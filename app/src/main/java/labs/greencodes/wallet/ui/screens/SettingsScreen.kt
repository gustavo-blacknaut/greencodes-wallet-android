package labs.greencodes.wallet.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import labs.greencodes.wallet.model.FiatCurrency
import labs.greencodes.wallet.model.NetId
import labs.greencodes.wallet.ui.WalletUiState
import labs.greencodes.wallet.ui.WalletViewModel
import labs.greencodes.wallet.ui.theme.BorderDark
import labs.greencodes.wallet.ui.theme.DangerRed
import labs.greencodes.wallet.ui.theme.GreenAccent
import labs.greencodes.wallet.ui.theme.SurfaceDark
import labs.greencodes.wallet.ui.theme.TextMuted

@Composable
fun SettingsScreen(state: WalletUiState, viewModel: WalletViewModel) {
    val context = LocalContext.current
    val accounts = state.accounts
    var showSeedDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var seedErr by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("CONFIGURAÇÕES", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
        Text("Segurança e preferências", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("SEGURANÇA", style = MaterialTheme.typography.labelSmall, color = TextMuted)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bloquear captura de tela", fontWeight = FontWeight.Medium)
                        Text("Ativa FLAG_SECURE no app inteiro", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Switch(checked = state.prefs.shieldScreen, onCheckedChange = { viewModel.toggleShield(it) })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pedir senha para enviar", fontWeight = FontWeight.Medium)
                        Text("Confirma sua senha antes de transações", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Switch(checked = state.prefs.askOnSend, onCheckedChange = { viewModel.toggleAskOnSend(it) })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        passwordInput = ""
                        seedErr = null
                        showSeedDialog = true
                    }) {
                        Text("Mostrar palavras")
                    }
                    OutlinedButton(onClick = {
                        val payload = viewModel.exportBackupJson()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("gcwallet", payload))
                        viewModel.showToast("Backup criptografado copiado")
                    }) {
                        Text("Copiar backup .gcwallet")
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MOEDA DE EXIBIÇÃO", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FiatCurrency.entries.forEach { cur ->
                        FilterChip(
                            selected = state.prefs.currency == cur,
                            onClick = { viewModel.setCurrency(cur) },
                            label = { Text(cur.name) }
                        )
                    }
                }
            }
        }

        if (accounts != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ENDEREÇOS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    listOf(
                        "Bitcoin" to accounts.addressFor(NetId.BTC),
                        "Litecoin" to accounts.addressFor(NetId.LTC),
                        "Solana" to accounts.addressFor(NetId.SOL),
                        "EVM (ETH · BSC · POL)" to accounts.addressFor(NetId.ETH)
                    ).forEach { (label, addr) ->
                        Column {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(addr, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Button(
            onClick = { showWipeDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Apagar carteira deste aparelho")
        }
    }

    if (showSeedDialog) {
        AlertDialog(
            onDismissRequest = {
                showSeedDialog = false
                viewModel.hideSeed()
            },
            title = { Text("Palavras de recuperação") },
            text = {
                Column {
                    val revealed = state.revealedSeed
                    if (revealed == null) {
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; seedErr = null },
                            label = { Text("Digite sua senha") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        seedErr?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Text(revealed, fontFamily = FontFamily.Monospace)
                    }
                }
            },
            confirmButton = {
                if (state.revealedSeed == null) {
                    TextButton(onClick = {
                        viewModel.revealSeed(passwordInput) { err -> seedErr = err }
                    }) { Text("Mostrar") }
                } else {
                    TextButton(onClick = {
                        showSeedDialog = false
                        viewModel.hideSeed()
                    }) { Text("Ocultar") }
                }
            },
            dismissButton = {
                if (state.revealedSeed == null) {
                    TextButton(onClick = { showSeedDialog = false }) { Text("Cancelar") }
                }
            }
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Apagar carteira?") },
            text = { Text("Sem suas palavras de recuperação ou backup, seus fundos não poderão ser recuperados.") },
            confirmButton = {
                TextButton(onClick = {
                    showWipeDialog = false
                    viewModel.wipeWallet()
                }) { Text("Apagar", color = DangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
