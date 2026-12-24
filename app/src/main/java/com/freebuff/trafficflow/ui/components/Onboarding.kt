package com.freebuff.trafficflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freebuff.trafficflow.ui.theme.Amber
import com.freebuff.trafficflow.ui.theme.Cyan
import com.freebuff.trafficflow.ui.theme.Ink
import com.freebuff.trafficflow.ui.theme.Sky
import com.freebuff.trafficflow.ui.theme.TextMain
import com.freebuff.trafficflow.ui.theme.TextMuted
import com.freebuff.trafficflow.ui.theme.Violet

@Composable
fun OnboardingOverlay(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.copy(alpha = 0.82f))
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF131A31), Color(0xFF0A0E1D))))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SpeedMark()
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Трафик без догадок",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextMain
                        )
                        Text(
                            text = "Сначала цифры, потом разрешения",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                ValueLine(
                    accent = Cyan,
                    title = "Скорость — каждую секунду",
                    body = "Стрелка показывает, сколько данных идёт прямо сейчас. Не среднее за месяц, а живой момент."
                )
                ValueLine(
                    accent = Violet,
                    title = "Кто съел трафик",
                    body = "Топ приложений за месяц. Видно, что тянуло гигабайт: видео, обновления или облако."
                )
                ValueLine(
                    accent = Amber,
                    title = "Лимит с характером",
                    body = "Кольцо заполняется и краснеет при переборе. Ставь 10, 30 или 50 ГБ в месяц — как удобно."
                )

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Cyan,
                        contentColor = Ink
                    )
                ) {
                    Text(
                        text = "Показать цифры",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Ни аккаунта, ни рекламы, ни отправки данных наружу.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun ValueLine(accent: Color, title: String, body: String) {
    Row(
        modifier = Modifier.padding(bottom = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextMain
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = TextMuted
            )
        }
    }
}

@Composable
private fun SpeedMark() {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Cyan, Sky, Violet))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val width = size.width
            val center = Offset(width / 2f, width / 2f)
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = width * 0.42f,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width * 0.12f)
            )
            drawLine(
                color = Color.White,
                start = center,
                end = Offset(width * 0.72f, width * 0.32f),
                strokeWidth = width * 0.14f,
                cap = StrokeCap.Round
            )
        }
    }
}
