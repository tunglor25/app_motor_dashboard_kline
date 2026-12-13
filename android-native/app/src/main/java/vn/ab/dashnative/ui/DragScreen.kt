package vn.ab.dashnative.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.ab.dashnative.data.DragRecorder
import vn.ab.dashnative.data.DragRun
import vn.ab.dashnative.data.DragState
import vn.ab.dashnative.ui.components.RacingStripe
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.DashTextSecondary
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

// Do gia toc 0-40/0-60/100m tu du lieu Speed/TPS/RPM da co san qua BLE --
// khong can GPS. Xem DragRecorder.kt cho state machine chi tiet.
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
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RacingStripe()
            ScreenHeader(title = "ĐO GIA TỐC", onBack = onBack, modifier = Modifier.weight(1f).padding(start = 12.dp))
        }

        Column(modifier = Modifier.padding(top = 20.dp)) {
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
        }
    }
}

@Composable
private fun IdleContent(onArm: () -> Unit) {
    Column {
        Text(
            text = "Đo thời gian tăng tốc 0-40, 0-60 km/h và 100m đầu tiên bằng dữ liệu tốc độ/ga thật từ ECU. Không cần GPS.",
            color = DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 20.dp),
        )
        BigButton(text = "BẮT ĐẦU", color = DashCyan, onClick = onArm)
    }
}

@Composable
private fun StagedContent(onCancel: () -> Unit) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DashAmber.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                .border(1.dp, DashAmber.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "🏁 SẴN SÀNG\nDừng hẳn xe, vặn ga hết cỡ để bắt đầu bấm giờ",
                color = DashAmber,
                fontFamily = ShareTechMono,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
        }
        Spacer(Modifier.height(16.dp))
        BigButton(text = "HỦY", color = DashTextSecondary, onClick = onCancel)
    }
}

@Composable
private fun RunningContent(elapsedMs: Long, to40Ms: Long?, to60Ms: Long?, to100mMs: Long?, onCancel: () -> Unit) {
    Column {
        Text(
            text = "%.2fs".format(elapsedMs / 1000.0),
            color = Color.White,
            fontFamily = ShareTechMono,
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(shadow = textGlow(DashCyan, 20f)),
        )
        Spacer(Modifier.height(20.dp))
        SplitRow(label = "0-40 km/h", timeMs = to40Ms)
        SplitRow(label = "0-60 km/h", timeMs = to60Ms)
        SplitRow(label = "100m đầu", timeMs = to100mMs)
        Spacer(Modifier.height(16.dp))
        BigButton(text = "⏹ DỪNG / HỦY LƯỢT CHẠY", color = DashRed, onClick = onCancel)
    }
}

@Composable
private fun FinishedContent(run: DragRun?, best: DragRun?, isNewRecord: Boolean, onRetry: () -> Unit, onCancel: () -> Unit) {
    if (run == null) return
    Column {
        if (isNewRecord) {
            Text(
                text = "🏆 KỶ LỤC MỚI!",
                color = DashGreen,
                fontFamily = ShareTechMono,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = textGlow(DashGreen, 14f)),
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        SplitRow(label = "0-40 km/h", timeMs = run.to40Ms, best = best?.to40Ms)
        SplitRow(label = "0-60 km/h", timeMs = run.to60Ms, best = best?.to60Ms)
        SplitRow(label = "100m đầu", timeMs = run.to100mMs, best = best?.to100mMs)

        if (run.samples.size > 1) {
            Spacer(Modifier.height(16.dp))
            Text(text = "TỐC ĐỘ / VÒNG TUA THEO THỜI GIAN", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            DragChart(run.samples)
        }

        Spacer(Modifier.height(20.dp))
        Row {
            BigButton(text = "THỬ LẠI", color = DashCyan, onClick = onRetry, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            BigButton(text = "THOÁT", color = DashTextSecondary, onClick = onCancel, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SplitRow(label: String, timeMs: Long?, best: Long? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(DashCardBackground, RoundedCornerShape(12.dp))
            .border(1.dp, DashCardBorder, RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(
            text = timeMs?.let { "%.2fs".format(it / 1000.0) } ?: "--",
            color = if (timeMs != null) Color.White else DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
        if (best != null && timeMs != null) {
            Text(
                text = "  (kỷ lục: %.2fs)".format(best / 1000.0),
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun BigButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF111111), RoundedCornerShape(10.dp))
            .border(1.dp, color, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = color, fontFamily = ShareTechMono, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
    }
}

// Bieu do duong cong Speed (cyan) + RPM (amber, thu nho ty le) theo thoi gian,
// tu ve bang Canvas -- khong can thu vien bieu do rieng.
@Composable
private fun DragChart(samples: List<vn.ab.dashnative.data.DragSample>) {
    val maxTime = (samples.lastOrNull()?.timeMs ?: 1L).coerceAtLeast(1L).toFloat()
    val maxSpeed = (samples.maxOfOrNull { it.speedKmh } ?: 1).coerceAtLeast(1).toFloat()
    val maxRpm = (samples.maxOfOrNull { it.rpm } ?: 1).coerceAtLeast(1).toFloat()

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .background(DashCardBackground, RoundedCornerShape(12.dp))
            .border(1.dp, DashCardBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        fun pointsFor(valueOf: (vn.ab.dashnative.data.DragSample) -> Float, maxValue: Float): List<Offset> =
            samples.map { s ->
                Offset(
                    x = (s.timeMs / maxTime) * size.width,
                    y = size.height - (valueOf(s) / maxValue) * size.height,
                )
            }

        val speedPoints = pointsFor({ it.speedKmh.toFloat() }, maxSpeed)
        val rpmPoints = pointsFor({ it.rpm.toFloat() }, maxRpm)

        fun drawLineSeries(points: List<Offset>, color: Color) {
            for (i in 0 until points.size - 1) {
                drawLine(color = color, start = points[i], end = points[i + 1], strokeWidth = 3f, cap = StrokeCap.Round)
            }
        }
        drawLineSeries(rpmPoints, DashAmber.copy(alpha = 0.6f))
        drawLineSeries(speedPoints, DashCyan)
    }
}
