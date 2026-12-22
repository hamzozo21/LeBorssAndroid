package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.leborss.app.data.db.CategoryCount
import com.leborss.app.ui.theme.LeBorss

/** Films/Séries façon 1.3.4 : volet catégories à gauche + hero + grille à droite. */
@Composable
fun CatalogLayout(
    title: String,
    categories: List<CategoryCount>,
    selected: String?,
    onSelect: (String?) -> Unit,
    items: List<BrowseItem>,
    onOpen: (Long) -> Unit,
) {
    Row(Modifier.fillMaxSize()) {
        // Volet catégories
        LazyColumn(
            Modifier.width(190.dp).fillMaxHeight().background(LeBorss.colors.surface),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            item {
                Text(title.uppercase(), style = MaterialTheme.typography.labelMedium,
                    color = LeBorss.colors.textMuted, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
            }
            item { CatRow("Derniers ajouts", null, selected == null) { onSelect(null) } }
            items(categories) { cat -> CatRow(cat.name, cat.count, selected == cat.name) { onSelect(cat.name) } }
        }
        // Contenu
        Column(Modifier.weight(1f).fillMaxHeight()) {
            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aucun contenu", color = LeBorss.colors.textMuted)
                }
            } else {
                val featured = items.first()
                HeroBanner(featured) { onOpen(featured.id) }
                Text(selected ?: "Derniers ajouts", style = MaterialTheme.typography.titleLarge,
                    color = LeBorss.colors.text, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        Column(Modifier.clickable { onOpen(item.id) }) {
                            Box {
                                AsyncImage(
                                    model = item.poster, contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)),
                                )
                                RatingBadge(item.rating, Modifier.align(Alignment.BottomStart))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.title, style = MaterialTheme.typography.labelMedium,
                                color = LeBorss.colors.text, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatRow(name: String, count: Int?, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) LeBorss.colors.surface2 else androidx.compose.ui.graphics.Color.Transparent
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).background(bg)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium,
            color = if (selected) LeBorss.colors.accent else LeBorss.colors.text,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
            modifier = Modifier.weight(1f, fill = false))
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Text("$count", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
        }
    }
}
