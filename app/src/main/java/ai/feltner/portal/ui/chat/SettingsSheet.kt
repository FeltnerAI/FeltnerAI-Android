package ai.feltner.portal.ui.chat

import ai.feltner.portal.data.remote.Theme
import ai.feltner.portal.data.remote.User
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Account & appearance options shown in a modal bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheetContent(
    user: User?,
    onSetTheme: (Theme) -> Unit,
    onLogout: () -> Unit,
    onDisconnect: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
    ) {
        Text("Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = user?.username ?: "Signed in",
            style = MaterialTheme.typography.bodyLarge,
        )
        if (!user?.email.isNullOrBlank()) {
            Text(
                text = user!!.email!!,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(20.dp))
        Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        val selected = user?.theme ?: Theme.SYSTEM
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
        ) {
            val options = listOf(Theme.LIGHT, Theme.SYSTEM, Theme.DARK)
            options.forEachIndexed { index, theme ->
                SegmentedButton(
                    selected = selected == theme,
                    onClick = { onSetTheme(theme) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    icon = {},
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (theme) {
                                    Theme.LIGHT -> Icons.Default.LightMode
                                    Theme.DARK -> Icons.Default.DarkMode
                                    Theme.SYSTEM -> Icons.Default.SettingsBrightness
                                },
                                contentDescription = null,
                                modifier = Modifier.height(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when (theme) {
                                    Theme.LIGHT -> "Light"
                                    Theme.DARK -> "Dark"
                                    Theme.SYSTEM -> "System"
                                },
                            )
                        }
                    },
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Sign out")
        }
        TextButton(
            onClick = onDisconnect,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Disconnect from server", color = MaterialTheme.colorScheme.error)
        }
    }
}
