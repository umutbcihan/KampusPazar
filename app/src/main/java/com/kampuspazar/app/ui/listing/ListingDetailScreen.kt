package com.kampuspazar.app.ui.listing

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.data.model.ItemCondition
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.ListingStatus
import com.kampuspazar.app.data.model.MEETUP_SUGGESTIONS
import com.kampuspazar.app.ui.AppViewModelProvider
import com.kampuspazar.app.ui.components.AppTextField
import com.kampuspazar.app.ui.components.Avatar
import com.kampuspazar.app.ui.components.EmptyState
import com.kampuspazar.app.ui.components.FavoriteButton
import com.kampuspazar.app.ui.components.FloatingCircleButton
import com.kampuspazar.app.ui.components.ListingCard
import com.kampuspazar.app.ui.components.ListingImage
import com.kampuspazar.app.ui.components.LoadingBox
import com.kampuspazar.app.ui.components.Pill
import com.kampuspazar.app.ui.components.PrimaryButton
import com.kampuspazar.app.ui.components.SecondaryButton
import com.kampuspazar.app.ui.components.SoldOverlay
import com.kampuspazar.app.ui.components.style
import com.kampuspazar.app.ui.theme.Palette
import com.kampuspazar.app.util.formatPrice
import com.kampuspazar.app.util.formatRelative
import kotlin.math.roundToLong

private val REPORT_REASONS = listOf(
    "Sahte veya yanıltıcı ilan",
    "Dolandırıcılık şüphesi",
    "Yasaklı veya tehlikeli ürün",
    "Uygunsuz içerik",
    "Diğer",
)

@Composable
fun ListingDetailScreen(
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onListingClick: (String) -> Unit,
    onSellerClick: (String) -> Unit,
    vm: ListingDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showReport by rememberSaveable { mutableStateOf(false) }
    var showOffer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(vm.message) {
        vm.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when (val s = state) {
            DetailState.Loading -> LoadingBox()
            DetailState.NotFound -> EmptyState(
                Icons.Outlined.SearchOff, "İlan bulunamadı", "Bu ilan kaldırılmış olabilir.",
                Modifier.align(Alignment.Center),
            )
            is DetailState.Error -> EmptyState(Icons.Outlined.ErrorOutline, "Bir sorun oluştu", s.message, Modifier.align(Alignment.Center))
            is DetailState.Loaded -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    ListingContent(s, onSellerClick = { onSellerClick(s.listing.sellerId) }, onListingClick = onListingClick)
                }
                ActionBar(
                    s.listing, s.isOwner, vm.busy,
                    onContact = { vm.contactSeller(onOpenChat) },
                    onOffer = { showOffer = true },
                    onEdit = { showEdit = true },
                    onToggleSold = vm::toggleSold,
                    onDelete = { showDelete = true },
                )
            }
        }

        // Fotoğrafın üzerinde yüzen üst butonlar
        val loaded = state as? DetailState.Loaded
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FloatingCircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Geri", onBack)
            Spacer(Modifier.weight(1f))
            if (loaded != null) {
                FloatingCircleButton(Icons.Outlined.Share, "Paylaş", {
                    val l = loaded.listing
                    val text = "${l.title} – ${formatPrice(l.price)}\nKampüsPazar'da ${l.campus.uppercase()} öğrencilerine satışta."
                    context.startActivity(
                        Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "İlanı paylaş")
                    )
                })
                if (!loaded.isOwner) {
                    FloatingCircleButton(Icons.Outlined.Flag, "Şikayet et", { showReport = true })
                    FavoriteButton(loaded.isFavorite, vm::toggleFavorite, size = 44.dp)
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("İlan silinsin mi?") },
            text = { Text("Bu işlem geri alınamaz. Ürünü sattıysan silmek yerine \"Satıldı\" olarak işaretleyebilirsin.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    vm.delete(onBack)
                }) { Text("Sil", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Vazgeç") } },
        )
    }
    if (showReport) ReportDialog(onDismiss = { showReport = false }, onSubmit = { reason ->
        showReport = false
        vm.report(reason)
    })
    val editFor = (state as? DetailState.Loaded)?.listing
    if (showEdit && editFor != null) {
        EditListingSheet(
            listing = editFor,
            saving = vm.busy,
            onDismiss = { showEdit = false },
            onSave = { title, desc, price, cat, cond, brand, meetup ->
                vm.editListing(title, desc, price, cat, cond, brand, meetup) {
                    showEdit = false
                }
            },
        )
    }
    val offerFor = (state as? DetailState.Loaded)?.listing
    if (showOffer && offerFor != null) {
        OfferSheet(
            listing = offerFor,
            sending = vm.busy,
            onDismiss = { showOffer = false },
            onSend = { amount ->
                vm.sendOffer(amount) { chatId ->
                    showOffer = false
                    onOpenChat(chatId)
                }
            },
        )
    }
}

