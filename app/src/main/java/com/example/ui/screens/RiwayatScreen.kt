package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils
import com.example.data.preferences.AppSettings
import com.example.printer.EscPosReceiptFormatter
import com.example.ui.components.ReceiptPreviewCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiwayatScreen(
  transactions: List<TransactionEntity>,
  settings: AppSettings,
  onReprint: (TransactionEntity) -> Unit,
  onLoadToEditor: (TransactionEntity) -> Unit,
  onDeleteTransaction: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf<ReceiptCategory?>(null) }
  var selectedDetailTx by remember { mutableStateOf<TransactionEntity?>(null) }
  val context = LocalContext.current

  val filtered =
    remember(transactions, searchQuery, selectedFilter) {
      transactions.filter { tx ->
        val matchesCategory = selectedFilter == null || tx.category == selectedFilter
        val q = searchQuery.trim().lowercase()
        val matchesSearch =
          q.isEmpty() ||
            tx.customerName.lowercase().contains(q) ||
            tx.customerId.lowercase().contains(q) ||
            tx.meterNumber.lowercase().contains(q) ||
            tx.tokenNumber.lowercase().contains(q) ||
            tx.invoiceNo.lowercase().contains(q)
        matchesCategory && matchesSearch
      }
    }

  val totalOmzet = remember(transactions) { transactions.sumOf { it.totalAmount } }
  val totalAdminProfit = remember(transactions) { transactions.sumOf { it.adminFee } }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Spacer(modifier = Modifier.height(4.dp))

    // Summary Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Total Transaksi",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
          Text(
            text = "${transactions.size} Struk",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "Total Omzet",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
          Text(
            text = TokenNominalUtils.formatRupiah(totalOmzet),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "Laba Admin",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
          Text(
            text = TokenNominalUtils.formatRupiah(totalAdminProfit),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      placeholder = { Text("Cari nama, ID pelanggan, no. meter, atau token...") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = selectedFilter == null,
        onClick = { selectedFilter = null },
        label = { Text("Semua") },
      )
      ReceiptCategory.entries.forEach { cat ->
        FilterChip(
          selected = selectedFilter == cat,
          onClick = { selectedFilter = if (selectedFilter == cat) null else cat },
          label = { Text(cat.shortLabel) },
        )
      }
    }

    if (filtered.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.History,
          contentDescription = null,
          modifier = Modifier.size(56.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Belum ada riwayat transaksi",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "Struk yang Anda cetak atau simpan akan muncul di sini untuk dicetak ulang kapan saja.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filtered, key = { it.id }) { tx ->
          TransactionHistoryCard(
            transaction = tx,
            onClick = { selectedDetailTx = tx },
            onReprint = { onReprint(tx) },
          )
        }
      }
    }
  }

  selectedDetailTx?.let { tx ->
    ModalBottomSheet(
      onDismissRequest = { selectedDetailTx = null },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Detail Struk (${tx.invoiceNo})",
            style = MaterialTheme.typography.titleMedium,
          )
          IconButton(
            onClick = {
              onDeleteTransaction(tx.id)
              selectedDetailTx = null
            },
          ) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = "Hapus transaksi",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }

        ReceiptPreviewCard(transaction = tx, settings = settings)

        Button(
          onClick = { onReprint(tx) },
          modifier = Modifier.fillMaxWidth().testTag("reprint_detail_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Print,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Cetak Ulang Struk Bluetooth")
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              onLoadToEditor(tx)
              selectedDetailTx = null
            },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Edit & Salin")
          }
          OutlinedButton(
            onClick = {
              val shareText = EscPosReceiptFormatter.buildShareText(tx, settings)
              val intent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
              context.startActivity(Intent.createChooser(intent, "Bagikan Struk"))
            },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Bagikan")
          }
        }
      }
    }
  }
}

@Composable
private fun TransactionHistoryCard(
  transaction: TransactionEntity,
  onClick: () -> Unit,
  onReprint: () -> Unit,
) {
  val dateStr =
    SimpleDateFormat("dd MMM, HH:mm", Locale("in", "ID")).format(Date(transaction.createdAt))

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .testTag("history_item_${transaction.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = categoryIcon(transaction.category),
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = transaction.category.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
        Text(
          text = dateStr,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              transaction.customerName.ifBlank {
                transaction.productTitle.ifBlank { transaction.category.label }
              },
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val idOrMeter =
            when {
              transaction.meterNumber.isNotBlank() -> "Meter: ${transaction.meterNumber}"
              transaction.customerId.isNotBlank() -> "ID: ${transaction.customerId}"
              else -> transaction.invoiceNo
            }
          Text(
            text = idOrMeter,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = TokenNominalUtils.formatRupiah(transaction.totalAmount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Cetak: ${transaction.printedCount}x",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = onReprint,
          modifier = Modifier.testTag("reprint_button_${transaction.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Print,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Cetak Ulang")
        }
      }
    }
  }
}
