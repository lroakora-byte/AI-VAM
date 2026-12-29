package com.vam.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VAMApp()
        }
    }
}

data class ChatMessage(
    val text: String,
    val isUser: Boolean
)

@Composable
fun VAMApp() {
    var message by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            ChatMessage("أهلاً بك في VAM AI. كيف يمكنني مساعدتك؟", false)
        )
    }

    val background = Color(0xFF10131C)
    val surface = Color(0xFF1B2030)
    val accent = Color(0xFF8B7CFF)

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .padding(16.dp)
        ) {
            Text(
                "VAM AI",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Your intelligent assistant",
                color = accent,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(24.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (item.isUser)
                            Arrangement.End else Arrangement.Start
                    ) {
                        Text(
                            item.text,
                            color = Color.White,
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .background(
                                    if (item.isUser) accent else surface,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(14.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surface, RoundedCornerShape(18.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier
                        .weight(1f)
                        .padding(10.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = Color.White,
                        fontSize = 15.sp
                    ),
                    decorationBox = { innerTextField ->
                        if (message.isEmpty()) {
                            Text("اكتب مهمتك هنا...", color = Color.Gray)
                        }
                        innerTextField()
                    }
                )

                Button(
                    onClick = {
                        if (message.isNotBlank()) {
                            messages.add(ChatMessage(message, true))
                            messages.add(
                                ChatMessage(
                                    "تم استلام مهمتك. جاري تجهيز الاتصال بالخادم...",
                                    false
                                )
                            )
                            message = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent
                    )
                ) {
                    Text("إرسال")
                }
            }
        }
    }
}
