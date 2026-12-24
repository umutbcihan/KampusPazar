package com.kampuspazar.app.ui.components

import android.app.Activity
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.kampuspazar.app.R
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PedalBike
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.kampuspazar.app.data.model.Category
import com.kampuspazar.app.data.model.Listing
import com.kampuspazar.app.data.model.ListingStatus
import com.kampuspazar.app.ui.theme.Palette
import com.kampuspazar.app.util.formatPrice
import com.kampuspazar.app.util.formatRelative
import com.kampuspazar.app.util.initialsOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

// ------------------------------------------------------------ Kategori stilleri

/** Her kategorinin kendi rengi: kutucuklar, etiketler ve fotoğrafsız ilan görselleri için. */
data class CategoryStyle(val icon: ImageVector, val start: Color, val end: Color, val soft: Color, val strong: Color) {
    val gradient: Brush get() = Brush.linearGradient(listOf(start, end))
}

val Category.style: CategoryStyle
    get() = when (this) {
        Category.BOOKS -> CategoryStyle(Icons.AutoMirrored.Outlined.MenuBook,
            Color(0xFF6366F1), Color(0xFF8B5CF6), Color(0xFFEEF2FF), Color(0xFF4F46E5))
        Category.NOTES -> CategoryStyle(Icons.Outlined.EditNote,
            Color(0xFF8B5CF6), Color(0xFFA855F7), Color(0xFFF3E8FF), Color(0xFF7E22CE))
        Category.ELECTRONICS -> CategoryStyle(Icons.Outlined.Devices,
            Color(0xFF0EA5E9), Color(0xFF3B82F6), Color(0xFFE0F2FE), Color(0xFF0369A1))
        Category.DORM -> CategoryStyle(Icons.Outlined.Bed,
            Color(0xFFF59E0B), Color(0xFFF97316), Color(0xFFFEF3C7), Color(0xFFB45309))
        Category.CLOTHING -> CategoryStyle(Icons.Outlined.Checkroom,
            Color(0xFFEC4899), Color(0xFFF43F5E), Color(0xFFFCE7F3), Color(0xFFBE185D))
        Category.BIKE -> CategoryStyle(Icons.Outlined.PedalBike,
            Color(0xFF06B6D4), Color(0xFF0891B2), Color(0xFFCFFAFE), Color(0xFF0E7490))
        Category.MUSIC -> CategoryStyle(Icons.Outlined.MusicNote,
            Color(0xFFF97316), Color(0xFFEF4444), Color(0xFFFFEDD5), Color(0xFFC2410C))
        Category.HOBBY -> CategoryStyle(Icons.Outlined.SportsBasketball,
            Color(0xFF10B981), Color(0xFF14B8A6), Color(0xFFD1FAE5), Color(0xFF047857))
        Category.OTHER -> CategoryStyle(Icons.Outlined.Category,
            Color(0xFF64748B), Color(0xFF475569), Color(0xFFF1F5F9), Color(0xFF334155))
    }

val Category.icon: ImageVector get() = style.icon

// ------------------------------------------------------------ İlan görseli

/** Base64 gömülü fotoğrafları her kaydırmada yeniden çözmemek için küçük bir bellek önbelleği. */
private object DataUriCache {
    private val cache = LruCache<Int, ImageBitmap>(40)
    fun get(uri: String): ImageBitmap? = cache.get(uri.hashCode())
    fun decode(uri: String): ImageBitmap? = get(uri) ?: runCatching {
        val bytes = Base64.decode(uri.substringAfter(','), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()?.also { cache.put(uri.hashCode(), it) }
}

/** İlan fotoğrafı: Storage URL'si, gömülü Base64 veya fotoğrafsız ilan için kategori gradyanı. */
@Composable
fun ListingImage(
    url: String?,
    category: Category,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    when {
        url.isNullOrBlank() -> CategoryArtwork(category, modifier)
        url.startsWith("data:") -> {
            val bitmap by produceState(DataUriCache.get(url), url) {
                if (value == null) value = withContext(Dispatchers.Default) { DataUriCache.decode(url) }
            }
            bitmap?.let {
                Image(it, contentDescription = null, modifier = modifier, contentScale = contentScale)
            } ?: CategoryArtwork(category, modifier)
        }
        else -> AsyncImage(
            model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
            contentDescription = null,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = contentScale,
        )
    }
}

/** Fotoğrafsız ilanlar için dekoratif, kategoriye özel gradyan görsel. */
@Composable
fun CategoryArtwork(category: Category, modifier: Modifier = Modifier) {
    val s = category.style
    BoxWithConstraints(
        modifier
            .background(s.gradient)
            .drawBehind {
                val w = size.width
                drawCircle(Color.White.copy(alpha = 0.12f), radius = w * 0.55f, center = Offset(w * 1.0f, 0f))
                drawCircle(Color.White.copy(alpha = 0.08f), radius = w * 0.4f, center = Offset(0f, size.height))
            },
        contentAlignment = Alignment.Center,
    ) {
        val iconSize = (maxWidth * 0.3f).coerceIn(28.dp, 120.dp)
        Box(
            Modifier
                .size(iconSize * 1.7f)
                .background(Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(s.icon, null, Modifier.size(iconSize), tint = Color.White)
        }
    }
}

// ------------------------------------------------------------ Avatar

private val AvatarGradients = listOf(
    listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)),
    listOf(Color(0xFF0EA5E9), Color(0xFF6366F1)),
    listOf(Color(0xFFF59E0B), Color(0xFFEF4444)),
    listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)),
    listOf(Color(0xFF10B981), Color(0xFF0EA5E9)),
    listOf(Color(0xFF14B8A6), Color(0xFF22C55E)),
)

