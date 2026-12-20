package com.sunjinoo.twoway

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// نفس مشروع سوبابيز اللي الموقع بيستخدمه، ونفس الدوال بالظبط.
// المفتاح ده عام (publishable) ومش سر: الجداول نفسها مقفولة، وكل حاجة
// بتعدي من دوال بتتحقق من توكن المقعد.
const val SB_URL = "https://mikkkljrladodmxgpwpk.supabase.co"
const val SB_KEY = "sb_publishable_9xYH62K2qxrOFsE88iRfAQ_I9xT2AdA"

object Api {
    fun rpc(fn: String, body: JSONObject): JSONObject {
        val conn = URL("$SB_URL/rest/v1/rpc/$fn").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.setRequestProperty("apikey", SB_KEY)
            conn.setRequestProperty("Authorization", "Bearer $SB_KEY")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw RuntimeException("HTTP $code: $text")
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }
}

data class Msg(
    val id: String,
    val seat: Int,
    val body: String?,
    val kind: String,
    val sticker: String?,
    val replyTo: String?,
    val pinnedAt: String?,
    val editedAt: String?,
    val deletedAt: String?,
    val createdAt: String
)

data class React(val messageId: String, val seat: Int, val emoji: String)

data class RoomInfo(
    val code: String,
    val seat1: String?,
    val seat2: String?,
    val accent: String
)

private fun JSONObject.strOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).ifBlank { null }

private fun parseMsg(o: JSONObject) = Msg(
    id = o.optString("id"),
    seat = o.optInt("seat", 1),
    body = o.strOrNull("body"),
    kind = o.optString("kind", "text"),
    sticker = o.strOrNull("sticker"),
    replyTo = o.strOrNull("reply_to"),
    pinnedAt = o.strOrNull("pinned_at"),
    editedAt = o.strOrNull("edited_at"),
    deletedAt = o.strOrNull("deleted_at"),
    createdAt = o.optString("created_at")
)

