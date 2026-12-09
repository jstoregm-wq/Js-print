package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TransactionEntity
import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils
import com.example.data.preferences.AppSettings
import com.example.printer.EscPosReceiptFormatter
import com.example.ui.theme.ReceiptMonoFamily
import com.example.ui.theme.ThermalInkColor
import com.example.ui.theme.ThermalMutedInk
import com.example.ui.theme.ThermalPaperColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReceiptPreviewCard(
  transaction: TransactionEntity,
  settings: AppSettings,
  modifier: Modifier = Modifier,
) {
  val dateStr =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("in", "ID")).format(Date(transaction.createdAt))

  Surface(
    modifier = modifier.fillMaxWidth(),
    shadowElevation = 3.dp,
    color = ThermalPaperColor,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      SerratedTicketEdge(isTop = true)

      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = settings.storeName.ifBlank { "JSPRINT PPOB" },
          fontFamily = ReceiptMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp,
          color = ThermalInkColor,
          textAlign = TextAlign.Center,
        )
        if (settings.storeAddress.isNotBlank()) {
          Text(
            text = settings.storeAddress,
            fontFamily = ReceiptMonoFamily,
            fontSize = 11.sp,
            color = ThermalMutedInk,
            textAlign = TextAlign.Center,
          )
        }
        if (settings.storePhone.isNotBlank()) {
          Text(
            text = "Telp: ${settings.storePhone}",
            fontFamily = ReceiptMonoFamily,
            fontSize = 11.sp,
            color = ThermalMutedInk,
            textAlign = TextAlign.Center,
          )
        }

        Spacer(modifier = Modifier.height(8.dp))
        DashedReceiptDivider()
        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = transaction.category.receiptTitle,
          fontFamily = ReceiptMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          color = ThermalInkColor,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))

        ReceiptRow("Tanggal", dateStr)
        ReceiptRow("No. Ref", transaction.invoiceNo)

        Spacer(modifier = Modifier.height(8.dp))
        DashedReceiptDivider()
        Spacer(modifier = Modifier.height(10.dp))

        if (transaction.category == ReceiptCategory.TOKEN_LISTRIK) {
          val formattedToken = TokenNominalUtils.formatToken20Digits(transaction.tokenNumber)
          Text(
            text = "NOMOR TOKEN",
            fontFamily = ReceiptMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = ThermalMutedInk,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(ThermalInkColor.copy(alpha = 0.05f))
                .padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = formattedToken.ifBlank { "---- ---- ---- ---- ----" },
              fontFamily = ReceiptMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 19.sp,
              lineHeight = 26.sp,
              letterSpacing = 0.8.sp,
              color = ThermalInkColor,
              textAlign = TextAlign.Center,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          DashedReceiptDivider()
          Spacer(modifier = Modifier.height(8.dp))

          // Exact order below 20-digit token:
          ReceiptRow("Nominal", TokenNominalUtils.formatRupiah(transaction.baseAmount))
          ReceiptRow("Nama", transaction.customerName.ifBlank { "-" })
          ReceiptRow("No. Meter", transaction.meterNumber.ifBlank { "-" })
          ReceiptRow("ID Pel", transaction.customerId.ifBlank { "-" })
          ReceiptRow("Tarif/Daya", transaction.tariffPower.ifBlank { "-" })

          val kwhDisplay = EscPosReceiptFormatter.formatKwhDisplay(transaction.kwhAmount)
          if (kwhDisplay.isNotBlank()) {
            ReceiptRow("Jml kWh", kwhDisplay)
          } else {
            // Baris dikosongkan saja bila kWh tidak terbaca dari gambar
            Spacer(modifier = Modifier.height(16.dp))
          }

          if (settings.showAdminOnTokenReceipt) {
            Spacer(modifier = Modifier.height(6.dp))
            DashedReceiptDivider()
            Spacer(modifier = Modifier.height(6.dp))
            ReceiptRow("Admin", TokenNominalUtils.formatRupiah(transaction.adminFee))
            ReceiptRow(
              label = "Total Bayar",
              value = TokenNominalUtils.formatRupiah(transaction.totalAmount),
              bold = true,
            )
          }
        } else {
          if (transaction.productTitle.isNotBlank() && transaction.category == ReceiptCategory.PPOB) {
            ReceiptRow("Produk", transaction.productTitle)
          }
          ReceiptRow("ID Pel", transaction.customerId.ifBlank { "-" })
          if (transaction.meterNumber.isNotBlank()) {
            ReceiptRow("No. Meter", transaction.meterNumber)
          }
          ReceiptRow("Nama", transaction.customerName.ifBlank { "-" })
          if (transaction.tariffPower.isNotBlank()) {
            ReceiptRow("Tarif/Daya", transaction.tariffPower)
          }
          if (transaction.billingPeriod.isNotBlank()) {
            ReceiptRow("Periode", transaction.billingPeriod)
          }
          if (transaction.standMeter.isNotBlank()) {
            ReceiptRow("Stand Mtr", transaction.standMeter)
          }
          if (transaction.notes.isNotBlank()) {
            ReceiptRow("Ket", transaction.notes)
          }
          Spacer(modifier = Modifier.height(6.dp))
          DashedReceiptDivider()
          Spacer(modifier = Modifier.height(6.dp))
          ReceiptRow("Rp Bayar", TokenNominalUtils.formatRupiah(transaction.baseAmount))
          ReceiptRow("Biaya Admin", TokenNominalUtils.formatRupiah(transaction.adminFee))
          Spacer(modifier = Modifier.height(4.dp))
          ReceiptRow(
            label = "TOTAL BAYAR",
            value = TokenNominalUtils.formatRupiah(transaction.totalAmount),
            bold = true,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        DashedReceiptDivider()
        Spacer(modifier = Modifier.height(8.dp))

        if (settings.receiptFooter.isNotBlank()) {
          Text(
            text = settings.receiptFooter,
            fontFamily = ReceiptMonoFamily,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = ThermalMutedInk,
            textAlign = TextAlign.Center,
          )
        }
      }

      SerratedTicketEdge(isTop = false)
    }
  }
}

