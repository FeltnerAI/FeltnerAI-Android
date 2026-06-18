package ai.feltner.portal.ui.screens

import ai.feltner.portal.data.remote.Branding
import ai.feltner.portal.data.remote.ConnectionTestResponse
import ai.feltner.portal.data.remote.ProviderDraft
import ai.feltner.portal.data.remote.SetupRequest
import ai.feltner.portal.ui.components.BrandLogo
import ai.feltner.portal.ui.components.ErrorBanner
import ai.feltner.portal.ui.components.LoadingButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

/** First-run setup: creates the first admin and basic server identity. */
@Composable
fun SetupScreen(
    branding: Branding,
    baseUrl: String?,
    busy: Boolean,
    error: String?,
    testResult: ConnectionTestResponse?,
    onTestProvider: (token: String, draft: ProviderDraft) -> Unit,
    onSubmit: (token: String, request: SetupRequest) -> Unit,
    onChangeServer: () -> Unit,
    onDismissError: () -> Unit,
) {
    var token by remember { mutableStateOf("") }
    var serverName by remember { mutableStateOf(branding.serverName) }
    var accent by remember { mutableStateOf("") }
    var publicUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf("") }
    var providerUrl by remember { mutableStateOf("") }
    var providerKey by remember { mutableStateOf("") }

    fun draftOrNull(): ProviderDraft? =
        if (providerName.isNotBlank() && providerUrl.isNotBlank()) {
            ProviderDraft(
                name = providerName.trim(),
                baseUrl = providerUrl.trim(),
                apiKey = providerKey.ifBlank { null },
            )
        } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandLogo(baseUrl = baseUrl, logoUrl = branding.logoUrl, size = 64)
        Spacer(Modifier.height(12.dp))
        Text("Set up this server", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Create the first administrator. The setup token is printed in the server's console log.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(Modifier.height(16.dp))
        ErrorBanner(message = error, onDismiss = onDismissError, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))

        Field(token, { token = it }, "Setup token")
        SectionLabel("Server")
        Field(serverName, { serverName = it }, "Server name")
        Field(accent, { accent = it }, "Accent color (optional, e.g. #6d5dfc)")
        Field(publicUrl, { publicUrl = it }, "Public URL (optional)", KeyboardType.Uri)

        SectionLabel("Administrator")
        Field(username, { username = it }, "Username")
        Field(email, { email = it }, "Email (optional)", KeyboardType.Email)
        Field(password, { password = it }, "Password", KeyboardType.Password, password = true)

        SectionLabel("Model provider (optional)")
        Field(providerName, { providerName = it }, "Provider name")
        Field(providerUrl, { providerUrl = it }, "Base URL", KeyboardType.Uri)
        Field(providerKey, { providerKey = it }, "API key (optional)", password = true)
        OutlinedButton(
            onClick = { draftOrNull()?.let { onTestProvider(token, it) } },
            enabled = !busy && draftOrNull() != null,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Test provider connection") }
        if (testResult != null) {
            Text(
                text = testResult.message,
                color = if (testResult.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }

        Spacer(Modifier.height(20.dp))
        LoadingButton(
            text = "Complete setup",
            loading = busy,
            onClick = {
                onSubmit(
                    token.trim(),
                    SetupRequest(
                        serverName = serverName.trim(),
                        publicUrl = publicUrl.ifBlank { null },
                        accentColor = accent.ifBlank { null },
                        username = username.trim(),
                        email = email.ifBlank { null },
                        password = password,
                        provider = draftOrNull(),
                    ),
                )
            },
        )
        TextButton(onClick = onChangeServer, modifier = Modifier.padding(top = 4.dp)) {
            Text("Use a different server")
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}
