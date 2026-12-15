package labs.greencodes.wallet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import labs.greencodes.wallet.ui.WalletUiState
import labs.greencodes.wallet.ui.WalletViewModel
import labs.greencodes.wallet.ui.theme.BorderDark
import labs.greencodes.wallet.ui.theme.DangerRed
import labs.greencodes.wallet.ui.theme.GreenAccent
import labs.greencodes.wallet.ui.theme.SurfaceDark
import labs.greencodes.wallet.ui.theme.TextMuted
import labs.greencodes.wallet.ui.theme.WarnAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendScreen(state: WalletUiState, viewModel: WalletViewModel) {
    val asset = state.assets.firstOrNull { it.id == state.selectedSendAssetId } ?: state.assets.first()
    val available = state.balances[asset.id] ?: 0.0

    var expanded by remember { mutableStateOf(false) }
    var destination by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val trimmedDest = destination.trim()
    val addressHint = when {
        trimmedDest.isEmpty() -> null
        !viewModel.isValidAddress(asset.net, trimmedDest) -> "Endereço inválido para ${asset.net.displayName}" to DangerRed
        viewModel.isSameAddress(asset.net, trimmedDest) -> "Este é o seu próprio endereço" to DangerRed
        viewModel.isKnownAddress(asset.net, trimmedDest) -> "Você já enviou para este endereço" to GreenAccent
        else -> "Endereço novo. Confira com atenção." to WarnAmber
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ENVIAR", style = MaterialTheme.typography.labelSmall, color = GreenAccent)
        Text("Transferir ${asset.symbol}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = "${asset.symbol} · ${asset.net.displayName} (Disp: $available)",
                onValueChange = {},
                readOnly = true,
                label = { Text("Ativo") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                state.assets.forEach { item ->
                    DropdownMenuItem(
                        text = { Text("${item.symbol} · ${item.net.displayName}") },
                        onClick = {
                            viewModel.selectSendAsset(item.id)
                            expanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = destination,
            onValueChange = { destination = it; validationError = null },
            label = { Text("Endereço de destino (${asset.net.displayName})") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        addressHint?.let { (text, color) ->
            Text(text, color = color, style = MaterialTheme.typography.bodySmall)
        }

        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it; validationError = null },
            label = { Text("Quantidade (${asset.symbol})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        validationError?.let {
            Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, BorderDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Rede: ${asset.net.displayName}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Text("Disponível: $available ${asset.symbol}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Text(
                    "Envie apenas para endereços da rede ${asset.net.displayName}. Transações em blockchain não podem ser desfeitas.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                val parsed = amount.trim().replace(',', '.').toDoubleOrNull()
                validationError = when {
                    !viewModel.isValidAddress(asset.net, trimmedDest) -> "Endereço inválido para ${asset.net.displayName}."
                    viewModel.isSameAddress(asset.net, trimmedDest) -> "Este é o seu próprio endereço."
                    parsed == null || parsed <= 0.0 -> "Informe uma quantidade válida."
                    parsed > available -> "Saldo insuficiente."
                    else -> null
                }
                if (validationError == null) {
                    viewModel.showToast("Validação concluída. Assinatura de envio em desenvolvimento para esta versão mobile.")
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Revisar envio")
        }
    }
}
