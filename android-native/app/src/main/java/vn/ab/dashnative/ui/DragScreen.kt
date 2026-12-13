package vn.ab.dashnative.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.ab.dashnative.data.DragRecorder
import vn.ab.dashnative.data.DragRun
import vn.ab.dashnative.data.DragSample
import vn.ab.dashnative.data.DragState
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashBackground
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.DashSurfaceRaised
import vn.ab.dashnative.ui.theme.DashTextSecondary
import vn.ab.dashnative.ui.theme.ShareTechMono

@Composable
fun DragScreen(recorder: DragRecorder, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by recorder.state.collectAsStateWithLifecycle()
    val elapsedMs by recorder.elapsedMs.collectAsStateWithLifecycle()
    val to40Ms by recorder.to40Ms.collectAsStateWithLifecycle()
    val to60Ms by recorder.to60Ms.collectAsStateWithLifecycle()
    val to100mMs by recorder.to100mMs.collectAsStateWithLifecycle()
    val lastRun by recorder.lastRun.collectAsStateWithLifecycle()
    val bestRun by recorder.bestRun.collectAsStateWithLifecycle()
    val isNewRecord by recorder.isNewRecord.collectAsStateWithLifecycle()

    val shown40 = when (state) {
        DragState.RUNNING -> to40Ms
        DragState.FINISHED -> lastRun?.to40Ms
        else -> lastRun?.to40Ms ?: bestRun?.to40Ms
    }
    val shown60 = when (state) {
        DragState.RUNNING -> to60Ms
        DragState.FINISHED -> lastRun?.to60Ms
        else -> lastRun?.to60Ms ?: bestRun?.to60Ms
    }
    val shown100m = when (state) {
        DragState.RUNNING -> to100mMs
        DragState.FINISHED -> lastRun?.to100mMs
        else -> lastRun?.to100mMs ?: bestRun?.to100mMs
    }
    val shownElapsed = when (state) {
        DragState.RUNNING -> elapsedMs
        DragState.FINISHED -> lastRun?.to60Ms ?: lastRun?.to100mMs ?: lastRun?.to40Ms ?: elapsedMs
        else -> 0L
    }

    Column(
        modifier = modifier
            .dashboardBackground()
            .padding(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DashBackground)
                .padding(top = 8.dp, bottom = 12.dp),
        ) {
            ScreenHeader(title = "Đo gia tốc Chrono", onBack = onBack)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChronoHeroCard(
                state = state,
                elapsedMs = shownElapsed,
                isNewRecord = state == DragState.FINISHED && isNewRecord,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SplitMetricCard(
                    label = "0–40 km/h",
                    timeMs = shown40,
                    accent = DashCyan,
                    modifier = Modifier.weight(1f),
                )
                SplitMetricCard(
                    label = "0–60 km/h",
                    timeMs = shown60,
                    accent = DashAmber,
                    modifier = Modifier.weight(1f),
                )
                SplitMetricCard(
                    label = "0–100 m",
                    timeMs = shown100m,
                    accent = DashGreen,
                    modifier = Modifier.weight(1f),
                )
            }

            if (state == DragState.FINISHED && lastRun != null && lastRun!!.samples.size > 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DashCardBackground)
                        .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Biểu đồ tăng tốc (ECU)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Tốc độ · RPM", color = DashTextSecondary, fontSize = 11.sp)
                    }
                    DragChart(lastRun!!.samples)
                }
            }

            PersonalBestCard(bestRun)

            LaunchGuideStrip()

            Spacer(Modifier.height(4.dp))

            when (state) {
                DragState.IDLE -> DragActionButton("Bắt đầu đo — Sẵn sàng xuất phát", DashCyan, filled = true, onClick = { recorder.arm() })
                DragState.STAGED -> DragActionButton("Hủy chờ xuất phát", DashAmber, filled = false, onClick = { recorder.cancel() })
                DragState.RUNNING -> DragActionButton("Dừng lượt chạy", DashRed, filled = true, onClick = { recorder.cancel() })
                DragState.FINISHED -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DragActionButton("Đo lượt mới", DashCyan, filled = true, onClick = { recorder.arm() }, modifier = Modifier.weight(1f))
                    DragActionButton("Đặt lại", DashTextSecondary, filled = false, onClick = { recorder.cancel() }, modifier = Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ChronoHeroCard(state: DragState, elapsedMs: Long, isNewRecord: Boolean) {
    val (statusLabel, statusColor) = when (state) {
        DragState.IDLE -> "Sẵn sàng" to DashTextSecondary
        DragState.STAGED -> "Chờ xuất phát — Dừng < 3 km/h" to DashAmber
        DragState.RUNNING -> "Đang bấm giờ" to DashGreen
        DragState.FINISHED -> (if (isNewRecord) "Kỷ lục mới" else "Hoàn thành") to if (isNewRecord) DashGreen else DashCyan
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DashCardBackground)
            .border(1.dp, if (state == DragState.RUNNING) DashGreen.copy(alpha = 0.55f) else if (state == DragState.STAGED) DashAmber.copy(alpha = 0.55f) else DashCardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            StartTreeLamp(active = state == DragState.STAGED || state == DragState.RUNNING, color = DashAmber)
            StartTreeLamp(active = state == DragState.STAGED || state == DragState.RUNNING, color = DashAmber)
            StartTreeLamp(active = state == DragState.RUNNING || state == DragState.FINISHED, color = DashGreen)
        }

        Text(
            text = "${"%.2f".format(elapsedMs / 1000.0)} s",
            color = Color.White,
            fontFamily = ShareTechMono,
            fontSize = 54.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(statusColor.copy(alpha = 0.14f))
                .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isNewRecord) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = DashGreen, modifier = Modifier.size(14.dp))
            }
            Text(statusLabel, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StartTreeLamp(active: Boolean, color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(if (active) color else DashSurfaceRaised)
            .border(1.dp, if (active) color else DashCardBorder, CircleShape),
    )
}

@Composable
private fun SplitMetricCard(label: String, timeMs: Long?, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(DashCardBackground)
            .border(1.dp, if (timeMs != null) accent.copy(alpha = 0.4f) else DashCardBorder, RoundedCornerShape(13.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = DashTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(
            text = timeMs?.let { "${"%.2f".format(it / 1000.0)}s" } ?: "--.--",
            color = if (timeMs != null) Color.White else DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun PersonalBestCard(best: DragRun?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = DashAmber, modifier = Modifier.size(18.dp))
            Text("Kỷ lục cá nhân (ECU)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        if (best == null) {
            Text(
                text = "Chưa có lượt chạy nào được lưu. Bấm Bắt đầu đo để thiết lập thành tích đầu tiên.",
                color = DashTextSecondary,
                fontSize = 12.sp,
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BestInlineStat("0–40", best.to40Ms?.let { "${"%.2f".format(it / 1000.0)}s" } ?: "--")
                BestInlineStat("0–60", best.to60Ms?.let { "${"%.2f".format(it / 1000.0)}s" } ?: "--")
                BestInlineStat("100m", best.to100mMs?.let { "${"%.2f".format(it / 1000.0)}s" } ?: "--")
            }
        }
    }
}

@Composable
private fun BestInlineStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = DashTextSecondary, fontSize = 11.sp)
        Text(value, color = DashAmber, fontFamily = ShareTechMono, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LaunchGuideStrip() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        GuideStep("1", "Dừng < 3 km/h", Modifier.weight(1f))
        GuideStep("2", "Vặn ga >= 80%", Modifier.weight(1f))
        GuideStep("3", "Tự bấm giờ", Modifier.weight(1f))
    }
}

@Composable
private fun GuideStep(step: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(step, color = DashCyan, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text, color = DashTextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun DragActionButton(
    text: String,
    color: Color,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (filled) color else color.copy(alpha = 0.14f))
            .border(1.dp, if (filled) color else color.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (filled && color == DashCyan) Color(0xFF05070A) else if (filled) Color.White else color,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DragChart(samples: List<DragSample>) {
    val maxTime = (samples.lastOrNull()?.timeMs ?: 1L).coerceAtLeast(1L).toFloat()
    val maxSpeed = (samples.maxOfOrNull { it.speedKmh } ?: 1).coerceAtLeast(1).toFloat()
    val maxRpm = (samples.maxOfOrNull { it.rpm } ?: 1).coerceAtLeast(1).toFloat()
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(DashBackground)
            .padding(10.dp),
    ) {
        fun drawSeries(pts: List<Offset>, color: Color) {
            for (i in 0 until pts.size - 1) {
                drawLine(color = color, start = pts[i], end = pts[i + 1], strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        val rpmPts = samples.map { Offset((it.timeMs / maxTime) * size.width, size.height - (it.rpm / maxRpm) * size.height) }
        val spdPts = samples.map { Offset((it.timeMs / maxTime) * size.width, size.height - (it.speedKmh / maxSpeed) * size.height) }
        drawSeries(rpmPts, DashAmber.copy(alpha = 0.65f))
        drawSeries(spdPts, DashCyan)
    }
}
