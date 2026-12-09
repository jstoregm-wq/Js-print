package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ReceiptCategory

@Entity(tableName = "transactions")
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val invoiceNo: String,
  val categoryName: String,
  val productTitle: String,
  val customerId: String = "",
  val meterNumber: String = "",
  val customerName: String = "",
  val tariffPower: String = "",
  val tokenNumber: String = "",
  val kwhAmount: String = "",
  val billingPeriod: String = "",
  val standMeter: String = "",
  val baseAmount: Long = 0L,
  val adminFee: Long = 0L,
  val totalAmount: Long = 0L,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val printedCount: Int = 1,
) {
  val category: ReceiptCategory
    get() = ReceiptCategory.fromName(categoryName)
}
