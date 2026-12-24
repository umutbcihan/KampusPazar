package com.kampuspazar.app.ui.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kampuspazar.app.data.model.Chat
import com.kampuspazar.app.data.model.Message
import com.kampuspazar.app.data.repository.ChatRepository
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.util.formatPrice
import com.kampuspazar.app.util.toUserMessage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatListUiState(
    val loading: Boolean = true,
    val chats: List<Chat> = emptyList(),
    val error: String? = null,
)

class ChatListViewModel(chats: ChatRepository, session: SessionManager) : ViewModel() {
    val me: String = session.requireProfile().uid

    val state: StateFlow<ChatListUiState> = chats.observeMyChats(me)
        // Henüz mesaj yazılmamış (sadece açılmış) sohbetleri gizle.
        .map { list -> ChatListUiState(loading = false, chats = list.filter { it.lastMessage.isNotEmpty() }) }
        .catch { emit(ChatListUiState(loading = false, error = it.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatListUiState())
}

data class ChatUiState(
    val loading: Boolean = true,
    val chat: Chat? = null,
    val messages: List<Message> = emptyList(),
    val error: String? = null,
)

class ChatViewModel(
    savedState: SavedStateHandle,
    private val chats: ChatRepository,
    session: SessionManager,
) : ViewModel() {
    private val chatId: String = checkNotNull(savedState["chatId"])
    val me: String = session.requireProfile().uid

    val state: StateFlow<ChatUiState> =
        combine(chats.observeChat(chatId), chats.observeMessages(chatId)) { chat, messages ->
            ChatUiState(loading = false, chat = chat, messages = messages)
        }
            .catch { emit(ChatUiState(loading = false, error = it.toUserMessage())) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatUiState())

    var draft by mutableStateOf("")
        private set
    var sendError by mutableStateOf<String?>(null)
        private set

    fun onDraftChange(value: String) {
        if (value.length <= 1000) draft = value
    }

    /** Satıcının teklife hızlı yanıtı; normal bir mesaj olarak gönderilir. */
    fun respondToOffer(offer: Long, accept: Boolean) = post(
        if (accept) "${formatPrice(offer)} teklifini kabul ettim. Ne zaman buluşalım?"
        else "Teklifini kabul edemiyorum, biraz daha yükseltebilir misin?"
    )

    fun send() {
        val text = draft.trim()
        if (text.isEmpty()) return
        draft = ""
        post(text)
    }

    private fun post(text: String) {
        sendError = null
        // Firestore yazımı önce yerel önbelleğe uygular; mesaj anında listede (saat simgesiyle) görünür.
        viewModelScope.launch {
            runCatching { chats.sendMessage(chatId, me, text) }
                .onFailure { sendError = it.toUserMessage() }
        }
    }
}
