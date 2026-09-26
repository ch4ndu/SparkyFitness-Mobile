package com.mobile.unifyhealth.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.SamsungSleepBloodOxygenState
import com.mobile.unifyhealth.model.SamsungSleepDay
import com.mobile.unifyhealth.model.SamsungSleepHeartRateState
import com.mobile.unifyhealth.model.SamsungSleepRespiratoryRateState
import com.mobile.unifyhealth.model.SamsungSleepSkinTemperatureState
import com.mobile.unifyhealth.model.SamsungSleepStage
import com.mobile.unifyhealth.model.SamsungSleepStageRow
import com.mobile.unifyhealth.model.SamsungTimedValue
import com.mobile.unifyhealth.model.actualSleepMinutes
import com.mobile.unifyhealth.ui.theme.SamsungAwake
import com.mobile.unifyhealth.ui.theme.SamsungBlack
import com.mobile.unifyhealth.ui.theme.SamsungCard
import com.mobile.unifyhealth.ui.theme.SamsungCardAlt
import com.mobile.unifyhealth.ui.theme.SamsungDeep
import com.mobile.unifyhealth.ui.theme.SamsungDivider
import com.mobile.unifyhealth.ui.theme.SamsungLight
import com.mobile.unifyhealth.ui.theme.SamsungMuted
import com.mobile.unifyhealth.ui.theme.SamsungRem
import com.mobile.unifyhealth.ui.theme.SamsungSleepBlue
import com.mobile.unifyhealth.ui.theme.SamsungText
import com.mobile.unifyhealth.util.formattedClockTime
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnSeries
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerDimensions
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerMargins
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerController
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerVisibilityListener
import com.patrykandpatrick.vico.compose.cartesian.marker.Interaction
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.Position
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
internal fun SamsungSleepDateRail(
    days: List<SamsungSleepDay>,
    selectedIndex: Int,
    targetMinutes: Long,
    onActiveIndexChange: (Int) -> Unit
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    val initialRailScroll = remember(days.lastIndex) {
        Scroll.Absolute.x(days.lastIndex.toDouble(), bias = SamsungSleepRailInitialSelectedBias)
    }
    val fixedRailZoom = remember { Zoom.x(7.0) }
    val scrollState = rememberVicoScrollState(
        initialScroll = initialRailScroll
    )
    val zoomState = rememberVicoZoomState(
        zoomEnabled = true,
        initialZoom = fixedRailZoom,
        minZoom = fixedRailZoom,
        maxZoom = fixedRailZoom
    )
    LaunchedEffect(days) {
        modelProducer.runTransaction {
            columnSeries {
                series(
                    x = days.indices.map { it.toDouble() },
                    y = days.map { (it.totalMinutes.toDouble() / 60.0).coerceAtLeast(0.08) }
                )
            }
        }
    }
    val axisLabel = rememberTextComponent(
        style = TextStyle(
            color = SamsungText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        ),
        padding = Insets(top = 5.dp)
    )
    val bottomAxisFormatter = remember(days) {
        CartesianValueFormatter { _, value, _ ->
            val index = value.roundToInt()
            days.getOrNull(index)?.label ?: index.toString()
        }
    }
    val targetHours = (targetMinutes.toDouble() / 60.0).coerceAtLeast(0.1)
    val railMaxHours = targetHours / 0.62
    val guideLine = rememberLineComponent(Fill(SamsungSleepBlue.copy(alpha = 0.7f)), 1.dp)
    val lowGuideLine = rememberLineComponent(Fill(SamsungMuted.copy(alpha = 0.45f)), 1.dp)
    val column = rememberLineComponent(Fill(SamsungSleepBlue), 3.dp, shape = CircleShape)
    val selectedMarkerBackground = rememberLineComponent(Fill(SamsungCardAlt), 40.dp, shape = CircleShape)
    val selectedMarker = remember(days, axisLabel, selectedMarkerBackground) {
        SamsungSleepSelectedRailMarker(
            days = days,
            label = axisLabel,
            background = selectedMarkerBackground
        )
    }
    val tapMarker = remember { NoOpCartesianMarker }
    val tapMarkerController = remember { SelectOnTapMarkerController }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SamsungBlack)
            .padding(top = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(178.dp)) {
            val tapMarkerVisibilityListener = remember(days.size) {
                object : CartesianMarkerVisibilityListener {
                    override fun onShown(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                        selectTappedTarget(
                            targets = targets,
                            daysSize = days.size,
                            onActiveIndexChange = onActiveIndexChange
                        )
                    }

                    override fun onUpdated(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                        selectTappedTarget(
                            targets = targets,
                            daysSize = days.size,
                            onActiveIndexChange = onActiveIndexChange
                        )
                    }
                }
            }
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberColumnCartesianLayer(
                        columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                            column
                        ),
                        rangeProvider = CartesianLayerRangeProvider.fixed(
                            minY = 0.0,
                            maxY = railMaxHours
                        )
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        line = null,
                        tick = null,
                        guideline = null,
                        label = axisLabel,
                        valueFormatter = bottomAxisFormatter,
                        itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned(addExtremeLabelPadding = false) }
                    ),
                    decorations = listOf(
                        HorizontalLine(
                            y = { targetHours },
                            line = guideLine
                        ),
                        HorizontalLine(
                            y = { targetHours * 0.63 },
                            line = lowGuideLine
                        )
                    ),
                    persistentMarkers = {
                        selectedMarker at selectedIndex
                    },
                    marker = tapMarker,
                    markerVisibilityListener = tapMarkerVisibilityListener,
                    markerController = tapMarkerController
                ),
                modelProducer = modelProducer,
                scrollState = scrollState,
                zoomState = zoomState,
                modifier = Modifier
                    .fillMaxWidth(SamsungSleepRailChartWidthFraction)
                    .height(154.dp)
                    .align(Alignment.TopStart)
            )
            Text(
                targetMinutes.formatSamsungDurationMultiline(),
                color = SamsungSleepBlue,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)
            )
        }
    }
}