class ChatController(private val prefs: SharedPreferences) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    var seat by mutableStateOf(prefs.getInt("seat", 0))
        private set
    var code by mutableStateOf(prefs.getString("code", "") ?: "")
        private set
    var roomId by mutableStateOf(prefs.getString("roomId", "") ?: "")
        private set
    var token by mutableStateOf(prefs.getString("token", "") ?: "")
        private set

    var room by mutableStateOf<RoomInfo?>(null)
        private set
    var messages by mutableStateOf<List<Msg>>(emptyList())
        private set
    var reactions by mutableStateOf<List<React>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set

    val loggedIn: Boolean get() = roomId.isNotBlank() && token.isNotBlank()

    fun myName(): String? = when (seat) {
        1 -> room?.seat1
        2 -> room?.seat2
        else -> null
    }

    fun peerName(): String? = when (seat) {
        1 -> room?.seat2
        2 -> room?.seat1
        else -> null
    }

    fun nameOf(s: Int): String = when (s) {
        1 -> room?.seat1 ?: "المستخدم الأول"
        2 -> room?.seat2 ?: "المستخدم التاني"
        else -> ""
    }

    private fun save(id: String, codeStr: String, seatNo: Int, tok: String) {
        roomId = id; code = codeStr; seat = seatNo; token = tok
        prefs.edit().putString("roomId", id).putString("code", codeStr)
            .putInt("seat", seatNo).putString("token", tok).apply()
    }

    fun refresh() {
        if (!loggedIn) return
        scope.launch {
            try {
                val out = withContext(Dispatchers.IO) {
                    Api.rpc("twoway_state", JSONObject().put("p_room", roomId).put("p_token", token))
                }
                if (out.has("error")) {
                    if (out.optString("error") == "denied") {
                        logout()
                        error = "المقعد ده مش بتاع الجهاز ده."
                    }
                    return@launch
                }
                seat = out.optInt("seat", seat)
                val r = out.optJSONObject("room")
                if (r != null) {
                    room = RoomInfo(
                        code = r.optString("code"),
                        seat1 = r.strOrNull("seat1_name"),
                        seat2 = r.strOrNull("seat2_name"),
                        accent = r.optJSONObject("theme")?.optString("accent") ?: "violet"
                    )
                }
                val msgs = out.optJSONArray("messages") ?: JSONArray()
                val list = ArrayList<Msg>(msgs.length())
                for (i in 0 until msgs.length()) list.add(parseMsg(msgs.getJSONObject(i)))
                messages = list
                val rs = out.optJSONArray("reactions") ?: JSONArray()
                val rl = ArrayList<React>(rs.length())
                for (i in 0 until rs.length()) {
                    val o = rs.getJSONObject(i)
                    rl.add(React(o.optString("message_id"), o.optInt("seat"), o.optString("emoji")))
                }
                reactions = rl
                error = null
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    fun create(name: String, onDone: (String?) -> Unit) {
        busy = true
        scope.launch {
            try {
                val out = withContext(Dispatchers.IO) {
                    Api.rpc("twoway_create_room", JSONObject().put("p_name", name))
                }
                if (out.has("error")) {
                    onDone("مش قادر أبدأ محادثة دلوقتي.")
                } else {
                    save(out.optString("room_id"), out.optString("code"), out.optInt("seat", 1), out.optString("token"))
                    refresh()
                    onDone(null)
                }
            } catch (e: Exception) {
                onDone("حصل خطأ في الاتصال: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    fun join(codeIn: String, name: String, onDone: (String?) -> Unit) {
        busy = true
        scope.launch {
            try {
                val out = withContext(Dispatchers.IO) {
                    Api.rpc("twoway_join_room", JSONObject().put("p_code", codeIn).put("p_name", name))
                }
                when (out.optString("error")) {
                    "full" -> onDone("المحادثة كاملة — مفيش مكان تالت.")
                    "notfound" -> onDone("الكود غلط.")
                    "name" -> onDone("اكتب اسمك.")
                    "" -> {
                        save(out.optString("room_id"), out.optString("code"), out.optInt("seat", 2), out.optString("token"))
                        refresh()
                        onDone(null)
                    }
                    else -> onDone("مش قادر أدخل.")
                }
            } catch (e: Exception) {
                onDone("حصل خطأ في الاتصال: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    fun recover(codeIn: String, rec: String, onDone: (String?) -> Unit) {
        busy = true
        scope.launch {
            try {
                val out = withContext(Dispatchers.IO) {
                    Api.rpc("twoway_recover", JSONObject().put("p_code", codeIn).put("p_recovery", rec))
                }
                if (out.has("error")) {
                    onDone(if (out.optString("error") == "badcode") "كود الاسترجاع غلط." else "مش قادر أسترجع المقعد.")
                } else {
                    save(out.optString("room_id"), out.optString("code"), out.optInt("seat"), out.optString("token"))
                    refresh()
                    onDone(null)
                }
            } catch (e: Exception) {
                onDone("حصل خطأ في الاتصال: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    private fun action(fn: String, body: JSONObject) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { Api.rpc(fn, body) }
                refresh()
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    fun send(text: String, replyTo: String?) {
        if (text.isBlank()) return
        action("twoway_send", JSONObject()
            .put("p_room", roomId).put("p_token", token)
            .put("p_body", text.take(4000)).put("p_kind", "text")
            .put("p_reply_to", replyTo))
    }

    fun sendSticker(sticker: String, replyTo: String?) {
        action("twoway_send", JSONObject()
            .put("p_room", roomId).put("p_token", token)
            .put("p_kind", "sticker").put("p_sticker", sticker)
            .put("p_reply_to", replyTo))
    }

    fun edit(id: String, body: String) {
        action("twoway_edit", JSONObject()
            .put("p_room", roomId).put("p_token", token)
            .put("p_id", id).put("p_body", body))
    }

    fun delete(id: String) {
        action("twoway_delete", JSONObject().put("p_room", roomId).put("p_token", token).put("p_id", id))
    }

    fun pin(id: String, on: Boolean) {
        action("twoway_pin", JSONObject()
            .put("p_room", roomId).put("p_token", token).put("p_id", id).put("p_on", on))
    }

    fun react(id: String, emoji: String, on: Boolean) {
        action("twoway_react", JSONObject()
            .put("p_room", roomId).put("p_token", token)
            .put("p_id", id).put("p_emoji", emoji).put("p_on", on))
    }

    fun setTheme(accent: String) {
        val theme = JSONObject().put("accent", accent).put("shape", "soft")
        action("twoway_set_theme", JSONObject()
            .put("p_room", roomId).put("p_token", token).put("p_theme", theme))
    }

    fun setName(name: String) {
        action("twoway_set_name", JSONObject()
            .put("p_room", roomId).put("p_token", token).put("p_name", name))
    }

    fun recoveryCode(onDone: (String?) -> Unit) {
        scope.launch {
            try {
                val out = withContext(Dispatchers.IO) {
                    Api.rpc("twoway_recovery_code", JSONObject().put("p_room", roomId).put("p_token", token))
                }
                onDone(out.strOrNull("recovery"))
            } catch (e: Exception) {
                onDone(null)
            }
        }
    }

    fun logout() {
        roomId = ""; token = ""; seat = 0; code = ""
        room = null; messages = emptyList(); reactions = emptyList()
        prefs.edit().clear().apply()
    }
}
