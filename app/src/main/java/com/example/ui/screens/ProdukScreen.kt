package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils

@Composable
fun ProdukScreen(
  products: List<ProductEntity>,
  onUseProduct: (ProductEntity) -> Unit,
  onSaveProduct: (ProductEntity) -> Unit,
  onDeleteProduct: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<ReceiptCategory?>(null) }
  var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var showEditorSheet by remember { mutableStateOf(false) }

  val filtered =
    remember(products, searchQuery, selectedCategory) {
      products.filter { item ->
        val catMatches =
          selectedCategory == null || item.categoryName == selectedCategory?.name
        val q = searchQuery.trim().lowercase()
        val queryMatches =
          q.isEmpty() ||
            item.name.lowercase().contains(q) ||
            item.sku.lowercase().contains(q) ||
            item.notes.lowercase().contains(q)
        catMatches && queryMatches
      }
    }

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Spacer(modifier = Modifier.height(4.dp))

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        placeholder = { Text("Cari produk, kode SKU, atau layanan...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("product_search_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedCategory == null,
          onClick = { selectedCategory = null },
          label = { Text("Semua (${products.size})") },
        )
        ReceiptCategory.entries.forEach { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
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
            imageVector = Icons.Rounded.Inventory2,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text("Belum ada produk", style = MaterialTheme.typography.titleMedium)
          Text(
            text = "Tambahkan produk PPOB atau barang UMKM untuk cetak struk lebih cepat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentPadding = PaddingValues(bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(filtered, key = { it.id }) { product ->
            ProductCard(
              product = product,
              onUse = { onUseProduct(product) },
              onEdit = {
                editingProduct = product
                showEditorSheet = true
              },
              onDelete = { onDeleteProduct(product.id) },
            )
          }
        }
      }
    }

    FloatingActionButton(
      onClick = {
        editingProduct = null
        showEditorSheet = true
      },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(20.dp)
          .testTag("add_product_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Tambah produk")
    }
  }

  if (showEditorSheet) {
    ProductEditorSheet(
      initial = editingProduct,
      onDismiss = { showEditorSheet = false },
      onSave = { saved ->
        onSaveProduct(saved)
        showEditorSheet = false
      },
    )
  }
}

@Composable
private fun ProductCard(
  product: ProductEntity,
  onUse: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val category = ReceiptCategory.fromName(product.categoryName)
  val margin = (product.sellPrice - product.costPrice).coerceAtLeast(0L)

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onUse)
        .testTag("product_card_${product.id}"),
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
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.small,
        ) {
          Text(
            text = category.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        if (product.sku.isNotBlank()) {
          Text(
            text = "SKU: ${product.sku}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = product.name,
            style = MaterialTheme.typography.titleMedium,
          )
          if (product.notes.isNotBlank()) {
            Text(
              text = product.notes,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          if (product.sellPrice > 0L) {
            Text(
              text = TokenNominalUtils.formatRupiah(product.sellPrice),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            if (product.costPrice > 0L) {
              Text(
                text = "Laba ${TokenNominalUtils.formatRupiah(margin)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
          } else {
            Text(
              text = "Nominal Bebas",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = "Admin ${TokenNominalUtils.formatRupiah(product.defaultAdminFee)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onEdit) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Ubah produk",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = "Hapus produk",
            tint = MaterialTheme.colorScheme.error,
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        OutlinedButton(onClick = onUse) {
          Icon(
            imageVector = Icons.Rounded.Print,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Pakai")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
  initial: ProductEntity?,
  onDismiss: () -> Unit,
  onSave: (ProductEntity) -> Unit,
) {
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var category by remember {
    mutableStateOf(ReceiptCategory.fromName(initial?.categoryName ?: ReceiptCategory.PPOB.name))
  }
  var sku by remember { mutableStateOf(initial?.sku ?: "") }
  var costPrice by remember { mutableStateOf(initial?.costPrice?.takeIf { it > 0 }?.toString() ?: "") }
  var sellPrice by remember { mutableStateOf(initial?.sellPrice?.takeIf { it > 0 }?.toString() ?: "") }
  var adminFee by remember {
    mutableStateOf(
      (initial?.defaultAdminFee ?: category.defaultAdminFee).takeIf { it > 0 }?.toString() ?: "",
    )
  }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (initial == null) "Tambah Produk UMKM / PPOB" else "Edit Produk",
        style = MaterialTheme.typography.titleLarge,
      )

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Nama Produk") },
        placeholder = { Text("Contoh: Token PLN 50.000 / Pulsa Telkomsel 25rb") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("product_name_input"),
      )

      Text("Kategori", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ReceiptCategory.entries.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat.shortLabel) },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = sku,
          onValueChange = { sku = it },
          label = { Text("Kode / SKU") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = adminFee,
          onValueChange = { adminFee = it.filter { c -> c.isDigit() } },
          label = { Text("Admin Default") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = costPrice,
          onValueChange = { costPrice = it.filter { c -> c.isDigit() } },
          label = { Text("Harga Modal") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = sellPrice,
          onValueChange = { sellPrice = it.filter { c -> c.isDigit() } },
          label = { Text("Harga Jual") },
          prefix = { Text("Rp ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Keterangan (Opsional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = {
          onSave(
            ProductEntity(
              id = initial?.id ?: 0L,
              name = name.trim(),
              categoryName = category.name,
              sku = sku.trim(),
              costPrice = costPrice.toLongOrNull() ?: 0L,
              sellPrice = sellPrice.toLongOrNull() ?: 0L,
              defaultAdminFee = adminFee.toLongOrNull() ?: 0L,
              notes = notes.trim(),
            ),
          )
        },
        enabled = name.isNotBlank(),
        modifier = Modifier.fillMaxWidth().testTag("save_product_button"),
      ) {
        Text("Simpan Produk")
      }
    }
  }
}
