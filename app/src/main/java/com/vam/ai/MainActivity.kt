package com.vam.ai

import android.os.Bundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.text.TextStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VAMApp() }
    }
}

data class ChatMessage(val text: String, val isUser: Boolean)

private val Cream = Color(0xFFF3EFE5)
private val Navy = Color(0xFF172536)
private val Blue = Color(0xFF3979B9)
private val LocalAccent = staticCompositionLocalOf { Blue }
private val DarkBg = Color(0xFF101820)
private val DarkSurface = Color(0xFF1B2936)


data class RemoteConfig(
    val lightBackground: Color,
    val lightSurface: Color,
    val lightText: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkText: Color,
    val accent: Color
)

private suspend fun loadRemoteConfig(): RemoteConfig? =
    withContext(Dispatchers.IO) {
        try {
            val connection = URL("http://127.0.0.1:8000/api/config")
                .openConnection() as HttpURLConnection
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.requestMethod = "GET"
            try {
                val json = JSONObject(
                    connection.inputStream.bufferedReader().use { it.readText() }
                )
                val theme = json.getJSONObject("theme")
                val light = theme.getJSONObject("light")
                val dark = theme.getJSONObject("dark")
                fun color(value: String) =
                    Color(android.graphics.Color.parseColor(value))
                RemoteConfig(
                    color(light.getString("background")),
                    color(light.getString("surface")),
                    color(light.getString("text")),
                    color(dark.getString("background")),
                    color(dark.getString("surface")),
                    color(dark.getString("text")),
                    color(light.getString("accent"))
                )
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            android.util.Log.e("VAM-AI", "Remote config failed", e)
            null
        }
    }


private suspend fun sendChatMessage(message: String): String =
    withContext(Dispatchers.IO) {
        val connection = URL("http://127.0.0.1:8000/api/chat")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 120000
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        try {
            val body = JSONObject().put("message", message).toString()
            connection.outputStream.use {
                it.write(body.toByteArray(Charsets.UTF_8))
            }
            val success = connection.responseCode in 200..299
            val stream = if (success) connection.inputStream else connection.errorStream
            val result = stream.bufferedReader().use { it.readText() }
            val json = JSONObject(result)
            if (success) {
                json.getString("reply")
            } else {
                throw Exception(json.optString("detail", "حدث خطأ في السيرفر"))
            }
        } finally {
            connection.disconnect()
        }
    }

@Composable

data class VAMTool(
    val id: Int,
    val name: String,
    val description: String,
    val type: String,
    val enabled: Boolean
)

private suspend fun loadTools(): List<VAMTool> = withContext(Dispatchers.IO) {
    val connection = URL("http://127.0.0.1:8000/api/tools")
        .openConnection() as HttpURLConnection
    connection.connectTimeout = 10000
    connection.readTimeout = 10000
    try {
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val array = org.json.JSONArray(response)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            VAMTool(
                item.getInt("id"),
                item.optString("name"),
                item.optString("description"),
                item.optString("tool_type"),
                item.optBoolean("enabled")
            )
        }
    } finally {
        connection.disconnect()
    }
}

private suspend fun changeToolState(id: Int, enabled: Boolean) =
    withContext(Dispatchers.IO) {
        val connection = URL("http://127.0.0.1:8000/api/tools/$id")
            .openConnection() as HttpURLConnection
        connection.requestMethod = "PATCH"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        try {
            connection.outputStream.use {
                it.write(JSONObject().put("enabled", enabled).toString().toByteArray())
            }
            if (connection.responseCode !in 200..299) {
                throw Exception("فشل تحديث حالة الأداة")
            }
        } finally {
            connection.disconnect()
        }
    }

private suspend fun removeTool(id: Int) = withContext(Dispatchers.IO) {
    val connection = URL("http://127.0.0.1:8000/api/tools/$id")
        .openConnection() as HttpURLConnection
    connection.requestMethod = "DELETE"
    try {
        if (connection.responseCode !in 200..299) {
            throw Exception("فشل حذف الأداة")
        }
    } finally {
        connection.disconnect()
    }
}

