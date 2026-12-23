package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.leborss.app.data.MovieMeta
import com.leborss.app.data.db.CategoryCount
import com.leborss.app.ui.container
import com.leborss.app.ui.theme.LeBorss
import com.leborss.app.ui.tvFocus

/** Films/Séries responsive : barre de catégories + grosses affiches sur mobile,
 *  deux volets sur grand écran / TV. */
@Composable
fun CatalogLayout(
    title: String,
    categories: List<CategoryCount>,
    selected: String?,
    onSelect: (String?) -> Unit,
    items: List<BrowseItem>,
    series: Boolean = false,
    onOpen: (Long) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 620.dp
        if (wide) WideCatalog(title, categories, selected, onSelect, items, series, onOpen)
        else NarrowCatalog(title, categories, selected, onSelect, items, series, onOpen)
    }
}

/** Jaquette : pour les séries on préfère la vraie affiche (Cinemeta), l'image de la
 *  liste (souvent une photo d'épisode) servant de secours. Pour les films, on garde
 *  l'affiche fournie et on ne cherche que si elle manque. Résultats mis en cache. */
@Composable
fun resolvePoster(poster: String?, title: String, series: Boolean): String? {
    // Affiche fournie si présente (Xtream/M3U donnent souvent une vraie jaquette),
    // sinon on la cherche (Cinemeta) et on met en cache.
    if (!poster.isNullOrBlank()) return poster
    val c = container()
    val url by produceState<String?>(initialValue = null, title) {
        value = runCatching { c.channelRepo.posterFor(title, series) }.getOrNull()
    }
    return url
}

/** Affiche avec repli : fond + titre quand aucune image n'est disponible (jamais de carte vide). */
@Composable
fun PosterImage(poster: String?, title: String, series: Boolean, modifier: Modifier) {
    val model = resolvePoster(poster, title, series)
    Box(modifier.shadow(5.dp, RoundedCornerShape(12.dp), clip = false)
        .background(LeBorss.colors.surface2), contentAlignment = Alignment.Center) {
        if (model != null) {
            AsyncImage(model = model, contentDescription = title, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        } else {
            Text(title, color = LeBorss.colors.textMuted, style = MaterialTheme.typography.labelMedium,
                maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.padding(6.dp))
        }
    }
}

/* ---------------- Mobile : une colonne, grosses affiches ---------------- */

@Composable
private fun NarrowCatalog(
    title: String, categories: List<CategoryCount>, selected: String?,
    onSelect: (String?) -> Unit, items: List<BrowseItem>, series: Boolean, onOpen: (Long) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Barre de catégories (pleine largeur)
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { CatChip("Derniers ajouts", null, selected == null) { onSelect(null) } }
                items(categories) { cat -> CatChip(cat.name, cat.count, selected == cat.name) { onSelect(cat.name) } }
            }
        }
        if (items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Text("Aucun contenu", color = LeBorss.colors.textMuted)
                }
            }
        } else {
            val featured = items.first()
            item(span = { GridItemSpan(maxLineSpan) }) { CatalogHero(featured) { onOpen(featured.id) } }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(selected ?: "Derniers ajouts", style = MaterialTheme.typography.titleLarge,
                    color = LeBorss.colors.text,
                    modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 2.dp))
            }
            gridItems(items, key = { it.id }) { item -> PosterCell(item, series, onOpen) }
        }
    }
}

/* ---------------- Grand écran / TV : deux volets ---------------- */

@Composable
private fun WideCatalog(
    title: String, categories: List<CategoryCount>, selected: String?,
    onSelect: (String?) -> Unit, items: List<BrowseItem>, series: Boolean, onOpen: (Long) -> Unit,
) {
    val c = container()
    val catAlpha = com.leborss.app.ui.LivePreview.frac(c.settings.get("op_cat", "100 %"))
    // Affiche du contenu mis en avant = fond plein écran : révélée quand on baisse
    // l'opacité des panneaux (menu/catégories). Assombrie pour rester lisible.
    val featuredId = items.firstOrNull()?.id
    val heroBg by produceState<String?>(initialValue = null, featuredId) {
        value = featuredId?.let { id ->
            runCatching { c.channelRepo.getMovie(id)?.let { c.channelRepo.movieMeta(it)?.backdrop } }.getOrNull()
        } ?: items.firstOrNull()?.poster
    }
    Box(Modifier.fillMaxSize()) {
      val bgImg = heroBg ?: items.firstOrNull()?.poster
      if (bgImg != null) {
          AsyncImage(model = bgImg, contentDescription = null, contentScale = ContentScale.Crop,
              alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
          Box(Modifier.fillMaxSize().background(
              Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.45f), 1f to Color.Black.copy(alpha = 0.78f))))
      }
      Row(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.width(178.dp).fillMaxHeight().background(com.leborss.app.ui.theme.SurfaceCard.copy(alpha = catAlpha)),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            item {
                Text(title.uppercase(), style = MaterialTheme.typography.labelMedium,
                    color = LeBorss.colors.textMuted, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
            }
            item { CatRow("Derniers ajouts", null, selected == null) { onSelect(null) } }
            items(categories) { cat -> CatRow(cat.name, cat.count, selected == cat.name) { onSelect(cat.name) } }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aucun contenu", color = LeBorss.colors.textMuted)
                }
            } else {
                val featured = items.first()
                val newIds = items.take(12).map { it.id }.toSet()
                // Hero + grille scrollent ensemble : le hero ne pousse plus les affiches hors écran
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(132.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        WideHero(featured) { onOpen(featured.id) }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(selected ?: "Derniers ajouts", style = MaterialTheme.typography.titleLarge,
                                color = LeBorss.colors.text)
                            Spacer(Modifier.width(10.dp))
                            Text("Tri : Ajout récent · ${items.size}",
                                style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
                        }
                    }
                    gridItems(items, key = { it.id }) { item ->
                        PosterCell(item, series, onOpen, item.id in newIds)
                    }
                }
            }
        }
      }
    }
}

