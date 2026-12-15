package labs.greencodes.wallet.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import labs.greencodes.wallet.model.NetId
import labs.greencodes.wallet.ui.WalletUiState
import labs.greencodes.wallet.ui.WalletViewModel
import labs.greencodes.wallet.ui.theme.BorderDark
import labs.greencodes.wallet.ui.theme.GreenAccent
import labs.greencodes.wallet.ui.theme.SurfaceDark
import labs.greencodes.wallet.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(state: WalletUiState, viewModel: WalletViewModel) {
    val context = LocalContext.current
    val accounts = state.accounts
    val dateFormat = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("HISTÓRICO", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
            Text("Transações e exploradores", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        if (state.history.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhum envio registrado neste dispositivo ainda.",
                        modifier = Modifier.padding(16.dp),
                        color = TextMuted
                    )
                }
            }
        } else {
            items(state.history) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.net.txUrl(entry.hash))))
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("${entry.symbol} · ${entry.net.displayName}", fontWeight = FontWeight.SemiBold)
                            Text(dateFormat.format(Date(entry.timestamp)), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Text("-${entry.amount} ${entry.symbol}", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        if (accounts != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("EXPLORADORES PÚBLICOS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NetId.entries.forEach { net ->
                                OutlinedButton(onClick = {
                                    val url = net.addressUrl(accounts.addressFor(net))
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }) {
                                    Text(net.displayName)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
