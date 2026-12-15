package labs.greencodes.wallet

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import labs.greencodes.wallet.model.MainTab
import labs.greencodes.wallet.model.OnboardingStep
import labs.greencodes.wallet.ui.WalletViewModel
import labs.greencodes.wallet.ui.screens.HistoryScreen
import labs.greencodes.wallet.ui.screens.OnboardingScreen
import labs.greencodes.wallet.ui.screens.PortfolioScreen
import labs.greencodes.wallet.ui.screens.ReceiveScreen
import labs.greencodes.wallet.ui.screens.SendScreen
import labs.greencodes.wallet.ui.screens.SettingsScreen
import labs.greencodes.wallet.ui.theme.BgDark
import labs.greencodes.wallet.ui.theme.GreenAccent
import labs.greencodes.wallet.ui.theme.GreenCodesTheme
import labs.greencodes.wallet.ui.theme.SurfaceDark
import labs.greencodes.wallet.ui.theme.TextMuted

class MainActivity : ComponentActivity() {
    private val viewModel: WalletViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsState()
            val shouldProtectScreen = state.prefs.shieldScreen ||
                state.revealedSeed != null ||
                (!state.unlocked && (state.onboardingStep == OnboardingStep.CREATE_SEED || state.onboardingStep == OnboardingStep.CONFIRM_SEED))

            LaunchedEffect(shouldProtectScreen) {
                if (shouldProtectScreen) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            GreenCodesTheme {
                GreenCodesWalletApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavItem(
    val tab: MainTab,
    val labelRes: Int,
    val icon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItem(MainTab.PORTFOLIO, R.string.nav_portfolio, Icons.Rounded.AccountBalanceWallet),
    NavItem(MainTab.SEND, R.string.nav_send, Icons.Rounded.ArrowUpward),
    NavItem(MainTab.RECEIVE, R.string.nav_receive, Icons.Rounded.ArrowDownward),
    NavItem(MainTab.HISTORY, R.string.nav_history, Icons.Rounded.History),
    NavItem(MainTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings)
)

@Composable
fun GreenCodesWalletApp(viewModel: WalletViewModel) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toast) {
        val message = state.toast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearToast()
    }

    if (!state.unlocked) {
        Scaffold(
            containerColor = BgDark,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                OnboardingScreen(state = state, viewModel = viewModel)
            }
        }
        return
    }

    Scaffold(
        containerColor = BgDark,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                NAV_ITEMS.forEach { item ->
                    val selected = state.activeTab == item.tab
                    val label = stringResource(item.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(item.tab) },
                        icon = { Icon(item.icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = GreenAccent,
                            selectedTextColor = GreenAccent,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.activeTab) {
                MainTab.PORTFOLIO -> PortfolioScreen(state = state, viewModel = viewModel)
                MainTab.SEND -> SendScreen(state = state, viewModel = viewModel)
                MainTab.RECEIVE -> ReceiveScreen(state = state, viewModel = viewModel)
                MainTab.HISTORY -> HistoryScreen(state = state, viewModel = viewModel)
                MainTab.SETTINGS -> SettingsScreen(state = state, viewModel = viewModel)
            }
        }
    }
}
