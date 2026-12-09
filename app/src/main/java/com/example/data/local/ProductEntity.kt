package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val categoryName: String,
  val sku: String = "",
  val costPrice: Long = 0L,
  val sellPrice: Long = 0L,
  val defaultAdminFee: Long = 0L,
  val notes: String = "",
  val updatedAt: Long = System.currentTimeMillis(),
)
