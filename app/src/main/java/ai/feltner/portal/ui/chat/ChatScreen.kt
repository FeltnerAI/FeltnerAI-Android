package ai.feltner.portal.ui.chat

import ai.feltner.portal.data.remote.Branding
import ai.feltner.portal.data.remote.Chat
import ai.feltner.portal.data.remote.MessageRole
import ai.feltner.portal.data.remote.Theme
import ai.feltner.portal.data.remote.User
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chatViewModel: ChatViewModel,
    user: User?,
    branding: Branding,
    onSetTheme: (Theme) -> Unit,
    onLogout: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val state by chatViewModel.state.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Chat?>(null) }
    var deleteTarget by remember { mutableStateOf<Chat?>(null) }
    var modelMenuOpen by remember { mutableStateOf(false) }

    // Keep the latest message in view as content streams in.
    val lastContentLength = state.messages.lastOrNull()?.content?.length ?: 0
    androidx.compose.runtime.LaunchedEffect(state.messages.size, lastContentLength) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ChatDrawer(
                serverName = branding.serverName,
                chats = state.chats,
                activeChatId = state.activeChatId,
                onNewChat = {
                    chatViewModel.startNewChat()
                    scope.launch { drawerState.close() }
                },
                onSelect = {
                    chatViewModel.selectChat(it)
                    scope.launch { drawerState.close() }
                },
                onRename = { renameTarget = it },
                onDelete = { deleteTarget = it },
                onOpenSettings = {
                    showSettings = true
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Open chats")
                        }
                    },
                    title = {
                        Text(
                            text = state.activeChat?.title ?: "New chat",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        Box {
                            AssistChip(
                                onClick = { modelMenuOpen = true },
                                label = {
                                    Text(
                                        text = state.selectedModel?.displayName ?: "Model",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(110.dp),
                                    )
                                },
                                trailingIcon = {
                                    Icon(Icons.Default.ExpandMore, contentDescription = null)
                                },
                                colors = AssistChipDefaults.assistChipColors(),
                            )
                            DropdownMenu(
                                expanded = modelMenuOpen,
                                onDismissRequest = { modelMenuOpen = false },
                            ) {
                                if (state.models.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No models available") },
                                        onClick = { modelMenuOpen = false },
                                        enabled = false,
                                    )
                                }
                                state.models.forEach { model ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${model.displayName}  ·  ${model.providerName}")
                                        },
                                        onClick = {
                                            chatViewModel.selectModel(model.id)
                                            modelMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
            },
            bottomBar = {
                ChatInputBar(
                    value = input,
                    onValueChange = { input = it },
                    streaming = state.streaming,
                    onSend = {
                        val text = input
                        input = ""
                        chatViewModel.send(text)
                    },
                    onStop = chatViewModel::stop,
                )
            },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (state.loadingChats || state.loadingMessages) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(2.dp),
                        )
                    }
                    if (state.messages.isEmpty() && !state.loadingMessages) {
                        EmptyChat(
                            serverName = branding.serverName,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
                        ) {
                            items(state.messages, key = { it.id }) { message ->
                                MessageBubble(message)
                            }
                        }
                    }

                    // Offer regeneration after a completed assistant reply.
                    val lastIsAssistant = state.messages.lastOrNull()?.role == MessageRole.ASSISTANT
                    if (lastIsAssistant && !state.streaming && state.activeChatId != null) {
                        TextButton(
                            onClick = chatViewModel::regenerate,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 4.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Regenerate")
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = sheetState,
        ) {
            SettingsSheetContent(
                user = user,
                onSetTheme = onSetTheme,
                onLogout = {
                    showSettings = false
                    onLogout()
                },
                onDisconnect = {
                    showSettings = false
                    onDisconnect()
                },
            )
        }
    }

    renameTarget?.let { chat ->
        RenameDialog(
            initial = chat.title,
            onDismiss = { renameTarget = null },
            onConfirm = { title ->
                chatViewModel.renameChat(chat.id, title)
                renameTarget = null
            },
        )
    }

    deleteTarget?.let { chat ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete chat?") },
            text = { Text("\"${chat.title}\" will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    chatViewModel.deleteChat(chat.id)
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun RenameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename chat") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Title") },
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