private const val SamsungSleepRailInitialSelectedBias = 0.80f
private const val SamsungSleepRailChartWidthFraction = 0.87f

private object NoOpCartesianMarker : CartesianMarker

private object SelectOnTapMarkerController : CartesianMarkerController {
    override val acceptsLongPress: Boolean = false

    override fun shouldAcceptInteraction(
        interaction: Interaction,
        targets: List<CartesianMarker.Target>
    ): Boolean = interaction is Interaction.Tap && targets.isNotEmpty()

    override fun shouldShowMarker(
        interaction: Interaction,
        targets: List<CartesianMarker.Target>
    ): Boolean = true
}

private class SamsungSleepSelectedRailMarker(
    private val days: List<SamsungSleepDay>,
    private val label: TextComponent,
    private val background: com.patrykandpatrick.vico.compose.common.component.LineComponent
) : CartesianMarker {
    override fun drawUnderLayers(context: CartesianDrawingContext, targets: List<CartesianMarker.Target>) {
        val target = targets.firstOrNull() ?: return
        with(context) {
            val axisExtension = with(density) { 38.dp.toPx() }
            background.drawVertical(
                context = this,
                x = target.canvasX,
                top = layerBounds.top,
                bottom = layerBounds.bottom + axisExtension
            )
        }
    }

    override fun drawOverLayers(context: CartesianDrawingContext, targets: List<CartesianMarker.Target>) {
        val target = targets.firstOrNull() ?: return
        val labelText = days.getOrNull(target.x.roundToInt())?.label ?: return
        with(context) {
            val maxLabelWidth = with(density) { 44.dp.toPx() }.roundToInt()
            label.draw(
                context = this,
                text = labelText,
                x = target.canvasX,
                y = layerBounds.bottom,
                verticalPosition = Position.Vertical.Bottom,
                maxWidth = maxLabelWidth
            )
        }
    }

    override fun updateLayerMargins(
        context: CartesianMeasuringContext,
        layerMargins: CartesianLayerMargins,
        layerDimensions: CartesianLayerDimensions,
        model: CartesianChartModel
    ) = Unit
}

private fun selectTappedTarget(
    targets: List<CartesianMarker.Target>,
    daysSize: Int,
    onActiveIndexChange: (Int) -> Unit
) {
    val target = targets.firstOrNull() ?: return
    if (daysSize <= 0) return
    val selectedIndex = target.x.roundToInt().coerceIn(0, daysSize - 1)
    onActiveIndexChange(selectedIndex)
}

