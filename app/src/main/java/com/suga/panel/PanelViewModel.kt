package com.suga.panel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suga.panel.data.ChatDto
import com.suga.panel.data.ConfigDto
import com.suga.panel.data.EnabledBody
import com.suga.panel.data.HistoryDto
import com.suga.panel.data.LogLine
import com.suga.panel.data.PanelApi
import com.suga.panel.data.PanelClient
import com.suga.panel.data.ProviderBody
import com.suga.panel.data.ProviderDto
import com.suga.panel.data.SettingsStore
import com.suga.panel.data.StatusDto
import com.suga.panel.data.friendlyError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

class PanelViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SettingsStore(app)
    private var api: PanelApi? = null
    private var lastLogId = 0L

    val loggedIn = MutableStateFlow(false)
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val message = MutableStateFlow<String?>(null)

    val status = MutableStateFlow<StatusDto?>(null)
    val qr = MutableStateFlow<String?>(null)
    val chats = MutableStateFlow<List<ChatDto>>(emptyList())
    val history = MutableStateFlow<HistoryDto?>(null)
    val providers = MutableStateFlow<ProviderDto?>(null)
    val logs = MutableStateFlow<List<LogLine>>(emptyList())

    val savedUrl: String get() = store.baseUrl

    init {
        if (store.baseUrl.isNotBlank() && store.token.isNotBlank()) {
            runCatching { PanelClient.create(store.baseUrl, store.token) }
                .onSuccess {
                    api = it
                    loggedIn.value = true
                }
        }
    }

    fun clearError() { error.value = null }
    fun clearMessage() { message.value = null }

    /** Menjalankan panggilan API dan menangani error dengan seragam. */
    private fun call(block: suspend (PanelApi) -> Unit) {
        val client = api ?: return
        viewModelScope.launch {
            try {
                block(client)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = friendlyError(e)
                if (e is HttpException && e.code() == 401) logout()
            }
        }
    }

    fun connect(url: String, token: String) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                val client = PanelClient.create(url, token)
                client.status() // uji koneksi + token
                store.baseUrl = url.trim()
                store.token = token.trim()
                api = client
                loggedIn.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = friendlyError(e)
            } finally {
                busy.value = false
            }
        }
    }

    fun logout() {
        store.token = ""
        api = null
        loggedIn.value = false
        status.value = null
        qr.value = null
        chats.value = emptyList()
        history.value = null
        providers.value = null
        logs.value = emptyList()
        lastLogId = 0L
    }

    fun refreshStatus() = call { a ->
        val s = a.status()
        status.value = s
        qr.value = if (s.whatsapp.hasQr) a.qr().qr else null
    }

    fun refreshChats() = call { a -> chats.value = a.chats().chats }

    fun toggleChat(jid: String, enabled: Boolean) {
        // Perbarui tampilan lebih dulu, lalu sinkronkan ke server.
        chats.value = chats.value.map { if (it.jid == jid) it.copy(enabled = enabled) else it }
        call { a ->
            try {
                a.setEnabled(jid, EnabledBody(enabled))
            } catch (e: Exception) {
                chats.value = a.chats().chats
                throw e
            }
        }
    }

    fun openHistory(jid: String) = call { a -> history.value = a.history(jid) }
    fun closeHistory() { history.value = null }

    fun resetChat(jid: String) = call { a ->
        a.reset(jid)
        history.value = null
        chats.value = a.chats().chats
        message.value = "Riwayat direset"
    }

    fun loadProviders() = call { a -> providers.value = a.provider() }

    fun setProvider(value: String) = call { a ->
        val r = a.setProvider(ProviderBody(value))
        message.value = r.message.lineSequence().firstOrNull() ?: "Provider diganti"
        providers.value = a.provider()
        status.value = a.status()
    }

    fun saveDebounce(ms: Int) = call { a ->
        val r = a.setConfig(ConfigDto(ms))
        message.value = "Jeda disimpan: ${r.contactDebounceMs} ms (sampai bot restart)"
        status.value = a.status()
    }

    fun loadLogs() = call { a ->
        val r = a.logs(lastLogId)
        if (r.lastId < lastLogId) {
            // Bot direstart: nomor log mulai dari awal lagi.
            logs.value = emptyList()
            lastLogId = 0L
            return@call
        }
        if (r.logs.isNotEmpty()) logs.value = (logs.value + r.logs).takeLast(500)
        lastLogId = r.lastId
    }
}
