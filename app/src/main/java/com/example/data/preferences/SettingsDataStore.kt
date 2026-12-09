package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ReceiptCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jsPrintDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "jsprint_settings")

data class AppSettings(
  val storeName: String = "TOKO BERKAH PPOB",
  val storeAddress: String = "Jl. Raya UMKM No. 12",
  val storePhone: String = "0812-3456-7890",
  val receiptFooter: String = "Terima kasih telah bertransaksi.\nSimpan struk ini sebagai bukti sah.",
  val printerName: String = "",
  val printerAddress: String = "",
  val paperWidthMm: Int = 58,
  val feedLines: Int = 3,
  val showAdminOnTokenReceipt: Boolean = true,
  val adminFees: Map<ReceiptCategory, Long> =
    ReceiptCategory.entries.associateWith { it.defaultAdminFee },
) {
  fun adminFor(category: ReceiptCategory): Long {
    return adminFees[category] ?: category.defaultAdminFee
  }
}

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val STORE_NAME = stringPreferencesKey("store_name")
    val STORE_ADDRESS = stringPreferencesKey("store_address")
    val STORE_PHONE = stringPreferencesKey("store_phone")
    val RECEIPT_FOOTER = stringPreferencesKey("receipt_footer")
    val PRINTER_NAME = stringPreferencesKey("printer_name")
    val PRINTER_ADDRESS = stringPreferencesKey("printer_address")
    val PAPER_WIDTH_MM = intPreferencesKey("paper_width_mm")
    val FEED_LINES = intPreferencesKey("feed_lines")
    val SHOW_ADMIN_ON_TOKEN = booleanPreferencesKey("show_admin_on_token")
    val ADMIN_TOKEN_LISTRIK = longPreferencesKey("admin_token_listrik")
    val ADMIN_TAGIHAN_LISTRIK = longPreferencesKey("admin_tagihan_listrik")
    val ADMIN_PDAM = longPreferencesKey("admin_pdam")
    val ADMIN_INDIHOME = longPreferencesKey("admin_indihome")
    val ADMIN_KARTU_HALO = longPreferencesKey("admin_kartu_halo")
    val ADMIN_PPOB = longPreferencesKey("admin_ppob")
  }

  val settingsFlow: Flow<AppSettings> =
    context.jsPrintDataStore.data.map { prefs ->
      val fees =
        mapOf(
          ReceiptCategory.TOKEN_LISTRIK to
            (prefs[Keys.ADMIN_TOKEN_LISTRIK] ?: ReceiptCategory.TOKEN_LISTRIK.defaultAdminFee),
          ReceiptCategory.TAGIHAN_LISTRIK to
            (prefs[Keys.ADMIN_TAGIHAN_LISTRIK] ?: ReceiptCategory.TAGIHAN_LISTRIK.defaultAdminFee),
          ReceiptCategory.PDAM to (prefs[Keys.ADMIN_PDAM] ?: ReceiptCategory.PDAM.defaultAdminFee),
          ReceiptCategory.INDIHOME to
            (prefs[Keys.ADMIN_INDIHOME] ?: ReceiptCategory.INDIHOME.defaultAdminFee),
          ReceiptCategory.KARTU_HALO to
            (prefs[Keys.ADMIN_KARTU_HALO] ?: ReceiptCategory.KARTU_HALO.defaultAdminFee),
          ReceiptCategory.PPOB to (prefs[Keys.ADMIN_PPOB] ?: ReceiptCategory.PPOB.defaultAdminFee),
        )
      AppSettings(
        storeName = prefs[Keys.STORE_NAME] ?: "TOKO BERKAH PPOB",
        storeAddress = prefs[Keys.STORE_ADDRESS] ?: "Jl. Raya UMKM No. 12",
        storePhone = prefs[Keys.STORE_PHONE] ?: "0812-3456-7890",
        receiptFooter =
          prefs[Keys.RECEIPT_FOOTER]
            ?: "Terima kasih telah bertransaksi.\nSimpan struk ini sebagai bukti sah.",
        printerName = prefs[Keys.PRINTER_NAME] ?: "",
        printerAddress = prefs[Keys.PRINTER_ADDRESS] ?: "",
        paperWidthMm = prefs[Keys.PAPER_WIDTH_MM] ?: 58,
        feedLines = prefs[Keys.FEED_LINES] ?: 3,
        showAdminOnTokenReceipt = prefs[Keys.SHOW_ADMIN_ON_TOKEN] ?: true,
        adminFees = fees,
      )
    }

  suspend fun saveStoreProfile(
    storeName: String,
    storeAddress: String,
    storePhone: String,
    receiptFooter: String,
  ) {
    context.jsPrintDataStore.edit { prefs ->
      prefs[Keys.STORE_NAME] = storeName.trim().ifEmpty { "TOKO BERKAH PPOB" }
      prefs[Keys.STORE_ADDRESS] = storeAddress.trim()
      prefs[Keys.STORE_PHONE] = storePhone.trim()
      prefs[Keys.RECEIPT_FOOTER] = receiptFooter.trim()
    }
  }

  suspend fun saveAdminFees(fees: Map<ReceiptCategory, Long>) {
    context.jsPrintDataStore.edit { prefs ->
      fees[ReceiptCategory.TOKEN_LISTRIK]?.let { prefs[Keys.ADMIN_TOKEN_LISTRIK] = it }
      fees[ReceiptCategory.TAGIHAN_LISTRIK]?.let { prefs[Keys.ADMIN_TAGIHAN_LISTRIK] = it }
      fees[ReceiptCategory.PDAM]?.let { prefs[Keys.ADMIN_PDAM] = it }
      fees[ReceiptCategory.INDIHOME]?.let { prefs[Keys.ADMIN_INDIHOME] = it }
      fees[ReceiptCategory.KARTU_HALO]?.let { prefs[Keys.ADMIN_KARTU_HALO] = it }
      fees[ReceiptCategory.PPOB]?.let { prefs[Keys.ADMIN_PPOB] = it }
    }
  }

  suspend fun savePrinterDevice(name: String, address: String) {
    context.jsPrintDataStore.edit { prefs ->
      prefs[Keys.PRINTER_NAME] = name
      prefs[Keys.PRINTER_ADDRESS] = address
    }
  }

  suspend fun savePrinterConfig(
    paperWidthMm: Int,
    feedLines: Int,
    showAdminOnTokenReceipt: Boolean,
  ) {
    context.jsPrintDataStore.edit { prefs ->
      prefs[Keys.PAPER_WIDTH_MM] = paperWidthMm
      prefs[Keys.FEED_LINES] = feedLines.coerceIn(1, 6)
      prefs[Keys.SHOW_ADMIN_ON_TOKEN] = showAdminOnTokenReceipt
    }
  }
}