@Composable
internal fun SamsungSleepTimeCard(day: SamsungSleepDay) {
    SamsungSleepCard {
        SamsungSectionTitle("Sleep time")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.Bottom
        ) {
            BedGlyph(Modifier.size(42.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                day.totalMinutes.formatSamsungDuration(),
                color = SamsungText,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSamsungLarge()
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            day.sessions.forEach { session ->
                Text(
                    "${session.startTime.formattedClockTime()} - ${session.endTime.formattedClockTime()}",
                    color = SamsungMuted,
                    fontSize = fontSizeSamsungBody()
                )
            }
            Text(
                "Actual sleep time   ${day.actualSleepMinutes.formatSamsungDuration()}",
                color = SamsungMuted,
                fontSize = fontSizeSamsungBody()
            )
        }
    }
}

@Composable
internal fun SamsungSleepScoreCard(day: SamsungSleepDay) {
    val score = day.score
    SamsungSleepCard {
        SamsungSectionTitle("Sleep score")
        if (day.napCount > 0) {
            Text("${day.napCount} nap added\n(score unchanged)", color = SamsungText, fontSize = fontSizeSamsungBody())
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(score.scoreLabel(), color = SamsungText, fontWeight = FontWeight.Bold, fontSize = fontSizeSamsungTitle())
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(score?.toString() ?: "--", color = SamsungText, fontWeight = FontWeight.Bold, fontSize = fontSizeSamsungHero())
                    if (score != null) {
                        Text("▼ 9", color = SamsungText, fontWeight = FontWeight.Bold, fontSize = fontSizeSamsungTitle())
                    }
                }
            }
            SamsungSleepMascot(Modifier.size(112.dp))
        }
        SamsungDividerLine()
        Text("Sleep score factors", color = SamsungText, fontWeight = FontWeight.Bold, fontSize = fontSizeSamsungTitle())
        SamsungSleepFactorRow("Actual sleep time", day.actualSleepRatio, if (day.actualSleepRatio >= 0.82f) "Good" else "Attention", SamsungAwake)
        SamsungSleepFactorRow("Deep sleep", day.deepSleepRatio, "Good", Color(0xFF99A3AE))
        SamsungSleepFactorRow("REM sleep", day.remSleepRatio, "Excellent", Color(0xFF4EA4FF))
        SamsungSleepFactorRow("Restfulness", day.restfulnessRatio, "Excellent", Color(0xFF4EA4FF))
        SamsungSleepFactorRow("Sleep latency", 1f, "Excellent", Color(0xFF4EA4FF))
    }
}

@Composable
private fun SamsungSleepFactorRow(label: String, progress: Float, status: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$label 〉", color = SamsungMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = fontSizeSamsungBody())
            Text(status, color = if (status == "Attention") SamsungAwake else Color(0xFF3396FF), fontSize = fontSizeSamsungBody())
        }
        ProgressTrack(progress = progress, color = color)
    }
}

@Composable
internal fun SamsungSleepBloodOxygenCard(state: SamsungSleepBloodOxygenState) {
    SamsungSleepCard {
        SamsungSectionTitle("Blood oxygen")
        SleepRangeChart(
            values = state.values,
            lineColor = Color(0xFF777A80),
            highlightColor = SamsungSleepBlue,
            yTopLabel = "100",
            yBottomLabel = "70",
            fixedMin = 70.0,
            fixedMax = 100.0,
            modifier = Modifier.fillMaxWidth().height(208.dp)
        )
        LegendValueRow(label = "Average", value = state.averageLabel, color = Color(0xFF777A80))
        if (state.showRecurringFluctuations) {
            LegendTextRow(label = "Recurring fluctuations", color = SamsungSleepBlue)
        }
    }
}

@Composable
internal fun SamsungSleepSnoringCard() {
    SamsungSleepCard {
        SamsungSectionTitle("Snoring")
        Text("No snoring data", color = SamsungMuted, fontSize = fontSizeSamsungBody())
    }
}

@Composable
internal fun SamsungSleepSkinTemperatureCard(state: SamsungSleepSkinTemperatureState) {
    SamsungSleepCard {
        SamsungSectionTitle("Skin temperature")
        Text(
            state.rangeLabel,
            color = SamsungText,
            fontSize = fontSizeSamsungBody()
        )
        Text("Compared to recent average", color = SamsungText, fontSize = fontSizeSamsungBody())
        SleepLineChart(
            values = state.values,
            lineColor = Color(0xFFB8B9BD),
            yTopLabel = "+2.8",
            yBottomLabel = "-2.7",
            fixedMin = -2.7,
            fixedMax = 2.8,
            modifier = Modifier.fillMaxWidth().height(142.dp)
        )
        LegendTextRow("Recent range", color = SamsungCardAlt)
        LegendTextRow("Recent average", color = SamsungMuted)
    }
}

