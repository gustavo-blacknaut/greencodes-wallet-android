package labs.greencodes.wallet.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import labs.greencodes.wallet.model.NetId
import labs.greencodes.wallet.ui.WalletUiState
import labs.greencodes.wallet.ui.WalletViewModel
import labs.greencodes.wallet.ui.theme.BorderDark
import labs.greencodes.wallet.ui.theme.GreenAccent
import labs.greencodes.wallet.ui.theme.SurfaceDark
import labs.greencodes.wallet.ui.theme.TextMuted

@Composable
fun ReceiveScreen(state: WalletUiState, viewModel: WalletViewModel) {
    val accounts = state.accounts ?: return
    val net = state.selectedReceiveNet
    val address = accounts.addressFor(net)
    val context = LocalContext.current
    val qrBitmap = remember(address) { viewModel.generateQrBitmap(address) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("RECEBER", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
        Text("Seu endereço ${net.displayName}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NetId.entries.forEach { item ->
                FilterChip(
                    selected = item == net,
                    onClick = { viewModel.selectReceiveNet(item) },
                    label = { Text(item.displayName) }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(color = Color.White, shape = RoundedCornerShape(12.dp)) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR Code",
                        modifier = Modifier
                            .size(210.dp)
                            .padding(10.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = address,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("address", address))
                        viewModel.showToast("Endereço copiado")
                    }) {
                        Text("Copiar endereço")
                    }
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(net.addressUrl(address))))
                    }) {
                        Text("Explorador")
                    }
                }
            }
        }

        Text(
            text = "Receber é gratuito. Envie apenas ativos pela rede ${net.displayName}.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}
