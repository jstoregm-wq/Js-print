package com.example.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

data class PrinterDeviceInfo(
  val name: String,
  val address: String,
  val isPaired: Boolean,
)

enum class PrinterConnectionState {
  DISCONNECTED,
  CONNECTING,
  CONNECTED,
  PRINTING,
}

data class BluetoothPrinterUiState(
  val isBluetoothSupported: Boolean = true,
  val isBluetoothEnabled: Boolean = false,
  val hasPermission: Boolean = false,
  val connectionState: PrinterConnectionState = PrinterConnectionState.DISCONNECTED,
  val connectedDevice: PrinterDeviceInfo? = null,
  val pairedDevices: List<PrinterDeviceInfo> = emptyList(),
  val discoveredDevices: List<PrinterDeviceInfo> = emptyList(),
  val isScanning: Boolean = false,
  val statusMessage: String? = null,
)

class BluetoothPrinterManager(private val context: Context) {

  private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

  private val bluetoothAdapter: BluetoothAdapter? by lazy {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    manager?.adapter
  }

  private var activeSocket: BluetoothSocket? = null
  private var isReceiverRegistered = false

  private val _state = MutableStateFlow(BluetoothPrinterUiState())
  val state: StateFlow<BluetoothPrinterUiState> = _state.asStateFlow()

