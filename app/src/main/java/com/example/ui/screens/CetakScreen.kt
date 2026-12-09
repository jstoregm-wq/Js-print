package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils
import com.example.data.preferences.AppSettings
import com.example.printer.BluetoothPrinterUiState
import com.example.printer.EscPosReceiptFormatter
import com.example.printer.PrinterConnectionState
import com.example.ui.ReceiptFormState
import com.example.ui.components.ReceiptPreviewCard
import com.example.ui.theme.ReceiptMonoFamily

@Composable
fun CetakScreen(
  formState: ReceiptFormState,
  settings: AppSettings,
  printerState: BluetoothPrinterUiState,
  onSelectCategory: (ReceiptCategory) -> Unit,
  onPickImageUri: (android.net.Uri) -> Unit,
  onPasteText: (String) -> Unit,
  onUpdateMeterNumber: (String) -> Unit,
  onUpdateCustomerId: (String) -> Unit,
  onUpdateCustomerName: (String) -> Unit,
  onUpdateTariffPower: (String) -> Unit,
  onUpdateTokenNumber: (String) -> Unit,
  onUpdateKwhAmount: (String) -> Unit,
  onUpdateBillingPeriod: (String) -> Unit,
  onUpdateStandMeter: (String) -> Unit,
  onUpdateProductTitle: (String) -> Unit,
  onUpdateNotes: (String) -> Unit,
  onSelectTokenNominal: (Long) -> Unit,
  onUpdateBaseAmount: (String) -> Unit,
  onRoundTokenAmount: () -> Unit,
  onUpdateAdminFee: (String) -> Unit,
  onResetAdminFee: () -> Unit,
  onClearForm: () -> Unit,
  onSaveOnly: () -> Unit,
  onPrintAndSave: () -> Unit,
  onOpenAdminSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showPasteDialog by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onPickImageUri(uri)
      }
    }

  val previewTx =
    remember(formState, settings) { formState.toPreviewTransaction() }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 820.dp

    if (isWide) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        Column(
          modifier =
            Modifier.weight(1.25f)
              .verticalScroll(rememberScrollState())
              .padding(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          OcrHeroBanner(
            isOcrLoading = formState.isOcrLoading,
            ocrStatusBanner = formState.ocrStatusBanner,
            onScanPhoto = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            onOpenPaste = { showPasteDialog = true },
          )
          CategorySelectorRow(
            selected = formState.category,
            onSelect = onSelectCategory,
          )
          ReceiptFormCard(
            formState = formState,
            settings = settings,
            onUpdateMeterNumber = onUpdateMeterNumber,
            onUpdateCustomerId = onUpdateCustomerId,
            onUpdateCustomerName = onUpdateCustomerName,
            onUpdateTariffPower = onUpdateTariffPower,
            onUpdateTokenNumber = onUpdateTokenNumber,
            onUpdateKwhAmount = onUpdateKwhAmount,
            onUpdateBillingPeriod = onUpdateBillingPeriod,
            onUpdateStandMeter = onUpdateStandMeter,
            onUpdateProductTitle = onUpdateProductTitle,
            onUpdateNotes = onUpdateNotes,
            onSelectTokenNominal = onSelectTokenNominal,
            onUpdateBaseAmount = onUpdateBaseAmount,
            onRoundTokenAmount = onRoundTokenAmount,
            onUpdateAdminFee = onUpdateAdminFee,
            onResetAdminFee = onResetAdminFee,
            onClearForm = onClearForm,
            onOpenAdminSettings = onOpenAdminSettings,
          )
          PrintActionButtons(
            isPrinting = printerState.connectionState == PrinterConnectionState.PRINTING,
            onPrintAndSave = onPrintAndSave,
            onSaveOnly = onSaveOnly,
            onShareText = {
              val shareText = EscPosReceiptFormatter.buildShareText(previewTx, settings)
              val sendIntent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
              context.startActivity(Intent.createChooser(sendIntent, "Bagikan Struk"))
            },
          )
        }

        Column(
          modifier =
            Modifier.weight(0.95f)
              .verticalScroll(rememberScrollState())
              .padding(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Pratinjau Struk (${settings.paperWidthMm}mm)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          ReceiptPreviewCard(transaction = previewTx, settings = settings)
        }
      }
    } else {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        OcrHeroBanner(
          isOcrLoading = formState.isOcrLoading,
          ocrStatusBanner = formState.ocrStatusBanner,
          onScanPhoto = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          onOpenPaste = { showPasteDialog = true },
        )

        CategorySelectorRow(
          selected = formState.category,
          onSelect = onSelectCategory,
        )

        ReceiptFormCard(
          formState = formState,
          settings = settings,
          onUpdateMeterNumber = onUpdateMeterNumber,
          onUpdateCustomerId = onUpdateCustomerId,
          onUpdateCustomerName = onUpdateCustomerName,
          onUpdateTariffPower = onUpdateTariffPower,
          onUpdateTokenNumber = onUpdateTokenNumber,
          onUpdateKwhAmount = onUpdateKwhAmount,
          onUpdateBillingPeriod = onUpdateBillingPeriod,
          onUpdateStandMeter = onUpdateStandMeter,
          onUpdateProductTitle = onUpdateProductTitle,
          onUpdateNotes = onUpdateNotes,
          onSelectTokenNominal = onSelectTokenNominal,
          onUpdateBaseAmount = onUpdateBaseAmount,
          onRoundTokenAmount = onRoundTokenAmount,
          onUpdateAdminFee = onUpdateAdminFee,
          onResetAdminFee = onResetAdminFee,
          onClearForm = onClearForm,
          onOpenAdminSettings = onOpenAdminSettings,
        )

        PrintActionButtons(
          isPrinting = printerState.connectionState == PrinterConnectionState.PRINTING,
          onPrintAndSave = onPrintAndSave,
          onSaveOnly = onSaveOnly,
          onShareText = {
            val shareText = EscPosReceiptFormatter.buildShareText(previewTx, settings)
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
              }
            context.startActivity(Intent.createChooser(sendIntent, "Bagikan Struk"))
          },
        )

        Text(
          text = "Pratinjau Struk (${settings.paperWidthMm}mm)",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 4.dp),
        )
        ReceiptPreviewCard(transaction = previewTx, settings = settings)
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showPasteDialog) {
    PasteOcrTextDialog(
      onDismiss = { showPasteDialog = false },
      onConfirm = { pasted ->
        showPasteDialog = false
        onPasteText(pasted)
      },
    )
  }
}

