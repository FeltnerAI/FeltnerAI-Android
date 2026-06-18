package ai.feltner.portal.ui.chat

import ai.feltner.portal.data.remote.Chat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun ChatDrawer(
    serverName: String,
    chats: List<Chat>,
    activeChatId: String?,
    onNewChat: () -> Unit,
    onSelect: (String) -> Unit,
    onRename: (Chat) -> Unit,
    onDelete: (Chat) -> Unit,
    isAdmin: Boolean,
    onNavigate: (String) -> Unit,
) {
    ModalDrawerSheet {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Text(
                text = serverName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            OutlinedButton(
                onClick = onNewChat,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("New chat")
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()

            if (chats.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "No conversations yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                    items(chats, key = { it.id }) { chat ->
                        ChatRow(
                            chat = chat,
                            selected = chat.id == activeChatId,
                            onSelect = { onSelect(chat.id) },
                            onRename = { onRename(chat) },
                            onDelete = { onDelete(chat) },
                        )
                    }
                }
            }

            HorizontalDivider()
            DrawerNavItem("Settings", Icons.Default.Settings) { onNavigate("settings") }
            if (isAdmin) {
                Text(
                    text = "ADMINISTRATION",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 4.dp),
                )
                DrawerNavItem("Users", Icons.Default.People) { onNavigate("admin/users") }
                DrawerNavItem("Providers", Icons.Default.Apartment) { onNavigate("admin/providers") }
                DrawerNavItem("Models", Icons.Default.SmartToy) { onNavigate("admin/models") }
                DrawerNavItem("LM Studio", Icons.Default.Memory) { onNavigate("admin/lmstudio") }
                DrawerNavItem("Server", Icons.Default.Dns) { onNavigate("admin/server") }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun DrawerNavItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label) },
        selected = false,
        icon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun ChatRow(
    chat: Chat,
    selected: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    NavigationDrawerItem(
        label = {
            Text(chat.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        selected = selected,
        icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
        badge = {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Chat options")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) },
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        },
        onClick = onSelect,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}
