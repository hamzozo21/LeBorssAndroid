package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clipToBounds
import coil.compose.AsyncImage
import com.leborss.app.ui.theme.LeBorss

data class BrowseItem(val id: Long, val title: String, val poster: String?, val category: String?, val rating: String? = null)

/** Liste type Netflix : grande affiche + rangées par catégorie (Films/Séries). */
@Composable
fun BrowseScreen(items: List<BrowseItem>, loading: Boolean, emptyText: String, onOpen: (Long) -> Unit) {
    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LeBorss.colors.accent)
        }
        return
    }
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyText, color = LeBorss.colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    val featured = items.first()
    val byCat = items.groupBy { it.category ?: "Autres" }
    LazyColumn(Modifier.fillMaxSize()) {
        item { HeroBanner(featured) { onOpen(featured.id) } }
        byCat.forEach { (cat, list) ->
            item { PosterRail(cat, list, onOpen) }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun HeroBanner(item: BrowseItem, onPlay: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(240.dp).clickable { onPlay() }) {
        AsyncImage(
            model = item.poster, contentDescription = item.title,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color.Transparent, LeBorss.colors.bg))))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(item.title, style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text, maxLines = 2)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onPlay, colors = ButtonDefaults.buttonColors(
                containerColor = LeBorss.colors.accent, contentColor = LeBorss.colors.onAccent)) {
                Text("Lecture")
            }
        }
    }
}

@Composable
fun PosterRail(title: String, items: List<BrowseItem>, onOpen: (Long) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
            modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { it.id }) { PosterCard(it, onOpen) }
        }
    }
}

/** Rangée classée « Top … de la semaine » avec gros numéro façon Atlas Pro. */
@Composable
fun NumberedRail(title: String, items: List<BrowseItem>, onOpen: (Long) -> Unit) {
    if (items.isEmpty()) return
    Column {
        Text(title, style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
            modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 8.dp))
        LazyRow(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(items.take(10), key = { _, it -> it.id }) { i, item ->
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.clickable { onOpen(item.id) }) {
                    Text(
                        "${i + 1}",
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = 72.sp, fontWeight = FontWeight.Black),
                        color = LeBorss.colors.textMuted,
                    )
                    Box(Modifier.offset(x = (-14).dp)) {
                        AsyncImage(
                            model = item.poster, contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.width(104.dp).height(156.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        RatingBadge(item.rating, Modifier.align(Alignment.BottomStart))
                    }
                }
            }
        }
    }
}

@Composable
fun RatingBadge(rating: String?, modifier: Modifier = Modifier) {
    if (rating.isNullOrBlank()) return
    Surface(color = LeBorss.colors.accent, shape = RoundedCornerShape(topEnd = 8.dp), modifier = modifier) {
        Text("★ $rating", color = LeBorss.colors.onAccent, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}

@Composable
private fun PosterCard(item: BrowseItem, onOpen: (Long) -> Unit) {
    Column(Modifier.width(120.dp).clickable { onOpen(item.id) }) {
        Box {
            AsyncImage(
                model = item.poster, contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(120.dp).height(180.dp).clip(RoundedCornerShape(12.dp)),
            )
            RatingBadge(item.rating, Modifier.align(Alignment.BottomStart))
        }
        Spacer(Modifier.height(6.dp))
        Text(item.title, style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.text, maxLines = 2)
    }
}
