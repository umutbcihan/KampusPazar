package com.kampuspazar.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kampuspazar.app.KampusPazarApp
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.ListingStatus
import com.kampuspazar.app.data.model.Review
import com.kampuspazar.app.data.model.UserProfile
import com.kampuspazar.app.util.ThemeMode
import com.kampuspazar.app.util.formatRelative
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import com.kampuspazar.app.ui.AppViewModelProvider
import com.kampuspazar.app.ui.auth.DEPARTMENT_MAX
import com.kampuspazar.app.ui.auth.NAME_MAX
import com.kampuspazar.app.ui.components.AppTextField
import com.kampuspazar.app.ui.components.Avatar
import com.kampuspazar.app.ui.components.EmptyState
import com.kampuspazar.app.ui.components.LoadingBox
import com.kampuspazar.app.ui.components.Pill
import com.kampuspazar.app.ui.components.PrimaryButton
import com.kampuspazar.app.ui.components.SecondaryButton
import com.kampuspazar.app.ui.components.StatusBarScrim
import com.kampuspazar.app.ui.components.fullWidth
import com.kampuspazar.app.ui.components.listingItems

/** Profilim: kendi dolabım (satıştaki/satılan ürünlerim) ve hesap ayarları. */
@Composable
fun ProfileScreen(
    onListingClick: (String) -> Unit,
    onCreateClick: () -> Unit,
    vm: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val listings by vm.myListings.collectAsStateWithLifecycle()
    val reviews by vm.reviews.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    var showTips by rememberSaveable { mutableStateOf(false) }
    var showTheme by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    val themePrefs = (LocalContext.current.applicationContext as KampusPazarApp).container.themePreferences
    val themeMode by themePrefs.mode.collectAsStateWithLifecycle()

    ClosetLayout(
        profile = profile,
        listings = listings,
        reviews = reviews,
        filter = vm.filter,
        onFilterChange = vm::onFilterChange,
        topBar = {
            Text("Profilim", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 4.dp))
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Diğer") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Tema: ${themeMode.label}") },
                        leadingIcon = { Icon(Icons.Outlined.DarkMode, null) },
                        onClick = { menu = false; showTheme = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Güvenli alışveriş") },
                        leadingIcon = { Icon(Icons.Outlined.Shield, null) },
                        onClick = { menu = false; showTips = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Çıkış yap", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; confirmLogout = true },
                    )
                }
            }
        },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Profili düzenle", { editing = true }, Modifier.weight(1f).height(44.dp), icon = Icons.Outlined.Edit)
                PrimaryButton("İlan ver", onCreateClick, Modifier.weight(1f).height(44.dp), icon = Icons.Filled.Add)
            }
        },
        emptyActive = {
            EmptyState(Icons.Outlined.Storefront, "Dolabın boş", "Kullanmadığın eşyalar başka bir öğrencinin işine yarayabilir.") {
                PrimaryButton("İlan ver", onCreateClick, icon = Icons.Filled.Add)
            }
        },
        emptySold = {
            EmptyState(Icons.Outlined.Sell, "Henüz satış yok", "Sattığın ürünleri \"Satıldı\" olarak işaretlediğinde burada görünür.")
        },
        items = { shown -> listingItems(shown, profile.uid, emptySet(), onListingClick, onToggleFavorite = {}) },
    )

    if (editing) {
        EditProfileDialog(
            profile = profile,
            saving = vm.saving,
            error = vm.error,
            onDismiss = { editing = false },
            onSave = { name, dept -> vm.updateProfile(name, dept) { editing = false } },
        )
    }
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Çıkış yapılsın mı?") },
            confirmButton = {
                TextButton(onClick = vm::logout) { Text("Çıkış yap", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Vazgeç") } },
        )
    }
    if (showTheme) {
        AlertDialog(
            onDismissRequest = { showTheme = false },
            icon = { Icon(Icons.Outlined.DarkMode, null) },
            title = { Text("Görünüm teması") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == themeMode
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable {
                                    themePrefs.setMode(mode)
                                    showTheme = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Text("Seçili", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTheme = false }) { Text("Kapat") } },
        )
    }
    if (showTips) {
        AlertDialog(
            onDismissRequest = { showTips = false },
            icon = { Icon(Icons.Outlined.Shield, null) },
            title = { Text("Güvenli alışveriş") },
            text = {
                Text(
                    "• Buluşmaları kampüs içinde, kalabalık ve aydınlık yerlerde yap.\n\n" +
                        "• Ürünü görmeden ön ödeme veya kapora gönderme.\n\n" +
                        "• Kişisel bilgilerini (TC, adres, banka) paylaşma; yazışmayı uygulama içinde tut.\n\n" +
                        "• Şüpheli ilanları bayrak simgesiyle bildir."
                )
            },
            confirmButton = { TextButton(onClick = { showTips = false }) { Text("Anladım") } },
        )
    }
}

