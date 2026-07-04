package com.example.shixun.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shixun.model.AiChatMessage

/**
 * AI 自然语言对话卡片组件。
 *
 * @param messages 当前对话消息列表
 * @param inputText 输入框文本（外部状态）
 * @param onInputChanged 输入变化回调
 * @param onSend 用户点击发送
 * @param isLoading AI 思考中
 * @param isListening 是否正在语音收音
 * @param partialText 实时部分识别文本
 * @param onMicClick 点击麦克风按钮
 * @param onCancelVoice 取消语音收音
 */
@Composable
fun AiChatCard(
    messages: List<AiChatMessage>,
    inputText: String,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    isVoiceAvailable: Boolean = false,
    isListening: Boolean = false,
    partialText: String = "",
    onMicClick: () -> Unit = {},
    onCancelVoice: () -> Unit = {},
) {
    val listState = rememberLazyListState()

    // Auto-scroll to bottom on new messages
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier) {
        // ─── Header ─────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = Color(0xFF7C3AED),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "AI 语音助手",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.textPrimary,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (isVoiceAvailable) "试试说\"打开灯光\"或按🎤语音" else "试试说\"打开灯光\"或\"关闭蜂鸣器\"",
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.textMuted,
            )
        }

        // ─── Messages ───────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 100.dp, max = 280.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F3FF)),
        ) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "在下方输入自然语言指令或点击🎤使用语音控制",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.textMuted,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(messages, key = { it.timestamp }) { msg ->
                        ChatBubble(message = msg)
                    }
                    if (isLoading) {
                        item(key = "loading") {
                            Row(
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF7C3AED),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "AI 思考中...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppColors.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ─── Listening Overlay ──────────────────────────────────
        AnimatedVisibility(
            visible = isListening,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "正在聆听...",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF92400E),
                        )
                        if (partialText.isNotBlank()) {
                            Text(
                                text = "\"$partialText\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF92400E),
                                maxLines = 1,
                            )
                        }
                    }
                    TextButton(onClick = onCancelVoice) {
                        Text("取消", color = Color(0xFFDC2626))
                    }
                }
            }
        }

        // ─── Input Row ──────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputChanged,
                modifier = Modifier.weight(1f),
                placeholder = { Text(
                    if (isListening) "正在语音识别中..." else "输入控制指令...",
                    color = AppColors.textMuted,
                )},
                singleLine = true,
                enabled = !isListening,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF7C3AED),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                ),
            )
            Spacer(modifier = Modifier.width(8.dp))

            // ─── Mic Button (always visible; disabled when voice unavailable)─
            IconButton(
                onClick = {
                    if (!isVoiceAvailable) {
                        return@IconButton
                    }
                    if (isListening) onCancelVoice()
                    else onMicClick()
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (!isVoiceAvailable) Color(0xFFD1D5DB)
                        else if (isListening) Color(0xFFDC2626)
                        else Color(0xFFF59E0B)
                    ),
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = if (!isVoiceAvailable) "语音不可用" 
                        else if (isListening) "停止收音" else "语音输入",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))

            // ─── Send Button ─────────────────────────────────────
            IconButton(
                onClick = onSend,
                enabled = inputText.isNotBlank() && !isLoading && !isListening,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (inputText.isNotBlank() && !isLoading && !isListening) Color(0xFF7C3AED)
                        else Color(0xFFE0E0E0)
                    ),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "发送",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

// ─── Chat Bubble ────────────────────────────────────────────────

@Composable
private fun ChatBubble(message: AiChatMessage) {
    val isUser = message.role == AiChatMessage.Role.USER
    val alignment = if (isUser) Arrangement.End else Arrangement.Start
    val bgColor = if (isUser) Color(0xFF7C3AED) else Color.White
    val textColor = if (isUser) Color.White else Color(0xFF1F2937)
    val shape = if (isUser) {
        RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = alignment,
    ) {
        Box(
            modifier = Modifier.widthIn(max = 260.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
            ) {
                if (!isUser) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDE9FE)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = Color(0xFF7C3AED),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = message.content,
                    modifier = Modifier
                        .background(bgColor, shape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = textColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
                if (isUser) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF7C3AED)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
