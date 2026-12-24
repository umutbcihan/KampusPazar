package com.kampuspazar.app.ui.listing

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kampuspazar.app.AppConfig
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.data.model.ItemCondition
import com.kampuspazar.app.data.model.MEETUP_SUGGESTIONS
import com.kampuspazar.app.ui.AppViewModelProvider
import com.kampuspazar.app.ui.components.AppCard
import com.kampuspazar.app.ui.components.AppTextField
import com.kampuspazar.app.ui.components.Banner
import com.kampuspazar.app.ui.components.Pill
import com.kampuspazar.app.ui.components.PrimaryButton
import com.kampuspazar.app.ui.components.style
import com.kampuspazar.app.ui.theme.Palette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateListingScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    vm: CreateListingViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val s = vm.state
    val context = LocalContext.current
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(AppConfig.MAX_PHOTOS)) { uris ->
        if (uris.isNotEmpty()) vm.onPhotosAdded(uris)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val captured = cameraUri
        if (ok && captured != null) vm.onPhotosAdded(listOf(captured))
        cameraUri = null
    }
    val pick = {
        runCatching {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        Unit
    }
    val takePhoto = {
        runCatching {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "listing_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraUri = uri
            cameraLauncher.launch(uri)
        }
        Unit
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Üst bar
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.Close, "Kapat") }
            Text("Yeni ilan", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (s.imageUris.isEmpty()) {
                PhotoPicker(enabled = !s.submitting, onPick = pick, onCamera = takePhoto)
            } else {
                PhotoStrip(
                    uris = s.imageUris,
                    enabled = !s.submitting,
                    onAdd = pick,
                    onCamera = takePhoto,
                    onRemove = vm::onPhotoRemoved,
                    onMakeCover = vm::onMakeCover,
                )
            }

            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    AppTextField(
                        s.title, vm::onTitleChange, "Başlık",
                        placeholder = "Örn. Calculus 8. baskı ders kitabı",
                        error = s.titleError,
                        supporting = "${s.title.length}/${CreateListingViewModel.TITLE_MAX}",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    )
                    AppTextField(
                        s.brand, vm::onBrandChange, "Marka (isteğe bağlı)",
                        placeholder = "Örn. Apple, IKEA, Pearson",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    )
                    AppTextField(
                        s.price, vm::onPriceChange, "Fiyat",
                        placeholder = "0",
                        suffix = "₺",
                        error = s.priceError,
                        supporting = "Ücretsiz vermek için 0 yaz",
                        keyboardType = KeyboardType.Number,
                    )
                }
            }

            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Kategori", style = MaterialTheme.typography.titleMedium)
                    Category.entries.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { c ->
                                CategoryOption(c, selected = s.category == c, onClick = { vm.onCategoryChange(c) }, Modifier.weight(1f))
                            }
                        }
                    }
                    s.categoryError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ürünün durumu", style = MaterialTheme.typography.titleMedium)
                    Segmented(
                        options = ItemCondition.entries,
                        selected = s.condition,
                        label = { it.label },
                        onSelect = vm::onConditionChange,
                    )
                }
            }

            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.LocationOn, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Buluşma noktası (isteğe bağlı)", style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MEETUP_SUGGESTIONS.forEach { spot ->
                            FilterChip(
                                selected = s.meetupPoint == spot,
                                onClick = { vm.onMeetupPointChange(if (s.meetupPoint == spot) "" else spot) },
                                label = { Text(spot, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                    AppTextField(
                        s.meetupPoint,
                        vm::onMeetupPointChange,
                        "Özel buluşma noktası",
                        placeholder = "Örn. Müh. Fakültesi C Blok önü",
                        supporting = "${s.meetupPoint.length}/${CreateListingViewModel.MEETUP_MAX}",
                    )
                }
            }

            AppCard {
                AppTextField(
                    s.description, vm::onDescriptionChange, "Açıklama",
                    placeholder = "Ürünün durumu, eksikleri, nerede teslim edebileceğin…",
                    supporting = "${s.description.length}/${CreateListingViewModel.DESCRIPTION_MAX}",
                    singleLine = false,
                    minLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }

            s.error?.let { Banner(it, isError = true) }
            Spacer(Modifier.height(8.dp))
        }

        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 12.dp) {
            PrimaryButton(
                "İlanı yayınla",
                { vm.submit(onCreated) },
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                loading = s.submitting,
                icon = Icons.Outlined.Check,
            )
        }
    }
}

/** Henüz fotoğraf seçilmemişken gösterilen büyük, kesik çizgili alan. */
@Composable
private fun PhotoPicker(enabled: Boolean, onPick: () -> Unit, onCamera: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
            .drawBehind {
                drawRoundRect(
                    color = primary.copy(alpha = 0.6f),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))),
                    cornerRadius = CornerRadius(24.dp.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onCamera,
                    enabled = enabled,
                    shape = MaterialTheme.shapes.medium,
                    color = primary,
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CameraAlt, null, Modifier.size(20.dp), tint = Color.White)
                        Text("Kamera", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    onClick = onPick,
                    enabled = enabled,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondary,
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSecondary)
                        Text("Galeri", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                "En fazla ${AppConfig.MAX_PHOTOS} fotoğraf · fotoğraflı ilanlar daha hızlı satılır",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Seçilen fotoğraflar: ilki kapak; dokunulan fotoğraf kapak yapılır, çarpı ile kaldırılır. */
@Composable
private fun PhotoStrip(
    uris: List<Uri>,
    enabled: Boolean,
    onAdd: () -> Unit,
    onCamera: () -> Unit,
    onRemove: (Uri) -> Unit,
    onMakeCover: (Uri) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(uris, key = { _, uri -> uri.toString() }) { index, uri ->
                Box(
                    Modifier
                        .size(width = 120.dp, height = 150.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(enabled = enabled && index > 0) { onMakeCover(uri) },
                ) {
                    AsyncImage(uri, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    if (index == 0) {
                        Pill("Kapak", Modifier.align(Alignment.BottomStart).padding(6.dp), container = Palette.Ink.copy(alpha = 0.75f), content = Color.White)
                    }
                    Surface(
                        onClick = { onRemove(uri) },
                        enabled = enabled,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Close, "Fotoğrafı kaldır", Modifier.size(16.dp)) }
                    }
                }
            }
            if (uris.size < AppConfig.MAX_PHOTOS) {
                item {
                    Column(
                        Modifier
                            .size(width = 96.dp, height = 150.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                            .clickable(enabled = enabled, onClick = onCamera),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.CameraAlt, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text("Kamera", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                item {
                    Column(
                        Modifier
                            .size(width = 96.dp, height = 150.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                            .clickable(enabled = enabled, onClick = onAdd),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text("${uris.size}/${AppConfig.MAX_PHOTOS}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Text(
            "İlk fotoğraf kapak olarak görünür. Kapak yapmak için bir fotoğrafa dokun.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryOption(category: Category, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val s = category.style
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) s.soft else MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) s.strong else MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.medium,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(s.icon, null, Modifier.size(24.dp), tint = s.strong)
        Spacer(Modifier.height(6.dp))
        Text(
            category.shortLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) s.strong else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (isSelected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