fun VAMApp() {
    var darkMode by remember { mutableStateOf(false) }
    var remoteConfig by remember { mutableStateOf<RemoteConfig?>(null) }
    LaunchedEffect(Unit) { remoteConfig = loadRemoteConfig() }
    var screen by remember { mutableStateOf("الرئيسية") }
    var message by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val messages = remember {
        mutableStateListOf(
            ChatMessage("أهلاً بك في VAM AI. كيف يمكنني مساعدتك؟", false)
        )
    }

    val bg = if (darkMode) remoteConfig?.darkBackground ?: DarkBg else remoteConfig?.lightBackground ?: Cream
    val surface = if (darkMode) remoteConfig?.darkSurface ?: DarkSurface else remoteConfig?.lightSurface ?: Color.White
    val textColor = if (darkMode) remoteConfig?.darkText ?: Color(0xFFF3EFE5) else remoteConfig?.lightText ?: Navy
    val accent = remoteConfig?.accent ?: Blue
    val muted = if (darkMode) Color(0xFF9BAAB8) else Color(0xFF78818A)

    MaterialTheme {
        CompositionLocalProvider(LocalAccent provides accent) {
        Column(
            Modifier
                .fillMaxSize()
                .background(bg)
                .statusBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VAMLogo()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("VAM AI", color = textColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Intelligence, simplified.", color = muted, fontSize = 11.sp)
                }
                Surface(
                    shape = CircleShape,
                    color = surface,
                    modifier = Modifier.size(42.dp).clickable { darkMode = !darkMode }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (darkMode) "☀" else "☾", color = textColor, fontSize = 21.sp)
                    }
                }
            }

            AnimatedContent(
                targetState = screen,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    fadeIn(tween(220)) + slideInHorizontally { it / 12 } togetherWith
                    fadeOut(tween(150)) + slideOutHorizontally { -it / 12 }
                },
                label = "screen"
            ) { page ->
                when (page) {
                    "الرئيسية" -> HomeScreen(surface, textColor, muted, darkMode) {
                        screen = "المحادثة"
                    }
                    "المحادثة" -> ChatScreen(
                        surface, textColor, muted, messages, message,
                        onMessageChange = { message = it },
                        sending = sending,
                        onSend = {
                            val outgoing = message.trim()
                            if (outgoing.isNotEmpty() && !sending) {
                                messages.add(ChatMessage(outgoing, true))
                                message = ""
                                sending = true
                                scope.launch {
                                    try {
                                        val reply = sendChatMessage(outgoing)
                                        messages.add(ChatMessage(reply, false))
                                    } catch (e: Exception) {
                                        messages.add(ChatMessage("تعذر الاتصال: ${e.message ?: "خطأ غير معروف"}", false))
                                    } finally {
                                        sending = false
                                    }
                                }
                            }
                        }
                    )
                    "المهام" -> TasksScreen(surface, textColor, muted)
                    "الملفات" -> FilesScreen(surface, textColor, muted)
                    "الأدوات" -> ToolStoreScreen(surface, textColor, muted)
                    else -> SettingsScreen(surface, textColor, muted, darkMode) {
                        darkMode = !darkMode
                    }
                }
            }

            NavigationBar(
                containerColor = surface,
                contentColor = textColor,
                tonalElevation = 8.dp
            ) {
                val tabs = listOf(
                    Triple("الرئيسية", "⌂", "home"),
                    Triple("المحادثة", "✦", "chat"),
                    Triple("المهام", "▤", "tasks"),
                    Triple("الملفات", "▧", "files"),
                    Triple("الأدوات", "⚒", "tools"),
                    Triple("الإعدادات", "⚙", "settings")
                )
                tabs.forEach { (name, symbol, key) ->
                    NavigationBarItem(
                        selected = screen == name,
                        onClick = { screen = name },
                        icon = { Text(symbol, fontSize = 20.sp) },
                        label = { Text(name, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = LocalAccent.current,
                            selectedTextColor = LocalAccent.current,
                            indicatorColor = LocalAccent.current.copy(alpha = 0.13f),
                            unselectedIconColor = muted,
                            unselectedTextColor = muted
                        )
                    )
                }
            }
        }
        }
    }
}

@Composable
fun VAMLogo() {
    val accent = LocalAccent.current
    val rotation by animateFloatAsState(
        targetValue = 360f,
        animationSpec = tween(1100, easing = FastOutSlowInEasing),
        label = "logo"
    )
    Canvas(Modifier.size(46.dp).rotate(rotation)) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension * 0.43f
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val end = androidx.compose.ui.geometry.Offset(
                center.x + kotlin.math.cos(angle).toFloat() * radius,
                center.y + kotlin.math.sin(angle).toFloat() * radius
            )
            drawLine(
                color = if (i % 3 == 0) accent else Navy,
                start = center,
                end = end,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        drawCircle(Navy, radius = 5.dp.toPx(), center = center)
    }
}

