package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ReceiptCategory
import com.example.data.preferences.AppSettings
import com.example.printer.BluetoothPrinterUiState

@Composable
fun PengaturanScreen(
  settings: AppSettings,
  printerState: BluetoothPrinterUiState,
  onSaveAdminFees: (Map<ReceiptCategory, Long>) -> Unit,
  onSaveStoreProfile: (String, String, String, String) -> Unit,
  onSavePrinterConfig: (Int, Int, Boolean) -> Unit,
  onOpenPrinterManager: () -> Unit,
  onTestPrint: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val adminFeeInputs = remember { mutableStateMapOf<ReceiptCategory, String>() }
  var storeName by remember { mutableStateOf(settings.storeName) }
  var storeAddress by remember { mutableStateOf(settings.storeAddress) }
  var storePhone by remember { mutableStateOf(settings.storePhone) }
  var receiptFooter by remember { mutableStateOf(settings.receiptFooter) }
  var paperWidthMm by remember { mutableIntStateOf(settings.paperWidthMm) }
  var feedLines by remember { mutableIntStateOf(settings.feedLines) }
  var showAdminOnToken by remember { mutableStateOf(settings.showAdminOnTokenReceipt) }

  LaunchedEffect(settings) {
    ReceiptCategory.entries.forEach { cat ->
      adminFeeInputs[cat] = settings.adminFor(cat).toString()
    }
    storeName = settings.storeName
    storeAddress = settings.storeAddress
    storePhone = settings.storePhone
    receiptFooter = settings.receiptFooter
    paperWidthMm = settings.paperWidthMm
    feedLines = settings.feedLines
    showAdminOnToken = settings.showAdminOnTokenReceipt
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Biaya Admin Otomatis per Kategori (1x Set)
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Biaya Admin Otomatis per Kategori",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Set 1x saja — otomatis ditambahkan ke Rp Bayar untuk semua tagihan di kategori masing-masing.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        ReceiptCategory.entries.forEach { category ->
          OutlinedTextField(
            value = adminFeeInputs[category] ?: category.defaultAdminFee.toString(),
            onValueChange = { raw ->
              adminFeeInputs[category] = raw.filter { it.isDigit() }
            },
            label = { Text("Admin ${category.label}") },
            prefix = { Text("Rp ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("setting_admin_${category.name}"),
          )
        }

        Button(
          onClick = {
            val mapped =
              ReceiptCategory.entries.associateWith { cat ->
                adminFeeInputs[cat]?.toLongOrNull() ?: cat.defaultAdminFee
              }
            onSaveAdminFees(mapped)
          },
          modifier = Modifier.fillMaxWidth().testTag("save_admin_fees_button"),
        ) {
          Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Simpan Biaya Admin Kategori")
        }
      }
    }

    // 2. Pengaturan Printer Thermal Bluetooth
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Bluetooth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text("Printer Thermal Bluetooth", style = MaterialTheme.typography.titleMedium)
            Text(
              text =
                printerState.connectedDevice?.let { "Terhubung: ${it.name}" }
                  ?: settings.printerName.takeIf { it.isNotBlank() }?.let { "Default: $it" }
                  ?: "Belum ada printer dipilih",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onOpenPrinterManager,
            modifier = Modifier.weight(1f),
          ) {
            Text("Pilih / Scan Printer")
          }
          OutlinedButton(
            onClick = onTestPrint,
            enabled =
              printerState.connectedDevice != null || settings.printerAddress.isNotBlank(),
          ) {
            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Test Print")
          }
        }

        Text("Lebar Kertas Thermal", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = paperWidthMm == 58,
            onClick = { paperWidthMm = 58 },
            label = { Text("58mm (32 kolom)") },
          )
          FilterChip(
            selected = paperWidthMm == 80,
            onClick = { paperWidthMm = 80 },
            label = { Text("80mm (48 kolom)") },
          )
        }

        Text("Baris Spasi Akhir Kertas ($feedLines baris)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(2, 3, 4, 5).forEach { count ->
            FilterChip(
              selected = feedLines == count,
              onClick = { feedLines = count },
              label = { Text("$count") },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Tampilkan Admin & Total di Struk Token", style = MaterialTheme.typography.bodyMedium)
            Text(
              text = "Baris Admin & Total Bayar ditampilkan di bawah rincian kWh.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = showAdminOnToken,
            onCheckedChange = { showAdminOnToken = it },
          )
        }

        OutlinedButton(
          onClick = { onSavePrinterConfig(paperWidthMm, feedLines, showAdminOnToken) },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Simpan Pengaturan Kertas")
        }
      }
    }

    // 3. Profil Toko / Header & Footer Struk
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Store,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Profil Toko & Footer Struk", style = MaterialTheme.typography.titleMedium)
        }

        OutlinedTextField(
          value = storeName,
          onValueChange = { storeName = it },
          label = { Text("Nama Toko / Konter") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("setting_store_name"),
        )
        OutlinedTextField(
          value = storeAddress,
          onValueChange = { storeAddress = it },
          label = { Text("Alamat Toko") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = storePhone,
          onValueChange = { storePhone = it },
          label = { Text("No. HP / WhatsApp") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = receiptFooter,
          onValueChange = { receiptFooter = it },
          label = { Text("Catatan Bawah Struk") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = { onSaveStoreProfile(storeName, storeAddress, storePhone, receiptFooter) },
          modifier = Modifier.fillMaxWidth().testTag("save_store_profile_button"),
        ) {
          Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Simpan Profil Toko")
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}