@Composable
private fun ListingContent(s: DetailState.Loaded, onSellerClick: () -> Unit, onListingClick: (String) -> Unit) {
    val listing = s.listing
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PhotoPager(listing)

        // Satıcı satırı
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onSellerClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(listing.sellerName, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(listing.sellerName, style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Verified, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Doğrulanmış ${listing.campus.uppercase()} öğrencisi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text("Dolabı gör", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (listing.brand.isNotBlank()) {
                    Text(listing.brand, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Text(listing.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(formatPrice(listing.price), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    if (listing.previousPrice != null && listing.previousPrice > listing.price) {
                        Text(
                            formatPrice(listing.previousPrice),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                        Pill("Fiyat Düştü", container = Palette.Danger, content = Color.White)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val cat = listing.category.style
                Pill(listing.condition.label, container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.onPrimaryContainer)
                Pill(listing.category.label, icon = cat.icon, container = cat.soft, content = cat.strong)
                if (listing.likeCount > 0) {
                    Pill(
                        "${listing.likeCount} kişi beğendi",
                        icon = Icons.Outlined.FavoriteBorder,
                        container = Color(0xFFFEE2E2),
                        content = Color(0xFFB91C1C),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Ürün bilgileri", style = MaterialTheme.typography.titleMedium)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                val rows = buildList {
                    if (listing.brand.isNotBlank()) add("Marka" to listing.brand)
                    add("Durum" to listing.condition.label)
                    add("Kategori" to listing.category.label)
                    add("Kampüs" to listing.campus.uppercase())
                    if (listing.meetupPoint.isNotBlank()) add("Buluşma noktası" to listing.meetupPoint)
                    add("Yayınlanma" to formatRelative(listing.createdAt))
                }
                rows.forEachIndexed { i, (k, v) ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (listing.meetupPoint.isNotBlank()) {
                Pill(
                    "Buluşma: ${listing.meetupPoint}",
                    icon = Icons.Outlined.LocationOn,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Text("Açıklama", style = MaterialTheme.typography.titleMedium)
            Text(
                listing.description.ifBlank { "Satıcı açıklama eklememiş." },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SafetyTips()
        }

        if (s.sellerItems.isNotEmpty()) {
            Text(
                "${listing.sellerName.substringBefore(' ')} adlı satıcının diğer ürünleri",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(s.sellerItems, key = { it.id }) { item ->
                    ListingCard(item, onClick = { onListingClick(item.id) }, modifier = Modifier.width(150.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Kaydırılabilir fotoğraf galerisi; altta sayfa noktaları, köşede "1/3" sayacı. Dokununca tam ekran açılır. */
@Composable
private fun PhotoPager(listing: Listing) {
    val photos = listing.images.ifEmpty { listOf(null) }
    val pager = rememberPagerState { photos.size }
    var fullScreenPage by rememberSaveable { mutableStateOf<Int?>(null) }

    Box(Modifier.fillMaxWidth().aspectRatio(0.8f)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            ListingImage(
                photos[page],
                listing.category,
                Modifier
                    .fillMaxSize()
                    .clickable(enabled = photos[page] != null) { fullScreenPage = page },
            )
        }
        if (listing.status == ListingStatus.SOLD) SoldOverlay(Modifier.matchParentSize())
        if (photos.size > 1) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(photos.size) { i ->
                    val active = i == pager.currentPage
                    Box(
                        Modifier
                            .size(width = if (active) 18.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (active) Color.White else Color.White.copy(alpha = 0.55f)),
                    )
                }
            }
            Pill(
                "${pager.currentPage + 1}/${photos.size}",
                Modifier.align(Alignment.BottomEnd).padding(14.dp),
                container = Palette.Ink.copy(alpha = 0.6f),
                content = Color.White,
            )
        }
    }

    val openPage = fullScreenPage
    if (openPage != null) {
        FullscreenPhotoViewer(
            photos = photos.filterNotNull(),
            initialPage = openPage.coerceIn(0, (photos.filterNotNull().size - 1).coerceAtLeast(0)),
            category = listing.category,
            onDismiss = { fullScreenPage = null },
        )
    }
}

@Composable
private fun FullscreenPhotoViewer(
    photos: List<String>,
    initialPage: Int,
    category: Category,
    onDismiss: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = initialPage) { photos.size }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                var scale by remember { mutableFloatStateOf(1f) }
                var offset by remember { mutableStateOf(Offset.Zero) }
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                offset = if (nextScale > 1f) offset + pan else Offset.Zero
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    ListingImage(
                        photos[page],
                        category,
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.8f)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y,
                            ),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            FloatingCircleButton(
                Icons.Outlined.Close,
                "Kapat",
                onDismiss,
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
            )
            if (photos.size > 1) {
                Pill(
                    "${pager.currentPage + 1}/${photos.size}",
                    Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 24.dp),
                    container = Color.White.copy(alpha = 0.2f),
                    content = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SafetyTips() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Palette.AmberSoft, MaterialTheme.shapes.large)
            .padding(16.dp),
    ) {
        Box(Modifier.size(40.dp).background(Palette.Amber, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Shield, null, Modifier.size(22.dp), tint = Palette.Ink)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text("Güvenli alışveriş", style = MaterialTheme.typography.titleSmall, color = Palette.Ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "Buluşmayı kampüs içinde, kalabalık bir yerde ayarla. Ürünü görmeden ön ödeme veya kapora gönderme.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78350F),
            )
        }
    }
}

@Composable
private fun ActionBar(
    listing: Listing,
    isOwner: Boolean,
    busy: Boolean,
    onContact: () -> Unit,
    onOffer: () -> Unit,
    onEdit: () -> Unit,
    onToggleSold: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 12.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val sold = listing.status == ListingStatus.SOLD
            when {
                isOwner -> {
                    SecondaryButton("", onDelete, enabled = !busy, icon = Icons.Outlined.DeleteOutline,
                        contentColor = MaterialTheme.colorScheme.error)
                    SecondaryButton("", onEdit, enabled = !busy, icon = Icons.Outlined.Edit)
                    PrimaryButton(
                        if (sold) "Tekrar satışa çıkar" else "Satıldı olarak işaretle",
                        onToggleSold,
                        Modifier.weight(1f),
                        loading = busy,
                        icon = if (sold) Icons.Outlined.Replay else Icons.Outlined.CheckCircle,
                        dark = !sold,
                    )
                }
                sold -> PrimaryButton("Bu ürün satıldı", {}, Modifier.weight(1f), enabled = false)
                else -> {
                    // Ücretsiz üründe pazarlık olmaz; yalnızca mesaj.
                    if (listing.price > 0) {
                        SecondaryButton("Teklif ver", onOffer, Modifier.weight(1f), enabled = !busy, icon = Icons.Outlined.LocalOffer)
                    }
                    PrimaryButton(
                        "Mesaj gönder",
                        onContact,
                        Modifier.weight(1f),
                        loading = busy,
                        icon = Icons.AutoMirrored.Outlined.Chat,
                    )
                }
            }
        }
    }
}

/** Alt sayfa: hazır indirim seçenekleri veya elle tutar girerek fiyat teklifi. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfferSheet(listing: Listing, sending: Boolean, onDismiss: () -> Unit, onSend: (Long) -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val suggestions = listOf(10, 15, 20).map { pct ->
        pct to ((listing.price * (100 - pct) / 100.0) / 10).roundToLong() * 10
    }.filter { it.second in 1 until listing.price }.distinctBy { it.second }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Teklif ver", style = MaterialTheme.typography.titleLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ListingImage(listing.cover, listing.category, Modifier.size(56.dp).clip(MaterialTheme.shapes.small))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(listing.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "İlan fiyatı: ${formatPrice(listing.price)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (suggestions.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { (pct, value) ->
                        val selected = amount == value.toString()
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                .border(
                                    if (selected) 2.dp else 0.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    MaterialTheme.shapes.medium,
                                )
                                .clickable {
                                    amount = value.toString()
                                    error = null
                                }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(formatPrice(value), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("%$pct indirim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            AppTextField(
                amount,
                {
                    amount = it.filter(Char::isDigit).take(7)
                    error = null
                },
                "Teklifin",
                placeholder = "Tutar gir",
                suffix = "₺",
                error = error,
                supporting = "Satıcı teklifini mesajlarda görüp kabul edebilir veya reddedebilir.",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            )
            PrimaryButton(
                "Teklifi gönder",
                {
                    val value = amount.toLongOrNull()
                    when {
                        value == null || value <= 0 -> error = "Bir tutar gir."
                        value >= listing.price -> error = "Teklif, ilan fiyatından düşük olmalı."
                        else -> onSend(value)
                    }
                },
                Modifier.fillMaxWidth(),
                loading = sending,
                icon = Icons.Outlined.LocalOffer,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditListingSheet(
    listing: Listing,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Category, ItemCondition, String, String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(listing.title) }
    var brand by rememberSaveable { mutableStateOf(listing.brand) }
    var price by rememberSaveable { mutableStateOf(listing.price.toString()) }
    var description by rememberSaveable { mutableStateOf(listing.description) }
    var meetupPoint by rememberSaveable { mutableStateOf(listing.meetupPoint) }
    var category by rememberSaveable { mutableStateOf(listing.category) }
    var condition by rememberSaveable { mutableStateOf(listing.condition) }
    var titleError by rememberSaveable { mutableStateOf<String?>(null) }
    var priceError by rememberSaveable { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("İlanı düzenle", style = MaterialTheme.typography.titleLarge)
            AppTextField(title, { if (it.length <= CreateListingViewModel.TITLE_MAX) { title = it; titleError = null } }, "Başlık", error = titleError)
            AppTextField(brand, { if (it.length <= CreateListingViewModel.BRAND_MAX) brand = it }, "Marka (isteğe bağlı)")
            AppTextField(
                price,
                { price = it.filter(Char::isDigit).take(7); priceError = null },
                "Fiyat",
                suffix = "₺",
                error = priceError,
                keyboardType = KeyboardType.Number,
            )
            Text("Kategori", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.shortLabel) })
                }
            }
            Text("Durum", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ItemCondition.entries.forEach { c ->
                    FilterChip(selected = condition == c, onClick = { condition = c }, label = { Text(c.label) })
                }
            }
            Text("Buluşma noktası", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MEETUP_SUGGESTIONS.forEach { spot ->
                    FilterChip(
                        selected = meetupPoint == spot,
                        onClick = { meetupPoint = if (meetupPoint == spot) "" else spot },
                        label = { Text(spot, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
            AppTextField(
                meetupPoint,
                { if (it.length <= CreateListingViewModel.MEETUP_MAX) meetupPoint = it },
                "Özel buluşma noktası",
            )
            AppTextField(
                description,
                { if (it.length <= CreateListingViewModel.DESCRIPTION_MAX) description = it },
                "Açıklama",
                singleLine = false,
                minLines = 3,
            )
            PrimaryButton(
                "Değişiklikleri kaydet",
                {
                    val parsedPrice = price.toLongOrNull()
                    titleError = if (title.trim().length < 3) "Başlık en az 3 karakter olmalı." else null
                    priceError = when {
                        parsedPrice == null -> "Fiyat girin (ücretsiz için 0)."
                        parsedPrice > CreateListingViewModel.PRICE_MAX -> "Fiyat en fazla 1.000.000 ₺ olabilir."
                        else -> null
                    }
                    if (titleError == null && priceError == null) {
                        onSave(title, description, parsedPrice!!, category, condition, brand, meetupPoint)
                    }
                },
                Modifier.fillMaxWidth(),
                loading = saving,
            )
        }
    }
}

@Composable
private fun ReportDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(REPORT_REASONS.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("İlanı şikayet et") },
        text = {
            Column {
                REPORT_REASONS.forEach { reason ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(selected = selected == reason, onClick = { selected = reason }, role = Role.RadioButton)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == reason, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(reason)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSubmit(selected) }) { Text("Gönder", fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}