@Composable
fun HomeScreen(
    surface: Color,
    textColor: Color,
    muted: Color,
    darkMode: Boolean,
    onStart: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("مساء الخير 👋", color = muted, fontSize = 14.sp)
        Text("إيه اللي نقدر ننجزه؟", color = textColor, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(22.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (darkMode) Color(0xFF243D54) else Navy,
            modifier = Modifier.fillMaxWidth().clickable { onStart() }
        ) {
            Column(Modifier.padding(22.dp)) {
                Text("VAM AI ASSISTANT", color = Color(0xFF9DC8EF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("حوّل أفكارك إلى مهام منجزة.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("ابدأ محادثة جديدة مع مساعدك الذكي.", color = Color(0xFFD2DCE5), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                Surface(color = LocalAccent.current, shape = RoundedCornerShape(12.dp)) {
                    Text("ابدأ الآن  →", color = Color.White, modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Text("نظرة عامة", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("المهام", "0", "إجمالي المهام", surface, textColor, muted, Modifier.weight(1f))
            StatCard("المكتملة", "0", "مهام منجزة", surface, textColor, muted, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("الملفات", "0", "ملفات مرفوعة", surface, textColor, muted, Modifier.weight(1f))
            StatCard("الردود", "0", "ردود مستلمة", surface, textColor, muted, Modifier.weight(1f))
        }

        Spacer(Modifier.height(26.dp))
        Text("ابدأ بشيء جديد", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        ActionRow("✦", "محادثة جديدة", "ابدأ مهمة مع VAM AI", surface, textColor, muted, onStart)
        Spacer(Modifier.height(10.dp))
        ActionRow("▧", "إدارة الملفات", "ملفات PDF والمرفقات", surface, textColor, muted) {}
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    surface: Color,
    textColor: Color,
    muted: Color,
    modifier: Modifier
) {
    Surface(modifier = modifier, color = surface, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = muted, fontSize = 12.sp)
            Spacer(Modifier.height(7.dp))
            Text(value, color = textColor, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun ActionRow(
    icon: String,
    title: String,
    subtitle: String,
    surface: Color,
    textColor: Color,
    muted: Color,
    onClick: () -> Unit
) {
    Surface(
        color = surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = LocalAccent.current, fontSize = 23.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = textColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = muted, fontSize = 11.sp)
            }
            Text("›", color = muted, fontSize = 25.sp)
        }
    }
}

@Composable
fun ChatScreen(
    surface: Color,
    textColor: Color,
    muted: Color,
    messages: List<ChatMessage>,
    message: String,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit,
    sending: Boolean
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("المحادثة", color = textColor, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("مساحة العمل مع VAM AI", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { item ->

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (item.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (item.isUser) LocalAccent.current else surface,
                        shape = RoundedCornerShape(
                            topStart = 17.dp, topEnd = 17.dp,
                            bottomStart = if (item.isUser) 17.dp else 4.dp,
                            bottomEnd = if (item.isUser) 4.dp else 17.dp
                        ),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            item.text.replace("**", "").replace(Regex("\\n{3,}"), "\n\n"),
                            color = if (item.isUser) Color.White else textColor,
                            modifier = Modifier.padding(15.dp),
                            fontSize = 14.sp
                        )
                    }
                }
            }
            if (sending) {
                item {
                    Text("VAM AI بيفكر...", color = muted, fontSize = 13.sp)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(surface, RoundedCornerShape(20.dp)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = message,
                onValueChange = onMessageChange,
                modifier = Modifier.weight(1f).padding(10.dp),
                textStyle = TextStyle(color = textColor, fontSize = 14.sp),
                decorationBox = { inner ->
                    if (message.isEmpty()) Text("اكتب مهمتك هنا...", color = muted, fontSize = 14.sp)
                    inner()
                }
            )
            Button(
                onClick = onSend,
                enabled = !sending,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LocalAccent.current),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) { Text("إرسال") }
        }
    }
}

@Composable
fun TasksScreen(surface: Color, textColor: Color, muted: Color) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("المهام", color = textColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("تابع تقدم أعمالك", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))
        EmptyState("▤", "لا توجد مهام حتى الآن", "المهام التي تبدأها ستظهر هنا.", surface, textColor, muted)
    }
}


private suspend fun createTool(name: String, baseUrl: String) =
    withContext(Dispatchers.IO) {
        val connection = URL("http://127.0.0.1:8000/api/tools")
            .openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        try {
            val body = JSONObject()
                .put("name", name)
                .put("description", "Custom API")
                .put("tool_type", "api")
                .put("config", JSONObject().put("base_url", baseUrl))
            connection.outputStream.use {
                it.write(body.toString().toByteArray())
            }
            if (connection.responseCode !in 200..299) {
                throw Exception("فشل إضافة الأداة: ${connection.responseCode}")
            }
        } finally {
            connection.disconnect()
        }
    }

@Composable
fun ToolStoreScreen(
    surface: Color,
    textColor: Color,
    muted: Color
) {
    var tools by remember { mutableStateOf<List<VAMTool>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var toolName by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun refreshTools() {
        loading = true
        error = ""
        try {
            tools = loadTools()
        } catch (e: Exception) {
            error = e.message ?: "تعذر تحميل الأدوات"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshTools()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surface)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("متجر الأدوات", color = textColor, fontSize = 22.sp,
                fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = { scope.launch { refreshTools() } }) {
                    Text("تحديث")
                }
                TextButton(onClick = { showAdd = true }) {
                    Text("＋ إضافة")
                }
            }
        }

        if (loading) {
            CircularProgressIndicator()
        }

        if (error.isNotEmpty()) {
            Text(error, color = Color.Red)
        }

        if (!loading && tools.isEmpty() && error.isEmpty()) {
            Text("لا توجد أدوات مضافة حاليًا", color = muted)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(tools, key = { it.id }) { tool ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tool.name, color = textColor,
                                    fontWeight = FontWeight.Bold)
                                Text(tool.description, color = muted,
                                    fontSize = 12.sp)
                                Text("النوع: ${tool.type}", color = muted,
                                    fontSize = 12.sp)
                            }
                            Switch(
                                checked = tool.enabled,
                                onCheckedChange = { enabled ->
                                    scope.launch {
                                        try {
                                            changeToolState(tool.id, enabled)
                                            refreshTools()
                                        } catch (e: Exception) {
                                            error = e.message ?: "فشل تحديث الأداة"
                                        }
                                    }
                                }
                            )
                        }
                        TextButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        removeTool(tool.id)
                                        refreshTools()
                                    } catch (e: Exception) {
                                        error = e.message ?: "فشل حذف الأداة"
                                    }
                                }
                            }
                        ) {
                            Text("حذف", color = Color.Red)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة API") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = toolName,
                        onValueChange = { toolName = it },
                        label = { Text("اسم الأداة") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("رابط API") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && toolName.isNotBlank() && baseUrl.startsWith("https://"),
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                createTool(toolName.trim(), baseUrl.trim())
                                toolName = ""
                                baseUrl = ""
                                showAdd = false
                                refreshTools()
                            } catch (e: Exception) {
                                error = e.message ?: "فشل إضافة الأداة"
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(if (busy) "جاري الإضافة..." else "إضافة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun FilesScreen(surface: Color, textColor: Color, muted: Color) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("ملفاتي", color = textColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("ملفات PDF والمرفقات", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))
        EmptyState("▧", "مساحة ملفاتك", "سيظهر هنا خيار رفع الملفات وإدارتها.", surface, textColor, muted)
    }
}

@Composable
fun SettingsScreen(
    surface: Color,
    textColor: Color,
    muted: Color,
    darkMode: Boolean,
    onToggleTheme: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("الإعدادات", color = textColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("تحكم في تجربة VAM AI", color = muted, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))
        Surface(color = surface, shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth().clickable { onToggleTheme() }) {
            Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (darkMode) "☀" else "☾", color = LocalAccent.current, fontSize = 22.sp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("مظهر التطبيق", color = textColor, fontWeight = FontWeight.SemiBold)
                    Text(if (darkMode) "الوضع الداكن" else "الوضع الفاتح", color = muted, fontSize = 11.sp)
                }
                Text("تغيير", color = LocalAccent.current, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(color = surface, shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(17.dp)) {
                Text("حول التطبيق", color = textColor, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text("VAM AI  •  Version 1.0", color = muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: String,
    title: String,
    subtitle: String,
    surface: Color,
    textColor: Color,
    muted: Color
) {
    Surface(color = surface, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 38.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, color = LocalAccent.current, fontSize = 38.sp)
            Spacer(Modifier.height(12.dp))
            Text(title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = muted, fontSize = 12.sp)
        }
    }
}