@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val colors = AvatarGradients[name.hashCode().absoluteValue % AvatarGradients.size]
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initialsOf(name),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            style = when {
                size >= 72.dp -> MaterialTheme.typography.headlineMedium
                size >= 48.dp -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.labelLarge
            },
        )
    }
}

// ------------------------------------------------------------ Form öğeleri

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    placeholder: String? = null,
    error: String? = null,
    supporting: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    minLines: Int = 1,
    suffix: String? = null,
    onDone: () -> Unit = {},
    keyboardOptions: KeyboardOptions? = null,
) {
    val isPassword = keyboardType == KeyboardType.Password
    var visible by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder?.let { { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)) } },
            leadingIcon = leadingIcon?.let { { Icon(it, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) } },
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (visible) "Şifreyi gizle" else "Şifreyi göster",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else null,
            suffix = suffix?.let { { Text(it, fontWeight = FontWeight.SemiBold) } },
            visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            isError = error != null,
            supportingText = (error ?: supporting)?.let { { Text(it) } },
            singleLine = singleLine,
            minLines = minLines,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
            ),
            keyboardOptions = keyboardOptions ?: KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    dark: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = MaterialTheme.shapes.medium,
        colors = if (dark) ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ) else ButtonDefaults.buttonColors(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = modifier.height(56.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = LocalContentColor.current)
        } else {
            icon?.let {
                Icon(it, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.height(56.dp),
    ) {
        icon?.let {
            Icon(it, null, Modifier.size(20.dp))
            if (text.isNotEmpty()) Spacer(Modifier.width(8.dp))
        }
        if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/** Hata veya bilgi kutusu. */
@Composable
fun Banner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text,
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

// ------------------------------------------------------------ Küçük parçalar

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    content: Color = MaterialTheme.colorScheme.onSurface,
    icon: ImageVector? = null,
) {
    Row(
        modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(it, null, Modifier.size(14.dp), tint = content)
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

@Composable
fun LiveDot(fromCache: Boolean, modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "livePulse")
    val alpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "liveAlpha",
    )
    Row(
        modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(
                    if (fromCache) MaterialTheme.colorScheme.outline else Palette.Live.copy(alpha = alpha),
                    CircleShape,
                ),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (fromCache) "Çevrimdışı" else "Canlı",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        trailing?.let {
            Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Beyaz, ince kenarlıklı içerik kartı. */
@Composable
fun AppCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(Modifier.padding(padding)) { content() }
    }
}

/** Görsellerin üzerinde duran yuvarlak buton (geri, şikâyet vb.). */
@Composable
fun FloatingCircleButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.92f),
        contentColor = Palette.Ink,
        shadowElevation = 2.dp,
        modifier = modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription, Modifier.size(22.dp)) }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(strokeWidth = 3.dp)
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action?.let {
            Spacer(Modifier.height(6.dp))
            it()
        }
    }
}

// ------------------------------------------------------------ İlan kartı

/** Kalp (beğeni) butonu; dokununca kısa bir "zıplama" animasyonu yapar. */
@Composable
fun FavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
) {
    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1f else 0.9f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "heart",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 1.dp,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) "Favorilerden çıkar" else "Favorilere ekle",
                tint = if (isFavorite) Palette.Heart else Palette.Ink,
                modifier = Modifier.size(size * 0.55f).scale(scale),
            )
        }
    }
}

/**
 * Fotoğraf odaklı ilan kartı: büyük 4:5 fotoğraf, üzerinde beğeni butonu; altında fiyat,
 * marka ve başlık. [isFavorite] null ise (ör. kendi ilanı) kalp gösterilmez.
 */