@Composable
private fun OcrHeroBanner(
  isOcrLoading: Boolean,
  ocrStatusBanner: String?,
  onScanPhoto: () -> Unit,
  onOpenPaste: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_umkm_banner),
        contentDescription = "Ilustrasi kasir UMKM jsprint",
        contentScale = ContentScale.Crop,
        alpha = 0.22f,
        modifier = Modifier.matchParentSize().clip(MaterialTheme.shapes.large),
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.horizontalGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                ),
              ),
            ),
      )
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color(0xFFFDE68A),
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Auto OCR Foto ke Struk Instan",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
        }
        Text(
          text = "Share foto dari WhatsApp/Galeri atau pilih gambar di sini. Nomor meter, ID pelanggan, token & nominal otomatis terbaca.",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.92f),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onScanPhoto,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f).testTag("pick_ocr_image_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PhotoLibrary,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pilih Foto Struk", maxLines = 1)
          }
          OutlinedButton(
            onClick = onOpenPaste,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.testTag("paste_ocr_text_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentPaste,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tempel Teks", maxLines = 1)
          }
        }

        AnimatedVisibility(visible = isOcrLoading) {
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small),
            color = Color(0xFFFDE68A),
            trackColor = Color.White.copy(alpha = 0.25f),
          )
        }

        AnimatedVisibility(visible = !ocrStatusBanner.isNullOrBlank()) {
          Surface(
            color = Color.Black.copy(alpha = 0.28f),
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = ocrStatusBanner.orEmpty(),
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFFEF3C7),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CategorySelectorRow(
  selected: ReceiptCategory,
  onSelect: (ReceiptCategory) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    ReceiptCategory.entries.forEach { category ->
      val isSelected = category == selected
      FilterChip(
        selected = isSelected,
        onClick = { onSelect(category) },
        leadingIcon = {
          Icon(
            imageVector = categoryIcon(category),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        label = { Text(category.shortLabel) },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.testTag("category_chip_${category.name}"),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptFormCard(
  formState: ReceiptFormState,
  settings: AppSettings,
  onUpdateMeterNumber: (String) -> Unit,
  onUpdateCustomerId: (String) -> Unit,
  onUpdateCustomerName: (String) -> Unit,
  onUpdateTariffPower: (String) -> Unit,
  onUpdateTokenNumber: (String) -> Unit,
  onUpdateKwhAmount: (String) -> Unit,
  onUpdateBillingPeriod: (String) -> Unit,
  onUpdateStandMeter: (String) -> Unit,
  onUpdateProductTitle: (String) -> Unit,
  onUpdateNotes: (String) -> Unit,
  onSelectTokenNominal: (Long) -> Unit,
  onUpdateBaseAmount: (String) -> Unit,
  onRoundTokenAmount: () -> Unit,
  onUpdateAdminFee: (String) -> Unit,
  onResetAdminFee: () -> Unit,
  onClearForm: () -> Unit,
  onOpenAdminSettings: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Form ${formState.category.label}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        TextButton(onClick = onClearForm) {
          Icon(
            imageVector = Icons.Rounded.Clear,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Reset")
        }
      }

      if (formState.category == ReceiptCategory.TOKEN_LISTRIK) {
        OutlinedTextField(
          value = formState.meterNumber,
          onValueChange = onUpdateMeterNumber,
          label = { Text("Nomor Meter") },
          placeholder = { Text("Contoh: 14201234567") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_meter_number"),
        )

        OutlinedTextField(
          value = formState.customerId,
          onValueChange = onUpdateCustomerId,
          label = { Text("ID Pelanggan (ID Pel)") },
          placeholder = { Text("Contoh: 538210123456") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_customer_id"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = formState.customerName,
            onValueChange = onUpdateCustomerName,
            label = { Text("Nama Pelanggan") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            singleLine = true,
            modifier = Modifier.weight(1.3f).testTag("input_customer_name"),
          )
          OutlinedTextField(
            value = formState.tariffPower,
            onValueChange = onUpdateTariffPower,
            label = { Text("Tarif / Daya") },
            placeholder = { Text("R1/900 VA") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_tariff_power"),
          )
        }

        OutlinedTextField(
          value = formState.tokenNumber,
          onValueChange = onUpdateTokenNumber,
          label = { Text("Nomor Token (20 Digit)") },
          placeholder = { Text("XXXX XXXX XXXX XXXX XXXX") },
          supportingText = {
            val count = formState.tokenNumber.count { it.isDigit() }
            Text("$count / 20 digit (otomatis dipisah spasi per 4 digit)")
          },
          textStyle =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = ReceiptMonoFamily,
              fontWeight = FontWeight.Bold,
            ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_token_number"),
        )

        Text(
          text = "Nominal Token (Otomatis Bulat Standar PLN)",
          style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          TokenNominalUtils.ALLOWED_NOMINALS.forEach { nominal ->
            val selected = formState.baseAmount == nominal
            FilterChip(
              selected = selected,
              onClick = { onSelectTokenNominal(nominal) },
              label = { Text(TokenNominalUtils.formatNumberOnly(nominal)) },
              modifier = Modifier.testTag("nominal_chip_$nominal"),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          OutlinedTextField(
            value = if (formState.baseAmount > 0L) formState.baseAmount.toString() else "",
            onValueChange = onUpdateBaseAmount,
            label = { Text("Nominal Terdeteksi") },
            prefix = { Text("Rp ") },
            trailingIcon = {
              TextButton(onClick = onRoundTokenAmount) { Text("Bulatkan") }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1.2f).testTag("input_token_nominal"),
          )
          OutlinedTextField(
            value = formState.kwhAmount,
            onValueChange = onUpdateKwhAmount,
            label = { Text("Jml kWh (Opsional)") },
            placeholder = { Text("Kosong jika tdk ada") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_kwh_amount"),
          )
        }
      } else {
        // Tagihan Listrik / PDAM / IndiHome / Kartu Halo / PPOB
        if (formState.category == ReceiptCategory.PPOB) {
          OutlinedTextField(
            value = formState.productTitle,
            onValueChange = onUpdateProductTitle,
            label = { Text("Nama Produk / Layanan PPOB") },
            placeholder = { Text("Contoh: BPJS Kesehatan / Angsuran FIF") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_product_title"),
          )
        }

        OutlinedTextField(
          value = formState.customerId,
          onValueChange = onUpdateCustomerId,
          label = {
            Text(
              when (formState.category) {
                ReceiptCategory.KARTU_HALO -> "Nomor Kartu Halo"
                ReceiptCategory.INDIHOME -> "Nomor Internet / ID Pelanggan"
                ReceiptCategory.PDAM -> "Nomor Sambungan / ID Pelanggan"
                else -> "ID Pelanggan (ID Pel)"
              },
            )
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_customer_id"),
        )

        OutlinedTextField(
          value = formState.customerName,
          onValueChange = onUpdateCustomerName,
          label = { Text("Nama Pelanggan") },
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_customer_name"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = formState.billingPeriod,
            onValueChange = onUpdateBillingPeriod,
            label = { Text("Periode / BL-TH") },
            placeholder = { Text("DES 2026") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          if (
            formState.category == ReceiptCategory.TAGIHAN_LISTRIK ||
              formState.category == ReceiptCategory.PDAM
          ) {
            OutlinedTextField(
              value = formState.standMeter,
              onValueChange = onUpdateStandMeter,
              label = { Text("Stand Meter / Kubik") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }

        if (formState.category == ReceiptCategory.TAGIHAN_LISTRIK) {
          OutlinedTextField(
            value = formState.tariffPower,
            onValueChange = onUpdateTariffPower,
            label = { Text("Tarif / Daya") },
            placeholder = { Text("R1/1300 VA") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        OutlinedTextField(
          value = if (formState.baseAmount > 0L) formState.baseAmount.toString() else "",
          onValueChange = onUpdateBaseAmount,
          label = { Text("Rp Bayar / Tagihan Pokok") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("input_rp_bayar"),
        )
      }

      // Admin Fee & Total Summary Row
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Biaya Admin (${formState.category.shortLabel})",
                style = MaterialTheme.typography.labelLarge,
              )
              Text(
                text =
                  if (formState.adminOverridden) {
                    "Diubah manual • Default: ${TokenNominalUtils.formatRupiah(settings.adminFor(formState.category))}"
                  } else {
                    "Otomatis dari Pengaturan"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = onOpenAdminSettings) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Atur admin kategori",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = formState.adminFee.toString(),
              onValueChange = onUpdateAdminFee,
              label = { Text("Admin") },
              prefix = { Text("Rp ") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("input_admin_fee"),
            )
            if (formState.adminOverridden) {
              TextButton(onClick = onResetAdminFee) { Text("Ikuti Pengaturan") }
            }
            Column(
              horizontalAlignment = Alignment.End,
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = "Total Bayar",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = TokenNominalUtils.formatRupiah(formState.totalAmount),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      if (formState.category == ReceiptCategory.PPOB) {
        OutlinedTextField(
          value = formState.notes,
          onValueChange = onUpdateNotes,
          label = { Text("Catatan (Opsional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun PrintActionButtons(
  isPrinting: Boolean,
  onPrintAndSave: () -> Unit,
  onSaveOnly: () -> Unit,
  onShareText: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Button(
      onClick = onPrintAndSave,
      enabled = !isPrinting,
      shape = MaterialTheme.shapes.medium,
      contentPadding = PaddingValues(vertical = 15.dp),
      modifier = Modifier.fillMaxWidth().testTag("print_bluetooth_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Print,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (isPrinting) "Sedang Mencetak..." else "Cetak Struk Bluetooth",
        style = MaterialTheme.typography.titleMedium,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onSaveOnly,
        modifier = Modifier.weight(1f).testTag("save_only_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.BookmarkAdd,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Simpan Riwayat")
      }
      OutlinedButton(
        onClick = onShareText,
        modifier = Modifier.weight(1f).testTag("share_receipt_text_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Share,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Bagikan Teks")
      }
    }
  }
}

@Composable
private fun PasteOcrTextDialog(
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tempel Teks Struk / Pesan WA") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Tempel teks token listrik atau tagihan dari WhatsApp/aplikasi PPOB untuk diisi otomatis ke form struk.",
          style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          placeholder = { Text("Contoh:\nNo Meter: 14201234567\nNama: BUDI\nToken: 1234 5678 9012 3456 7890\nRp 52.500") },
          minLines = 5,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("paste_text_field"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(text) },
        enabled = text.isNotBlank(),
      ) {
        Text("Proses Otomatis")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

fun categoryIcon(category: ReceiptCategory): ImageVector {
  return when (category) {
    ReceiptCategory.TOKEN_LISTRIK -> Icons.Rounded.ElectricBolt
    ReceiptCategory.TAGIHAN_LISTRIK -> Icons.Rounded.Bolt
    ReceiptCategory.PDAM -> Icons.Rounded.WaterDrop
    ReceiptCategory.INDIHOME -> Icons.Rounded.Router
    ReceiptCategory.KARTU_HALO -> Icons.Rounded.PhoneAndroid
    ReceiptCategory.PPOB -> Icons.Rounded.ReceiptLong
  }
}
