package com.example.ui.components

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppSettings
import com.example.printer.BluetoothPrinterUiState
import com.example.printer.PrinterConnectionState
import com.example.printer.PrinterDeviceInfo
import com.example.ui.theme.StatusSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothPrinterSheet(
  printerState: BluetoothPrinterUiState,
  settings: AppSettings,
  requiredPermissions: Array<String>,
  onDismiss: () -> Unit,
  onRefreshStatus: () -> Unit,
  onStartScan: () -> Unit,
  onConnectDevice: (PrinterDeviceInfo) -> Unit,
  onDisconnect: () -> Unit,
  onTestPrint: () -> Unit,
  onSelectPaperWidth: (Int) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      onRefreshStatus()
    }

  val enableBtLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      onRefreshStatus()
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector =
              if (printerState.connectionState == PrinterConnectionState.CONNECTED) {
                Icons.Rounded.BluetoothConnected
              } else {
                Icons.Rounded.Bluetooth
              },
            contentDescription = "Printer Bluetooth",
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Printer Thermal Bluetooth",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text =
                printerState.connectedDevice?.let { "Terhubung: ${it.name}" }
                  ?: settings.printerName.takeIf { it.isNotBlank() }?.let { "Tersimpan: $it" }
                  ?: "Belum ada printer terhubung",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (printerState.connectedDevice != null) {
          OutlinedButton(onClick = onDisconnect) { Text("Putus") }
        }
      }

      // Paper width quick switcher & Test Print
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = settings.paperWidthMm == 58,
          onClick = { onSelectPaperWidth(58) },
          label = { Text("Kertas 58mm") },
        )
        FilterChip(
          selected = settings.paperWidthMm == 80,
          onClick = { onSelectPaperWidth(80) },
          label = { Text("Kertas 80mm") },
        )
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(
          onClick = onTestPrint,
          enabled =
            printerState.connectedDevice != null || settings.printerAddress.isNotBlank(),
          modifier = Modifier.testTag("test_print_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Print,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Test")
        }
      }

      if (!printerState.isBluetoothSupported) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(
            text = "Perangkat ini tidak memiliki modul Bluetooth.",
            modifier = Modifier.padding(14.dp),
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      } else if (!printerState.hasPermission) {
        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
              text = "Izin Bluetooth Diperlukan",
              style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Izinkan akses Bluetooth agar jsprint dapat menemukan dan mencetak ke printer thermal.",
              style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = { permissionLauncher.launch(requiredPermissions) },
              modifier = Modifier.testTag("grant_bluetooth_permission_button"),
            ) {
              Text("Izinkan Bluetooth")
            }
          }
        }
      } else if (!printerState.isBluetoothEnabled) {
        Card(
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
              text = "Bluetooth Nonaktif",
              style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Aktifkan Bluetooth untuk melihat daftar printer thermal yang sudah dipasangkan.",
              style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = {
                enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
              },
              modifier = Modifier.testTag("enable_bluetooth_button"),
            ) {
              Text("Aktifkan Bluetooth")
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onStartScan,
            enabled = !printerState.isScanning,
            modifier = Modifier.weight(1f).testTag("scan_printer_button"),
          ) {
            if (printerState.isScanning) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Memindai...")
            } else {
              Icon(
                imageVector = Icons.Rounded.BluetoothSearching,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Cari Printer")
            }
          }
          OutlinedButton(onClick = onRefreshStatus) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Muat ulang daftar",
              modifier = Modifier.size(18.dp),
            )
          }
        }

        if (printerState.connectionState == PrinterConnectionState.CONNECTING) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 4.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text("Menghubungkan ke printer...", style = MaterialTheme.typography.bodySmall)
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(260.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (printerState.pairedDevices.isEmpty() && printerState.discoveredDevices.isEmpty()) {
            item {
              Text(
                text =
                  "Belum ada printer ditemukan. Pastikan printer thermal sudah menyala dan dipasangkan di Pengaturan Bluetooth HP atau tekan 'Cari Printer'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
              )
            }
          } else {
            if (printerState.pairedDevices.isNotEmpty()) {
              item {
                Text(
                  text = "Perangkat Terpasang (Paired)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              items(printerState.pairedDevices, key = { "paired_${it.address}" }) { device ->
                val isConnected = printerState.connectedDevice?.address == device.address
                PrinterDeviceRow(
                  device = device,
                  isConnected = isConnected,
                  onClick = { onConnectDevice(device) },
                )
              }
            }
            if (printerState.discoveredDevices.isNotEmpty()) {
              item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                  text = "Perangkat Ditemukan",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              items(printerState.discoveredDevices, key = { "disc_${it.address}" }) { device ->
                PrinterDeviceRow(
                  device = device,
                  isConnected = false,
                  onClick = { onConnectDevice(device) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PrinterDeviceRow(
  device: PrinterDeviceInfo,
  isConnected: Boolean,
  onClick: () -> Unit,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .testTag("printer_device_${device.address}"),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isConnected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = device.name,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = device.address,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (isConnected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = "Terhubung",
          tint = StatusSuccess,
        )
      } else {
        Text(
          text = "Hubungkan",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}
