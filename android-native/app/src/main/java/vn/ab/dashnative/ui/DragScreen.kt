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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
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

    Column(
        modifier = modifier
            .dashboardBackground()
            .padding(horizontal = 16.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().background(DashBackground).padding(top = 8.dp, bottom = 12.dp)) {
            ScreenHeader(title = "Đo gia tốc", onBack = onBack)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state) {
                DragState.IDLE -> IdleContent(onArm = { recorder.arm() })
                DragState.STAGED -> StagedContent(onCancel = { recorder.cancel() })
                DragState.RUNNING -> RunningContent(elapsedMs, to40Ms, to60Ms, to100mMs, onCancel = { recorder.cancel() })
                DragState.FINISHED -> FinishedContent(
                    run = lastRun,
                    best = bestRun,
                    isNewRecord = isNewRecord,
                    onRetry = { recorder.arm() },
                    onCancel = { recorder.cancel() },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun IdleContent(onArm: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Đo thời gian tăng tốc 0–40, 0–60 km/h và 100m đầu tiên trực tiếp bằng dữ liệu tốc độ và bướm ga thật từ ECU.",
            color = DashTextSecondary,
            fontSize = 14.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DashCardBackground)
                .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
        )
        DragActionButton("Bắt đầu đo", DashCyan, onArm)
    }
}

@Composable
private fun StagedContent(onCancel: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DashCardBackground)
                .border(1.dp, DashAmber.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Default.Flag, contentDescription = null, tint = DashAmber, modifier = Modifier.size(28.dp))
            Text("Sẵn sàng xuất phát", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Dừng hẳn xe về 0 km/h, sau đó vặn ga để đồng hồ tự động bấm giờ.", color = DashTextSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
        DragActionButton("Hủy", DashTextSecondary, onCancel)
    }
}

@Composable
private fun RunningContent(elapsedMs: Long, to40Ms: Long?, to60Ms: Long?, to100mMs: Long?, onCancel: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "${"%.2f".format(elapsedMs / 1000.0)}s",
            color = Color.White,
            fontFamily = ShareTechMono,
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        )
        SplitRow("0–40 km/h", to40Ms)
        SplitRow("0–60 km/h", to60Ms)
        SplitRow("100m đầu", to100mMs)
        Spacer(Modifier.height(4.dp))
        DragActionButton("Dừng lượt chạy", DashRed, onCancel)
    }
}

@Composable
private fun FinishedContent(run: DragRun?, best: DragRun?, isNewRecord: Boolean, onRetry: () -> Unit, onCancel: () -> Unit) {
    if (run == null) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isNewRecord) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = DashGreen, modifier = Modifier.size(20.dp))
                Text("Kỷ lục mới", color = DashGreen, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        SplitRow("0–40 km/h", run.to40Ms, best?.to40Ms)
        SplitRow("0–60 km/h", run.to60Ms, best?.to60Ms)
        SplitRow("100m đầu", run.to100mMs, best?.to100mMs)
        if (run.samples.size > 1) {
            Text("Biểu đồ tốc độ / vòng tua", color = DashTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
            DragChart(run.samples)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            DragActionButton("Thử lại", DashCyan, onRetry, Modifier.weight(1f))
            DragActionButton("Thoát", DashTextSecondary, onCancel, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SplitRow(label: String, timeMs: Long?, bestMs: Long? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = DashTextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (bestMs != null && timeMs != null) {
            Text("Kỷ lục ${"%.2f".format(bestMs / 1000.0)}s", color = DashTextSecondary, fontSize = 12.sp, modifier = Modifier.padding(end = 10.dp))
        }
        Text(
            text = timeMs?.let { "${"%.2f".format(it / 1000.0)}s" } ?: "--",
            color = if (timeMs != null) Color.White else DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DragActionButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
            .height(160.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        fun drawSeries(pts: List<Offset>, color: Color) {
            for (i in 0 until pts.size - 1) {
                drawLine(color = color, start = pts[i], end = pts[i + 1], strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        val rpmPts = samples.map { Offset((it.timeMs / maxTime) * size.width, size.height - (it.rpm / maxRpm) * size.height) }
        val spdPts = samples.map { Offset((it.timeMs / maxTime) * size.width, size.height - (it.speedKmh / maxSpeed) * size.height) }
        drawSeries(rpmPts, DashAmber.copy(alpha = 0.6f))
        drawSeries(spdPts, DashCyan)
    }
}
