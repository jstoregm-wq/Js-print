package com.example.data.repository

import com.example.data.local.ProductDao
import com.example.data.local.ProductEntity
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.model.ReceiptCategory
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsDataStore
import kotlinx.coroutines.flow.Flow

class JsPrintRepository(
  private val productDao: ProductDao,
  private val transactionDao: TransactionDao,
  private val settingsDataStore: SettingsDataStore,
) {
  val products: Flow<List<ProductEntity>> = productDao.observeAllProducts()
  val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
  val settings: Flow<AppSettings> = settingsDataStore.settingsFlow

  suspend fun ensureStarterProducts() {
    if (productDao.countProducts() == 0) {
      val starter =
        listOf(
          ProductEntity(
            name = "Token PLN 20.000",
            categoryName = ReceiptCategory.TOKEN_LISTRIK.name,
            sku = "PLN20",
            costPrice = 20_500L,
            sellPrice = 22_500L,
            defaultAdminFee = 2_500L,
            notes = "Token listrik prabayar nominal Rp 20.000",
          ),
          ProductEntity(
            name = "Token PLN 50.000",
            categoryName = ReceiptCategory.TOKEN_LISTRIK.name,
            sku = "PLN50",
            costPrice = 50_500L,
            sellPrice = 52_500L,
            defaultAdminFee = 2_500L,
            notes = "Token listrik prabayar nominal Rp 50.000",
          ),
          ProductEntity(
            name = "Token PLN 100.000",
            categoryName = ReceiptCategory.TOKEN_LISTRIK.name,
            sku = "PLN100",
            costPrice = 100_500L,
            sellPrice = 102_500L,
            defaultAdminFee = 2_500L,
            notes = "Token listrik prabayar nominal Rp 100.000",
          ),
          ProductEntity(
            name = "Token PLN 200.000",
            categoryName = ReceiptCategory.TOKEN_LISTRIK.name,
            sku = "PLN200",
            costPrice = 200_500L,
            sellPrice = 202_500L,
            defaultAdminFee = 2_500L,
            notes = "Token listrik prabayar nominal Rp 200.000",
          ),
          ProductEntity(
            name = "Pembayaran Tagihan PLN Pascabayar",
            categoryName = ReceiptCategory.TAGIHAN_LISTRIK.name,
            sku = "PLNPASCA",
            costPrice = 0L,
            sellPrice = 0L,
            defaultAdminFee = 3_000L,
            notes = "Bayar tagihan listrik bulanan",
          ),
          ProductEntity(
            name = "Pembayaran Tagihan PDAM",
            categoryName = ReceiptCategory.PDAM.name,
            sku = "PDAM",
            costPrice = 0L,
            sellPrice = 0L,
            defaultAdminFee = 3_000L,
            notes = "Tagihan air minum PDAM",
          ),
          ProductEntity(
            name = "Pembayaran IndiHome",
            categoryName = ReceiptCategory.INDIHOME.name,
            sku = "INDIHOME",
            costPrice = 0L,
            sellPrice = 0L,
            defaultAdminFee = 3_500L,
            notes = "Internet & TV kabel Telkom IndiHome",
          ),
          ProductEntity(
            name = "Pembayaran Telkomsel Kartu Halo",
            categoryName = ReceiptCategory.KARTU_HALO.name,
            sku = "HALO",
            costPrice = 0L,
            sellPrice = 0L,
            defaultAdminFee = 3_000L,
            notes = "Tagihan pascabayar Kartu Halo",
          ),
          ProductEntity(
            name = "BPJS Kesehatan / PPOB Umum",
            categoryName = ReceiptCategory.PPOB.name,
            sku = "PPOB-BPJS",
            costPrice = 0L,
            sellPrice = 0L,
            defaultAdminFee = 2_500L,
            notes = "Iuran BPJS, cicilan, atau tagihan PPOB",
          ),
        )
      productDao.insertAll(starter)
    }
  }

  suspend fun saveProduct(product: ProductEntity): Long {
    return if (product.id == 0L) {
      productDao.insertProduct(product)
    } else {
      productDao.updateProduct(product.copy(updatedAt = System.currentTimeMillis()))
      product.id
    }
  }

  suspend fun deleteProduct(id: Long) = productDao.deleteProductById(id)

  suspend fun recordTransaction(transaction: TransactionEntity): Long {
    return transactionDao.insertTransaction(transaction)
  }

  suspend fun incrementPrintCount(transactionId: Long) {
    transactionDao.incrementPrintCount(transactionId)
  }

  suspend fun deleteTransaction(id: Long) = transactionDao.deleteTransactionById(id)

  suspend fun clearAllTransactions() = transactionDao.clearAllTransactions()

  suspend fun saveStoreProfile(
    storeName: String,
    storeAddress: String,
    storePhone: String,
    receiptFooter: String,
  ) = settingsDataStore.saveStoreProfile(storeName, storeAddress, storePhone, receiptFooter)

  suspend fun saveAdminFees(fees: Map<ReceiptCategory, Long>) =
    settingsDataStore.saveAdminFees(fees)

  suspend fun savePrinterDevice(name: String, address: String) =
    settingsDataStore.savePrinterDevice(name, address)

  suspend fun savePrinterConfig(
    paperWidthMm: Int,
    feedLines: Int,
    showAdminOnTokenReceipt: Boolean,
  ) = settingsDataStore.savePrinterConfig(paperWidthMm, feedLines, showAdminOnTokenReceipt)
}
