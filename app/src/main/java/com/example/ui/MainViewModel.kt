package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.JsPrintApplication
import com.example.data.local.ProductEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils
import com.example.data.preferences.AppSettings
import com.example.ocr.OcrImageProcessor
import com.example.ocr.ParsedReceiptData
import com.example.ocr.ReceiptOcrParser
import com.example.printer.BluetoothPrinterUiState
import com.example.printer.EscPosReceiptFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
  CETAK("Cetak"),
  RIWAYAT("Riwayat"),
  PRODUK("Produk"),
  PENGATURAN("Pengaturan"),
}

data class ReceiptFormState(
  val category: ReceiptCategory = ReceiptCategory.TOKEN_LISTRIK,
  val productTitle: String = "",
  val customerId: String = "",
  val meterNumber: String = "",
  val customerName: String = "",
  val tariffPower: String = "",
  val tokenNumber: String = "",
  val kwhAmount: String = "",
  val billingPeriod: String = "",
  val standMeter: String = "",
  val baseAmount: Long = 20_000L,
  val adminFee: Long = ReceiptCategory.TOKEN_LISTRIK.defaultAdminFee,
  val adminOverridden: Boolean = false,
  val notes: String = "",
  val isOcrLoading: Boolean = false,
  val ocrStatusBanner: String? = null,
  val detectedRawAmount: Long = 0L,
  val lastInvoiceNo: String = "",
) {
  val totalAmount: Long
    get() = (baseAmount + adminFee).coerceAtLeast(0L)

  fun toPreviewTransaction(): TransactionEntity {
    val invoice =
      lastInvoiceNo.ifBlank {
        "JSP-${SimpleDateFormat("yyMMdd-HHmm", Locale.US).format(Date())}"
      }
    return TransactionEntity(
      invoiceNo = invoice,
      categoryName = category.name,
      productTitle = productTitle.ifBlank { category.label },
      customerId = customerId.trim(),
      meterNumber = meterNumber.trim(),
      customerName = customerName.trim(),
      tariffPower = tariffPower.trim(),
      tokenNumber = TokenNominalUtils.formatToken20Digits(tokenNumber),
      kwhAmount = kwhAmount.trim(),
      billingPeriod = billingPeriod.trim(),
      standMeter = standMeter.trim(),
      baseAmount = baseAmount,
      adminFee = adminFee,
      totalAmount = totalAmount,
      notes = notes.trim(),
      createdAt = System.currentTimeMillis(),
    )
  }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as JsPrintApplication
  private val repository = app.repository
  val printerManager = app.printerManager

  val settings: StateFlow<AppSettings> =
    repository.settings.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = AppSettings(),
    )

  val products: StateFlow<List<ProductEntity>> =
    repository.products.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val transactions: StateFlow<List<TransactionEntity>> =
    repository.transactions.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val printerState: StateFlow<BluetoothPrinterUiState> = printerManager.state

  private val _selectedTab = MutableStateFlow(AppTab.CETAK)
  val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

  private val _formState = MutableStateFlow(ReceiptFormState())
  val formState: StateFlow<ReceiptFormState> = _formState.asStateFlow()

  private val _showPrinterSheet = MutableStateFlow(false)
  val showPrinterSheet: StateFlow<Boolean> = _showPrinterSheet.asStateFlow()

  private val _snackbarMessages = MutableSharedFlow<String>()
  val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

  init {
    viewModelScope.launch { repository.ensureStarterProducts() }
    viewModelScope.launch {
      settings.collect { currentSettings ->
        _formState.update { form ->
          if (!form.adminOverridden) {
            form.copy(adminFee = currentSettings.adminFor(form.category))
          } else {
            form
          }
        }
      }
    }
    printerManager.refreshStatus()
  }

  fun selectTab(tab: AppTab) {
    _selectedTab.value = tab
  }

  fun openPrinterSheet() {
    printerManager.refreshStatus()
    _showPrinterSheet.value = true
  }

  fun closePrinterSheet() {
    printerManager.stopScan()
    _showPrinterSheet.value = false
  }

  fun selectCategory(category: ReceiptCategory) {
    val defaultAdmin = settings.value.adminFor(category)
    _formState.update { current ->
      val updatedBase =
        if (category == ReceiptCategory.TOKEN_LISTRIK) {
          if (current.baseAmount > 0L) TokenNominalUtils.roundToTokenNominal(current.baseAmount)
          else 20_000L
        } else {
          if (current.category == ReceiptCategory.TOKEN_LISTRIK) 0L else current.baseAmount
        }
      current.copy(
        category = category,
        baseAmount = updatedBase,
        adminFee = defaultAdmin,
        adminOverridden = false,
        ocrStatusBanner = null,
      )
    }
  }

  fun updateMeterNumber(value: String) {
    _formState.update { it.copy(meterNumber = value) }
  }

  fun updateCustomerId(value: String) {
    _formState.update { it.copy(customerId = value) }
  }

  fun updateCustomerName(value: String) {
    _formState.update { it.copy(customerName = value) }
  }

  fun updateTariffPower(value: String) {
    _formState.update { it.copy(tariffPower = value) }
  }

  fun updateTokenNumber(value: String) {
    val digitsOnly = value.filter { it.isDigit() }.take(20)
    _formState.update { it.copy(tokenNumber = TokenNominalUtils.formatToken20Digits(digitsOnly)) }
  }

  fun updateKwhAmount(value: String) {
    _formState.update { it.copy(kwhAmount = value) }
  }

  fun updateBillingPeriod(value: String) {
    _formState.update { it.copy(billingPeriod = value) }
  }

  fun updateStandMeter(value: String) {
    _formState.update { it.copy(standMeter = value) }
  }

  fun updateProductTitle(value: String) {
    _formState.update { it.copy(productTitle = value) }
  }

  fun updateNotes(value: String) {
    _formState.update { it.copy(notes = value) }
  }

  fun selectTokenNominal(nominal: Long) {
    _formState.update {
      it.copy(
        baseAmount = TokenNominalUtils.roundToTokenNominal(nominal),
        detectedRawAmount = 0L,
      )
    }
  }

  fun updateBaseAmount(rawInput: String) {
    val parsed = TokenNominalUtils.parseRupiahDigits(rawInput)
    _formState.update { it.copy(baseAmount = parsed) }
  }

  fun roundCurrentTokenAmountIfNeeded() {
    _formState.update { form ->
      if (form.category == ReceiptCategory.TOKEN_LISTRIK && form.baseAmount > 0L) {
        form.copy(baseAmount = TokenNominalUtils.roundToTokenNominal(form.baseAmount))
      } else {
        form
      }
    }
  }

  fun updateAdminFeeOverride(rawInput: String) {
    val parsed = TokenNominalUtils.parseRupiahDigits(rawInput)
    _formState.update { it.copy(adminFee = parsed, adminOverridden = true) }
  }

  fun resetAdminFeeToSetting() {
    _formState.update { form ->
      form.copy(
        adminFee = settings.value.adminFor(form.category),
        adminOverridden = false,
      )
    }
  }

  fun clearForm() {
    val category = _formState.value.category
    _formState.value =
      ReceiptFormState(
        category = category,
        baseAmount = if (category == ReceiptCategory.TOKEN_LISTRIK) 20_000L else 0L,
        adminFee = settings.value.adminFor(category),
      )
  }

  fun processSharedOrPickedImage(uri: Uri) {
    _selectedTab.value = AppTab.CETAK
    _formState.update {
      it.copy(isOcrLoading = true, ocrStatusBanner = "Membaca gambar dengan Auto OCR...")
    }
    viewModelScope.launch {
      val result = OcrImageProcessor.recognizeFromUri(app, uri)
      result
        .onSuccess { parsed -> applyParsedOcrData(parsed) }
        .onFailure { err ->
          _formState.update {
            it.copy(
              isOcrLoading = false,
              ocrStatusBanner = "OCR gagal membaca gambar: ${err.localizedMessage ?: "Coba gambar lebih jelas"}",
            )
          }
          emitMessage("Gagal membaca teks dari gambar")
        }
    }
  }

  fun processPastedText(rawText: String) {
    if (rawText.isBlank()) return
    _selectedTab.value = AppTab.CETAK
    val parsed = ReceiptOcrParser.parseOcrText(rawText)
    applyParsedOcrData(parsed)
  }

  private fun applyParsedOcrData(parsed: ParsedReceiptData) {
    val autoAdmin = settings.value.adminFor(parsed.category)
    val banner =
      if (parsed.category == ReceiptCategory.TOKEN_LISTRIK) {
        val nominalText = TokenNominalUtils.formatRupiah(parsed.roundedNominalOrBayar)
        val meterInfo =
          if (parsed.meterNumber.isNotBlank()) " • No. Meter ${parsed.meterNumber}" else ""
        val roundInfo =
          if (parsed.detectedRawAmount > 0L && parsed.detectedRawAmount != parsed.roundedNominalOrBayar) {
            " (dibulatkan dari ${TokenNominalUtils.formatRupiah(parsed.detectedRawAmount)})"
          } else {
            ""
          }
        "Token Listrik terdeteksi: $nominalText$roundInfo$meterInfo"
      } else {
        val idInfo = if (parsed.customerId.isNotBlank()) " • ID ${parsed.customerId}" else ""
        "${parsed.category.label} terdeteksi$idInfo"
      }

    _formState.value =
      ReceiptFormState(
        category = parsed.category,
        productTitle = parsed.productTitle,
        customerId = parsed.customerId,
        meterNumber = parsed.meterNumber,
        customerName = parsed.customerName,
        tariffPower = parsed.tariffPower,
        tokenNumber = parsed.tokenNumber,
        kwhAmount = parsed.kwhAmount,
        billingPeriod = parsed.billingPeriod,
        standMeter = parsed.standMeter,
        baseAmount = parsed.roundedNominalOrBayar,
        adminFee = autoAdmin,
        adminOverridden = false,
        isOcrLoading = false,
        ocrStatusBanner = banner,
        detectedRawAmount = parsed.detectedRawAmount,
      )
    viewModelScope.launch { emitMessage(banner) }
  }

  fun useProductInForm(product: ProductEntity) {
    val category = ReceiptCategory.fromName(product.categoryName)
    val base =
      if (category == ReceiptCategory.TOKEN_LISTRIK) {
        val raw = if (product.costPrice > 0L) product.costPrice else product.sellPrice
        if (raw > 0L) TokenNominalUtils.roundToTokenNominal(raw) else 20_000L
      } else {
        product.sellPrice
      }
    val admin =
      if (product.defaultAdminFee > 0L) product.defaultAdminFee
      else settings.value.adminFor(category)

    _formState.value =
      ReceiptFormState(
        category = category,
        productTitle = product.name,
        baseAmount = base,
        adminFee = admin,
        adminOverridden = product.defaultAdminFee > 0L,
        ocrStatusBanner = "Produk dipilih: ${product.name}",
      )
    _selectedTab.value = AppTab.CETAK
  }

  fun saveOnlyCurrentReceipt() {
    viewModelScope.launch {
      val tx = buildValidatedTransactionOrNull() ?: return@launch
      repository.recordTransaction(tx.copy(printedCount = 0))
      _formState.update { it.copy(lastInvoiceNo = tx.invoiceNo) }
      emitMessage("Transaksi ${tx.invoiceNo} disimpan ke Riwayat")
    }
  }

  fun printAndSaveCurrentReceipt() {
    viewModelScope.launch {
      val tx = buildValidatedTransactionOrNull() ?: return@launch
      val currentSettings = settings.value
      val printerAddress =
        printerState.value.connectedDevice?.address ?: currentSettings.printerAddress

      if (printerAddress.isBlank()) {
        // Save transaction to history so user never loses it, then prompt printer connection
        repository.recordTransaction(tx.copy(printedCount = 0))
        _formState.update { it.copy(lastInvoiceNo = tx.invoiceNo) }
        emitMessage("Pilih printer Bluetooth terlebih dahulu untuk mencetak")
        openPrinterSheet()
        return@launch
      }

      val escPosBytes = EscPosReceiptFormatter.buildEscPosBytes(tx, currentSettings)
      val printResult =
        printerManager.printBytes(escPosBytes, fallbackPrinterAddress = printerAddress)
      if (printResult.isSuccess) {
        repository.recordTransaction(tx.copy(printedCount = 1))
        _formState.update { it.copy(lastInvoiceNo = tx.invoiceNo) }
        emitMessage("Struk ${tx.invoiceNo} berhasil dicetak!")
      } else {
        repository.recordTransaction(tx.copy(printedCount = 0))
        _formState.update { it.copy(lastInvoiceNo = tx.invoiceNo) }
        val reason = printResult.exceptionOrNull()?.localizedMessage ?: "Printer tidak terjangkau"
        emitMessage("Tersimpan di Riwayat, gagal cetak: $reason")
        openPrinterSheet()
      }
    }
  }

  fun reprintTransaction(transaction: TransactionEntity) {
    viewModelScope.launch {
      val currentSettings = settings.value
      val printerAddress =
        printerState.value.connectedDevice?.address ?: currentSettings.printerAddress
      if (printerAddress.isBlank()) {
        emitMessage("Hubungkan printer Bluetooth terlebih dahulu")
        openPrinterSheet()
        return@launch
      }
      val bytes = EscPosReceiptFormatter.buildEscPosBytes(transaction, currentSettings)
      val result = printerManager.printBytes(bytes, fallbackPrinterAddress = printerAddress)
      if (result.isSuccess) {
        repository.incrementPrintCount(transaction.id)
        emitMessage("Cetak ulang struk ${transaction.invoiceNo} berhasil!")
      } else {
        emitMessage(
          "Gagal cetak ulang: ${result.exceptionOrNull()?.localizedMessage ?: "Periksa printer"}",
        )
        openPrinterSheet()
      }
    }
  }

  fun loadTransactionToEditor(transaction: TransactionEntity) {
    val category = transaction.category
    _formState.value =
      ReceiptFormState(
        category = category,
        productTitle = transaction.productTitle,
        customerId = transaction.customerId,
        meterNumber = transaction.meterNumber,
        customerName = transaction.customerName,
        tariffPower = transaction.tariffPower,
        tokenNumber = transaction.tokenNumber,
        kwhAmount = transaction.kwhAmount,
        billingPeriod = transaction.billingPeriod,
        standMeter = transaction.standMeter,
        baseAmount = transaction.baseAmount,
        adminFee = transaction.adminFee,
        adminOverridden = true,
        notes = transaction.notes,
        ocrStatusBanner = "Dimuat dari riwayat ${transaction.invoiceNo}",
      )
    _selectedTab.value = AppTab.CETAK
  }

  fun deleteTransaction(id: Long) {
    viewModelScope.launch {
      repository.deleteTransaction(id)
      emitMessage("Transaksi dihapus")
    }
  }

  fun saveProduct(product: ProductEntity) {
    viewModelScope.launch {
      repository.saveProduct(product)
      emitMessage("Produk \"${product.name}\" disimpan")
    }
  }

  fun deleteProduct(id: Long) {
    viewModelScope.launch {
      repository.deleteProduct(id)
      emitMessage("Produk dihapus")
    }
  }

  fun saveAdminFees(fees: Map<ReceiptCategory, Long>) {
    viewModelScope.launch {
      repository.saveAdminFees(fees)
      emitMessage("Pengaturan biaya admin per kategori disimpan")
    }
  }

  fun saveStoreProfile(
    storeName: String,
    storeAddress: String,
    storePhone: String,
    receiptFooter: String,
  ) {
    viewModelScope.launch {
      repository.saveStoreProfile(storeName, storeAddress, storePhone, receiptFooter)
      emitMessage("Profil toko disimpan")
    }
  }

  fun savePrinterConfig(paperWidthMm: Int, feedLines: Int, showAdminOnToken: Boolean) {
    viewModelScope.launch {
      repository.savePrinterConfig(paperWidthMm, feedLines, showAdminOnToken)
      emitMessage("Pengaturan kertas & struk disimpan")
    }
  }

  fun connectPrinter(address: String) {
    viewModelScope.launch {
      val res = printerManager.connect(address)
      res
        .onSuccess { device ->
          repository.savePrinterDevice(device.name, device.address)
          emitMessage("Terhubung ke ${device.name}")
        }
        .onFailure { err ->
          emitMessage("Gagal menghubungkan printer: ${err.localizedMessage ?: "Coba lagi"}")
        }
    }
  }

  fun testPrint() {
    viewModelScope.launch {
      val currentSettings = settings.value
      val address = printerState.value.connectedDevice?.address ?: currentSettings.printerAddress
      if (address.isBlank()) {
        emitMessage("Pilih printer Bluetooth terlebih dahulu")
        return@launch
      }
      val bytes = EscPosReceiptFormatter.buildTestPrintBytes(currentSettings)
      val res = printerManager.printBytes(bytes, fallbackPrinterAddress = address)
      res
        .onSuccess { emitMessage("Test print berhasil dikirim ke printer") }
        .onFailure { err ->
          emitMessage("Test print gagal: ${err.localizedMessage ?: "Periksa koneksi printer"}")
        }
    }
  }

  private suspend fun buildValidatedTransactionOrNull(): TransactionEntity? {
    val form = _formState.value
    if (form.category == ReceiptCategory.TOKEN_LISTRIK) {
      val cleanToken = form.tokenNumber.filter { it.isDigit() }
      if (cleanToken.isNotBlank() && cleanToken.length != 20) {
        emitMessage("Nomor token harus 20 digit (saat ini ${cleanToken.length} digit)")
        return null
      }
      if (cleanToken.isBlank() && form.meterNumber.isBlank() && form.customerId.isBlank()) {
        emitMessage("Isi Nomor Token atau No. Meter / ID Pelanggan terlebih dahulu")
        return null
      }
    } else {
      if (form.baseAmount <= 0L) {
        emitMessage("Masukkan nominal Rp Bayar terlebih dahulu")
        return null
      }
    }

    val roundedBase =
      if (form.category == ReceiptCategory.TOKEN_LISTRIK) {
        TokenNominalUtils.roundToTokenNominal(form.baseAmount)
      } else {
        form.baseAmount
      }

    val invoiceNo =
      "JSP-${SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())}"

    return TransactionEntity(
      invoiceNo = invoiceNo,
      categoryName = form.category.name,
      productTitle = form.productTitle.ifBlank { form.category.label },
      customerId = form.customerId.trim(),
      meterNumber = form.meterNumber.trim(),
      customerName = form.customerName.trim(),
      tariffPower = form.tariffPower.trim(),
      tokenNumber = TokenNominalUtils.formatToken20Digits(form.tokenNumber),
      kwhAmount = form.kwhAmount.trim(),
      billingPeriod = form.billingPeriod.trim(),
      standMeter = form.standMeter.trim(),
      baseAmount = roundedBase,
      adminFee = form.adminFee,
      totalAmount = roundedBase + form.adminFee,
      notes = form.notes.trim(),
      createdAt = System.currentTimeMillis(),
    )
  }

  private suspend fun emitMessage(message: String) {
    _snackbarMessages.emit(message)
  }
}