@Composable
fun ListingCard(
    listing: Listing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean? = null,
    onToggleFavorite: () -> Unit = {},
    showSeller: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "cardScale",
    )
    Column(
        modifier
            .scale(cardScale)
            .clickable(onClick = onClick, indication = null, interactionSource = interactionSource),
    ) {
        if (showSeller) {
            Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(listing.sellerName, size = 24.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    listing.sellerName.substringBefore(' '),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.8f)
                .clip(MaterialTheme.shapes.medium),
        ) {
            ListingImage(listing.cover, listing.category, Modifier.fillMaxSize())
            if (listing.price == 0L && listing.status == ListingStatus.ACTIVE) {
                Pill("Ücretsiz", Modifier.padding(8.dp).align(Alignment.TopStart), container = Palette.Emerald, content = Color.White)
            } else if (listing.previousPrice != null && listing.previousPrice > listing.price && listing.status == ListingStatus.ACTIVE) {
                Pill("Fiyat Düştü", Modifier.padding(8.dp).align(Alignment.TopStart), container = Palette.Danger, content = Color.White)
            }
            if (listing.status == ListingStatus.SOLD) SoldOverlay(Modifier.matchParentSize())
            if (isFavorite != null) {
                FavoriteButton(isFavorite, onToggleFavorite, Modifier.align(Alignment.BottomEnd).padding(8.dp))
            }
        }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    formatPrice(listing.price),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (listing.previousPrice != null && listing.previousPrice > listing.price) {
                    Text(
                        formatPrice(listing.previousPrice),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough,
                    )
                }
            }
            if (listing.likeCount > 0) {
                Icon(Icons.Outlined.FavoriteBorder, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(2.dp))
                Text(
                    listing.likeCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            listing.brand.ifBlank { listing.category.label },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listing.title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listing.condition.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
        )
    }
}

/** İki sütunlu ilan ızgarası için ortak öğe listesi (ana sayfa, favoriler, dolaplar). */
fun LazyGridScope.listingItems(
    listings: List<Listing>,
    me: String,
    favorites: Set<String>,
    onClick: (String) -> Unit,
    onToggleFavorite: (Listing) -> Unit,
    showSeller: Boolean = false,
) {
    items(listings, key = { it.id }) { listing ->
        ListingCard(
            listing,
            onClick = { onClick(listing.id) },
            isFavorite = if (listing.sellerId == me) null else listing.id in favorites,
            onToggleFavorite = { onToggleFavorite(listing) },
            showSeller = showSeller,
            modifier = Modifier.animateItem(),
        )
    }
}

/** Yükleme sırasında gösterilen parıldayan (shimmer) iskelet kartları. */
@Composable
fun ShimmerListingCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart),
        label = "shimmerShift",
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerLowest
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift - 300f, 0f),
        end = Offset(shift, 200f),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(MaterialTheme.shapes.medium).background(brush))
        Box(Modifier.fillMaxWidth(0.45f).height(16.dp).clip(CircleShape).background(brush))
        Box(Modifier.fillMaxWidth(0.75f).height(13.dp).clip(CircleShape).background(brush))
        Box(Modifier.fillMaxWidth(0.55f).height(11.dp).clip(CircleShape).background(brush))
    }
}

/** Izgarada tüm satırı kaplayan öğe (başlıklar, filtreler, boş durumlar). */
fun LazyGridScope.fullWidth(key: Any? = null, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

/** Kategorilerin yuvarlak kategori kutucuklarında kullanılan fotoğrafları (res/drawable-nodpi). */
@get:DrawableRes
val Category.photo: Int?
    get() = when (this) {
        Category.BOOKS -> R.drawable.cat_books
        Category.ELECTRONICS -> R.drawable.cat_electronics
        Category.DORM -> R.drawable.cat_dorm
        Category.CLOTHING -> R.drawable.cat_clothing
        Category.HOBBY -> R.drawable.cat_hobby
        Category.OTHER -> R.drawable.cat_other
        Category.NOTES, Category.BIKE, Category.MUSIC -> null
    }

@Composable
fun SoldOverlay(modifier: Modifier = Modifier) {
    Box(modifier.background(Palette.Ink.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
        Pill("SATILDI", container = Color.White, content = Palette.Ink)
    }
}

/** Kaydırılan içeriğin durum çubuğunun (saat, pil) altına girmemesi için üstte zemin renginde şerit. */
@Composable
fun StatusBarScrim(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f)),
    )
}

/** Koyu/renkli başlık arkasında durum çubuğu simgelerini beyaz yapar; ekrandan çıkınca eski hâline döner. */
@Composable
fun LightStatusBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        var ctx = view.context
        while (ctx is ContextWrapper && ctx !is Activity) ctx = ctx.baseContext
        val window = (ctx as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }
}
