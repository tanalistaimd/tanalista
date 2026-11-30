package br.ufrn.tanalista.presentation.conexao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import br.ufrn.tanalista.presentation.AvisoDaTela

@Composable
internal fun ConexaoScreen(
    estado: EstadoConexao,
    onEntrar: (String, String, String, Boolean) -> Unit,
    onLocal: () -> Unit,
    onVoltar: () -> Unit,
    urlApiFixa: String? = null,
) {
    var url by remember(estado.conta.url, urlApiFixa) { mutableStateOf(urlApiFixa ?: estado.conta.url) }
    var email by remember(estado.conta.email) { mutableStateOf(estado.conta.email) }
    // Não usa rememberSaveable: senha não deve ir ao estado salvo da Activity.
    var senha by remember { mutableStateOf("") }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("API e conta")
        Text(
            if (urlApiFixa == null) {
                "Informe a origem HTTPS da API. A configuração fica salva neste aparelho; a senha e o token não."
            } else {
                "API já configurada neste APK. Entre ou crie sua conta; a senha e o token não ficam salvos."
            },
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("URL da API") },
            placeholder = { Text("https://seu-codespace-8081.app.github.dev") },
            singleLine = true,
            enabled = !estado.ocupada,
            readOnly = urlApiFixa != null,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-mail") },
            singleLine = true,
            enabled = !estado.ocupada,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        OutlinedTextField(
            value = senha,
            onValueChange = { senha = it },
            label = { Text("Senha") },
            singleLine = true,
            enabled = !estado.ocupada,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        AvisoDaTela(estado.mensagem)
        if (estado.ocupada) CircularProgressIndicator()
        Button(
            enabled = !estado.ocupada && url.isNotBlank() && email.isNotBlank() && senha.isNotEmpty(),
            onClick = { onEntrar(url, email, senha, false) },
        ) { Text("Entrar") }
        TextButton(
            enabled = !estado.ocupada && url.isNotBlank() && email.isNotBlank() && senha.isNotEmpty(),
            onClick = { onEntrar(url, email, senha, true) },
        ) { Text("Criar conta e entrar") }
        Text("Sem rede, volte para consultar o cache da última conta. Para salvar na API, entre novamente.")
        TextButton(enabled = !estado.ocupada, onClick = onLocal) { Text("Usar somente neste aparelho") }
        TextButton(enabled = !estado.ocupada, onClick = onVoltar) { Text("Voltar") }
    }
}
