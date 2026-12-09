package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.printer.PrinterConnectionState
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.BluetoothPrinterSheet
import com.example.ui.screens.CetakScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.screens.ProdukScreen
import com.example.ui.screens.RiwayatScreen
import com.example.ui.theme.JsPrintTheme
import com.example.ui.theme.StatusSuccess

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingShareIntent(intent)

    setContent {
      JsPrintTheme {
        JsPrintApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingShareIntent(intent)
  }

  private fun handleIncomingShareIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
      val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
      if (uri != null) {
        viewModel.processSharedOrPickedImage(uri)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JsPrintApp(viewModel: MainViewModel) {
  val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
  val formState by viewModel.formState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val products by viewModel.products.collectAsStateWithLifecycle()
  val transactions by viewModel.transactions.collectAsStateWithLifecycle()
  val printerState by viewModel.printerState.collectAsStateWithLifecycle()
  val showPrinterSheet by viewModel.showPrinterSheet.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.snackbarMessages.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // Navigate back to Cetak tab if user presses system back on secondary tabs
  BackHandler(enabled = selectedTab != AppTab.CETAK) {
    viewModel.selectTab(AppTab.CETAK)
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 720.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = MaterialTheme.shapes.small,
              ) {
                Text(
                  text = "js",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "jsprint",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          },
          actions = {
            val isConnected = printerState.connectionState == PrinterConnectionState.CONNECTED
            val label =
              printerState.connectedDevice?.name?.take(14)
                ?: settings.printerName.takeIf { it.isNotBlank() }?.take(14)
                ?: "Printer"
            Surface(
              onClick = { viewModel.openPrinterSheet() },
              shape = MaterialTheme.shapes.medium,
              color =
                if (isConnected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.padding(end = 12.dp).testTag("printer_status_chip"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(8.dp)
                      .clip(CircleShape)
                      .background(
                        if (isConnected) StatusSuccess
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                      ),
                )
                Icon(
                  imageVector =
                    if (isConnected) Icons.Rounded.BluetoothConnected
                    else Icons.Rounded.BluetoothDisabled,
                  contentDescription = "Status printer Bluetooth",
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            AppTab.entries.forEach { tab ->
              val selected = selectedTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_tab_${tab.name}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail {
            AppTab.entries.forEach { tab ->
              val selected = selectedTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_rail_${tab.name}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (selectedTab) {
            AppTab.CETAK ->
              CetakScreen(
                formState = formState,
                settings = settings,
                printerState = printerState,
                onSelectCategory = viewModel::selectCategory,
                onPickImageUri = viewModel::processSharedOrPickedImage,
                onPasteText = viewModel::processPastedText,
                onUpdateMeterNumber = viewModel::updateMeterNumber,
                onUpdateCustomerId = viewModel::updateCustomerId,
                onUpdateCustomerName = viewModel::updateCustomerName,
                onUpdateTariffPower = viewModel::updateTariffPower,
                onUpdateTokenNumber = viewModel::updateTokenNumber,
                onUpdateKwhAmount = viewModel::updateKwhAmount,
                onUpdateBillingPeriod = viewModel::updateBillingPeriod,
                onUpdateStandMeter = viewModel::updateStandMeter,
                onUpdateProductTitle = viewModel::updateProductTitle,
                onUpdateNotes = viewModel::updateNotes,
                onSelectTokenNominal = viewModel::selectTokenNominal,
                onUpdateBaseAmount = viewModel::updateBaseAmount,
                onRoundTokenAmount = viewModel::roundCurrentTokenAmountIfNeeded,
                onUpdateAdminFee = viewModel::updateAdminFeeOverride,
                onResetAdminFee = viewModel::resetAdminFeeToSetting,
                onClearForm = viewModel::clearForm,
                onSaveOnly = viewModel::saveOnlyCurrentReceipt,
                onPrintAndSave = viewModel::printAndSaveCurrentReceipt,
                onOpenAdminSettings = { viewModel.selectTab(AppTab.PENGATURAN) },
              )

            AppTab.RIWAYAT ->
              RiwayatScreen(
                transactions = transactions,
                settings = settings,
                onReprint = viewModel::reprintTransaction,
                onLoadToEditor = viewModel::loadTransactionToEditor,
                onDeleteTransaction = viewModel::deleteTransaction,
              )

            AppTab.PRODUK ->
              ProdukScreen(
                products = products,
                onUseProduct = viewModel::useProductInForm,
                onSaveProduct = viewModel::saveProduct,
                onDeleteProduct = viewModel::deleteProduct,
              )

            AppTab.PENGATURAN ->
              PengaturanScreen(
                settings = settings,
                printerState = printerState,
                onSaveAdminFees = viewModel::saveAdminFees,
                onSaveStoreProfile = viewModel::saveStoreProfile,
                onSavePrinterConfig = viewModel::savePrinterConfig,
                onOpenPrinterManager = viewModel::openPrinterSheet,
                onTestPrint = viewModel::testPrint,
              )
          }
        }
      }
    }
  }

  if (showPrinterSheet) {
    BluetoothPrinterSheet(
      printerState = printerState,
      settings = settings,
      requiredPermissions = viewModel.printerManager.requiredPermissions(),
      onDismiss = viewModel::closePrinterSheet,
      onRefreshStatus = { viewModel.printerManager.refreshStatus() },
      onStartScan = { viewModel.printerManager.startScan() },
      onConnectDevice = { device -> viewModel.connectPrinter(device.address) },
      onDisconnect = { viewModel.printerManager.disconnect() },
      onTestPrint = viewModel::testPrint,
      onSelectPaperWidth = { width ->
        viewModel.savePrinterConfig(width, settings.feedLines, settings.showAdminOnTokenReceipt)
      },
    )
  }
}

private fun tabIcon(tab: AppTab, selected: Boolean) =
  when (tab) {
    AppTab.CETAK -> if (selected) Icons.Rounded.Print else Icons.Outlined.Print
    AppTab.RIWAYAT -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    AppTab.PRODUK -> if (selected) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2
    AppTab.PENGATURAN -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
  }
