package com.vam.ai

import android.os.Bundle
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
private val DarkBg = Color(0xFF101820)
private val DarkSurface = Color(0xFF1B2936)

@Composable
fun VAMApp() {
    var darkMode by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf("الرئيسية") }
    var message by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            ChatMessage("أهلاً بك في VAM AI. كيف يمكنني مساعدتك؟", false)
        )
    }

    val bg = if (darkMode) DarkBg else Cream
    val surface = if (darkMode) DarkSurface else Color.White
    val textColor = if (darkMode) Color(0xFFF3EFE5) else Navy
    val muted = if (darkMode) Color(0xFF9BAAB8) else Color(0xFF78818A)

    MaterialTheme {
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
                        onSend = {
                            if (message.isNotBlank()) {
                                messages.add(ChatMessage(message.trim(), true))
                                messages.add(ChatMessage("تم استلام رسالتك. سيتم تفعيل الاتصال بالخادم في المرحلة القادمة.", false))
                                message = ""
                            }
                        }
                    )
                    "المهام" -> TasksScreen(surface, textColor, muted)
                    "الملفات" -> FilesScreen(surface, textColor, muted)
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
                    Triple("الإعدادات", "⚙", "settings")
                )
                tabs.forEach { (name, symbol, key) ->
                    NavigationBarItem(
                        selected = screen == name,
                        onClick = { screen = name },
                        icon = { Text(symbol, fontSize = 20.sp) },
                        label = { Text(name, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Blue.copy(alpha = 0.13f),
                            unselectedIconColor = muted,
                            unselectedTextColor = muted
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun VAMLogo() {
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
                color = if (i % 3 == 0) Blue else Navy,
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
                Surface(color = Blue, shape = RoundedCornerShape(12.dp)) {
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
            Text(icon, color = Blue, fontSize = 23.sp)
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
    onSend: () -> Unit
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
                        color = if (item.isUser) Blue else surface,
                        shape = RoundedCornerShape(
                            topStart = 17.dp, topEnd = 17.dp,
                            bottomStart = if (item.isUser) 17.dp else 4.dp,
                            bottomEnd = if (item.isUser) 4.dp else 17.dp
                        ),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            item.text,
                            color = if (item.isUser) Color.White else textColor,
                            modifier = Modifier.padding(15.dp),
                            fontSize = 14.sp
                        )
                    }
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
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue),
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
                Text(if (darkMode) "☀" else "☾", color = Blue, fontSize = 22.sp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("مظهر التطبيق", color = textColor, fontWeight = FontWeight.SemiBold)
                    Text(if (darkMode) "الوضع الداكن" else "الوضع الفاتح", color = muted, fontSize = 11.sp)
                }
                Text("تغيير", color = Blue, fontSize = 12.sp)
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
            Text(icon, color = Blue, fontSize = 38.sp)
            Spacer(Modifier.height(12.dp))
            Text(title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = muted, fontSize = 12.sp)
        }
    }
}
