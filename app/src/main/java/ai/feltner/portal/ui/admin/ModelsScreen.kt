package ai.feltner.portal.ui.admin

import ai.feltner.portal.data.remote.ConfigureModelRequest
import ai.feltner.portal.data.remote.Model
import ai.feltner.portal.data.remote.UpdateModelRequest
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(viewModel: AdminViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.loadModels()
        viewModel.loadProviders()
    }

    var editing by remember { mutableStateOf<Model?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Model?>(null) }

    AdminScaffold(
        title = "Models",
        onBack = onBack,
        busy = state.busy,
        error = state.error,
        onClearError = viewModel::clearError,
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add model")
            }
        },
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(state.models, key = { it.id }) { model ->
                var menu by remember { mutableStateOf(false) }
                ListItem(
                    headlineContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(model.displayName)
                            if (model.isDefault) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = "Default",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 6.dp).height(18.dp),
                                )
                            }
                        }
                    },
                    supportingContent = { Text("${model.providerName} · ${model.upstreamId}") },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = model.enabled,
                                onCheckedChange = {
                                    viewModel.updateModel(model.id, UpdateModelRequest(enabled = it))
                                },
                            )
                            Box {
                                IconButton(onClick = { menu = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Options")
                                }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Set as default") },
                                        enabled = !model.isDefault,
                                        onClick = {
                                            menu = false
                                            viewModel.updateModel(model.id, UpdateModelRequest(isDefault = true))
                                        },
                                    )
                                    DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; editing = model })
                                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = model })
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    if (adding) {
        AddModelDialog(
            providers = state.providers.map { it.id to it.name },
            onDismiss = { adding = false },
            onSave = { providerId, upstreamId, displayName, enabled, isDefault ->
                viewModel.configureModel(
                    providerId,
                    ConfigureModelRequest(upstreamId, displayName, enabled, isDefault),
                )
                adding = false
            },
        )
    }
    editing?.let { model ->
        EditModelDialog(
            model = model,
            onDismiss = { editing = null },
            onSave = { upstreamId, displayName, enabled, isDefault ->
                viewModel.updateModel(
                    model.id,
                    UpdateModelRequest(upstreamId, displayName, enabled, isDefault),
                )
                editing = null
            },
        )
    }
    deleting?.let { model ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete model?") },
            text = { Text("\"${model.displayName}\" will be removed.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteModel(model.id); deleting = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AddModelDialog(
    providers: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSave: (providerId: String, upstreamId: String, displayName: String, enabled: Boolean, isDefault: Boolean) -> Unit,
) {
    var providerId by remember { mutableStateOf(providers.firstOrNull()?.first ?: "") }
    var providerLabel by remember { mutableStateOf(providers.firstOrNull()?.second ?: "Select provider") }
    var providerMenu by remember { mutableStateOf(false) }
    var upstreamId by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(true) }
    var isDefault by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add model") },
        text = {
            Column {
                Box {
                    OutlinedButton(onClick = { providerMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(providerLabel)
                    }
                    DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                        providers.forEach { (id, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { providerId = id; providerLabel = label; providerMenu = false },
                            )
                        }
                    }
                }
                OutlinedTextField(upstreamId, { upstreamId = it }, label = { Text("Upstream model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                ToggleRow("Enabled", enabled) { enabled = it }
                ToggleRow("Default model", isDefault) { isDefault = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(providerId, upstreamId.trim(), displayName.trim(), enabled, isDefault) },
                enabled = providerId.isNotBlank() && upstreamId.isNotBlank() && displayName.isNotBlank(),
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun EditModelDialog(
    model: Model,
    onDismiss: () -> Unit,
    onSave: (upstreamId: String, displayName: String, enabled: Boolean, isDefault: Boolean) -> Unit,
) {
    var upstreamId by remember { mutableStateOf(model.upstreamId) }
    var displayName by remember { mutableStateOf(model.displayName) }
    var enabled by remember { mutableStateOf(model.enabled) }
    var isDefault by remember { mutableStateOf(model.isDefault) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit model") },
        text = {
            Column {
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(upstreamId, { upstreamId = it }, label = { Text("Upstream model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                ToggleRow("Enabled", enabled) { enabled = it }
                ToggleRow("Default model", isDefault) { isDefault = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(upstreamId.trim(), displayName.trim(), enabled, isDefault) },
                enabled = upstreamId.isNotBlank() && displayName.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
