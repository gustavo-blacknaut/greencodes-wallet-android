package labs.greencodes.wallet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import labs.greencodes.wallet.model.OnboardingStep
import labs.greencodes.wallet.ui.WalletUiState
import labs.greencodes.wallet.ui.WalletViewModel
import labs.greencodes.wallet.ui.theme.BorderDark
import labs.greencodes.wallet.ui.theme.DangerRed
import labs.greencodes.wallet.ui.theme.GreenAccent
import labs.greencodes.wallet.ui.theme.SurfaceAlt
import labs.greencodes.wallet.ui.theme.SurfaceDark
import labs.greencodes.wallet.ui.theme.TextMuted
import labs.greencodes.wallet.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(state: WalletUiState, viewModel: WalletViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "GREENCODES WALLET",
            style = MaterialTheme.typography.labelSmall,
            color = GreenAccent,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))

        when (state.onboardingStep) {
            OnboardingStep.WELCOME -> {
                Text(
                    text = "Suas chaves.\nSeu dinheiro.",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Carteira autocustodial para Bitcoin, Litecoin, Solana, Ethereum, BNB Chain e Polygon.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                Spacer(Modifier.height(28.dp))
                Button(
                    onClick = { viewModel.startCreate() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenAccent)
                ) {
                    Text("Criar carteira nova (24 palavras)", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { viewModel.startImport() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    border = BorderStroke(1.dp, BorderDark)
                ) {
                    Text("Importar palavras (12 ou 24)", color = TextPrimary)
                }
            }

            OnboardingStep.CREATE_SEED -> {
                var revealed by remember { mutableStateOf(false) }
                var confirmed by remember { mutableStateOf(false) }
                val words = state.pendingMnemonic.split(" ").filter { it.isNotBlank() }

                Text("Palavras de recuperação", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Anote as 24 palavras no papel, na ordem. Capturas de tela estão bloqueadas nesta etapa.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                Spacer(Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, BorderDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!revealed) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Toque para revelar as palavras", color = TextMuted)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { revealed = true }) {
                                Text("Mostrar palavras")
                            }
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            words.forEachIndexed { index, word ->
                                Surface(
                                    color = SurfaceAlt,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BorderDark)
                                ) {
                                    Text(
                                        text = "${(index + 1).toString().padStart(2, '0')} $word",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                    Text("Anotei as 24 palavras em papel", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.proceedToConfirmSeed() },
                    enabled = revealed && confirmed,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Continuar")
                }
                TextButton(onClick = { viewModel.backInOnboarding() }) {
                    Text("Voltar", color = TextMuted)
                }
            }

            OnboardingStep.CONFIRM_SEED -> {
                val answers = remember { mutableStateMapOf<Int, String>() }
                Text("Confirme as palavras", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Digite as palavras pedidas para validar sua anotação.", color = TextMuted)
                Spacer(Modifier.height(16.dp))

                state.confirmIndices.forEach { idx ->
                    OutlinedTextField(
                        value = answers[idx].orEmpty(),
                        onValueChange = { answers[idx] = it; viewModel.clearError() },
                        label = { Text("Palavra ${(idx + 1).toString().padStart(2, '0')}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    )
                }

                state.error?.let {
                    Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                }

                Button(
                    onClick = { viewModel.verifyConfirmWords(answers) },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Confirmar")
                }
                TextButton(onClick = { viewModel.backInOnboarding() }) {
                    Text("Voltar", color = TextMuted)
                }
            }

            OnboardingStep.IMPORT_SEED -> {
                var wordsInput by remember { mutableStateOf("") }
                Text("Restaurar com palavras", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Digite as 12 ou 24 palavras separadas por espaço.", color = TextMuted)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = wordsInput,
                    onValueChange = { wordsInput = it; viewModel.clearError() },
                    label = { Text("Frase de recuperação") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                state.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.submitImportMnemonic(wordsInput) },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Continuar")
                }
                TextButton(onClick = { viewModel.backInOnboarding() }) {
                    Text("Voltar", color = TextMuted)
                }
            }

            OnboardingStep.SET_PASSWORD -> {
                var p1 by remember { mutableStateOf("") }
                var p2 by remember { mutableStateOf("") }
                Text("Defina uma senha", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Ela criptografa o cofre localmente com AES-256-GCM e PBKDF2.", color = TextMuted)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = p1,
                    onValueChange = { p1 = it; viewModel.clearError() },
                    label = { Text("Senha (mín. 8 caracteres)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = p2,
                    onValueChange = { p2 = it; viewModel.clearError() },
                    label = { Text("Confirmar senha") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                state.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.createVaultWithPassword(p1, p2) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (state.busy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Criar carteira")
                    }
                }
            }

            OnboardingStep.UNLOCK -> {
                var pw by remember { mutableStateOf("") }
                Text("Bem-vindo de volta", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Digite sua senha para desbloquear a carteira.", color = TextMuted)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it; viewModel.clearError() },
                    label = { Text("Senha") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                state.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.unlock(pw) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (state.busy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Desbloquear")
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { viewModel.startImport() }) {
                    Text("Restaurar com outra frase de recuperação", color = TextMuted)
                }
            }
        }
    }
}
