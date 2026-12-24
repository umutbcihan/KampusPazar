package com.kampuspazar.app.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.kampuspazar.app.data.model.ItemCondition
import com.kampuspazar.app.data.model.MEETUP_SUGGESTIONS
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kampuspazar.app.KampusPazarApp
import com.kampuspazar.app.R
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.ui.AppViewModelProvider
import com.kampuspazar.app.ui.components.EmptyState
import com.kampuspazar.app.ui.components.LoadingBox
import com.kampuspazar.app.ui.components.PrimaryButton
import com.kampuspazar.app.ui.components.ShimmerListingCard
import com.kampuspazar.app.ui.components.StatusBarScrim
import com.kampuspazar.app.ui.components.fullWidth
import com.kampuspazar.app.ui.components.listingItems
import com.kampuspazar.app.ui.components.style
import com.kampuspazar.app.util.ThemeMode
import com.kampuspazar.app.ui.theme.Palette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onListingClick: (String) -> Unit,
    onCreateClick: () -> Unit,
    vm: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val f = state.filters
    val gridState = rememberLazyGridState()
    val themePrefs = (LocalContext.current.applicationContext as KampusPazarApp).container.themePreferences
    val themeMode by themePrefs.mode.collectAsStateWithLifecycle()

    // Canlı akışta listenin başına yeni ilan eklendiğinde, kullanıcı en üstteyse en üstte kalsın.
    LaunchedEffect(state.listings.firstOrNull()?.id) {
        if (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0) {
            gridState.scrollToItem(0)
        }
    }

    PullToRefreshBox(
        isRefreshing = state.loading,
        onRefresh = vm::retry,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            fullWidth("header") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TopBar(
                        campus = state.campus,
                        isDark = themeMode == ThemeMode.DARK,
                        onToggleTheme = {
                            themePrefs.setMode(if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
                        },
                    )
                    SearchBar(f.query, vm::onQueryChange)
                    if (!f.active) {
                        Banners(
                            onCreate = onCreateClick,
                            onFree = { vm.onFreeOnlyChange(true) },
                            onBooks = { vm.onCategorySelect(Category.BOOKS) },
                        )
                    }
                    CategoryCircles(f.category, vm::onCategorySelect)
                    FilterBar(
                        filters = f,
                        count = if (state.loading || state.error != null) null else state.listings.size,
                        onFreeOnly = vm::onFreeOnlyChange,
                        onSort = vm::onSortChange,
                        onApplyAdvanced = vm::applyAdvancedFilters,
                        onClear = vm::clearFilters,
                    )
                }
            }
            when {
                state.loading -> items(6) { ShimmerListingCard() }
                state.error != null -> fullWidth {
                    EmptyState(Icons.Outlined.ErrorOutline, "İlanlar yüklenemedi", state.error!!) {
                        PrimaryButton("Tekrar dene", vm::retry)
                    }
                }
                state.listings.isEmpty() && f.active -> fullWidth {
                    EmptyState(Icons.Outlined.SearchOff, "Sonuç bulunamadı", "Farklı bir kelime dene ya da filtreleri temizle.") {
                        PrimaryButton("Filtreleri temizle", vm::clearFilters)
                    }
                }
                state.listings.isEmpty() -> fullWidth {
                    EmptyState(Icons.Outlined.Inventory2, "Henüz ilan yok", "Kampüsündeki ilk ilanı sen ver!") {
                        PrimaryButton("İlan ver", onCreateClick, icon = Icons.Filled.Add)
                    }
                }
                else -> listingItems(
                    state.listings, state.me, state.favorites,
                    onClick = onListingClick,
                    onToggleFavorite = vm::toggleFavorite,
                    showSeller = true,
                )
            }
        }
        StatusBarScrim()
    }
}

@Composable
private fun TopBar(campus: String, isDark: Boolean, onToggleTheme: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(R.drawable.kampuspazar_mark),
            contentDescription = "KampüsPazar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "kampüspazar",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onToggleTheme, modifier = Modifier.size(36.dp)) {
            Icon(
                if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = if (isDark) "Açık tema" else "Koyu tema",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(4.dp))
        Row(
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(2.dp))
            Text(
                campus.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SearchBar(query: String, onChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    "Ürün, marka veya kategori ara",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, "Temizle") }
        }
    }
}

private data class BannerSpec(
    val title: String,
    val subtitle: String,
    val action: String,
    val colors: List<Color>,
    @param:DrawableRes val image: Int,
    val onClick: () -> Unit,
)

