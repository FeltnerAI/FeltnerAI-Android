package ai.feltner.portal.ui.chat

import ai.feltner.portal.data.Outcome
import ai.feltner.portal.data.PortalRepository
import ai.feltner.portal.data.remote.Chat
import ai.feltner.portal.data.remote.Message
import ai.feltner.portal.data.remote.MessageRole
import ai.feltner.portal.data.remote.MessageStatus
import ai.feltner.portal.data.remote.Model
import ai.feltner.portal.data.remote.StreamEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiState(
    val chats: List<Chat> = emptyList(),
    val models: List<Model> = emptyList(),
    val activeChatId: String? = null,
    val messages: List<Message> = emptyList(),
    val selectedModelId: String? = null,
    val loadingChats: Boolean = false,
    val loadingMessages: Boolean = false,
    val streaming: Boolean = false,
    val error: String? = null,
) {
    val activeChat: Chat? get() = chats.firstOrNull { it.id == activeChatId }
    val selectedModel: Model? get() = models.firstOrNull { it.id == selectedModelId }
    val canSend: Boolean get() = !streaming
}

/**
 * Drives the chat experience: the chat list, the active conversation's messages,
 * model selection, and streaming generation over SSE. Generation appends an
 * optimistic user message and a placeholder assistant message, then mutates the
 * assistant content as deltas arrive until the stream completes or errors.
 */
class ChatViewModel(private val repository: PortalRepository) : ViewModel() {
    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var generationJob: Job? = null
    private var streamingMessageId: String? = null

    init {
        refreshModels()
        refreshChats(selectFirst = false)
    }

    fun clearError() = _state.update { it.copy(error = null) }

    fun refreshModels() {
        viewModelScope.launch {
            when (val result = repository.models()) {
                is Outcome.Success -> _state.update { current ->
                    val models = result.value
                    val selected = current.selectedModelId
                        ?: models.firstOrNull { it.isDefault }?.id
                        ?: models.firstOrNull()?.id
                    current.copy(models = models, selectedModelId = selected)
                }
                is Outcome.Failure -> _state.update { it.copy(error = result.message) }
            }
        }
    }

