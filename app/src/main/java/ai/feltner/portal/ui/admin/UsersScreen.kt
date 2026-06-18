package ai.feltner.portal.ui.admin

import ai.feltner.portal.data.remote.CreateUserRequest
import ai.feltner.portal.data.remote.Role
import ai.feltner.portal.data.remote.UpdateUserRequest
import ai.feltner.portal.data.remote.User
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
fun UsersScreen(viewModel: AdminViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadUsers() }

    var editing by remember { mutableStateOf<User?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<User?>(null) }

    AdminScaffold(
        title = "Users",
        onBack = onBack,
        busy = state.busy,
        error = state.error,
        onClearError = viewModel::clearError,
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add user")
            }
        },
    ) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(state.users, key = { it.id }) { user ->
                var menu by remember { mutableStateOf(false) }
                ListItem(
                    headlineContent = { Text(user.username) },
                    supportingContent = {
                        Text(
                            buildString {
                                append(user.role.name.lowercase().replaceFirstChar { it.uppercase() })
                                user.email?.let { append(" · $it") }
                                if (user.disabled) append(" · disabled")
                            },
                        )
                    },
                    trailingContent = {
                        Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Options")
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; editing = user })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = user })
                            }
                        }
                    },
                )
            }
        }
    }

    if (creating) {
        UserDialog(
            existing = null,
            onDismiss = { creating = false },
            onSave = { username, email, password, role, _, _ ->
                viewModel.createUser(CreateUserRequest(username, email, password.orEmpty(), role))
                creating = false
            },
        )
    }
    editing?.let { user ->
        UserDialog(
            existing = user,
            onDismiss = { editing = null },
            onSave = { username, email, password, role, disabled, _ ->
                viewModel.updateUser(
                    user.id,
                    UpdateUserRequest(
                        username = username,
                        email = email,
                        role = role,
                        disabled = disabled,
                        replacementPassword = password,
                    ),
                )
                editing = null
            },
        )
    }
    deleting?.let { user ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete user?") },
            text = { Text("\"${user.username}\" will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteUser(user.id); deleting = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserDialog(
    existing: User?,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        email: String?,
        password: String?,
        role: Role,
        disabled: Boolean,
        unused: Unit,
    ) -> Unit,
) {
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(existing?.role ?: Role.USER) }
    var disabled by remember { mutableStateOf(existing?.disabled ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create user" else "Edit user") },
        text = {
            Column {
                OutlinedTextField(username, { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (existing == null) "Temporary password" else "Reset password (optional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Spacer(Modifier.padding(top = 8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                    val roles = listOf(Role.USER, Role.ADMIN)
                    roles.forEachIndexed { index, value ->
                        SegmentedButton(
                            selected = role == value,
                            onClick = { role = value },
                            shape = SegmentedButtonDefaults.itemShape(index, roles.size),
                            label = { Text(if (value == Role.ADMIN) "Admin" else "User") },
                        )
                    }
                }
                if (existing != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Text("Disabled", modifier = Modifier.weight(1f))
                        Switch(checked = disabled, onCheckedChange = { disabled = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        username.trim(),
                        email.ifBlank { null },
                        password.ifBlank { null },
                        role,
                        disabled,
                        Unit,
                    )
                },
                enabled = username.isNotBlank() && (existing != null || password.isNotBlank()),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