/* ---------------- Cellule affiche ---------------- */

@Composable
private fun PosterCell(item: BrowseItem, series: Boolean, onOpen: (Long) -> Unit, isNew: Boolean = false) {
    Column(Modifier.padding(horizontal = 2.dp).tvFocus(RoundedCornerShape(12.dp)).clickable { onOpen(item.id) }) {
        Box {
            PosterImage(item.poster, item.title, series,
                Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)))
            if (isNew) {
                Surface(color = LeBorss.colors.accent, shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                    Text("Nouveau", color = LeBorss.colors.onAccent, style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                }
            }
            RatingBadge(item.rating, Modifier.align(Alignment.BottomStart))
        }
        Spacer(Modifier.height(5.dp))
        Text(item.title, style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.text,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

/* ---------------- Hero paysage (catalogue grand écran) ---------------- */

@Composable
private fun WideHero(item: BrowseItem, onOpen: () -> Unit) {
    val c = container()
    val meta by produceState<MovieMeta?>(initialValue = null, item.id) {
        value = runCatching { c.channelRepo.getMovie(item.id)?.let { c.channelRepo.movieMeta(it) } }.getOrNull()
    }
    Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpen() }) {
        AsyncImage(model = meta?.backdrop ?: item.poster, contentDescription = item.title,
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(
            Brush.horizontalGradient(0f to LeBorss.colors.bg, 0.5f to LeBorss.colors.bg.copy(alpha = 0.55f), 1f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(0.55f to Color.Transparent, 1f to LeBorss.colors.bg)))
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.62f).padding(start = 4.dp, end = 12.dp)) {
            Text(item.title, style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text,
                maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                meta?.year?.takeIf { it.isNotBlank() }?.let { HeroChip(it) }
                meta?.genre?.takeIf { it.isNotBlank() }?.let { HeroChip(it.take(18)) }
                (item.rating ?: meta?.rating)?.takeIf { it.isNotBlank() }?.let { HeroChip("★ $it") }
            }
            meta?.plot?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/* ---------------- Hero avec chips ---------------- */

@Composable
private fun CatalogHero(item: BrowseItem, onPlay: () -> Unit) {
    val c = container()
    val meta by produceState<MovieMeta?>(initialValue = null, item.id) {
        value = runCatching { c.channelRepo.getMovie(item.id)?.let { c.channelRepo.movieMeta(it) } }.getOrNull()
    }
    Box(Modifier.fillMaxWidth().height(230.dp).clickable { onPlay() }) {
        AsyncImage(model = meta?.backdrop ?: item.poster, contentDescription = item.title,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(0.3f to Color.Transparent, 1f to LeBorss.colors.bg)))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(item.title, style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text,
                maxLines = 2, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                (item.rating ?: meta?.rating)?.takeIf { it.isNotBlank() }?.let { HeroChip("★ $it") }
                meta?.year?.takeIf { it.isNotBlank() }?.let { HeroChip(it) }
                meta?.genre?.takeIf { it.isNotBlank() }?.let { HeroChip(it.take(20)) }
                meta?.duration?.takeIf { it.isNotBlank() }?.let { HeroChip(it) }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = onPlay, colors = ButtonDefaults.buttonColors(
                containerColor = LeBorss.colors.accent, contentColor = LeBorss.colors.onAccent)) {
                Text("▶  Lecture", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Surface(color = LeBorss.colors.surface2, shape = MaterialTheme.shapes.small) {
        Text(text, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun CatChip(name: String, count: Int?, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) LeBorss.colors.accent else LeBorss.colors.surface2,
        shape = RoundedCornerShape(50),
        modifier = Modifier.tvFocus(RoundedCornerShape(50)).clickable(onClick = onClick),
    ) {
        Text(
            if (count != null) "$name  $count" else name,
            color = if (selected) LeBorss.colors.onAccent else LeBorss.colors.textMuted,
            style = MaterialTheme.typography.labelMedium, maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun CatRow(name: String, count: Int?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .background(if (selected) LeBorss.colors.accent.copy(alpha = 0.16f) else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium,
            color = if (selected) LeBorss.colors.accent else LeBorss.colors.text,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Text("$count", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
        }
    }
}
