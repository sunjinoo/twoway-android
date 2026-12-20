package com.sunjinoo.twoway

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val Bg = Color(0xFF0A0A11)
val Panel = Color(0xFF14141F)
val Panel2 = Color(0xFF1D1D2B)
val Ink = Color(0xFFECEAF6)
val Muted = Color(0xFF9A97B4)
val Accent = Color(0xFF7C5CFF)
val Accent2 = Color(0xFF3AA0FF)
val Danger = Color(0xFFFF6B6B)

val EMOJIS = listOf(
    "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🙂", "😉", "😊", "😍",
    "🥰", "😘", "😎", "🤩", "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁",
    "😣", "😖", "😫", "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤬", "🤯",
    "😳", "🥵", "🥶", "😱", "😨", "😰", "😌", "🤗", "🤔", "🤭", "🤫", "🤥",
    "😐", "😑", "😬", "🙄", "😯", "😦", "😧", "😮", "😲", "🥱", "😴", "🤤",
    "😪", "😵", "🤐", "🥴", "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "❤️", "🧡",
    "💛", "💚", "💙", "💜", "🖤", "🤍", "💔", "💕", "👍", "👎", "👏", "🙏",
    "💪", "🔥", "✨", "🎉", "😇", "🤝", "👌", "🫡"
)

val STICKERS = listOf("😍", "😂", "🥳", "❤️", "🔥", "😭", "🤯", "😴", "💪", "🙏", "👌", "🤝", "🌙", "☕", "🍀", "🎯")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctrl = ChatController(getSharedPreferences("twoway", MODE_PRIVATE))
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = Accent,
                        background = Bg,
                        surface = Panel,
                        onSurface = Ink,
                        onBackground = Ink
                    )
                ) {
                    Surface(color = Bg, modifier = Modifier.fillMaxSize()) {
                        Root(ctrl)
                    }
                }
            }
        }
    }
}

@Composable
fun Root(c: ChatController) {
    LaunchedEffect(Unit) {
        while (true) {
            if (c.loggedIn) c.refresh()
            delay(2000)
        }
    }
    if (!c.loggedIn) Welcome(c) else ChatScreen(c)
}