/** Yatay kayan kampanya kartları. */
@Composable
private fun Banners(onCreate: () -> Unit, onFree: () -> Unit, onBooks: () -> Unit) {
    val banners = listOf(
        BannerSpec("Dolabındakileri\nnakde çevir", "Fotoğrafını çek, hemen sat.", "İlan ver",
            listOf(Color(0xFF047857), Color(0xFF14B8A6)), R.drawable.cat_clothing, onCreate),
        BannerSpec("Ücretsiz köşe", "Mezunlardan bedava eşyalar.", "Göz at",
            listOf(Color(0xFFEA580C), Color(0xFFF59E0B)), R.drawable.cat_dorm, onFree),
        BannerSpec("Sınav dönemi", "Ders kitaplarında öğrenci fiyatları.", "Kitaplar",
            listOf(Color(0xFF4F46E5), Color(0xFF8B5CF6)), R.drawable.cat_books, onBooks),
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(end = 16.dp),
    ) {
        items(banners) { b ->
            Row(
                Modifier
                    .width(310.dp)
                    .height(150.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.linearGradient(b.colors))
                    .drawBehind {
                        drawCircle(Color.White.copy(alpha = 0.10f), radius = size.height * 0.8f, center = Offset(size.width * 0.86f, size.height * 1.1f))
                    }
                    .clickable(onClick = b.onClick)
                    .padding(start = 18.dp, top = 16.dp, bottom = 16.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(b.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Spacer(Modifier.height(2.dp))
                        Text(b.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f), maxLines = 2)
                    }
                    Text(
                        b.action,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = b.colors.first(),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Image(
                    painterResource(b.image), null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(3.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
                )
            }
        }
    }
}

/** Tüm kategoriler için uyumlu, sade gradyan ikon seçici. */
@Composable
private fun CategoryCircles(selected: Category?, onSelect: (Category?) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(end = 16.dp),
    ) {
        item {
            CategoryCircle("Tümü", selected == null, { onSelect(null) }) {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Apps, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        items(Category.entries) { c ->
            CategoryCircle(c.shortLabel, selected == c, { onSelect(if (selected == c) null else c) }) {
                Box(Modifier.fillMaxSize().background(c.style.gradient), contentAlignment = Alignment.Center) {
                    Icon(c.style.icon, null, Modifier.size(26.dp), tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun CategoryCircle(label: String, selected: Boolean, onClick: () -> Unit, image: @Composable () -> Unit) {
    Column(
        Modifier
            .width(68.dp)
            .clickable(onClick = onClick, indication = null, interactionSource = null),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(68.dp)
                .border(
                    BorderStroke(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
                    CircleShape,
                )
                .padding(4.dp)
                .clip(CircleShape),
        ) { image() }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** Sonuç sayısı, "Ücretsiz" filtresi, gelişmiş filtreler ve sıralama menüsü. */
@Composable
private fun FilterBar(
    filters: HomeFilters,
    count: Int?,
    onFreeOnly: (Boolean) -> Unit,
    onSort: (SortOption) -> Unit,
    onApplyAdvanced: (Long?, Long?, ItemCondition?, String?) -> Unit,
    onClear: () -> Unit,
) {
    var sortMenu by rememberSaveable { mutableStateOf(false) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    filters.query.isNotEmpty() -> "Arama sonuçları"
                    filters.category != null -> filters.category.label
                    filters.freeOnly -> "Ücretsiz ürünler"
                    else -> "Kampüsünde yeni"
                },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            if (filters.active) TextButton(onClick = onClear) { Text("Temizle") }
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                count?.let { "$it ürün" } ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Chip("Ücretsiz", selected = filters.freeOnly, onClick = { onFreeOnly(!filters.freeOnly) })
            Spacer(Modifier.width(8.dp))
            Chip(
                if (filters.advancedCount > 0) "Filtre (${filters.advancedCount})" else "Filtre",
                selected = filters.advancedCount > 0,
                onClick = { showAdvanced = true },
            )
            Spacer(Modifier.width(8.dp))
            Box {
                Chip(filters.sort.label, selected = filters.sort != SortOption.NEWEST, icon = true, onClick = { sortMenu = true })
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            trailingIcon = if (option == filters.sort) {
                                { Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary) }
                            } else null,
                            onClick = {
                                onSort(option)
                                sortMenu = false
                            },
                        )
                    }
                }
            }
        }
    }
    if (showAdvanced) {
        AdvancedFilterSheet(
            filters = filters,
            onDismiss = { showAdvanced = false },
            onApply = { minP, maxP, cond, meetup ->
                onApplyAdvanced(minP, maxP, cond, meetup)
                showAdvanced = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AdvancedFilterSheet(
    filters: HomeFilters,
    onDismiss: () -> Unit,
    onApply: (Long?, Long?, ItemCondition?, String?) -> Unit,
) {
    var minText by rememberSaveable { mutableStateOf(filters.minPrice?.toString().orEmpty()) }
    var maxText by rememberSaveable { mutableStateOf(filters.maxPrice?.toString().orEmpty()) }
    var condition by rememberSaveable { mutableStateOf(filters.condition) }
    var meetup by rememberSaveable { mutableStateOf(filters.meetupPoint) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Tune, null, tint = MaterialTheme.colorScheme.primary)
                Text("Gelişmiş filtreler", style = MaterialTheme.typography.titleLarge)
            }
            Text("Fiyat aralığı (₺)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it.filter(Char::isDigit).take(7) },
                    label = { Text("Min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { maxText = it.filter(Char::isDigit).take(7) },
                    label = { Text("Max") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Text("Ürün durumu", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemCondition.entries.forEach { c ->
                    FilterChip(
                        selected = condition == c,
                        onClick = { condition = if (condition == c) null else c },
                        label = { Text(c.label) },
                    )
                }
            }
            Text("Buluşma noktası", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MEETUP_SUGGESTIONS.forEach { spot ->
                    FilterChip(
                        selected = meetup == spot,
                        onClick = { meetup = if (meetup == spot) null else spot },
                        label = { Text(spot, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = { onApply(null, null, null, null) },
                    modifier = Modifier.weight(1f),
                ) { Text("Sıfırla") }
                PrimaryButton(
                    "Uygula",
                    {
                        onApply(
                            minText.toLongOrNull(),
                            maxText.toLongOrNull(),
                            condition,
                            meetup,
                        )
                    },
                    Modifier.weight(2f),
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit, icon: Boolean = false) {
    val container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val stroke = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Row(
        Modifier
            .clip(CircleShape)
            .background(container)
            .border(1.dp, stroke, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon) {
            Icon(Icons.Outlined.SwapVert, null, Modifier.size(16.dp), tint = content)
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = content,
        )
    }
}
