package com.kampuspazar.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SuggestionChip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kampuspazar.app.data.model.Message
import com.kampuspazar.app.ui.AppViewModelProvider
import com.kampuspazar.app.ui.components.Avatar
import com.kampuspazar.app.ui.components.EmptyState
import com.kampuspazar.app.ui.components.LoadingBox
import com.kampuspazar.app.ui.components.Pill
import com.kampuspazar.app.ui.theme.Palette
import com.kampuspazar.app.util.formatClock
import com.kampuspazar.app.util.formatPrice
import com.kampuspazar.app.util.formatRelative

@Composable
fun ChatListScreen(
    onChatClick: (String) -> Unit,
    vm: ChatListViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Text(
            "Mesajlar",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        )
        when {
            state.loading -> LoadingBox()
            state.error != null -> EmptyState(Icons.Outlined.ErrorOutline, "Mesajlar yüklenemedi", state.error!!)
            state.chats.isEmpty() -> EmptyState(
                Icons.AutoMirrored.Outlined.Chat,
                "Henüz mesajın yok",
                "Beğendiğin bir ilanda \"Mesaj gönder\" ile satıcıyla konuşmaya başla.",
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.chats, key = { it.id }) { chat ->
                    val mine = chat.lastSenderId == vm.me
                    val iAmSeller = chat.sellerId == vm.me
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .clickable { onChatClick(chat.id) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(chat.otherName(vm.me), size = 52.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    chat.otherName(vm.me),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    formatRelative(chat.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.size(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Pill(
                                    if (iAmSeller) "Alıcı" else "Satıcı",
                                    container = if (iAmSeller) Palette.AmberSoft else MaterialTheme.colorScheme.primaryContainer,
                                    content = if (iAmSeller) Color(0xFF78350F) else MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    chat.listingTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.size(2.dp))
                            Text(
                                (if (mine) "Sen: " else "") + chat.lastMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        chat.listingImage?.let { image ->
                            Spacer(Modifier.width(12.dp))
                            AsyncImage(
                                image, null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatScreen(
    onBack: () -> Unit,
    onListingClick: (String) -> Unit,
    vm: ChatViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val chat = state.chat
    val listState = rememberLazyListState()

    // Yeni mesaj geldiğinde (karşı taraftan bile olsa) en alta kaydır.
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.lastIndex + 1)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Üst bar
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 2.dp) {
            Column(Modifier.statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
                    if (chat != null) {
                        Avatar(chat.otherName(vm.me), size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(chat.otherName(vm.me), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(
                                if (chat.sellerId == vm.me) "Alıcı" else "Satıcı",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (chat != null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable { onListingClick(chat.listingId) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.LocalOffer, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            chat.listingTitle,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text("İlana git", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                state.loading -> LoadingBox()
                state.error != null -> EmptyState(Icons.Outlined.ErrorOutline, "Sohbet açılamadı", state.error!!)
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item { SafetyNote() }
                    val iAmSeller = chat?.sellerId == vm.me
                    val lastMine = state.messages.indexOfLast { it.senderId == vm.me }
                    itemsIndexed(state.messages, key = { _, m -> m.id }) { index, message ->
                        val mine = message.senderId == vm.me
                        val offer = message.offer
                        if (offer != null) {
                            // Satıcı, henüz yanıtlamadığı son teklifi tek dokunuşla kabul/ret edebilir.
                            OfferBubble(
                                message, offer, mine,
                                canRespond = iAmSeller && !mine && index > lastMine,
                                onRespond = { accept -> vm.respondToOffer(offer, accept) },
                            )
                        } else {
                            MessageBubble(message, mine)
                        }
                    }
                }
            }
        }

        // Mesaj yazma alanı
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 8.dp) {
            Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
                val quickReplies = if (chat?.sellerId == vm.me) {
                    listOf("Evet, hâlâ satılık", "Kütüphane önünde buluşalım", "Tamam, anlaştık!")
                } else {
                    listOf("Hâlâ satılık mı?", "Son fiyat ne olur?", "Kampüste nerede buluşabiliriz?")
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(quickReplies) { reply ->
                        SuggestionChip(
                            onClick = {
                                vm.onDraftChange(reply)
                                vm.send()
                            },
                            label = { Text(reply, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
                vm.sendError?.let {
                    Text(it, Modifier.padding(horizontal = 20.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.error)
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (vm.draft.isEmpty()) {
                            Text("Mesaj yaz…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        BasicTextField(
                            value = vm.draft,
                            onValueChange = vm::onDraftChange,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    val canSend = vm.draft.isNotBlank() && chat != null
                    Surface(
                        onClick = vm::send,
                        enabled = canSend,
                        shape = CircleShape,
                        color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.Send, "Gönder", Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafetyNote() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(
            Modifier
                .clip(MaterialTheme.shapes.medium)
                .background(Palette.AmberSoft)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Shield, null, Modifier.size(16.dp), tint = Color(0xFF78350F))
            Spacer(Modifier.width(8.dp))
            Text(
                "Ön ödeme yapma; buluşmayı kampüste, kalabalık bir yerde ayarla.",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF78350F),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun OfferBubble(message: Message, offer: Long, mine: Boolean, canRespond: Boolean, onRespond: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
        Column(
            Modifier
                .width(240.dp)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.5.dp, Palette.Amber, MaterialTheme.shapes.large)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).background(Palette.AmberSoft, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.LocalOffer, null, Modifier.size(16.dp), tint = Color(0xFFB45309))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (mine) "Teklifin" else "Fiyat teklifi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    formatClock(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(formatPrice(offer), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            if (canRespond) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onRespond(false) },
                        modifier = Modifier.weight(1f).height(40.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text("Reddet") }
                    Button(
                        onClick = { onRespond(true) },
                        modifier = Modifier.weight(1f).height(40.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text("Kabul et", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message, mine: Boolean) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        val shape = RoundedCornerShape(
            topStart = 20.dp, topEnd = 20.dp,
            bottomStart = if (mine) 20.dp else 6.dp,
            bottomEnd = if (mine) 6.dp else 20.dp,
        )
        Column(
            Modifier
                .widthIn(max = 290.dp)
                .clip(shape)
                .then(
                    if (mine) Modifier.background(Brush.linearGradient(listOf(Palette.Emerald, Palette.Teal)))
                    else Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            val textColor = if (mine) Color.White else MaterialTheme.colorScheme.onSurface
            Text(message.text, style = MaterialTheme.typography.bodyLarge, color = textColor)
            Row(Modifier.align(Alignment.End).padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatClock(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.7f),
                )
                if (mine && message.pending) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Outlined.Schedule, "Gönderiliyor", Modifier.size(12.dp), tint = textColor.copy(alpha = 0.7f))
                }
            }
        }
    }
}