    fun refreshChats(selectFirst: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(loadingChats = true) }
            when (val result = repository.chats()) {
                is Outcome.Success -> {
                    _state.update { it.copy(chats = result.value, loadingChats = false) }
                    if (selectFirst && _state.value.activeChatId == null) {
                        result.value.firstOrNull()?.let { selectChat(it.id) }
                    }
                }
                is Outcome.Failure -> _state.update {
                    it.copy(loadingChats = false, error = result.message)
                }
            }
        }
    }

    fun selectChat(chatId: String) {
        if (_state.value.activeChatId == chatId) return
        cancelStreamingLocally()
        val chat = _state.value.chats.firstOrNull { it.id == chatId }
        _state.update {
            it.copy(
                activeChatId = chatId,
                messages = emptyList(),
                selectedModelId = chat?.modelId ?: it.selectedModelId,
            )
        }
        loadMessages(chatId)
    }

    fun startNewChat() {
        cancelStreamingLocally()
        _state.update { it.copy(activeChatId = null, messages = emptyList()) }
    }

    private fun loadMessages(chatId: String) {
        viewModelScope.launch {
            _state.update { it.copy(loadingMessages = true) }
            when (val result = repository.messages(chatId)) {
                is Outcome.Success -> _state.update {
                    if (it.activeChatId == chatId) {
                        it.copy(messages = result.value, loadingMessages = false)
                    } else {
                        it.copy(loadingMessages = false)
                    }
                }
                is Outcome.Failure -> _state.update {
                    it.copy(loadingMessages = false, error = result.message)
                }
            }
        }
    }

    fun selectModel(modelId: String) {
        _state.update { it.copy(selectedModelId = modelId) }
        val chatId = _state.value.activeChatId ?: return
        viewModelScope.launch { repository.setChatModel(chatId, modelId) }
    }

    fun renameChat(chatId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            when (val result = repository.renameChat(chatId, trimmed)) {
                is Outcome.Success -> updateChatInList(result.value)
                is Outcome.Failure -> _state.update { it.copy(error = result.message) }
            }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            when (val result = repository.deleteChat(chatId)) {
                is Outcome.Success -> _state.update { current ->
                    val remaining = current.chats.filterNot { it.id == chatId }
                    val clearingActive = current.activeChatId == chatId
                    current.copy(
                        chats = remaining,
                        activeChatId = if (clearingActive) null else current.activeChatId,
                        messages = if (clearingActive) emptyList() else current.messages,
                    )
                }
                is Outcome.Failure -> _state.update { it.copy(error = result.message) }
            }
        }
    }

    fun send(content: String) {
        val text = content.trim()
        if (text.isEmpty() || _state.value.streaming) return
        viewModelScope.launch {
            val chatId = ensureChat() ?: return@launch
            val modelId = _state.value.selectedModelId
            appendUserAndPlaceholder(text)
            stream(chatId, text, modelId, regenerate = false)
        }
    }

    fun regenerate() {
        val chatId = _state.value.activeChatId ?: return
        if (_state.value.streaming) return
        val modelId = _state.value.selectedModelId
        // Drop the last assistant message locally; the server deletes it server-side.
        _state.update { current ->
            val trimmed = current.messages.toMutableList()
            if (trimmed.lastOrNull()?.role == MessageRole.ASSISTANT) trimmed.removeAt(trimmed.lastIndex)
            current.copy(messages = trimmed)
        }
        appendPlaceholder()
        viewModelScope.launch { stream(chatId, content = "", modelId = modelId, regenerate = true) }
    }

    fun stop() {
        val chatId = _state.value.activeChatId ?: return
        viewModelScope.launch { repository.stop(chatId) }
        cancelStreamingLocally()
        finalizeStreamingMessage(MessageStatus.CANCELED)
    }

    private suspend fun ensureChat(): String? {
        _state.value.activeChatId?.let { return it }
        return when (val result = repository.createChat(_state.value.selectedModelId)) {
            is Outcome.Success -> {
                val chat = result.value
                _state.update {
                    it.copy(
                        chats = listOf(chat) + it.chats,
                        activeChatId = chat.id,
                        messages = emptyList(),
                    )
                }
                chat.id
            }
            is Outcome.Failure -> {
                _state.update { it.copy(error = result.message) }
                null
            }
        }
    }

    private fun stream(chatId: String, content: String, modelId: String?, regenerate: Boolean) {
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _state.update { it.copy(streaming = true, error = null) }
            try {
                val flow = repository.generate(chatId, content, modelId, regenerate)
                flow.collect { event -> handleEvent(chatId, event) }
            } catch (e: Exception) {
                applyAssistantError(e.message ?: "Generation failed.")
            } finally {
                if (_state.value.streaming) {
                    _state.update { it.copy(streaming = false) }
                }
            }
        }
    }

    private fun handleEvent(chatId: String, event: StreamEvent) {
        when (event) {
            is StreamEvent.Started -> {
                streamingMessageId?.let { placeholder ->
                    updateMessage(placeholder) { it.copy(id = event.messageId) }
                    streamingMessageId = event.messageId
                }
            }
            is StreamEvent.Delta -> {
                val id = streamingMessageId ?: return
                updateMessage(id) { it.copy(content = it.content + event.content) }
            }
            is StreamEvent.Completed -> {
                finalizeStreamingMessage(MessageStatus.COMPLETE)
                _state.update { it.copy(streaming = false) }
                // Reconcile with canonical server state (title, ids, model metadata).
                refreshChats()
                loadMessages(chatId)
            }
            is StreamEvent.Error -> applyAssistantError(event.message)
        }
    }

    private fun applyAssistantError(message: String) {
        val id = streamingMessageId
        if (id != null) {
            updateMessage(id) {
                it.copy(
                    content = if (it.content.isBlank()) message else it.content,
                    status = MessageStatus.ERROR,
                )
            }
        }
        _state.update { it.copy(streaming = false, error = message) }
        streamingMessageId = null
    }

    private fun appendUserAndPlaceholder(text: String) {
        val now = nowIso()
        val userMessage = Message(
            id = "local-user-${UUID.randomUUID()}",
            chatId = _state.value.activeChatId.orEmpty(),
            role = MessageRole.USER,
            content = text,
            status = MessageStatus.COMPLETE,
            createdAt = now,
        )
        _state.update { it.copy(messages = it.messages + userMessage) }
        appendPlaceholder()
    }

    private fun appendPlaceholder() {
        val placeholderId = "local-assistant-${UUID.randomUUID()}"
        streamingMessageId = placeholderId
        val placeholder = Message(
            id = placeholderId,
            chatId = _state.value.activeChatId.orEmpty(),
            role = MessageRole.ASSISTANT,
            content = "",
            status = MessageStatus.STREAMING,
            modelId = _state.value.selectedModelId,
            modelName = _state.value.selectedModel?.displayName,
            providerName = _state.value.selectedModel?.providerName,
            createdAt = nowIso(),
        )
        _state.update { it.copy(messages = it.messages + placeholder) }
    }

    private fun finalizeStreamingMessage(status: MessageStatus) {
        val id = streamingMessageId ?: return
        updateMessage(id) { it.copy(status = status) }
        streamingMessageId = null
    }

    private fun updateMessage(id: String, transform: (Message) -> Message) {
        _state.update { current ->
            current.copy(messages = current.messages.map { if (it.id == id) transform(it) else it })
        }
    }

    private fun updateChatInList(chat: Chat) {
        _state.update { current ->
            current.copy(chats = current.chats.map { if (it.id == chat.id) chat else it })
        }
    }

    private fun cancelStreamingLocally() {
        generationJob?.cancel()
        generationJob = null
    }

    private fun nowIso(): String = java.time.Instant.now().toString()

    override fun onCleared() {
        super.onCleared()
        generationJob?.cancel()
    }
}