@Composable
internal fun SamsungSleepHeartRateCard(state: SamsungSleepHeartRateState) {
    SamsungSleepCard {
        SamsungSectionTitle("Heart rate")
        SleepRangeChart(
            values = state.values,
            lineColor = SamsungSleepBlue,
            highlightColor = SamsungSleepBlue,
            yTopLabel = "90 bpm",
            yBottomLabel = "",
            fixedMin = state.fixedMin,
            fixedMax = state.fixedMax,
            modifier = Modifier.fillMaxWidth().height(214.dp)
        )
        LegendValueRow(label = "Avg. heart rate", value = state.averageLabel, color = SamsungSleepBlue)
    }
}

@Composable
internal fun SamsungSleepRespiratoryRateCard(state: SamsungSleepRespiratoryRateState) {
    SamsungSleepCard {
        SamsungSectionTitle("Respiratory rate")
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Avg. respiratory rate", color = SamsungMuted, modifier = Modifier.weight(1f), fontSize = fontSizeSamsungBody())
            DottedLeader(Modifier.weight(0.8f))
            Text(
                state.averageLabel,
                color = SamsungText,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSamsungBody()
            )
        }
    }
}

@Composable
internal fun SamsungSleepEmptyCard(onOpenMetric: () -> Unit) {
    SamsungSleepCard {
        Text("No sleep records", color = SamsungText, fontWeight = FontWeight.Bold, fontSize = fontSizeSamsungTitle())
        Text(
            "Sync Samsung Health sleep data to see sleep time, score, stages, and overnight vitals.",
            color = SamsungMuted,
            fontSize = fontSizeSamsungBody()
        )
        OutlinedButton(
            onClick = onOpenMetric,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SamsungText),
            shape = RoundedCornerShape(999.dp)
        ) {
            Text("Open raw sleep records", fontSize = fontSizeSamsungBody())
        }
    }
}

@Composable
internal fun SamsungSleepCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SamsungCard,
        contentColor = SamsungText,
        shape = RoundedCornerShape(32.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
internal fun SamsungSectionTitle(title: String) {
    Text("$title 〉", color = SamsungText, fontWeight = FontWeight.Bold, fontSize = fontSizeSamsungTitle())
}

@Composable
internal fun SamsungStagePercentRow(row: SamsungSleepStageRow) {
    val percentFraction = (row.percent.toFloat() / 100f).coerceIn(0f, SamsungStagePercentMaxBarFraction)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(percentFraction)
                .widthIn(min = 58.dp)
                .height(22.dp)
                .background(row.stage.color, RoundedCornerShape(7.dp))
                    .padding(horizontal = 3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                "${row.percent}%",
                color = Color(0xFF202126),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                fontSize = fontSizeSamsungSmall()
            )
        }
        Text(
            row.stage.label,
            color = SamsungText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = fontSizeSamsungBody()
        )
        Text(
            row.minutes.formatSamsungDuration(),
            color = SamsungText,
            maxLines = 1,
            fontSize = fontSizeSamsungStageDuration()
        )
    }
}

@Composable
private fun ProgressTrack(progress: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(8.dp).background(Color(0xFF28282B), RoundedCornerShape(999.dp))) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(8.dp)
                .background(color, RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun BedGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 5f
        drawLine(SamsungSleepBlue, Offset(size.width * 0.12f, size.height * 0.74f), Offset(size.width * 0.88f, size.height * 0.74f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(SamsungSleepBlue, Offset(size.width * 0.16f, size.height * 0.30f), Offset(size.width * 0.16f, size.height * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawRoundRect(SamsungSleepBlue, Offset(size.width * 0.22f, size.height * 0.42f), Size(size.width * 0.52f, size.height * 0.24f), CornerRadius(8f, 8f), style = Stroke(stroke))
        drawCircle(SamsungSleepBlue, radius = size.minDimension * 0.24f, center = Offset(size.width * 0.72f, size.height * 0.28f), style = Stroke(stroke))
    }
}

@Composable
private fun SamsungSleepMascot(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val yellow = Color(0xFFFFD719)
        drawCircle(yellow, radius = size.minDimension * 0.34f, center = Offset(size.width * 0.42f, size.height * 0.40f))
        drawCircle(yellow, radius = size.minDimension * 0.34f, center = Offset(size.width * 0.58f, size.height * 0.60f))
        drawCircle(Color(0xFF594C29), radius = size.minDimension * 0.035f, center = Offset(size.width * 0.42f, size.height * 0.57f))
        drawCircle(Color(0xFF594C29), radius = size.minDimension * 0.035f, center = Offset(size.width * 0.62f, size.height * 0.57f))
        drawLine(Color(0xFF594C29), Offset(size.width * 0.49f, size.height * 0.67f), Offset(size.width * 0.57f, size.height * 0.67f), strokeWidth = 4f, cap = StrokeCap.Round)
    }
}

@Composable
private fun SamsungDividerLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(SamsungDivider))
}