/** Başka bir öğrencinin dolabı (ilan detayındaki "Dolabı gör"). */
@Composable
fun SellerScreen(
    onBack: () -> Unit,
    onListingClick: (String) -> Unit,
    vm: SellerViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val items by vm.items.collectAsStateWithLifecycle()
    val favorites by vm.favorites.ids.collectAsStateWithLifecycle()
    val reviews by vm.reviews.collectAsStateWithLifecycle()
    var showReview by rememberSaveable { mutableStateOf(false) }
    // Profil belgesi gelene kadar ilandaki satıcı adıyla geçici bir başlık gösterilir.
    val shown = profile ?: items?.firstOrNull()?.let { UserProfile(it.sellerId, it.sellerName, "", it.campus, "") }

    if (shown == null) {
        LoadingBox()
        return
    }
    val myReview = reviews.firstOrNull { it.reviewerId == vm.myUid }
    ClosetLayout(
        profile = shown,
        listings = items,
        reviews = reviews,
        filter = vm.filter,
        onFilterChange = vm::onFilterChange,
        topBar = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
            Text("${shown.name.substringBefore(' ')} adlı satıcının dolabı", style = MaterialTheme.typography.titleMedium)
        },
        actions = if (shown.uid != vm.myUid) {
            {
                SecondaryButton(
                    if (myReview != null) "Değerlendirmemi güncelle" else "Satıcıyı değerlendir",
                    { showReview = true },
                    Modifier.fillMaxWidth().height(44.dp),
                    icon = Icons.Outlined.RateReview,
                )
            }
        } else null,
        emptyActive = { EmptyState(Icons.Outlined.Storefront, "Satışta ürün yok", "Bu öğrencinin şu an satışta ürünü bulunmuyor.") },
        emptySold = { EmptyState(Icons.Outlined.Sell, "Henüz satış yok", "Bu öğrencinin satılmış ürünü yok.") },
        items = { list -> listingItems(list, vm.myUid, favorites, onListingClick, vm::toggleFavorite) },
    )
    if (showReview) {
        ReviewDialog(
            initialRating = myReview?.rating ?: 5,
            initialComment = myReview?.comment.orEmpty(),
            saving = vm.reviewSaving,
            error = vm.reviewError,
            onDismiss = { showReview = false },
            onSave = { rating, comment ->
                vm.submitReview(rating, comment) { showReview = false }
            },
        )
    }
}

/** Profil başlığı + istatistikler + Satışta/Satıldı sekmeleri + iki sütunlu ürün ızgarası. */
@Composable
private fun ClosetLayout(
    profile: UserProfile,
    listings: List<Listing>?,
    reviews: List<Review>,
    filter: ClosetFilter,
    onFilterChange: (ClosetFilter) -> Unit,
    topBar: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
    actions: (@Composable () -> Unit)?,
    emptyActive: @Composable () -> Unit,
    emptySold: @Composable () -> Unit,
    items: LazyGridScope.(List<Listing>) -> Unit,
) {
    val active = listings?.filter { it.status == ListingStatus.ACTIVE }
    val sold = listings?.filter { it.status == ListingStatus.SOLD }
    val shown = if (filter == ClosetFilter.ACTIVE) active else sold
    val avgRating = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else null

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            fullWidth("header") {
                Column(Modifier.statusBarsPadding()) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, content = topBar)
                    ClosetHeader(profile, active?.size, sold?.size, listings?.sumOf { it.likeCount }, avgRating, reviews.size)
                    actions?.let {
                        Spacer(Modifier.height(16.dp))
                        it()
                    }
                    Spacer(Modifier.height(20.dp))
                    Tabs(filter, active?.size, sold?.size, onFilterChange)
                }
            }
            when {
                shown == null -> fullWidth { LoadingBox(Modifier.height(240.dp)) }
                shown.isEmpty() -> fullWidth { if (filter == ClosetFilter.ACTIVE) emptyActive() else emptySold() }
                else -> items(shown)
            }
            if (reviews.isNotEmpty()) {
                fullWidth("reviews") {
                    ReviewsSection(reviews)
                }
            }
        }
        StatusBarScrim()
    }
}

