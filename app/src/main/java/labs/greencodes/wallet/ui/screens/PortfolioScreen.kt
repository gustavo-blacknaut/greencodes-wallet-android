package labs.greencodes.wallet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import labs.greencodes.wallet.model.Asset
import labs.greencodes.wallet.model.MainTab
import labs.greencodes.wallet.ui.WalletUiState
import labs.greencodes.wallet.ui.WalletViewModel
import labs.greencodes.wallet.ui.theme.BorderDark
import labs.greencodes.wallet.ui.theme.DangerRed
import labs.greencodes.wallet.ui.theme.GreenAccent
import labs.greencodes.wallet.ui.theme.SurfaceDark
import labs.greencodes.wallet.ui.theme.TextMuted
import labs.greencodes.wallet.ui.theme.TextPrimary
import java.text.NumberFormat
import java.util.Locale

@Composable
fun PortfolioScreen(state: WalletUiState, viewModel: WalletViewModel) {
    val cur = state.prefs.currency
    fun valueOf(asset: Asset): Double {
        val bal = state.balances[asset.id] ?: 0.0
        val price = asset.coingeckoId?.let { state.prices[it]?.price(cur) } ?: 0.0
        return bal * price
    }

    val total = state.assets.sumOf { valueOf(it) }
    val before = state.assets.sumOf { asset ->
        val v = valueOf(asset)
        val c = asset.coingeckoId?.let { state.prices[it]?.change24h(cur) }
        if (c == null || c <= -100.0) v else v / (1.0 + c / 100.0)
    }
    val delta = if (before > 0) (total / before - 1.0) * 100.0 else 0.0

    val rows = state.assets
        .filter { !state.prefs.hideZero || (state.balances[it.id] ?: 0.0) > 0.0 }
        .sortedByDescending { valueOf(it) }

    val numFormat = NumberFormat.getNumberInstance(Locale("pt", "BR")).apply {
        maximumFractionDigits = 6
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("PORTFÓLIO", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
                    Text(
                        if (state.online) "Conectado" else "Sem conexão",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.online) GreenAccent else DangerRed
                    )
                }
                Row {
                    IconButton(onClick = { viewModel.refresh(force = true) }) {
                        if (state.loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Atualizar")
                        }
                    }
                    IconButton(onClick = { viewModel.lock() }) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Bloquear")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Saldo total", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = viewModel.formatFiat(total),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    val sign = if (delta >= 0) "+" else ""
                    Text(
                        text = "$sign${"%.2f".format(delta).replace('.', ',')}% nas últimas 24h",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (delta >= 0) GreenAccent else DangerRed
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SEUS ATIVOS", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ocultar zerados", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Spacer(Modifier.size(8.dp))
                    Switch(
                        checked = state.prefs.hideZero,
                        onCheckedChange = { viewModel.toggleHideZero(it) }
                    )
                }
            }
        }

        items(rows, key = { it.id }) { asset ->
            val bal = state.balances[asset.id]
            val price = asset.coingeckoId?.let { state.prices[it]?.price(cur) }
            val change = asset.coingeckoId?.let { state.prices[it]?.change24h(cur) }
            val fiatVal = valueOf(asset)

            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.selectSendAsset(asset.id)
                        viewModel.selectTab(MainTab.SEND)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(asset.name, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text(
                            "${asset.symbol} · ${asset.net.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        if (price != null) {
                            val ch = change?.let { " (${if (it >= 0) "+" else ""}${"%.2f".format(it)}%)" }.orEmpty()
                            Text(
                                "${viewModel.formatFiat(price)}$ch",
                                style = MaterialTheme.typography.labelSmall,
                                color = if ((change ?: 0.0) >= 0) GreenAccent else DangerRed
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = when {
                                bal == null && !state.balances.containsKey(asset.id) -> "…"
                                bal == null -> "indisponível"
                                else -> "${numFormat.format(bal)} ${asset.symbol}"
                            },
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Text(
                            text = viewModel.formatFiat(fiatVal),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