@Composable
private fun LegendValueRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(28.dp).height(4.dp).background(color, RoundedCornerShape(999.dp)))
        Spacer(Modifier.width(7.dp))
        Text(label, color = SamsungMuted, fontSize = fontSizeSamsungBody())
        DottedLeader(Modifier.weight(1f).padding(horizontal = 6.dp))
        Text(value, color = SamsungText, fontWeight = FontWeight.Bold, fontSize = fontSizeSamsungBody())
    }
}

@Composable
private fun LegendTextRow(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(13.dp).background(color, CircleShape))
        Text(label, color = SamsungMuted, fontSize = fontSizeSamsungBody())
    }
}

@Composable
private fun DottedLeader(modifier: Modifier = Modifier) {
    Canvas(modifier.height(12.dp)) {
        var x = 0f
        while (x < size.width) {
            drawCircle(SamsungDivider, radius = 1.4f, center = Offset(x, size.height / 2f))
            x += 8f
        }
    }
}

@Composable
private fun SleepRangeChart(
    values: List<SamsungTimedValue>,
    lineColor: Color,
    highlightColor: Color,
    yTopLabel: String,
    yBottomLabel: String,
    fixedMin: Double?,
    fixedMax: Double?,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val chartTop = size.height * 0.14f
            val chartBottom = size.height * 0.80f
            drawChartFrame(chartTop = chartTop, chartBottom = chartBottom)
            if (values.isEmpty()) return@Canvas
            val minValue = fixedMin ?: values.minOf { it.value }
            val maxValue = max(fixedMax ?: values.maxOf { it.value }, minValue + 1.0)
            val points = values.toOffsets(chartTop = chartTop, chartBottom = chartBottom, minValue = minValue, maxValue = maxValue, width = size.width)
            points.forEachIndexed { index, offset ->
                val barColor = if (index % 11 == 0 && values.size > 8) highlightColor else Color(0xFF5D5D62)
                drawLine(
                    color = barColor.copy(alpha = if (barColor == highlightColor) 0.95f else 0.72f),
                    start = Offset(offset.x, offset.y - 42f),
                    end = Offset(offset.x, offset.y + 42f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
            drawSmoothedPath(points = points, color = lineColor, strokeWidth = 3.5f)
        }
        Text(yTopLabel, color = SamsungMuted, modifier = Modifier.align(Alignment.TopEnd), fontSize = 13.5f.sp)
        if (yBottomLabel.isNotBlank()) {
            Text(yBottomLabel, color = SamsungMuted, modifier = Modifier.align(Alignment.BottomEnd), fontSize = 13.5f.sp)
        }
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val first = values.firstOrNull()?.time?.formattedClockTime().orEmpty()
            val middle = values.getOrNull(values.size / 2)?.time?.formattedClockTime().orEmpty()
            val last = values.lastOrNull()?.time?.formattedClockTime().orEmpty()
            Text(first, color = SamsungMuted, fontSize = 12.sp)
            Text(middle, color = SamsungMuted, fontSize = 12.sp)
            Text(last, color = SamsungMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SleepLineChart(
    values: List<SamsungTimedValue>,
    lineColor: Color,
    yTopLabel: String,
    yBottomLabel: String,
    fixedMin: Double,
    fixedMax: Double,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val chartTop = size.height * 0.18f
            val chartBottom = size.height * 0.76f
            drawChartFrame(chartTop = chartTop, chartBottom = chartBottom)
            drawRect(
                color = SamsungCardAlt.copy(alpha = 0.72f),
                topLeft = Offset(0f, chartTop),
                size = Size(size.width, chartBottom - chartTop)
            )
            repeat(4) { index ->
                val y = chartTop + (chartBottom - chartTop) * (index / 3f)
                drawLine(SamsungMuted.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            if (values.isNotEmpty()) {
                val points = values.toOffsets(chartTop = chartTop, chartBottom = chartBottom, minValue = fixedMin, maxValue = fixedMax, width = size.width)
                drawSmoothedPath(points = points, color = lineColor, strokeWidth = 4f)
            }
        }
        Text(yTopLabel, color = SamsungMuted, modifier = Modifier.align(Alignment.TopEnd), fontSize = 12.sp)
        Text(yBottomLabel, color = SamsungMuted, modifier = Modifier.align(Alignment.BottomEnd), fontSize = 12.sp)
    }
}

private fun DrawScope.drawChartFrame(chartTop: Float, chartBottom: Float) {
    drawLine(SamsungDivider, Offset(0f, chartTop), Offset(size.width, chartTop), strokeWidth = 2f)
    drawLine(SamsungDivider, Offset(0f, chartBottom), Offset(size.width, chartBottom), strokeWidth = 2f)
    repeat(3) { index ->
        val y = chartTop + (chartBottom - chartTop) * ((index + 1) / 4f)
        drawLine(SamsungDivider.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
    }
}

private fun List<SamsungTimedValue>.toOffsets(
    chartTop: Float,
    chartBottom: Float,
    minValue: Double,
    maxValue: Double,
    width: Float
): List<Offset> {
    if (isEmpty()) return emptyList()
    val firstMillis = first().time.toEpochMilliseconds()
    val lastMillis = last().time.toEpochMilliseconds()
    val spanMillis = max(lastMillis - firstMillis, 1L).toDouble()
    val spanValue = maxValue - minValue
    return map { value ->
        val x = (((value.time.toEpochMilliseconds() - firstMillis) / spanMillis) * width).toFloat().coerceIn(0f, width)
        val normalized = ((value.value - minValue) / spanValue).toFloat().coerceIn(0f, 1f)
        val y = chartBottom - normalized * (chartBottom - chartTop)
        Offset(x, y)
    }
}

private fun DrawScope.drawSmoothedPath(points: List<Offset>, color: Color, strokeWidth: Float) {
    if (points.isEmpty()) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { point -> lineTo(point.x, point.y) }
    }
    drawPath(path = path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
}

private val SamsungSleepStage.label: String
    get() = when (this) {
        SamsungSleepStage.Awake -> "Awake"
        SamsungSleepStage.Rem -> "REM"
        SamsungSleepStage.Light -> "Light"
        SamsungSleepStage.Deep -> "Deep"
    }

internal val SamsungSleepStage.color: Color
    get() = when (this) {
        SamsungSleepStage.Awake -> SamsungAwake
        SamsungSleepStage.Rem -> SamsungRem
        SamsungSleepStage.Light -> SamsungLight
        SamsungSleepStage.Deep -> SamsungDeep
    }

internal fun Long.formatSamsungDuration(): String {
    val hours = this / 60L
    val minutes = this % 60L
    return if (hours > 0L) "${hours} h ${minutes} m" else "${minutes} m"
}

private fun Long.formatSamsungDurationMultiline(): String {
    val hours = this / 60L
    val minutes = this % 60L
    return "${hours} h\n${minutes} m"
}

private fun Int?.scoreLabel(): String = when {
    this == null -> "No score"
    this >= 80 -> "Good"
    this >= 65 -> "Fair"
    else -> "Attention"
}

private fun List<SamsungSleepDay>.visibleWindowEndingAt(index: Int): List<SamsungSleepDay> {
    if (isEmpty()) return emptyList()
    val end = index.coerceIn(0, lastIndex)
    val start = (end - 6).coerceAtLeast(0)
    val window = subList(start, end + 1)
    return if (window.size == 7) {
        window
    } else {
        List(7 - window.size) { first() } + window
    }
}

private fun fontSizeSamsungHero(): TextUnit = 36.sp

private fun fontSizeSamsungLarge(): TextUnit = 24.sp

private fun fontSizeSamsungTitle(): TextUnit = 16.5f.sp

private fun fontSizeSamsungBody(): TextUnit = 12.75f.sp

private fun fontSizeSamsungSmall(): TextUnit = 10.5f.sp

private fun fontSizeSamsungStageDuration(): TextUnit = 12.5f.sp

private const val SamsungStagePercentMaxBarFraction = 0.62f
