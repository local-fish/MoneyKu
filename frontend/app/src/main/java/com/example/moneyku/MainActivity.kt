package com.example.moneyku

import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.moneyku.data.model.EntryKind
import com.example.moneyku.data.model.SplitPrefill
import com.example.moneyku.ui.MainScreen
import com.example.moneyku.ui.components.appContainer
import com.example.moneyku.ui.components.showToast
import com.example.moneyku.ui.screens.LoginScreen
import com.example.moneyku.ui.screens.NotificationsScreen
import com.example.moneyku.ui.screens.OnboardingScreen
import com.example.moneyku.ui.screens.ReceiptVerificationScreen
import com.example.moneyku.ui.screens.RegisterScreen
import com.example.moneyku.ui.screens.SplitBillCreateScreen
import com.example.moneyku.ui.screens.SplitBillDetailScreen
import com.example.moneyku.ui.screens.SplitBillListScreen
import com.example.moneyku.ui.screens.TrackScreen
import com.example.moneyku.ui.screens.TransactionDetailScreen
import com.example.moneyku.ui.theme.MoneyKuTheme
import com.example.moneyku.ui.theme.ThemeController
import java.util.UUID

sealed class AppDestination {
    object Splash : AppDestination()
    object Onboarding : AppDestination()
    object Login : AppDestination()
    object Register : AppDestination()
    object Main : AppDestination()
    data class ReceiptScan(val key: String = UUID.randomUUID().toString()) : AppDestination()
    data class AddTransaction(val editId: String? = null, val key: String = UUID.randomUUID().toString()) : AppDestination()
    data class TransactionDetail(val id: String) : AppDestination()
    object SplitBillList : AppDestination()
    data class SplitBillCreate(val prefill: SplitPrefill? = null, val key: String = UUID.randomUUID().toString()) : AppDestination()
    data class SplitBillDetail(val id: String) : AppDestination()
    object Notifications : AppDestination()
}

private const val LocalNetworkPermission = "android.permission.ACCESS_LOCAL_NETWORK"
private val PrivateHost = Regex("""^(localhost|127\..*|10\..*|192\.168\..*|172\.(1[6-9]|2\d|3[01])\..*|.*\.local)$""")

class MainActivity : ComponentActivity() {
    private val localNetworkLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) showToast(this, "Allow local network access to connect to the MoneyKu server")
    }

    private fun needsLocalNetworkPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 37) return false
        if (ContextCompat.checkSelfPermission(this, LocalNetworkPermission) == PackageManager.PERMISSION_GRANTED) return false
        val host = Uri.parse(BuildConfig.API_BASE_URL).host ?: return false
        return PrivateHost.matches(host)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeController.load(this)
        ThemeController.systemDark =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (needsLocalNetworkPermission()) localNetworkLauncher.launch(LocalNetworkPermission)
        setContent {
            MoneyKuTheme(darkTheme = ThemeController.isDark) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .systemBarsPadding(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MoneyKuAppNavigationShell()
                    }
                }
            }
        }
    }
}

