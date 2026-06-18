package ai.feltner.portal.ui.admin

import ai.feltner.portal.data.remote.CreateProviderRequest
import ai.feltner.portal.data.remote.Provider
import ai.feltner.portal.data.remote.UpdateProviderRequest
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvidersScreen(viewModel: AdminViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadProviders() }

    var editing by remember { mutableStateOf<Provider?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Provider?>(null) }

    AdminScaffold(
        title = "Providers",
        onBack = onBack,
        busy = state.busy,
        error = state.error,
        onClearError = viewModel::clearError,
        notice = state.notice,
        onClearNotice = viewModel::clearNotice,
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add provider")
            }
        },
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(state.providers, key = { it.id }) { provider ->
                var menu by remember { mutableStateOf(false) }
                ListItem(
                    headlineContent = { Text(provider.name) },
                    supportingContent = {
                        Text(
                            buildString {
                                append(provider.baseUrl)
                                if (!provider.enabled) append(" · disabled")
                                if (provider.hasApiKey) append(" · key set")
                            },
                        )
                    },
                    trailingContent = {
                        Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Options")
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; editing = provider })
                                DropdownMenuItem(text = { Text("Test connection") }, onClick = { menu = false; viewModel.testProvider(provider.id) })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = provider })
                            }
                        }
                    },
                )
            }
        }
    }

    if (creating) {
        ProviderDialog(
            existing = null,
            onDismiss = { creating = false },
            onSave = { name, url, key, _, headers, enabled ->
                viewModel.createProvider(
                    CreateProviderRequest(name, url, key, headers ?: emptyMap(), enabled),
                )
                creating = false
            },
        )
    }
    editing?.let { provider ->
        ProviderDialog(
            existing = provider,
            onDismiss = { editing = null },
            onSave = { name, url, key, clearKey, headers, enabled ->
                viewModel.updateProvider(
                    provider.id,
                    UpdateProviderRequest(
                        name = name,
                        baseUrl = url,
                        apiKey = key,
                        clearApiKey = if (clearKey) true else null,
                        additionalHeaders = headers,
                        enabled = enabled,
                    ),
                )
                editing = null
            },
        )
    }
    deleting?.let { provider ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete provider?") },
            text = { Text("\"${provider.name}\" and its models will be removed.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteProvider(provider.id); deleting = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProviderDialog(
    existing: Provider?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        baseUrl: String,
        apiKey: String?,
        clearKey: Boolean,
        headers: Map<String, String>?,
        enabled: Boolean,
    ) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var url by remember { mutableStateOf(existing?.baseUrl ?: "") }
    var key by remember { mutableStateOf("") }
    var clearKey by remember { mutableStateOf(false) }
    var headersText by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(existing?.enabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add provider" else "Edit provider") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(url, { url = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text(if (existing?.hasApiKey == true) "API key (leave blank to keep)" else "API key (optional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !clearKey,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                if (existing?.hasApiKey == true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearKey, onCheckedChange = { clearKey = it })
                        Text("Clear stored API key")
                    }
                }
                OutlinedTextField(
                    value = headersText,
                    onValueChange = { headersText = it },
                    label = { Text("Headers — one per line, Key: Value") },
                    modifier = Modifier.fillMaxWidth().height(96.dp).padding(top = 8.dp),
                )
                if (existing != null && existing.additionalHeaderNames.isNotEmpty()) {
                    Text(
                        "Current: ${existing.additionalHeaderNames.joinToString(", ")} (re-enter to replace)",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Enabled", modifier = Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val headers = parseHeaders(headersText)
                    onSave(name.trim(), url.trim(), key.ifBlank { null }, clearKey, headers, enabled)
                },
                enabled = name.isNotBlank() && url.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Parses "Key: Value" / "Key=Value" lines into a header map, or null if empty. */
private fun parseHeaders(text: String): Map<String, String>? {
    val map = text.lineSequence()
        .mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val separator = trimmed.indexOfFirst { it == ':' || it == '=' }
            if (separator <= 0) return@mapNotNull null
            trimmed.substring(0, separator).trim() to trimmed.substring(separator + 1).trim()
        }
        .toMap()
    return map.ifEmpty { null }
}
