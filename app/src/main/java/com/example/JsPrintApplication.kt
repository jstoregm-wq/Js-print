package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.JsPrintRepository
import com.example.printer.BluetoothPrinterManager

class JsPrintApplication : Application() {
  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
  val repository: JsPrintRepository by lazy {
    JsPrintRepository(
      productDao = database.productDao(),
      transactionDao = database.transactionDao(),
      settingsDataStore = settingsDataStore,
    )
  }
  val printerManager: BluetoothPrinterManager by lazy { BluetoothPrinterManager(this) }
}
