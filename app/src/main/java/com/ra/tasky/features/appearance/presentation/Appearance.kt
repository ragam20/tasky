package com.ra.tasky.features.appearance.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ra.tasky.common.utils.tr
import com.ra.tasky.features.settings.model.Theme
import com.ra.tasky.ui.theme.backgroundBitmap
import com.ra.tasky.ui.theme.themeColors

@Composable
fun themeName(theme: Theme): String = when (theme) {
    Theme.SCI_FI -> "Sci-Fi"
    Theme.PAPER -> tr("Paper", "Kertas")
    Theme.NATURE -> tr("Nature", "Alam")
    Theme.MINIMAL -> tr("Minimal", "Minimalis")
    Theme.JAPANESE -> tr("Japanese", "Jepang")
}

@Composable
fun backgroundName(theme: Theme, index: Int): String {
    val names = when (theme) {
        Theme.SCI_FI -> listOf(
            tr("Galaxy", "Galaksi"), tr("Space station", "Stasiun antariksa"),
            "Planet", "Nebula", tr("Deep space", "Angkasa luar")
        )
        Theme.PAPER -> listOf(
            tr("Notebook", "Buku catatan"), tr("Kraft paper", "Kertas kraft"),
            tr("Grid paper", "Kertas kotak"), tr("Vintage paper", "Kertas lawas"), tr("Plain paper", "Kertas polos")
        )
        Theme.NATURE -> listOf(
            tr("Forest", "Hutan"), tr("Mountain", "Gunung"), tr("Ocean", "Laut"),
            tr("Lake", "Danau"), tr("Rain", "Hujan")
        )
        Theme.MINIMAL -> listOf(
            tr("White", "Putih"), tr("Black", "Hitam"), tr("Gray", "Abu-abu"), tr("Beige", "Krem"), "Pastel"
        )
        Theme.JAPANESE -> listOf(
            "Sakura", tr("Mount Fuji", "Gunung Fuji"), "Kyoto", tr("Bamboo", "Bambu"),
            tr("Japanese street", "Jalan di Jepang")
        )
    }
    return names.getOrElse(index) { names.first() }
}

@Composable
private fun Artwork(theme: Theme, index: Int, modifier: Modifier, width: Int) {
    val bitmap = remember(theme, index, width) {
        backgroundBitmap(theme, index, width, width * 5 / 8).asImageBitmap()
    }
    Image(bitmap, null, modifier, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
}

@Composable
fun AppearancePreview(theme: Theme, index: Int) {
    val colors = themeColors(theme, index)
    Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.background) {
        Box(Modifier.fillMaxWidth()) {
            Artwork(theme, index, Modifier.matchParentSize(), 640)
            Column(
                Modifier.fillMaxWidth().background(
                    Brush.horizontalGradient(listOf(colors.background.copy(alpha = .65f), Color.Transparent))
                ).padding(20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Text(tr("Today", "Hari ini"), style = MaterialTheme.typography.headlineMedium, color = colors.onBackground)
                Surface(shape = MaterialTheme.shapes.medium, color = colors.surface) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = colors.primary)
                        Text(tr("Plan my day", "Rencanakan hari ini"), color = colors.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtworkChoice(
    theme: Theme, index: Int, title: String, selected: Boolean, onSelect: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .background(if (selected) colors.primaryContainer else colors.surface)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Artwork(theme, index, Modifier.size(68.dp, 42.dp).clip(RoundedCornerShape(8.dp)), 160)
        Text(title, Modifier.weight(1f), color = colors.onSurface, style = MaterialTheme.typography.bodyLarge)
        RadioButton(selected, onClick = null)
    }
}

@Composable
fun ThemePicker(selected: Theme, backgrounds: Map<Theme, Int>, onSelect: (Theme) -> Unit) {
    AppearancePreview(selected, backgrounds[selected] ?: 0)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Theme.entries.forEach { theme ->
            ArtworkChoice(theme, backgrounds[theme] ?: 0, themeName(theme), theme == selected) { onSelect(theme) }
        }
    }
}

@Composable
fun BackgroundPicker(theme: Theme, selected: Int, onSelect: (Int) -> Unit) {
    AppearancePreview(theme, selected)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(5) { index ->
            ArtworkChoice(theme, index, backgroundName(theme, index), index == selected) { onSelect(index) }
        }
    }
}