@Composable
private fun ReceiptRow(label: String, value: String, bold: Boolean = false) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      fontFamily = ReceiptMonoFamily,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
      fontSize = if (bold) 13.sp else 12.sp,
      color = ThermalInkColor,
      modifier = Modifier.weight(0.42f),
    )
    Text(
      text = ": $value",
      fontFamily = ReceiptMonoFamily,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
      fontSize = if (bold) 13.sp else 12.sp,
      color = ThermalInkColor,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.58f),
    )
  }
}

@Composable
private fun DashedReceiptDivider() {
  HorizontalDivider(
    thickness = 1.dp,
    color = ThermalMutedInk.copy(alpha = 0.35f),
  )
}

@Composable
private fun SerratedTicketEdge(isTop: Boolean) {
  val toothColor = ThermalPaperColor
  Canvas(
    modifier =
      Modifier.fillMaxWidth()
        .height(8.dp)
        .background(androidx.compose.ui.graphics.Color.Transparent),
  ) {
    val toothWidth = 16.dp.toPx()
    val count = (size.width / toothWidth).toInt().coerceAtLeast(1)
    val actualWidth = size.width / count
    val path = Path()
    if (isTop) {
      path.moveTo(0f, size.height)
      for (i in 0 until count) {
        val xMid = i * actualWidth + actualWidth / 2f
        val xEnd = (i + 1) * actualWidth
        path.lineTo(xMid, 0f)
        path.lineTo(xEnd, size.height)
      }
    } else {
      path.moveTo(0f, 0f)
      for (i in 0 until count) {
        val xMid = i * actualWidth + actualWidth / 2f
        val xEnd = (i + 1) * actualWidth
        path.lineTo(xMid, size.height)
        path.lineTo(xEnd, 0f)
      }
    }
    path.close()
    drawPath(path = path, color = toothColor)
  }
}
