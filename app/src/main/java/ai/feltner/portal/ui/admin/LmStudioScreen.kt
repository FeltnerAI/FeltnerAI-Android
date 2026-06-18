package ai.feltner.portal.ui.admin

import ai.feltner.portal.data.remote.LmStudioModel
import ai.feltner.portal.data.remote.LmStudioServerAction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LmStudioScreen(viewModel: AdminViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadLmStudio() }
    val status = state.lmStudio

    AdminScaffold(
        title = "LM Studio",
        onBack = onBack,
        busy = state.busy,
        error = state.error,
        onClearError = viewModel::clearError,
        actions = {
            IconButton(onClick = { viewModel.loadLmStudio() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh")
            }
        },
    ) {
        if (status == null) return@AdminScaffold
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Status", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("CLI: " + if (status.cliAvailable) (status.version ?: "available") else "not found")
                    status.cliPath?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    Text("Server: " + if (status.serverRunning) "running" else "stopped")
                    status.serverUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    status.message?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (status.cliAvailable) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.lmStudioServer(
                            if (status.serverRunning) LmStudioServerAction.STOP else LmStudioServerAction.START,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (status.serverRunning) "Stop server" else "Start server") }

                Section("Loaded models")
                if (status.loaded.isEmpty()) {
                    Text("None loaded.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    status.loaded.forEach { model ->
                        ModelRow(model, action = "Unload") { viewModel.lmStudioUnload(model.id) }
                    }
                    OutlinedButton(onClick = { viewModel.lmStudioUnload(null) }, modifier = Modifier.padding(top = 8.dp)) {
                        Text("Unload all")
                    }
                }

                Section("Downloaded models")
                if (status.downloaded.isEmpty()) {
                    Text("None downloaded.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    status.downloaded.forEach { model ->
                        ModelRow(model, action = "Load") { viewModel.lmStudioLoad(model.id, null) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        text = title,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun ModelRow(model: LmStudioModel, action: String, onAction: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(model.displayName ?: model.id, maxLines = 1)
            if (model.displayName != null) {
                Text(model.id, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        OutlinedButton(onClick = onAction) { Text(action) }
    }
}