@Composable
private fun ClosetHeader(
    profile: UserProfile,
    active: Int?,
    sold: Int?,
    likes: Long?,
    avgRating: Double?,
    reviewCount: Int,
) {
    Column(Modifier.padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(profile.name, size = 76.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(
                        "${profile.campus.uppercase()} · Doğrulanmış",
                        icon = Icons.Outlined.Verified,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (profile.department.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.School, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text(profile.department, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                .padding(vertical = 12.dp),
        ) {
            Stat("Satışta", active?.toString(), Modifier.weight(1f))
            Divider()
            Stat("Satılan", sold?.toString(), Modifier.weight(1f))
            Divider()
            Stat("Beğeni", likes?.toString(), Modifier.weight(1f))
            Divider()
            val ratingText = avgRating?.let { String.format(Locale.US, "★%.1f", it) }
            val ratingLabel = if (reviewCount > 0) "Puan ($reviewCount)" else "Puan"
            Stat(ratingLabel, ratingText, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ReviewsSection(reviews: List<Review>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Değerlendirmeler (${reviews.size})", style = MaterialTheme.typography.titleMedium)
        reviews.forEach { review ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(review.reviewerName, size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(review.reviewerName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        review.createdAt?.let {
                            Text(formatRelative(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        repeat(5) { idx ->
                            Icon(
                                if (idx < review.rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                null,
                                Modifier.size(16.dp),
                                tint = if (idx < review.rating) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                    }
                }
                if (review.comment.isNotBlank()) {
                    Text(review.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ReviewDialog(
    initialRating: Int,
    initialComment: String,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit,
) {
    var rating by rememberSaveable { mutableIntStateOf(initialRating) }
    var comment by rememberSaveable { mutableStateOf(initialComment) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Satıcıyı değerlendir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                "$star yıldız",
                                Modifier.size(32.dp),
                                tint = if (star <= rating) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                    }
                }
                AppTextField(
                    comment,
                    { if (it.length <= 300) comment = it },
                    "Yorum (isteğe bağlı)",
                    placeholder = "İletişim ve teslimat nasıldı?",
                    supporting = "${comment.length}/300",
                    singleLine = false,
                    minLines = 3,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(rating, comment) }, enabled = !saving) {
                Text("Gönder", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}

@Composable
private fun Divider() {
    Box(Modifier.width(1.dp).height(36.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

@Composable
private fun Stat(label: String, value: String?, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value ?: "–", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Alt çizgili sekmeler: "Satışta (3)" / "Satıldı (1)". */
@Composable
private fun Tabs(filter: ClosetFilter, active: Int?, sold: Int?, onChange: (ClosetFilter) -> Unit) {
    Column {
        Row {
            ClosetFilter.entries.forEach { f ->
                val selected = f == filter
                val count = if (f == ClosetFilter.ACTIVE) active else sold
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onChange(f) }
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (count != null) "${f.label} ($count)" else f.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent),
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var department by rememberSaveable { mutableStateOf(profile.department) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profili düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppTextField(name, { name = it.take(NAME_MAX) }, "Ad soyad")
                AppTextField(department, { department = it.take(DEPARTMENT_MAX) }, "Bölüm")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Text(
                    "E-posta ve kampüs değiştirilemez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, department) }, enabled = !saving) { Text("Kaydet", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}