  private val discoveryReceiver =
    object : BroadcastReceiver() {
      @SuppressLint("MissingPermission")
      override fun onReceive(ctx: Context?, intent: Intent?) {
        when (intent?.action) {
          BluetoothDevice.ACTION_FOUND -> {
            val device: BluetoothDevice? =
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
              } else {
                @Suppress("DEPRECATION") intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
              }
            device?.let { d ->
              val address = d.address ?: return
              val name = safeDeviceName(d)
              val info = PrinterDeviceInfo(name = name, address = address, isPaired = false)
              _state.update { current ->
                val existsInPaired = current.pairedDevices.any { it.address == address }
                val existsInDiscovered = current.discoveredDevices.any { it.address == address }
                if (!existsInPaired && !existsInDiscovered) {
                  current.copy(discoveredDevices = current.discoveredDevices + info)
                } else {
                  current
                }
              }
            }
          }
          BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
            _state.update { it.copy(isScanning = false) }
          }
        }
      }
    }

  fun requiredPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      arrayOf(
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.BLUETOOTH_SCAN,
      )
    } else {
      arrayOf(
        Manifest.permission.BLUETOOTH,
        Manifest.permission.BLUETOOTH_ADMIN,
        Manifest.permission.ACCESS_FINE_LOCATION,
      )
    }
  }

  fun hasRequiredPermissions(): Boolean {
    return requiredPermissions().all { perm ->
      ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }
  }

  @SuppressLint("MissingPermission")
  fun refreshStatus() {
    val adapter = bluetoothAdapter
    val hasPerm = hasRequiredPermissions()
    if (adapter == null) {
      _state.update {
        it.copy(
          isBluetoothSupported = false,
          isBluetoothEnabled = false,
          hasPermission = hasPerm,
        )
      }
      return
    }
    val paired =
      if (hasPerm && adapter.isEnabled) {
        adapter.bondedDevices.orEmpty().map {
          PrinterDeviceInfo(
            name = safeDeviceName(it),
            address = it.address,
            isPaired = true,
          )
        }
      } else {
        emptyList()
      }
    _state.update {
      it.copy(
        isBluetoothSupported = true,
        isBluetoothEnabled = adapter.isEnabled,
        hasPermission = hasPerm,
        pairedDevices = paired.sortedBy { d -> d.name },
      )
    }
  }

  @SuppressLint("MissingPermission")
  fun startScan() {
    refreshStatus()
    val adapter = bluetoothAdapter ?: return
    if (!hasRequiredPermissions() || !adapter.isEnabled) return

    if (!isReceiverRegistered) {
      val filter =
        IntentFilter().apply {
          addAction(BluetoothDevice.ACTION_FOUND)
          addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
      ContextCompat.registerReceiver(
        context,
        discoveryReceiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      isReceiverRegistered = true
    }

    if (adapter.isDiscovering) {
      adapter.cancelDiscovery()
    }
    _state.update { it.copy(discoveredDevices = emptyList(), isScanning = true) }
    adapter.startDiscovery()
  }

  @SuppressLint("MissingPermission")
  fun stopScan() {
    val adapter = bluetoothAdapter ?: return
    if (hasRequiredPermissions() && adapter.isDiscovering) {
      adapter.cancelDiscovery()
    }
    _state.update { it.copy(isScanning = false) }
  }

  @SuppressLint("MissingPermission")
  suspend fun connect(address: String): Result<PrinterDeviceInfo> =
    withContext(Dispatchers.IO) {
      val adapter =
        bluetoothAdapter
          ?: return@withContext Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth"))
      if (!hasRequiredPermissions()) {
        return@withContext Result.failure(SecurityException("Izin Bluetooth belum diberikan"))
      }
      if (!adapter.isEnabled) {
        return@withContext Result.failure(IllegalStateException("Bluetooth belum aktif"))
      }

      stopScan()
      _state.update {
        it.copy(connectionState = PrinterConnectionState.CONNECTING, statusMessage = "Menghubungkan...")
      }

      try {
        closeSocketQuietly()
        val device = adapter.getRemoteDevice(address)
        val socket = createSocketWithFallback(device)
        socket.connect()
        activeSocket = socket
        val info =
          PrinterDeviceInfo(
            name = safeDeviceName(device),
            address = device.address,
            isPaired = device.bondState == BluetoothDevice.BOND_BONDED,
          )
        _state.update {
          it.copy(
            connectionState = PrinterConnectionState.CONNECTED,
            connectedDevice = info,
            statusMessage = "Terhubung ke ${info.name}",
          )
        }
        Result.success(info)
      } catch (e: Exception) {
        closeSocketQuietly()
        _state.update {
          it.copy(
            connectionState = PrinterConnectionState.DISCONNECTED,
            connectedDevice = null,
            statusMessage = "Gagal terhubung: ${e.localizedMessage ?: "Periksa printer"}",
          )
        }
        Result.failure(e)
      }
    }

  suspend fun printBytes(
    bytes: ByteArray,
    fallbackPrinterAddress: String? = null,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      if (!hasRequiredPermissions()) {
        return@withContext Result.failure(SecurityException("Izin Bluetooth diperlukan untuk mencetak"))
      }
      val adapter = bluetoothAdapter
      if (adapter == null || !adapter.isEnabled) {
        return@withContext Result.failure(IllegalStateException("Aktifkan Bluetooth terlebih dahulu"))
      }

      var socket = activeSocket
      if (socket == null || !socket.isConnected) {
        if (!fallbackPrinterAddress.isNullOrBlank()) {
          val connectResult = connect(fallbackPrinterAddress)
          if (connectResult.isFailure) {
            return@withContext Result.failure(
              connectResult.exceptionOrNull() ?: IOException("Tidak dapat terhubung ke printer"),
            )
          }
          socket = activeSocket
        } else {
          return@withContext Result.failure(IllegalStateException("Belum ada printer yang dipilih"))
        }
      }

      val connectedSocket =
        socket ?: return@withContext Result.failure(IOException("Koneksi printer terputus"))

      _state.update {
        it.copy(connectionState = PrinterConnectionState.PRINTING, statusMessage = "Mencetak struk...")
      }

      try {
        val output = connectedSocket.outputStream
        // Write in 512-byte chunks to avoid overflowing small thermal printer buffers
        val chunkSize = 512
        var offset = 0
        while (offset < bytes.size) {
          val count = minOf(chunkSize, bytes.size - offset)
          output.write(bytes, offset, count)
          output.flush()
          offset += count
          if (offset < bytes.size) {
            Thread.sleep(20)
          }
        }
        _state.update {
          it.copy(
            connectionState = PrinterConnectionState.CONNECTED,
            statusMessage = "Struk berhasil dicetak",
          )
        }
        Result.success(Unit)
      } catch (e: Exception) {
        closeSocketQuietly()
        _state.update {
          it.copy(
            connectionState = PrinterConnectionState.DISCONNECTED,
            connectedDevice = null,
            statusMessage = "Gagal mencetak: ${e.localizedMessage ?: "Koneksi terputus"}",
          )
        }
        Result.failure(e)
      }
    }

  fun disconnect() {
    closeSocketQuietly()
    _state.update {
      it.copy(
        connectionState = PrinterConnectionState.DISCONNECTED,
        connectedDevice = null,
        statusMessage = "Printer terputus",
      )
    }
  }

  private fun closeSocketQuietly() {
    try {
      activeSocket?.close()
    } catch (_: IOException) {}
    activeSocket = null
  }

  @SuppressLint("MissingPermission")
  private fun createSocketWithFallback(device: BluetoothDevice): BluetoothSocket {
    return try {
      device.createRfcommSocketToServiceRecord(sppUuid)
    } catch (_: Exception) {
      val method =
        device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
      method.invoke(device, 1) as BluetoothSocket
    }
  }

  @SuppressLint("MissingPermission")
  private fun safeDeviceName(device: BluetoothDevice): String {
    return try {
      device.name?.takeIf { it.isNotBlank() } ?: "Printer Thermal"
    } catch (_: SecurityException) {
      "Printer Thermal"
    }
  }
}
