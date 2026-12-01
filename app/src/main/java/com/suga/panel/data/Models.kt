package com.suga.panel.data

data class WaState(val connection: String, val hasQr: Boolean)

data class ProviderStat(
    val id: String,
    val label: String,
    val model: String,
    val requests: Int,
    val success: Int,
    val errors: Int,
    val limitPerMinute: Int
)

data class ConfigDto(val contactDebounceMs: Int)

data class ChatsCount(val total: Int, val disabled: Int)

data class StatusDto(
    val whatsapp: WaState,
    val uptimeSec: Long,
    val activeProvider: String,
    val providers: List<ProviderStat>,
    val voiceEnabled: Boolean,
    val config: ConfigDto,
    val chats: ChatsCount
)

data class QrDto(val connection: String, val qr: String?)

data class ChatDto(
    val jid: String,
    val name: String?,
    val isGroup: Boolean,
    val lastActive: Long,
    val messages: Int,
    val enabled: Boolean
)

data class ChatsDto(val chats: List<ChatDto>)

data class HistoryEntry(
    val role: String,
    val speaker: String?,
    val content: String,
    val kind: String?
)

data class HistoryDto(val jid: String, val history: List<HistoryEntry>)

data class EnabledBody(val enabled: Boolean)
data class EnabledDto(val jid: String, val enabled: Boolean)
data class ResetDto(val jid: String, val reset: Boolean)

data class ProviderInfo(val id: String, val label: String, val model: String)
data class ProviderDto(val active: String, val providers: List<ProviderInfo>)
data class ProviderBody(val value: String)
data class ProviderSetDto(val message: String, val active: String)

data class LogLine(val id: Long, val time: Long, val level: String, val text: String)
data class LogsDto(val logs: List<LogLine>, val lastId: Long)
