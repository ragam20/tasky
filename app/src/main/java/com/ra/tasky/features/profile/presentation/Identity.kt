package com.ra.tasky.features.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.settings.model.Settings
import com.ra.tasky.features.tasks.presentation.TaskPanel

private val avatars = listOf(
    Icons.Rounded.RocketLaunch to Color(0xFF7CE5DF),
    Icons.Rounded.Pets to Color(0xFFFFB98D),
    Icons.Rounded.LocalFlorist to Color(0xFFF1ABC4),
    Icons.Rounded.Headphones to Color(0xFFC4B1FE),
    Icons.Rounded.Landscape to Color(0xFFB0DD8C),
    Icons.Rounded.Coffee to Color(0xFFE7C29C),
    Icons.Rounded.AutoAwesome to Color(0xFFFFD783),
    Icons.Rounded.Sailing to Color(0xFF9AC4FF)
)

@Composable
fun Avatar(index: Int, size: Dp, description: String? = null) {
    val (icon, color) = avatars.getOrElse(index) { avatars.first() }
    val brush = Brush.linearGradient(listOf(lerp(color, Color.White, .36f), color, lerp(color, Color.Black, .15f)))
    Box(Modifier.size(size).background(brush, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, description, Modifier.size(size * .54f), tint = Color(0xFF112235))
    }
}

@Composable
fun IdentityFields(name: String, avatar: Int, onName: (String) -> Unit, onAvatar: (Int) -> Unit) {
    val focus = LocalFocusManager.current
    val descriptions = listOf(
        tr("Rocket", "Roket"), tr("Paw", "Jejak kaki"), tr("Flower", "Bunga"), tr("Headphones", "Headphone"),
        tr("Mountains", "Pegunungan"), tr("Coffee", "Kopi"), tr("Stars", "Bintang"), tr("Sailboat", "Perahu layar")
    )
    OutlinedTextField(
        name, onValueChange = onName, singleLine = true, modifier = Modifier.fillMaxWidth(),
        label = { Text(tr("Name (optional)", "Nama (opsional)")) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() })
    )
    Text(tr("Avatar", "Avatar"), style = MaterialTheme.typography.titleMedium)
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(), maxItemsInEachRow = 4,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        avatars.indices.forEach { index ->
            val selected = avatar == index
            val ring = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
            Box(
                Modifier.clip(CircleShape).border(2.dp, ring, CircleShape)
                    .selectable(selected, role = Role.RadioButton) { onAvatar(index) }.padding(6.dp)
            ) {
                Avatar(index, 48.dp, descriptions[index])
            }
        }
    }
}

@Composable
internal fun EditIdentity(settings: Settings, onSave: (Settings) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(settings.name) }
    var avatar by rememberSaveable { mutableIntStateOf(settings.avatar) }
    TaskPanel(
        tr("Edit profile", "Edit profil"), onDismiss,
        footer = {
            Button(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                onClick = {
                    onSave(settings.copy(name = name.trim(), avatar = avatar))
                    onDismiss()
                }
            ) { Text(tr("Save", "Simpan")) }
        }
    ) {
        IdentityFields(name, avatar, { name = it }, { avatar = it })
    }
}
