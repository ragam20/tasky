package com.ra.tasky.features.categories.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.label
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.tasks.model.Category
import com.ra.tasky.features.tasks.presentation.*

private val categoryColors = listOf(
    0xFF399C8E, 0xFF5A91EA, 0xFF9265C6, 0xFFDB6788, 0xFFE1913F, 0xFF7FA53A
).map { it.toInt() }

private val categoryIcons = linkedMapOf(
    "work" to Icons.Rounded.Work,
    "person" to Icons.Rounded.Person,
    "home" to Icons.Rounded.Home,
    "health" to Icons.Rounded.Favorite,
    "study" to Icons.Rounded.School,
    "shopping" to Icons.Rounded.ShoppingCart,
    "sport" to Icons.Rounded.FitnessCenter,
    "travel" to Icons.Rounded.Flight,
    "pets" to Icons.Rounded.Pets,
    "games" to Icons.Rounded.SportsEsports
)

internal fun Category.symbol(): ImageVector = categoryIcons[icon] ?: Icons.AutoMirrored.Rounded.Label

@Composable
internal fun CategorySheet(categories: List<Category>, actions: TaskActions, onDismiss: () -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    TaskPanel(tr("Categories", "Kategori"), onDismiss, footer = {
        Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Add, null)
            Text(tr("New category", "Kategori baru"))
        }
    }) {
        categories.forEach { category ->
            ListItem(
                headlineContent = { Text(category.label()) },
                leadingContent = { Icon(category.symbol(), null, tint = Color(category.color)) }
            )
        }
    }
    if (adding) NewCategory(categories, actions, onDismiss = { adding = false })
}

@Composable
internal fun NewCategory(
    categories: List<Category>,
    actions: TaskActions,
    onDismiss: () -> Unit,
    onCreated: (Category) -> Unit = {}
) {
    var name by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableIntStateOf(categoryColors.first()) }
    var icon by rememberSaveable { mutableStateOf("home") }
    val names = categories.map { it.name } + listOf("Work", "Kerja", "Personal", "Pribadi")
    val duplicate = names.any { it.equals(name.trim(), ignoreCase = true) }
    val colorNames = listOf(
        tr("Teal", "Toska"), tr("Blue", "Biru"), tr("Purple", "Ungu"),
        tr("Pink", "Merah muda"), tr("Orange", "Jingga"), tr("Green", "Hijau")
    )
    val iconNames = listOf(
        tr("Work", "Kerja"), tr("Personal", "Pribadi"), tr("Home", "Rumah"),
        tr("Health", "Kesehatan"), tr("Study", "Belajar"), tr("Shopping", "Belanja"),
        tr("Exercise", "Olahraga"), tr("Travel", "Perjalanan"), tr("Pets", "Hewan peliharaan"),
        tr("Games", "Permainan")
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("New category", "Kategori baru")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(tr("Name", "Nama")) },
                    leadingIcon = { Icon(categoryIcons.getValue(icon), null, tint = Color(color)) },
                    isError = duplicate
                )
                if (duplicate) Hint(tr("Name already in use", "Nama sudah dipakai"), error = true)
                Text(tr("Color", "Warna"), style = MaterialTheme.typography.labelLarge)
                FlowRow {
                    categoryColors.forEachIndexed { i, swatch ->
                        FilledIconToggleButton(
                            checked = swatch == color,
                            onCheckedChange = { color = swatch },
                            colors = IconButtonDefaults.filledIconToggleButtonColors(
                                containerColor = Color(swatch), checkedContainerColor = Color(swatch)
                            ),
                            shape = CircleShape
                        ) {
                            Icon(
                                if (swatch == color) Icons.Rounded.Done else Icons.Rounded.RadioButtonUnchecked,
                                colorNames[i],
                                tint = if (swatch != color) Color.Transparent
                                    else if (Color(swatch).luminance() > .35f) Color.Black else Color.White
                            )
                        }
                    }
                }
                Text(tr("Icon", "Ikon"), style = MaterialTheme.typography.labelLarge)
                FlowRow {
                    categoryIcons.entries.forEachIndexed { i, (key, image) ->
                        FilledTonalIconToggleButton(checked = icon == key, onCheckedChange = { icon = key }) {
                            Icon(image, iconNames[i])
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !duplicate,
                onClick = {
                    val category = Category(name = name.trim(), color = color, icon = icon)
                    actions.category(category) {
                        onCreated(category)
                        onDismiss()
                    }
                }
            ) { Text(tr("Create", "Buat")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Batal")) } }
    )
}