// ------------------------------------------------------------------ البداية
@Composable
fun Welcome(c: ChatController) {
    var pick by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var codeIn by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var showRecover by remember { mutableStateOf(false) }
    var rec by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp)
            .systemBarsPadding(),
        verticalArrangement = Arrangement.Center
    ) {
        Text("دردشة", color = Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("دردشة بين اتنين بس", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "مفيش طرف تالت. اختار انت مين، واكتب اسمك، وبعد كده التطبيق يفتكرك لوحده.",
            color = Muted, fontSize = 14.sp, lineHeight = 22.sp
        )
        Spacer(Modifier.height(20.dp))

        SeatCard(1, pick == 1, "المستخدم الأول", "أنت اللي بتبدأ المحادثة") { pick = 1 }
        Spacer(Modifier.height(10.dp))
        SeatCard(2, pick == 2, "المستخدم التاني", "هتدخل على محادثة موجودة") { pick = 2 }

        Spacer(Modifier.height(18.dp))
        FieldLabel("اسمك")
        OutlinedField(name, { name = it }, "اكتب اسمك")

        if (pick == 2) {
            Spacer(Modifier.height(12.dp))
            FieldLabel("كود المحادثة")
            OutlinedField(codeIn, { codeIn = it.uppercase() }, "مثال: K7M2QX")
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                err = null
                if (pick == 0) { err = "اختار انت المستخدم الأول ولا التاني."; return@Button }
                if (name.isBlank()) { err = "اكتب اسمك الأول."; return@Button }
                if (pick == 1) {
                    c.create(name.trim()) { e -> err = e }
                } else {
                    if (codeIn.isBlank()) { err = "اكتب كود المحادثة."; return@Button }
                    c.join(codeIn.trim(), name.trim()) { e -> err = e }
                }
            },
            enabled = !c.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(15.dp)
        ) { Text("يلا", fontSize = 16.sp, fontWeight = FontWeight.Bold) }

        err?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = Danger, fontSize = 13.sp)
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "ضيّعت جهازك؟ كود الاسترجاع اللي ظهر لك أول مرة بيرجّعك لنفس المقعد.",
            color = Muted, fontSize = 12.sp, lineHeight = 18.sp
        )
        Text(
            "عندك كود استرجاع؟",
            color = Accent2, fontSize = 13.sp,
            modifier = Modifier.clickable { showRecover = !showRecover }.padding(vertical = 10.dp)
        )
        if (showRecover) {
            OutlinedField(rec, { rec = it.uppercase() }, "XXXX-XXXX-XXXX")
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    err = null
                    if (rec.isBlank()) { err = "اكتب كود الاسترجاع."; return@OutlinedButton }
                    c.recover(codeIn.trim(), rec.trim()) { e -> err = e }
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("استرجع المقعد") }
            Spacer(Modifier.height(6.dp))
            Text("لو بتسترجع، اكتب كود المحادثة فوق الأول.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun SeatCard(seat: Int, selected: Boolean, title: String, sub: String, onClick: () -> Unit) {
    Surface(
        color = if (selected) Accent.copy(alpha = 0.18f) else Panel,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(Accent.copy(alpha = 0.22f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(if (seat == 1) "١" else "٢", color = Ink, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(sub, color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun FieldLabel(t: String) {
    Text(t, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
fun OutlinedField(value: String, onChange: (String) -> Unit, hint: String) {
    Surface(color = Color(0xFF08080E), shape = RoundedCornerShape(14.dp)) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {
            if (value.isEmpty()) Text(hint, color = Muted.copy(alpha = 0.7f), fontSize = 15.sp)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 15.sp),
                cursorBrush = SolidColor(Accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ------------------------------------------------------------------ الشات
@Composable
fun ChatScreen(c: ChatController) {
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<Msg?>(null) }
    var editing by remember { mutableStateOf<Msg?>(null) }
    var showEmojiFor by remember { mutableStateOf<String?>(null) }
    var showStickers by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(c.messages.size) {
        if (c.messages.isNotEmpty()) listState.animateScrollToItem(0)
    }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {

        // الهيدر
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(Accent, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text((c.peerName() ?: "؟").take(2), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(c.peerName() ?: "الطرف التاني", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (c.peerName() == null) "لسه محدش دخل" else "في المحادثة",
                    color = Muted, fontSize = 12.sp
                )
            }
            TextButton(onClick = { showSearch = true }) { Text("🔎", fontSize = 18.sp) }
            Box {
                TextButton(onClick = { showMenu = true }) { Text("⋮", fontSize = 20.sp, color = Muted) }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("كود المحادثة: ${c.code}") }, onClick = {
                        showMenu = false
                        clipboard.setText(AnnotatedString(c.code))
                        toast = "اتنسخ"
                    })
                    DropdownMenuItem(text = { Text("كود الاسترجاع") }, onClick = {
                        showMenu = false
                        c.recoveryCode { r -> toast = r ?: "مش قادر أجيبه" }
                    })
                    DropdownMenuItem(text = { Text("غيّر اسمك") }, onClick = {
                        showMenu = false; showRename = true
                    })
                    DropdownMenuItem(text = { Text("خروج من المحادثة") }, onClick = {
                        showMenu = false; c.logout()
                    })
                }
            }
        }

        // المثبّت
        val pinned = c.messages.filter { it.pinnedAt != null && it.deletedAt == null }
        if (pinned.isNotEmpty()) {
            Surface(color = Accent.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("📌", fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${c.nameOf(pinned.last().seat)}: ${pinned.last().body ?: pinned.last().sticker ?: ""}",
                        color = Ink, fontSize = 13.sp, maxLines = 1
                    )
                }
            }
        }

        Divider(color = Color(0xFF23233A))

        // الرسايل
        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            items(c.messages.asReversed(), key = { it.id }) { m ->
                MessageRow(
                    m = m,
                    c = c,
                    onReply = { replyTo = m },
                    onEdit = { editing = m },
                    onDelete = { c.delete(m.id) },
                    onPin = { c.pin(m.id, m.pinnedAt == null) },
                    onReact = { emoji -> showEmojiFor = m.id },
                    onCopy = {
                        clipboard.setText(AnnotatedString(m.body ?: m.sticker ?: ""))
                        toast = "اتنسخ"
                    }
                )
            }
        }

        // شريط الرد
        replyTo?.let { r ->
            Surface(color = Panel2, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(3.dp).height(30.dp).background(Accent, RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.nameOf(r.seat), color = Accent2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(r.body ?: r.sticker ?: "", color = Muted, fontSize = 12.sp, maxLines = 1)
                    }
                    Text("✕", color = Muted, modifier = Modifier.clickable { replyTo = null }.padding(6.dp))
                }
            }
        }

        // الكتابة
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                "😀", fontSize = 24.sp,
                modifier = Modifier.clickable { showStickers = true }.padding(8.dp)
            )
            Surface(color = Color(0xFF08080E), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                Box(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                    if (draft.isEmpty()) Text("اكتب رسالة…", color = Muted.copy(alpha = 0.7f), fontSize = 15.sp)
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it.take(4000) },
                        textStyle = TextStyle(color = Ink, fontSize = 15.sp),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val t = draft.trim()
                    if (t.isNotEmpty()) {
                        c.send(t, replyTo?.id)
                        draft = ""
                        replyTo = null
                    }
                },
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
            ) { Text("إرسال", fontSize = 14.sp) }
        }
    }

    // حوارات
    showEmojiFor?.let { id ->
        Dialog(onDismissRequest = { showEmojiFor = null }) {
            Surface(color = Panel2, shape = RoundedCornerShape(20.dp)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    modifier = Modifier.padding(12.dp).heightIn(max = 380.dp)
                ) {
                    gridItems(EMOJIS) { e ->
                        Text(
                            e, fontSize = 26.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(8.dp).clickable {
                                val mine = c.reactions.any { it.messageId == id && it.seat == c.seat && it.emoji == e }
                                c.react(id, e, !mine)
                                showEmojiFor = null
                            }
                        )
                    }
                }
            }
        }
    }

    if (showStickers) {
        Dialog(onDismissRequest = { showStickers = false }) {
            Surface(color = Panel2, shape = RoundedCornerShape(20.dp)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.padding(12.dp).heightIn(max = 380.dp)
                ) {
                    gridItems(STICKERS) { s ->
                        Text(
                            s, fontSize = 44.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp).clickable {
                                c.sendSticker(s, replyTo?.id)
                                replyTo = null
                                showStickers = false
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSearch) {
        var q by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showSearch = false }) {
            Surface(color = Panel2, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    OutlinedField(q, { q = it }, "دوّر في الرسايل…")
                    Spacer(Modifier.height(10.dp))
                    val hits = c.messages.filter {
                        it.deletedAt == null && it.kind != "sticker" &&
                            (it.body ?: "").contains(q, ignoreCase = true)
                    }.reversed()
                    if (q.isBlank()) {
                        Text("اكتب كلمة وهتلاقيها في كل الرسايل.", color = Muted, fontSize = 13.sp)
                    } else if (hits.isEmpty()) {
                        Text("مفيش نتايج.", color = Muted, fontSize = 13.sp)
                    } else {
                        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                            hits.take(40).forEach { m ->
                                Column(
                                    Modifier.fillMaxWidth()
                                        .clickable { showSearch = false }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(c.nameOf(m.seat), color = Accent2, fontSize = 11.sp)
                                    Text(m.body ?: "", color = Ink, fontSize = 14.sp, maxLines = 3)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRename) {
        var n by remember { mutableStateOf(c.myName() ?: "") }
        Dialog(onDismissRequest = { showRename = false }) {
            Surface(color = Panel2, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("اسمك", color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    OutlinedField(n, { n = it }, "اسمك")
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { if (n.isNotBlank()) { c.setName(n.trim()); showRename = false } },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ") }
                }
            }
        }
    }

    editing?.let { m ->
        var body by remember(m.id) { mutableStateOf(m.body ?: "") }
        Dialog(onDismissRequest = { editing = null }) {
            Surface(color = Panel2, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("تعديل الرسالة", color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    OutlinedField(body, { body = it }, "")
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Button(
                            onClick = {
                                if (body.isNotBlank()) { c.edit(m.id, body.trim()); editing = null }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("حفظ") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { editing = null }, modifier = Modifier.weight(1f)) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        }
    }

    toast?.let {
        LaunchedEffect(it) {
            delay(1800)
            toast = null
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Surface(color = Panel2, shape = RoundedCornerShape(14.dp), modifier = Modifier.padding(24.dp)) {
                Text(it, color = Ink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
fun MessageRow(
    m: Msg,
    c: ChatController,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit,
    onReact: (String) -> Unit,
    onCopy: () -> Unit
) {
    val mine = m.seat == c.seat
    var menu by remember { mutableStateOf(false) }
    val reacts = c.reactions.filter { it.messageId == m.id }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End
    ) {
        Box {
            Surface(
                color = if (mine) Color(0xFF2A2350) else Panel2,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .pointerInput(m.id) { detectTapGestures(onLongPress = { menu = true }) }
            ) {
                Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                    Text(c.nameOf(m.seat), color = Accent2, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                    if (m.deletedAt != null) {
                        Text("تم حذف هذه الرسالة", color = Muted, fontSize = 14.sp)
                    } else {
                        m.replyTo?.let { rid ->
                            val parent = c.messages.firstOrNull { it.id == rid }
                            if (parent != null) {
                                Surface(color = Color(0x22FFFFFF), shape = RoundedCornerShape(8.dp)) {
                                    Column(Modifier.padding(6.dp)) {
                                        Text(c.nameOf(parent.seat), color = Accent2, fontSize = 10.sp)
                                        Text(
                                            if (parent.deletedAt != null) "رسالة محذوفة" else (parent.body ?: parent.sticker ?: ""),
                                            color = Muted, fontSize = 11.sp, maxLines = 1
                                        )
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                            }
                        }
                        if (m.kind == "sticker") {
                            Text(m.sticker ?: "🙂", fontSize = 46.sp)
                        } else {
                            Text(m.body ?: "", color = Ink, fontSize = 15.sp, lineHeight = 23.sp)
                            if (m.editedAt != null) {
                                Text("معدّلة", color = Muted, fontSize = 10.sp)
                            }
                        }
                    }

                    Text(fmtTime(m.createdAt) + if (m.pinnedAt != null) "  📌" else "", color = Muted, fontSize = 10.sp)

                    if (reacts.isNotEmpty()) {
                        Row(Modifier.padding(top = 5.dp)) {
                            reacts.groupBy { it.emoji }.forEach { (emo, list) ->
                                Surface(
                                    color = if (list.any { it.seat == c.seat }) Accent.copy(alpha = 0.3f) else Color(0x22FFFFFF),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.padding(end = 4.dp).clickable {
                                        val mineReact = list.any { it.seat == c.seat }
                                        c.react(m.id, emo, !mineReact)
                                    }
                                ) {
                                    Text(
                                        "$emo ${list.size}",
                                        color = Ink, fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (m.deletedAt == null) {
                    DropdownMenuItem(text = { Text("رد") }, onClick = { menu = false; onReply() })
                    DropdownMenuItem(text = { Text("تفاعل") }, onClick = { menu = false; onReact("") })
                    DropdownMenuItem(
                        text = { Text(if (m.pinnedAt == null) "تثبيت" else "إلغاء التثبيت") },
                        onClick = { menu = false; onPin() })
                    DropdownMenuItem(text = { Text("نسخ النص") }, onClick = { menu = false; onCopy() })
                    if (m.seat == c.seat && m.kind == "text") {
                        DropdownMenuItem(text = { Text("تعديل") }, onClick = { menu = false; onEdit() })
                    }
                    if (m.seat == c.seat) {
                        DropdownMenuItem(text = { Text("حذف") }, onClick = { menu = false; onDelete() })
                    }
                }
            }
        }
    }
}

fun fmtTime(iso: String): String = try {
    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    val clean = iso.substringBefore('.').substringBefore('+')
    val d: Date = parser.parse(clean) ?: Date()
    SimpleDateFormat("h:mm a", Locale("ar", "EG")).format(d)
} catch (e: Exception) {
    ""
}