@Composable
fun MoneyKuAppNavigationShell() {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val container = appContainer()
    val backStack = remember { mutableStateListOf<AppDestination>(AppDestination.Splash) }
    var selectedTab by remember { mutableIntStateOf(0) }

    fun navigate(destination: AppDestination) {
        backStack.add(destination)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun replace(destination: AppDestination) {
        if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex)
        backStack.add(destination)
    }

    fun resetTo(destination: AppDestination) {
        backStack.clear()
        backStack.add(destination)
    }

    fun openSession() {
        selectedTab = 0
        resetTo(AppDestination.Main)
    }

    fun closeSession() {
        selectedTab = 0
        resetTo(AppDestination.Login)
        activity?.viewModelStore?.clear()
    }

    LaunchedEffect(Unit) {
        val hasSession = container.sessionManager.restore()
        resetTo(if (hasSession) AppDestination.Main else AppDestination.Onboarding)
    }

    LaunchedEffect(Unit) {
        container.sessionManager.expired.collect {
            container.sessionManager.end()
            showToast(context, "Your session has ended. Please log in again.")
            closeSession()
        }
    }

    BackHandler(enabled = backStack.size > 1) { back() }

    when (val destination = backStack.last()) {
        is AppDestination.Splash -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is AppDestination.Onboarding -> {
            OnboardingScreen(
                onNextClick = { resetTo(AppDestination.Login) },
                onLoginClick = { resetTo(AppDestination.Login) },
                onSkipClick = { resetTo(AppDestination.Login) }
            )
        }
        is AppDestination.Login -> {
            LoginScreen(
                onLoginSuccess = { openSession() },
                onSignUpClick = { navigate(AppDestination.Register) }
            )
        }
        is AppDestination.Register -> {
            RegisterScreen(
                onRegisterSuccess = { openSession() },
                onLoginClick = { back() },
                onBackClick = { back() }
            )
        }
        is AppDestination.Main -> {
            MainScreen(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                onOpenReceiptScan = { navigate(AppDestination.ReceiptScan()) },
                onOpenAddTransaction = { navigate(AppDestination.AddTransaction()) },
                onOpenEntry = { entry ->
                    if (entry.kind == EntryKind.SPLIT_BILL) {
                        navigate(AppDestination.SplitBillDetail(entry.id))
                    } else {
                        navigate(AppDestination.TransactionDetail(entry.id))
                    }
                },
                onOpenNotifications = { navigate(AppDestination.Notifications) },
                onOpenSplitBills = { navigate(AppDestination.SplitBillList) },
                onCreateSplitBill = { navigate(AppDestination.SplitBillCreate()) },
                onLogout = { closeSession() }
            )
        }
        is AppDestination.ReceiptScan -> {
            ReceiptVerificationScreen(
                instanceKey = destination.key,
                onCloseClick = { back() },
                onSaved = {
                    showToast(context, "Expense saved")
                    back()
                },
                onSplitClick = { prefill -> replace(AppDestination.SplitBillCreate(prefill)) }
            )
        }
        is AppDestination.AddTransaction -> {
            TrackScreen(
                instanceKey = destination.key,
                editTransactionId = destination.editId,
                onSaveSuccess = {
                    showToast(context, if (destination.editId == null) "Transaction saved" else "Changes saved")
                    back()
                },
                onContinueToSplit = { prefill -> replace(AppDestination.SplitBillCreate(prefill)) },
                onBackClick = { back() }
            )
        }
        is AppDestination.TransactionDetail -> {
            TransactionDetailScreen(
                transactionId = destination.id,
                onBackClick = { back() },
                onEditClick = { navigate(AppDestination.AddTransaction(editId = destination.id)) },
                onDeleted = {
                    showToast(context, "Transaction deleted")
                    back()
                }
            )
        }
        is AppDestination.SplitBillList -> {
            SplitBillListScreen(
                onBackClick = { back() },
                onBillClick = { id -> navigate(AppDestination.SplitBillDetail(id)) },
                onCreateClick = { navigate(AppDestination.SplitBillCreate()) }
            )
        }
        is AppDestination.SplitBillCreate -> {
            SplitBillCreateScreen(
                instanceKey = destination.key,
                prefill = destination.prefill,
                onBackClick = { back() },
                onCreated = { id ->
                    showToast(context, "Split bill created")
                    replace(AppDestination.SplitBillDetail(id))
                }
            )
        }
        is AppDestination.SplitBillDetail -> {
            SplitBillDetailScreen(
                billId = destination.id,
                onBackClick = { back() },
                onDeleted = {
                    showToast(context, "Split bill deleted")
                    back()
                }
            )
        }
        is AppDestination.Notifications -> {
            NotificationsScreen(
                onBackClick = { back() }
            )
        }
    }
}
