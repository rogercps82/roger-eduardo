package com.example.ui.components.gauge

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.util.Formatters
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.OxaniumFontFamily
import com.example.ui.theme.RajdhaniFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val HuracanObsidianBg = Color(0xFF03060A)
private val HuracanWingIceBlueDeep = Color(0xFF102A4A)
private val HuracanWingIceBlueGlow = Color(0xFF1E528C)
private val HuracanSilverBright = Color(0xFFECF2FA)
private val HuracanSilverMid = Color(0xFF8C9AAD)
private val HuracanCowlGunmetalLight = Color(0xFF232A35)
private val HuracanCowlGunmetalMid = Color(0xFF151A22)
private val HuracanCowlGunmetalDark = Color(0xFF0B0E13)
private val HuracanCorsaRed = Color(0xFFFF2E10)
private val HuracanCorsaOrange = Color(0xFFFF6D20)
private val HuracanLcdWhiteTop = Color(0xFFF6F9FC)
private val HuracanLcdWhiteBottom = Color(0xFFC4CEDB)
private val HuracanLcdInk = Color(0xFF12171F)
private val HuracanLcdInkMuted = Color(0xFF3A4654)

/**
 * Cluster digital horizontal fiel ao painel esportivo da imagem de referência (Huracán TFT Cockpit):
 * - Cúpula externa escura chanfrada com contorno escalonado Lamborghini e botões físicos CHK / 0.0
 * - Fundo interno com malha hexagonal 3D prateada na cúpula, brilho azul-gelo nas asas e faixa metálica central
 * - Sub-mostradores em asa com ícones (Temp. Olio / Press. Olio à esquerda; Benzina / Temp. Acqua à direita)
 * - Arco segmentado de 0 a 30 km/L com ticks na borda interna e numerais itálicos largos diretamente abaixo
 * - Numeral central grande vazado em vermelho-laranja Corsa sobre faixa PRN / 2 3 4 5 + ESC CORSA
 * - Placas brancas inferiores chanfradas em perspectiva e gráfico central de horizonte com marcadores 0.0
 */
@Composable
internal fun HuracanEfficiencyClusterCanvas(
    controller: SportGaugeAnimationController,
    isActiveMeasurement: Boolean,
    cycleNumber: Int? = null,
    odometerKm: Double? = null,
    estimatedRemainingKm: Double? = null,
    activeFuelLabel: String? = null,
    fuelFillFraction: Float? = null,
    cycleDistanceKm: Double? = null,
    cycleTotalLiters: Double? = null,
    avgSpeedKmh: Double? = null,
    maxSpeedKmh: Double? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val archNumeralTypeface = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.oxanium_bold)
                ?: ResourcesCompat.getFont(context, R.font.oxanium_semibold)
                ?: ResourcesCompat.getFont(context, R.font.orbitron_bold)
                ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }
    val centerGearTypeface = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.orbitron_black)
                ?: ResourcesCompat.getFont(context, R.font.orbitron_extrabold)
                ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }
    val hudLabelTypeface = remember(context) {
        try {
            ResourcesCompat.getFont(context, R.font.rajdhani_bold) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }

    val numeralPaint = remember(archNumeralTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(archNumeralTypeface, Typeface.BOLD_ITALIC)
            textSkewX = -0.18f
            isSubpixelText = true
        }
    }
    val numeralShadowPaint = remember(archNumeralTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(archNumeralTypeface, Typeface.BOLD_ITALIC)
            textSkewX = -0.18f
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            isSubpixelText = true
        }
    }
    val hudMicroPaint = remember(hudLabelTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(hudLabelTypeface, Typeface.BOLD_ITALIC)
            textSkewX = -0.14f
            isSubpixelText = true
        }
    }
    val centerGearGlowPaint = remember(centerGearTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(centerGearTypeface, Typeface.BOLD_ITALIC)
            textSkewX = -0.20f
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            isSubpixelText = true
        }
    }
    val centerGearStrokePaint = remember(centerGearTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(centerGearTypeface, Typeface.BOLD_ITALIC)
            textSkewX = -0.20f
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            isSubpixelText = true
        }
    }
    val centerGearFillPaint = remember(centerGearTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(centerGearTypeface, Typeface.BOLD_ITALIC)
            textSkewX = -0.20f
            style = Paint.Style.FILL
            isSubpixelText = true
        }
    }

    val outerPath = remember { Path() }
    val innerPath = remember { Path() }
    val leftWingPath = remember { Path() }
    val rightWingPath = remember { Path() }
    val leftPlatePath = remember { Path() }
    val rightPlatePath = remember { Path() }
    val segmentPath = remember { Path() }
    val whiteContourPath = remember { Path() }
    val redContourPath = remember { Path() }
    val hexPath = remember { Path() }
    val needlePath = remember { Path() }
    val numeralTextBounds = remember { android.graphics.Rect() }

    val activeBand = controller.activeClassificationBandState.value
    val clockText = remember(controller.formattedDigitalValueState.value) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
    val odometerText = remember(odometerKm) {
        odometerKm?.takeIf { it.isFinite() && it >= 0.0 }?.let { km ->
            val rounded = km.toLong().coerceAtLeast(0L)
            String.format(Locale.US, "%06d km", rounded)
        } ?: "------ km"
    }
    val rangeText = remember(estimatedRemainingKm) {
        estimatedRemainingKm?.takeIf { it.isFinite() && it >= 0.0 }?.let { rem ->
            "${Formatters.formatNumber(rem, 0)} km"
        } ?: "--- km"
    }
    val fuelShortTag = remember(activeFuelLabel) {
        when {
            activeFuelLabel.isNullOrBlank() -> "STANDBY"
            activeFuelLabel.contains("etanol", ignoreCase = true) -> "ETANOL"
            activeFuelLabel.contains("gasolina", ignoreCase = true) -> "GASOLINA"
            activeFuelLabel.contains("diesel", ignoreCase = true) -> "DIESEL"
            activeFuelLabel.contains("gnv", ignoreCase = true) -> "GNV"
            else -> activeFuelLabel.uppercase(Locale.getDefault()).take(9)
        }
    }
    val rightWingFuelTitle = remember(activeFuelLabel) {
        when {
            activeFuelLabel.isNullOrBlank() -> "Benzina"
            activeFuelLabel.contains("etanol", ignoreCase = true) -> "Etanol"
            activeFuelLabel.contains("diesel", ignoreCase = true) -> "Diesel"
            activeFuelLabel.contains("gnv", ignoreCase = true) -> "GNV"
            else -> "Benzina"
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2.14f)
            .testTag("speedometer_dial_canvas")
    ) {
        val scale = (maxWidth.value / 356f).coerceIn(0.68f, 1.48f)
        val archCenterYRatio = 0.742f
        val centerNumeralText = cycleNumber?.takeIf { it > 0 }?.toString()
            ?: if (isActiveMeasurement) "1" else "0"

        val leftSubTop = if (cycleDistanceKm != null && cycleTotalLiters != null) {
            "CICLO ${Formatters.formatNumber(cycleDistanceKm, 0)}km"
        } else {
            "CICLO --"
        }
        val leftSubBottom = if (cycleTotalLiters != null) {
            "${Formatters.formatNumber(cycleTotalLiters, 1)} L"
        } else {
            "00.00.00"
        }

        val vMedDisplay = avgSpeedKmh?.takeIf { it.isFinite() && it >= 0.0 }?.let {
            "${Formatters.formatNumber(it, 0)} km/h"
        } ?: "-- km/h"
        val vMaxDisplay = maxSpeedKmh?.takeIf { it.isFinite() && it >= 0.0 }?.let {
            "${Formatters.formatNumber(it, 0)} km/h"
        } ?: "-- km/h"

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 32f || h <= 24f) return@Canvas

            val needleKmL = controller.needleKmL
            val ledPower = controller.ledPower
            val hudWake = controller.hudWakeProgress
            val ignitionPulse = controller.ignitionPulseProgress
            val scaleWake = controller.scaleWakeProgress
            val fraction = SportGaugeMath.valueToFraction(needleKmL.toDouble())

            val center = Offset(w * 0.50f, h * archCenterYRatio)
            val archOuterR = minOf(w * 0.308f, h * 0.705f)
            val archInnerR = archOuterR * 0.742f
            val archMidR = (archOuterR + archInnerR) * 0.5f
            val archBandW = archOuterR - archInnerR
            val archFrameStartDeg = 180f
            val archFrameSweepDeg = 180f
            val startAngleDeg = 188f
            val totalSweepDeg = 164f

            // 1. Cúpula externa escura anodizada do cockpit Huracán + contorno escalonado da tela
            buildCowlBezelPath(outerPath, w, h)
            buildHuracanScreenPath(innerPath, w, h)

            drawPath(
                path = outerPath,
                color = Color(0xDD000000),
                style = Stroke(width = 3.5.dp.toPx(), join = StrokeJoin.Round)
            )
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        HuracanCowlGunmetalLight,
                        HuracanCowlGunmetalMid,
                        HuracanCowlGunmetalDark
                    ),
                    startY = 0f,
                    endY = h
                )
            )
            drawPath(
                path = outerPath,
                color = HuracanSilverMid.copy(alpha = 0.25f),
                style = Stroke(width = 1.0.dp.toPx(), join = StrokeJoin.Round)
            )

            // 2. Fundo interno fiel: preto profundo, brilho azul-gelo nas asas, colmeia 3D, faixa metálica PRN e V-grid
            clipPath(innerPath) {
                drawRect(color = HuracanObsidianBg)

                // Atmosfera azul-gelo Lamborghini nas duas asas laterais
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to HuracanWingIceBlueGlow.copy(alpha = 0.65f),
                            0.14f to HuracanWingIceBlueDeep.copy(alpha = 0.42f),
                            0.26f to Color.Transparent,
                            0.74f to Color.Transparent,
                            0.86f to HuracanWingIceBlueDeep.copy(alpha = 0.42f),
                            1.00f to HuracanWingIceBlueGlow.copy(alpha = 0.65f)
                        )
                    )
                )

                // Luz radial sutil no centro do arco
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x281D2B3D),
                            Color(0x100E1520),
                            Color.Transparent
                        ),
                        center = Offset(center.x, h * 0.56f),
                        radius = archInnerR * 0.95f
                    ),
                    center = Offset(center.x, h * 0.56f),
                    radius = archInnerR * 0.95f
                )

                // Malha hexagonal 3D na cúpula superior com brilho especular nos ombros
                drawHexagonalCockpitMesh(
                    path = hexPath,
                    w = w,
                    h = h,
                    hexRadius = (8.8f * scale).dp.toPx(),
                    alpha = 0.42f + 0.16f * hudWake
                )

                // Vigas diagonais cromadas superiores dividindo a colmeia das asas (estilo X-wing Huracán)
                val strutBrushLeft = Brush.linearGradient(
                    colors = listOf(HuracanSilverBright.copy(alpha = 0.82f), HuracanSilverMid.copy(alpha = 0.25f)),
                    start = Offset(w * 0.155f, h * 0.305f),
                    end = Offset(center.x - archOuterR * 0.80f, h * 0.405f)
                )
                drawLine(
                    brush = strutBrushLeft,
                    start = Offset(w * 0.155f, h * 0.305f),
                    end = Offset(center.x - archOuterR * 0.80f, h * 0.405f),
                    strokeWidth = 1.4.dp.toPx()
                )
                val strutBrushRight = Brush.linearGradient(
                    colors = listOf(HuracanSilverBright.copy(alpha = 0.82f), HuracanSilverMid.copy(alpha = 0.25f)),
                    start = Offset(w * 0.845f, h * 0.305f),
                    end = Offset(center.x + archOuterR * 0.80f, h * 0.405f)
                )
                drawLine(
                    brush = strutBrushRight,
                    start = Offset(w * 0.845f, h * 0.305f),
                    end = Offset(center.x + archOuterR * 0.80f, h * 0.405f),
                    strokeWidth = 1.4.dp.toPx()
                )

                // Faixa horizontal translúcida metálica atrás do "PRN  1  2 3 4 5"
                val bandTop = h * 0.485f
                val bandBottom = h * 0.605f
                val bandLeft = center.x - archInnerR * 0.90f
                val bandRight = center.x + archInnerR * 0.90f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x101C2634),
                            0.20f to Color(0x4C5E6E82),
                            0.50f to Color(0x6478899E),
                            0.80f to Color(0x4C5E6E82),
                            1.00f to Color(0x101C2634)
                        ),
                        startX = bandLeft,
                        endX = bandRight
                    ),
                    topLeft = Offset(bandLeft, bandTop),
                    size = Size(bandRight - bandLeft, bandBottom - bandTop)
                )
                val bandBorderColor = Color.White.copy(alpha = 0.24f + 0.12f * hudWake)
                drawLine(
                    color = bandBorderColor,
                    start = Offset(bandLeft, bandTop),
                    end = Offset(bandRight, bandTop),
                    strokeWidth = 0.8.dp.toPx()
                )
                drawLine(
                    color = bandBorderColor,
                    start = Offset(bandLeft, bandBottom),
                    end = Offset(bandRight, bandBottom),
                    strokeWidth = 0.8.dp.toPx()
                )

                // Linhas de perspectiva internas na base central do arco
                val wireAlpha = 0.18f + 0.10f * hudWake
                drawLine(
                    color = Color.White.copy(alpha = wireAlpha),
                    start = Offset(center.x - archInnerR * 0.62f, h * 0.775f),
                    end = Offset(center.x - archInnerR * 0.26f, h * 0.612f),
                    strokeWidth = 0.75.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = wireAlpha),
                    start = Offset(center.x + archInnerR * 0.62f, h * 0.775f),
                    end = Offset(center.x + archInnerR * 0.26f, h * 0.612f),
                    strokeWidth = 0.75.dp.toPx()
                )

                // Asa Esquerda escalonada (Temp. Olio / Press. Olio + ícones)
                drawLeftWingPanel(
                    wingPath = leftWingPath,
                    w = w,
                    h = h,
                    center = center,
                    archOuterR = archOuterR,
                    hudWake = hudWake,
                    scale = scale,
                    hudPaint = hudMicroPaint
                )

                // Asa Direita escalonada (Benzina / Temp. Acqua + ícones)
                drawRightWingPanel(
                    wingPath = rightWingPath,
                    w = w,
                    h = h,
                    center = center,
                    archOuterR = archOuterR,
                    fuelLabel = rightWingFuelTitle,
                    fuelFillFraction = fuelFillFraction,
                    hudWake = hudWake,
                    scale = scale,
                    hudPaint = hudMicroPaint
                )

                // 3. ARCO PRINCIPAL SEGMENTADO COM TEXTURA DE METAL ESCOVADO (Huracán)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF161E2A),
                            Color(0xFF425066),
                            Color(0xFF1B232F),
                            Color(0xFF5C6E8A),
                            Color(0xFF222C3B),
                            Color(0xFF6E82A0),
                            Color(0xFF1B232F),
                            Color(0xFF4A5A73),
                            Color(0xFF161E2A)
                        ),
                        center = center
                    ),
                    startAngle = archFrameStartDeg,
                    sweepAngle = archFrameSweepDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - archMidR, center.y - archMidR),
                    size = Size(archMidR * 2f, archMidR * 2f),
                    style = Stroke(width = archBandW, cap = StrokeCap.Butt)
                )

                // Micro-linhas radiais de escovado metálico (grão de aço escovado)
                for (bs in 0 until 56) {
                    val angle = startAngleDeg + (bs / 55f) * totalSweepDeg
                    val rad = Math.toRadians(angle.toDouble())
                    val c = cos(rad).toFloat()
                    val s = sin(rad).toFloat()
                    val grainAlpha = if (bs % 3 == 0) 0.22f else (if (bs % 2 == 0) 0.14f else 0.07f)
                    drawLine(
                        color = Color.White.copy(alpha = grainAlpha),
                        start = Offset(center.x + (archInnerR + 1.dp.toPx()) * c, center.y + (archInnerR + 1.dp.toPx()) * s),
                        end = Offset(center.x + (archOuterR - 1.2.dp.toPx()) * c, center.y + (archOuterR - 1.2.dp.toPx()) * s),
                        strokeWidth = 0.5.dp.toPx()
                    )
                }

                // 24 blocos trapezoidais curvos ao longo do arco
                val totalBlocks = 24
                val redStartBlock = 18 // últimos 6 blocos em vermelho Corsa alinhados à divisão 20..25
                val activeSweepFrac = fraction.coerceIn(0f, 1f)

                for (i in 0 until totalBlocks) {
                    val bStartFrac = i / totalBlocks.toFloat()
                    val bEndFrac = (i + 1) / totalBlocks.toFloat()
                    val gapDeg = 0.62f
                    val bStartAngle = startAngleDeg + bStartFrac * totalSweepDeg + gapDeg * 0.5f
                    val bSweepAngle = (bEndFrac - bStartFrac) * totalSweepDeg - gapDeg

                    val isCorsaRedBlock = i >= redStartBlock
                    val isLitByNeedle = activeSweepFrac > bStartFrac + 0.005f
                    val blockWake = ((scaleWake * totalBlocks) - i).coerceIn(0f, 1f)

                    buildAnnularSectorPath(
                        path = segmentPath,
                        center = center,
                        innerR = archInnerR + 1.2.dp.toPx(),
                        outerR = archOuterR - 1.7.dp.toPx(),
                        startDeg = bStartAngle,
                        sweepDeg = bSweepAngle
                    )

                    val blockBrush = when {
                        isCorsaRedBlock -> {
                            val intensity = (0.68f + 0.32f * maxOf(blockWake, if (isLitByNeedle) 1f else 0f)).coerceIn(0.55f, 1f)
                            Brush.radialGradient(
                                colorStops = arrayOf(
                                    (archInnerR / archOuterR) to Color(0xFF9E1204).copy(alpha = 0.78f * intensity),
                                    ((archInnerR + archBandW * 0.52f) / archOuterR) to HuracanCorsaRed.copy(alpha = 0.94f * intensity),
                                    1.0f to HuracanCorsaOrange.copy(alpha = 0.98f * intensity)
                                ),
                                center = center,
                                radius = archOuterR
                            )
                        }
                        isLitByNeedle -> {
                            val whiteAlpha = (0.72f + 0.28f * ledPower).coerceIn(0.6f, 1f)
                            Brush.radialGradient(
                                colorStops = arrayOf(
                                    (archInnerR / archOuterR) to Color(0xFF28313D).copy(alpha = 0.88f * whiteAlpha),
                                    ((archInnerR + archBandW * 0.45f) / archOuterR) to Color(0xFFB5C3D3).copy(alpha = 0.92f * whiteAlpha),
                                    1.0f to Color(0xFFFAFDFF).copy(alpha = 0.98f * whiteAlpha)
                                ),
                                center = center,
                                radius = archOuterR
                            )
                        }
                        else -> {
                            val idleGlow = 0.14f * blockWake
                            Brush.radialGradient(
                                colorStops = arrayOf(
                                    (archInnerR / archOuterR) to Color(0xFF121A25),
                                    ((archInnerR + archBandW * 0.50f) / archOuterR) to Color(0xFF34435A).copy(alpha = 0.90f + idleGlow),
                                    1.0f to Color(0xFF687B99).copy(alpha = 0.88f + idleGlow)
                                ),
                                center = center,
                                radius = archOuterR
                            )
                        }
                    }
                    drawPath(path = segmentPath, brush = blockBrush)
                }

                // Aro cromado externo espelhado + recortes chanfrados e contorno escalonado envolvendo cada numeral (fiel à foto)
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(HuracanSilverMid, HuracanSilverBright, Color.White, HuracanSilverBright, HuracanSilverMid),
                        start = Offset(center.x - archOuterR, center.y - archOuterR),
                        end = Offset(center.x + archOuterR, center.y)
                    ),
                    startAngle = archFrameStartDeg - 1f,
                    sweepAngle = archFrameSweepDeg + 2f,
                    useCenter = false,
                    topLeft = Offset(center.x - archOuterR, center.y - archOuterR),
                    size = Size(archOuterR * 2f, archOuterR * 2f),
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Butt)
                )

                val pocketOuterR = archInnerR + archBandW * 0.35f
                val majorStepCount = 6 // 0, 5, 10, 15, 20, 25, 30
                val pocketBaseHalfDeg = 7.4f
                val pocketTopHalfDeg = 5.3f

                // 1) Recorta os nichos trapezoidais sobre a borda interna dos blocos para alojar cada número com fundo escuro
                for (k in 0..majorStepCount) {
                    val mDeg = startAngleDeg + (k / majorStepCount.toFloat()) * totalSweepDeg
                    val pBaseStart = (mDeg - pocketBaseHalfDeg).coerceAtLeast(180.4f)
                    val pTopStart = (mDeg - pocketTopHalfDeg).coerceAtLeast(181.2f)
                    val pTopEnd = (mDeg + pocketTopHalfDeg).coerceAtMost(358.8f)
                    val pBaseEnd = (mDeg + pocketBaseHalfDeg).coerceAtMost(359.6f)

                    segmentPath.reset()
                    val rStartRad = Math.toRadians(pBaseStart.toDouble())
                    val innerCutR = archInnerR - 1.5.dp.toPx()
                    segmentPath.moveTo(
                        center.x + innerCutR * cos(rStartRad).toFloat(),
                        center.y + innerCutR * sin(rStartRad).toFloat()
                    )
                    val rTopStartRad = Math.toRadians(pTopStart.toDouble())
                    segmentPath.lineTo(
                        center.x + pocketOuterR * cos(rTopStartRad).toFloat(),
                        center.y + pocketOuterR * sin(rTopStartRad).toFloat()
                    )
                    segmentPath.arcTo(
                        rect = Rect(center.x - pocketOuterR, center.y - pocketOuterR, center.x + pocketOuterR, center.y + pocketOuterR),
                        startAngleDegrees = pTopStart,
                        sweepAngleDegrees = pTopEnd - pTopStart,
                        forceMoveTo = false
                    )
                    val rEndRad = Math.toRadians(pBaseEnd.toDouble())
                    segmentPath.lineTo(
                        center.x + innerCutR * cos(rEndRad).toFloat(),
                        center.y + innerCutR * sin(rEndRad).toFloat()
                    )
                    segmentPath.close()
                    drawPath(path = segmentPath, color = HuracanObsidianBg)
                }

                // 2) Contorno contínuo poligonal da escala interna: trecho branco/prata (0..20) + trecho vermelho Corsa (25..30)
                whiteContourPath.reset()
                var currentDeg = 180.4f
                whiteContourPath.moveTo(center.x - archOuterR + 1.dp.toPx(), center.y)
                whiteContourPath.lineTo(center.x - archInnerR, center.y)

                for (k in 0..4) { // 0, 5, 10, 15, 20
                    val mDeg = startAngleDeg + (k / majorStepCount.toFloat()) * totalSweepDeg
                    val pBaseStart = (mDeg - pocketBaseHalfDeg).coerceAtLeast(180.6f)
                    val pTopStart = (mDeg - pocketTopHalfDeg).coerceAtLeast(181.4f)
                    val pTopEnd = mDeg + pocketTopHalfDeg
                    val pBaseEnd = mDeg + pocketBaseHalfDeg

                    if (pBaseStart > currentDeg) {
                        whiteContourPath.arcTo(
                            rect = Rect(center.x - archInnerR, center.y - archInnerR, center.x + archInnerR, center.y + archInnerR),
                            startAngleDegrees = currentDeg,
                            sweepAngleDegrees = pBaseStart - currentDeg,
                            forceMoveTo = false
                        )
                    }
                    val tsRad = Math.toRadians(pTopStart.toDouble())
                    whiteContourPath.lineTo(
                        center.x + pocketOuterR * cos(tsRad).toFloat(),
                        center.y + pocketOuterR * sin(tsRad).toFloat()
                    )
                    whiteContourPath.arcTo(
                        rect = Rect(center.x - pocketOuterR, center.y - pocketOuterR, center.x + pocketOuterR, center.y + pocketOuterR),
                        startAngleDegrees = pTopStart,
                        sweepAngleDegrees = pTopEnd - pTopStart,
                        forceMoveTo = false
                    )
                    val beRad = Math.toRadians(pBaseEnd.toDouble())
                    whiteContourPath.lineTo(
                        center.x + archInnerR * cos(beRad).toFloat(),
                        center.y + archInnerR * sin(beRad).toFloat()
                    )
                    currentDeg = pBaseEnd
                }
                val redSplitDeg = startAngleDeg + (redStartBlock / totalBlocks.toFloat()) * totalSweepDeg
                if (redSplitDeg > currentDeg) {
                    whiteContourPath.arcTo(
                        rect = Rect(center.x - archInnerR, center.y - archInnerR, center.x + archInnerR, center.y + archInnerR),
                        startAngleDegrees = currentDeg,
                        sweepAngleDegrees = redSplitDeg - currentDeg,
                        forceMoveTo = false
                    )
                }
                drawPath(
                    path = whiteContourPath,
                    color = Color.White.copy(alpha = 0.88f + 0.12f * ignitionPulse),
                    style = Stroke(width = 1.25.dp.toPx(), join = StrokeJoin.Round)
                )

                redContourPath.reset()
                var redCurDeg = redSplitDeg
                val rsRad = Math.toRadians(redCurDeg.toDouble())
                redContourPath.moveTo(
                    center.x + archInnerR * cos(rsRad).toFloat(),
                    center.y + archInnerR * sin(rsRad).toFloat()
                )
                for (k in 5..6) { // 25, 30
                    val mDeg = startAngleDeg + (k / majorStepCount.toFloat()) * totalSweepDeg
                    val pBaseStart = mDeg - pocketBaseHalfDeg
                    val pTopStart = mDeg - pocketTopHalfDeg
                    val pTopEnd = (mDeg + pocketTopHalfDeg).coerceAtMost(358.6f)
                    val pBaseEnd = (mDeg + pocketBaseHalfDeg).coerceAtMost(359.4f)

                    if (pBaseStart > redCurDeg) {
                        redContourPath.arcTo(
                            rect = Rect(center.x - archInnerR, center.y - archInnerR, center.x + archInnerR, center.y + archInnerR),
                            startAngleDegrees = redCurDeg,
                            sweepAngleDegrees = pBaseStart - redCurDeg,
                            forceMoveTo = false
                        )
                    }
                    val tsRad = Math.toRadians(pTopStart.toDouble())
                    redContourPath.lineTo(
                        center.x + pocketOuterR * cos(tsRad).toFloat(),
                        center.y + pocketOuterR * sin(tsRad).toFloat()
                    )
                    redContourPath.arcTo(
                        rect = Rect(center.x - pocketOuterR, center.y - pocketOuterR, center.x + pocketOuterR, center.y + pocketOuterR),
                        startAngleDegrees = pTopStart,
                        sweepAngleDegrees = pTopEnd - pTopStart,
                        forceMoveTo = false
                    )
                    val beRad = Math.toRadians(pBaseEnd.toDouble())
                    redContourPath.lineTo(
                        center.x + archInnerR * cos(beRad).toFloat(),
                        center.y + archInnerR * sin(beRad).toFloat()
                    )
                    redCurDeg = pBaseEnd
                }
                if (359.6f > redCurDeg) {
                    redContourPath.arcTo(
                        rect = Rect(center.x - archInnerR, center.y - archInnerR, center.x + archInnerR, center.y + archInnerR),
                        startAngleDegrees = redCurDeg,
                        sweepAngleDegrees = 359.6f - redCurDeg,
                        forceMoveTo = false
                    )
                }
                redContourPath.lineTo(center.x + archOuterR - 1.dp.toPx(), center.y)
                drawPath(
                    path = redContourPath,
                    color = HuracanCorsaOrange.copy(alpha = 0.96f),
                    style = Stroke(width = 1.35.dp.toPx(), join = StrokeJoin.Round)
                )

                // Pulso de partida eletrônica no contorno interno
                if (ignitionPulse > 0.01f) {
                    drawPath(
                        path = whiteContourPath,
                        color = HuracanCorsaOrange.copy(alpha = 0.42f * ignitionPulse),
                        style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Round)
                    )
                }

                // Ticks radiais saindo do contorno recortado + numerais centralizados pelos limites do glifo dentro dos nichos
                val totalSubTicks = 24
                numeralPaint.textSize = (9.8f * scale).sp.toPx()
                numeralShadowPaint.textSize = numeralPaint.textSize
                numeralShadowPaint.strokeWidth = (1.0f * scale).dp.toPx()

                for (t in 0..totalSubTicks) {
                    val tFrac = t / totalSubTicks.toFloat()
                    val deg = startAngleDeg + tFrac * totalSweepDeg
                    val rad = Math.toRadians(deg.toDouble())
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    val isMajor = t % 4 == 0
                    val isMid = !isMajor && t % 2 == 0
                    val isRedTick = t >= redStartBlock
                    val tickIn = if (isMajor) pocketOuterR + 0.3.dp.toPx() else archInnerR + 0.3.dp.toPx()
                    val tickOut = when {
                        isMajor -> pocketOuterR + archBandW * 0.28f
                        isMid -> archInnerR + archBandW * 0.32f
                        else -> archInnerR + archBandW * 0.19f
                    }

                    drawLine(
                        color = when {
                            isRedTick -> HuracanCorsaOrange
                            isMajor -> Color.White.copy(alpha = 0.98f)
                            isMid -> Color.White.copy(alpha = 0.82f)
                            else -> Color.White.copy(alpha = 0.48f)
                        },
                        start = Offset(center.x + tickIn * cosA, center.y + tickIn * sinA),
                        end = Offset(center.x + tickOut * cosA, center.y + tickOut * sinA),
                        strokeWidth = when {
                            isMajor -> 1.55.dp.toPx()
                            isMid -> 1.05.dp.toPx()
                            else -> 0.70.dp.toPx()
                        },
                        cap = StrokeCap.Butt
                    )

                    if (isMajor) {
                        val labelStr = ((t / 4) * 5).toString()
                        numeralPaint.getTextBounds(labelStr, 0, labelStr.length, numeralTextBounds)
                        val halfW = numeralTextBounds.width() * 0.5f
                        val halfH = numeralTextBounds.height() * 0.5f
                        val halfRadialExtent =
                            halfW * kotlin.math.abs(cosA) + halfH * kotlin.math.abs(sinA)
                        val pocketMargin = (2.1f * scale).dp.toPx()
                        val minLabelR = archInnerR - (2.4f * scale).dp.toPx()
                        val labelR = (pocketOuterR - pocketMargin - halfRadialExtent)
                            .coerceAtLeast(minLabelR)
                        val lx = center.x + labelR * cosA
                        val ly = center.y + labelR * sinA
                        val drawX = lx - (numeralTextBounds.left + numeralTextBounds.right) * 0.5f
                        val drawY = ly - (numeralTextBounds.top + numeralTextBounds.bottom) * 0.5f

                        numeralShadowPaint.color = android.graphics.Color.argb(200, 0, 0, 0)
                        numeralPaint.color = if (t >= 20) {
                            android.graphics.Color.rgb(255, 62, 20)
                        } else {
                            android.graphics.Color.rgb(250, 252, 255)
                        }
                        drawContext.canvas.nativeCanvas.drawText(labelStr, drawX, drawY, numeralShadowPaint)
                        drawContext.canvas.nativeCanvas.drawText(labelStr, drawX, drawY, numeralPaint)
                    }
                }

                // Aba base esquerda vazada "km/L" (contorno chanfrado igual ao "Giri x 1000" da imagem)
                val unitTabW = archBandW * 1.02f
                val unitTabH = (5.4f * scale).dp.toPx()
                val unitTabLeft = center.x - archOuterR
                val unitTabTop = center.y + 0.8.dp.toPx()
                segmentPath.reset()
                segmentPath.moveTo(unitTabLeft, unitTabTop)
                segmentPath.lineTo(unitTabLeft + unitTabW, unitTabTop)
                segmentPath.lineTo(unitTabLeft + unitTabW - 2.5.dp.toPx(), unitTabTop + unitTabH)
                segmentPath.lineTo(unitTabLeft - 2.5.dp.toPx(), unitTabTop + unitTabH)
                segmentPath.close()
                drawPath(path = segmentPath, color = Color(0x99121822))
                drawPath(
                    path = segmentPath,
                    color = HuracanSilverBright.copy(alpha = 0.78f),
                    style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
                )
                hudMicroPaint.textSize = (4.5f * scale).sp.toPx()
                hudMicroPaint.color = android.graphics.Color.rgb(236, 244, 252)
                hudMicroPaint.textAlign = Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    "km/L",
                    unitTabLeft + unitTabW * 0.45f,
                    unitTabTop + unitTabH * 0.78f,
                    hudMicroPaint
                )

                // Aba base direita vazada "CORSA" (contorno vermelho chanfrado igual ao "CORSA" da imagem)
                val corsaBarW = archBandW * 1.02f
                val corsaBarH = (5.4f * scale).dp.toPx()
                val corsaBarLeft = center.x + archInnerR + 1.2.dp.toPx()
                val corsaBarTop = center.y + 0.8.dp.toPx()
                segmentPath.reset()
                segmentPath.moveTo(corsaBarLeft, corsaBarTop)
                segmentPath.lineTo(corsaBarLeft + corsaBarW, corsaBarTop)
                segmentPath.lineTo(corsaBarLeft + corsaBarW + 2.5.dp.toPx(), corsaBarTop + corsaBarH)
                segmentPath.lineTo(corsaBarLeft + 2.5.dp.toPx(), corsaBarTop + corsaBarH)
                segmentPath.close()
                drawPath(path = segmentPath, color = HuracanCorsaRed.copy(alpha = 0.24f))
                drawPath(
                    path = segmentPath,
                    color = HuracanCorsaOrange.copy(alpha = 0.92f),
                    style = Stroke(width = 0.95.dp.toPx(), join = StrokeJoin.Round)
                )
                hudMicroPaint.textSize = (4.5f * scale).sp.toPx()
                hudMicroPaint.color = android.graphics.Color.rgb(255, 198, 180)
                hudMicroPaint.textAlign = Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    "CORSA",
                    corsaBarLeft + corsaBarW * 0.54f,
                    corsaBarTop + corsaBarH * 0.78f,
                    hudMicroPaint
                )

                // 4. PONTEIRO LARANJA-VERMELHO LUMINOSO NO ARCO
                val needleDeg = startAngleDeg + activeSweepFrac * totalSweepDeg
                val nRad = Math.toRadians(needleDeg.toDouble())
                val cosN = cos(nRad).toFloat()
                val sinN = sin(nRad).toFloat()
                val perpX = -sinN
                val perpY = cosN
                val nInR = archInnerR * 0.95f
                val nOutR = archOuterR * 0.992f
                val nHalfW = (1.65f * scale).dp.toPx()

                drawLine(
                    color = HuracanCorsaRed.copy(alpha = 0.72f),
                    start = Offset(center.x + nInR * cosN, center.y + nInR * sinN),
                    end = Offset(center.x + nOutR * cosN, center.y + nOutR * sinN),
                    strokeWidth = (5.0f * scale).dp.toPx(),
                    cap = StrokeCap.Round
                )
                needlePath.reset()
                needlePath.moveTo(center.x + nInR * cosN + perpX * nHalfW, center.y + nInR * sinN + perpY * nHalfW)
                needlePath.lineTo(center.x + nOutR * cosN + perpX * (nHalfW * 0.42f), center.y + nOutR * sinN + perpY * (nHalfW * 0.42f))
                needlePath.lineTo(center.x + nOutR * cosN - perpX * (nHalfW * 0.42f), center.y + nOutR * sinN - perpY * (nHalfW * 0.42f))
                needlePath.lineTo(center.x + nInR * cosN - perpX * nHalfW, center.y + nInR * sinN - perpY * nHalfW)
                needlePath.close()
                drawPath(
                    path = needlePath,
                    brush = Brush.linearGradient(
                        colors = listOf(HuracanCorsaRed, HuracanCorsaOrange, Color.White),
                        start = Offset(center.x + nInR * cosN, center.y + nInR * sinN),
                        end = Offset(center.x + nOutR * cosN, center.y + nOutR * sinN)
                    )
                )

                // 5. NUMERAL CENTRAL GRANDE VAZADO (estilo "1" Huracán) + PRN / 2 3 4 5 + ESC CORSA
                val centerNumeralY = h * 0.562f
                centerGearGlowPaint.textSize = (37f * scale).sp.toPx()
                centerGearGlowPaint.strokeWidth = (3.4f * scale).dp.toPx()
                centerGearGlowPaint.color = android.graphics.Color.argb(
                    (110 * (0.45f + 0.55f * hudWake)).toInt().coerceIn(0, 255),
                    255, 58, 14
                )
                centerGearStrokePaint.textSize = centerGearGlowPaint.textSize
                centerGearStrokePaint.strokeWidth = (1.6f * scale).dp.toPx()
                centerGearStrokePaint.color = android.graphics.Color.argb(
                    (242 * (0.50f + 0.50f * hudWake)).toInt().coerceIn(0, 255),
                    255, 84, 24
                )
                centerGearFillPaint.textSize = centerGearGlowPaint.textSize
                centerGearFillPaint.color = android.graphics.Color.argb(42, 255, 62, 16)
                val gFm = centerGearStrokePaint.fontMetrics
                val gBaseY = centerNumeralY - (gFm.ascent + gFm.descent) / 2f
                drawContext.canvas.nativeCanvas.drawText(centerNumeralText, center.x, gBaseY, centerGearGlowPaint)
                drawContext.canvas.nativeCanvas.drawText(centerNumeralText, center.x, gBaseY, centerGearFillPaint)
                drawContext.canvas.nativeCanvas.drawText(centerNumeralText, center.x, gBaseY, centerGearStrokePaint)

                // ESC CORSA posicionado à direita do arco interno, acima de 2 3 4 5
                hudMicroPaint.textSize = (5.6f * scale).sp.toPx()
                hudMicroPaint.textAlign = Paint.Align.CENTER
                hudMicroPaint.color = android.graphics.Color.rgb(255, 114, 34)
                drawContext.canvas.nativeCanvas.drawText("ESC CORSA", center.x + w * 0.088f, h * 0.452f, hudMicroPaint)

                // PRN e 2 3 4 5 na faixa horizontal metálica
                hudMicroPaint.textSize = (7.2f * scale).sp.toPx()
                hudMicroPaint.textAlign = Paint.Align.RIGHT
                hudMicroPaint.color = android.graphics.Color.argb(175, 22, 28, 36)
                drawContext.canvas.nativeCanvas.drawText("P R N", center.x - (16f * scale).dp.toPx(), h * 0.558f, hudMicroPaint)

                hudMicroPaint.textAlign = Paint.Align.LEFT
                drawContext.canvas.nativeCanvas.drawText("2 3 4 5", center.x + (16f * scale).dp.toPx(), h * 0.558f, hudMicroPaint)

                // 6. PLACAS BRANCAS INFERIORES + V-RAILS CROMADOS DO COCKPIT
                buildBottomLeftPlatePath(leftPlatePath, w, h)
                buildBottomRightPlatePath(rightPlatePath, w, h)

                drawPath(
                    path = leftPlatePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(HuracanLcdWhiteTop, HuracanLcdWhiteBottom),
                        startY = h * 0.795f,
                        endY = h * 0.945f
                    )
                )
                drawPath(
                    path = leftPlatePath,
                    color = Color.White.copy(alpha = 0.92f),
                    style = Stroke(width = 1.1.dp.toPx())
                )

                drawPath(
                    path = rightPlatePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(HuracanLcdWhiteTop, HuracanLcdWhiteBottom),
                        startY = h * 0.795f,
                        endY = h * 0.945f
                    )
                )
                drawPath(
                    path = rightPlatePath,
                    color = Color.White.copy(alpha = 0.92f),
                    style = Stroke(width = 1.1.dp.toPx())
                )

                // Borda superior contínua sob as placas brancas inferiores
                drawLine(
                    color = HuracanSilverBright.copy(alpha = 0.55f),
                    start = Offset(w * 0.042f, h * 0.795f),
                    end = Offset(w * 0.365f, h * 0.795f),
                    strokeWidth = 0.9.dp.toPx()
                )
                drawLine(
                    color = HuracanSilverBright.copy(alpha = 0.55f),
                    start = Offset(w * 0.635f, h * 0.795f),
                    end = Offset(w * 0.958f, h * 0.795f),
                    strokeWidth = 0.9.dp.toPx()
                )

                // 7. GRÁFICO CENTRAL INFERIOR DE PISTA / HORIZONTE EM PERSPECTIVA + "0.0"
                drawHorizonPerspectiveGraphic(
                    w = w,
                    h = h,
                    scale = scale,
                    hudWake = hudWake,
                    hudPaint = hudMicroPaint
                )
            }

            // Contorno fino prateado/gelo nítido ao redor de toda a tela escalonada (exatamente como a imagem)
            drawPath(
                path = innerPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        HuracanSilverBright.copy(alpha = 0.92f),
                        HuracanSilverMid.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.95f),
                        HuracanSilverMid.copy(alpha = 0.72f),
                        HuracanSilverBright.copy(alpha = 0.92f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                style = Stroke(width = 1.35.dp.toPx(), join = StrokeJoin.Round)
            )

            // Botões físicos inferiores na cúpula escura: CHK e 0.0
            drawBezelHardwareButton(
                center = Offset(w * 0.145f, h * 0.915f),
                btnWidth = (20f * scale).dp.toPx(),
                btnHeight = (7.5f * scale).dp.toPx(),
                tiltDeg = 17f,
                label = "CHK",
                hudPaint = hudMicroPaint,
                scale = scale
            )
            drawBezelHardwareButton(
                center = Offset(w * 0.855f, h * 0.915f),
                btnWidth = (20f * scale).dp.toPx(),
                btnHeight = (7.5f * scale).dp.toPx(),
                tiltDeg = -17f,
                label = "0.0",
                hudPaint = hudMicroPaint,
                scale = scale
            )
        }

        // === OVERLAYS DE TEXTO COM SEMÂNTICA E TESTTAGS PARA LEITURA E TESTES ===

        // Badge oficial de classificação posicionado na abertura superior central do arco
        if (activeBand != ConsumptionClassificationBand.NO_MEASUREMENT) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = maxHeight * 0.375f)
                    .clip(CutCornerShape((3f * scale).dp))
                    .background(activeBand.primaryColor.copy(alpha = 0.22f))
                    .border(
                        width = 0.8.dp,
                        color = activeBand.glowColor.copy(alpha = 0.85f),
                        shape = CutCornerShape((3f * scale).dp)
                    )
                    .padding(horizontal = (5f * scale).dp, vertical = (0.5f * scale).dp)
            ) {
                Text(
                    text = activeBand.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = OxaniumFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (6.2f * scale).sp,
                        lineHeight = (6.8f * scale).sp,
                        letterSpacing = 0.4.sp,
                        color = activeBand.glowColor
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag("speedometer_classification_badge")
                )
            }
        }

        // Sub-telemetria esquerda dentro do arco (estilo GIRO 2 / cronômetro)
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = maxWidth * 0.285f, top = maxHeight * 0.635f)
        ) {
            Text(
                text = leftSubTop,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = (6.0f * scale).sp,
                    lineHeight = (6.5f * scale).sp,
                    color = Color(0xFFDDE6F0)
                ),
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = leftSubBottom,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = (5.4f * scale).sp,
                    lineHeight = (6.0f * scale).sp,
                    color = Color(0xFFA8B5C6)
                ),
                maxLines = 1,
                softWrap = false
            )
        }

        // Sub-telemetria direita dentro do arco (V MED / V MAX)
        Row(
            horizontalArrangement = Arrangement.spacedBy((5f * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = maxWidth * 0.285f, top = maxHeight * 0.635f)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = vMedDisplay,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = (6.2f * scale).sp,
                        lineHeight = (6.8f * scale).sp,
                        color = Color(0xFFE6EEF8)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "V MED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (5.0f * scale).sp,
                        lineHeight = (5.5f * scale).sp,
                        color = Color(0xFF98A6B8)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = vMaxDisplay,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = (6.2f * scale).sp,
                        lineHeight = (6.8f * scale).sp,
                        color = Color(0xFFE6EEF8)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "V MAX",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (5.0f * scale).sp,
                        lineHeight = (5.5f * scale).sp,
                        color = Color(0xFF98A6B8)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Placa Branca Inferior Esquerda (Odômetro, Autonomia, Relógio e Combustível)
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = maxWidth * 0.185f, bottom = maxHeight * 0.072f)
                .width(maxWidth * 0.235f)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy((4f * scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = odometerText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = (6.8f * scale).sp,
                        lineHeight = (7.5f * scale).sp,
                        fontFeatureSettings = "tnum",
                        color = HuracanLcdInk
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = rangeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = (6.8f * scale).sp,
                        lineHeight = (7.5f * scale).sp,
                        fontFeatureSettings = "tnum",
                        color = HuracanLcdInkMuted
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = (6.8f * scale).sp,
                        lineHeight = (7.5f * scale).sp,
                        fontFeatureSettings = "tnum",
                        color = HuracanLcdInk
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = fuelShortTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = (6.4f * scale).sp,
                        lineHeight = (7.2f * scale).sp,
                        color = HuracanLcdInkMuted
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Placa Branca Inferior Direita (Leitura Digital Principal + km/L alinhado no topo direito como na foto)
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = maxWidth * 0.185f, bottom = maxHeight * 0.072f)
                .width(maxWidth * 0.235f)
                .graphicsLayer {
                    alpha = (0.35f + 0.65f * controller.displayWakeProgress).coerceIn(0f, 1f)
                }
        ) {
            Text(
                text = controller.formattedDigitalValueState.value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = (16.0f * scale).sp,
                    lineHeight = (16.5f * scale).sp,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum",
                    color = HuracanLcdInk
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("speedometer_efficiency_value")
            )
            Spacer(modifier = Modifier.width((3f * scale).dp))
            Text(
                text = "km/L",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RajdhaniFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = (7.4f * scale).sp,
                    lineHeight = (8.0f * scale).sp,
                    color = HuracanLcdInkMuted
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .padding(top = (2.0f * scale).dp)
                    .testTag("speedometer_efficiency_unit")
            )
        }
    }
}

private fun buildCowlBezelPath(path: Path, w: Float, h: Float) {
    path.reset()
    path.moveTo(w * 0.235f, h * 0.015f)
    path.lineTo(w * 0.765f, h * 0.015f)
    path.lineTo(w * 0.860f, h * 0.275f)
    path.lineTo(w * 0.992f, h * 0.315f)
    path.lineTo(w * 0.978f, h * 0.810f)
    path.lineTo(w * 0.895f, h * 0.972f)
    path.lineTo(w * 0.105f, h * 0.972f)
    path.lineTo(w * 0.022f, h * 0.810f)
    path.lineTo(w * 0.008f, h * 0.315f)
    path.lineTo(w * 0.140f, h * 0.275f)
    path.close()
}

private fun buildHuracanScreenPath(path: Path, w: Float, h: Float) {
    path.reset()
    path.moveTo(w * 0.245f, h * 0.045f)
    path.lineTo(w * 0.755f, h * 0.045f)
    path.lineTo(w * 0.845f, h * 0.305f)
    path.lineTo(w * 0.978f, h * 0.340f)
    path.lineTo(w * 0.962f, h * 0.772f)
    path.lineTo(w * 0.855f, h * 0.785f)
    path.lineTo(w * 0.768f, h * 0.945f)
    path.lineTo(w * 0.232f, h * 0.945f)
    path.lineTo(w * 0.145f, h * 0.785f)
    path.lineTo(w * 0.038f, h * 0.772f)
    path.lineTo(w * 0.022f, h * 0.340f)
    path.lineTo(w * 0.155f, h * 0.305f)
    path.close()
}

private fun buildBottomLeftPlatePath(path: Path, w: Float, h: Float) {
    path.reset()
    path.moveTo(w * 0.155f, h * 0.795f)
    path.lineTo(w * 0.365f, h * 0.795f)
    path.lineTo(w * 0.432f, h * 0.942f)
    path.lineTo(w * 0.238f, h * 0.942f)
    path.lineTo(w * 0.155f, h * 0.816f)
    path.close()
}

private fun buildBottomRightPlatePath(path: Path, w: Float, h: Float) {
    path.reset()
    path.moveTo(w * 0.635f, h * 0.795f)
    path.lineTo(w * 0.845f, h * 0.795f)
    path.lineTo(w * 0.845f, h * 0.816f)
    path.lineTo(w * 0.762f, h * 0.942f)
    path.lineTo(w * 0.568f, h * 0.942f)
    path.close()
}

private fun buildAnnularSectorPath(
    path: Path,
    center: Offset,
    innerR: Float,
    outerR: Float,
    startDeg: Float,
    sweepDeg: Float
) {
    path.reset()
    path.arcTo(
        rect = Rect(center.x - outerR, center.y - outerR, center.x + outerR, center.y + outerR),
        startAngleDegrees = startDeg,
        sweepAngleDegrees = sweepDeg,
        forceMoveTo = true
    )
    path.arcTo(
        rect = Rect(center.x - innerR, center.y - innerR, center.x + innerR, center.y + innerR),
        startAngleDegrees = startDeg + sweepDeg,
        sweepAngleDegrees = -sweepDeg,
        forceMoveTo = false
    )
    path.close()
}

private fun DrawScope.drawHexagonalCockpitMesh(
    path: Path,
    w: Float,
    h: Float,
    hexRadius: Float,
    alpha: Float
) {
    val dx = hexRadius * 1.56f
    val dy = hexRadius * sqrt(3f)
    val cols = (w / dx).toInt() + 2
    val rows = ((h * 0.45f) / dy).toInt() + 2

    for (col in 0..cols) {
        for (row in 0..rows) {
            val cx = col * dx
            val cy = row * dy + if (col % 2 == 1) dy * 0.5f else 0f
            if (cy > h * 0.45f) continue
            val vertFade = (1f - (cy / (h * 0.45f))).coerceIn(0f, 1f)
            val shoulderFocus = ((kotlin.math.abs(cx - w * 0.5f) / (w * 0.36f))).coerceIn(0.32f, 1.15f)
            val cellAlpha = (alpha * vertFade * shoulderFocus).coerceIn(0f, 0.72f)
            if (cellAlpha < 0.04f) continue

            path.reset()
            for (v in 0 until 6) {
                val a = Math.toRadians((60.0 * v))
                val px = cx + hexRadius * 0.90f * cos(a).toFloat()
                val py = cy + hexRadius * 0.90f * sin(a).toFloat()
                if (v == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()

            drawPath(
                path = path,
                color = Color(0xFF101620).copy(alpha = cellAlpha * 0.45f)
            )
            drawPath(
                path = path,
                color = Color(0xFFA2B5CC).copy(alpha = cellAlpha),
                style = Stroke(width = 0.95.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawLeftWingPanel(
    wingPath: Path,
    w: Float,
    h: Float,
    center: Offset,
    archOuterR: Float,
    hudWake: Float,
    scale: Float,
    hudPaint: Paint
) {
    val leftTopX = w * 0.028f
    val leftBotX = w * 0.042f
    val topY = h * 0.348f
    val botY = h * 0.768f
    val innerTopX = w * 0.215f
    val innerBotX = w * 0.172f

    wingPath.reset()
    wingPath.moveTo(leftTopX, topY)
    wingPath.lineTo(innerTopX, topY)
    wingPath.lineTo(innerBotX, botY)
    wingPath.lineTo(leftBotX, botY)
    wingPath.close()

    drawPath(
        path = wingPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0x721E528C), Color(0x18070B12)),
            startX = leftTopX,
            endX = innerTopX
        )
    )
    drawPath(
        path = wingPath,
        color = HuracanSilverBright.copy(alpha = 0.52f),
        style = Stroke(width = 0.95.dp.toPx())
    )

    // Ícone discreto de temperatura do óleo à direita do título Temp. Olio
    drawMiniThermometerIcon(
        x = innerTopX - (10f * scale).dp.toPx(),
        y = h * 0.398f,
        scale = scale,
        color = HuracanSilverBright.copy(alpha = 0.78f)
    )

    // Sub-mostrador 1: Temp. Olio (50..130..170)
    drawWingLinearBarGauge(
        startX = w * 0.050f,
        endX = innerTopX - (4f * scale).dp.toPx(),
        y = h * 0.515f,
        needleFraction = 0.18f,
        redOnRight = true,
        title = "Temp. Olio",
        minLabel = "50",
        midLabel = "130",
        maxLabel = "170",
        titleAbove = true,
        hudWake = hudWake,
        scale = scale,
        hudPaint = hudPaint
    )

    // Ícone discreto de pressão do óleo à direita do título Press. Olio
    drawMiniOilCanIcon(
        x = innerBotX - (12f * scale).dp.toPx(),
        y = h * 0.728f,
        scale = scale,
        color = HuracanSilverBright.copy(alpha = 0.78f)
    )

    // Sub-mostrador 2: Press. Olio (0..5..10)
    drawWingLinearBarGauge(
        startX = w * 0.054f,
        endX = innerBotX - (2f * scale).dp.toPx(),
        y = h * 0.650f,
        needleFraction = 0.12f,
        redOnRight = true,
        title = "Press. Olio",
        minLabel = "0",
        midLabel = "5",
        maxLabel = "10",
        titleAbove = false,
        hudWake = hudWake,
        scale = scale,
        hudPaint = hudPaint
    )
}

private fun DrawScope.drawRightWingPanel(
    wingPath: Path,
    w: Float,
    h: Float,
    center: Offset,
    archOuterR: Float,
    fuelLabel: String,
    fuelFillFraction: Float?,
    hudWake: Float,
    scale: Float,
    hudPaint: Paint
) {
    val rightTopX = w * 0.972f
    val rightBotX = w * 0.958f
    val topY = h * 0.348f
    val botY = h * 0.768f
    val innerTopX = w * 0.785f
    val innerBotX = w * 0.828f

    wingPath.reset()
    wingPath.moveTo(innerTopX, topY)
    wingPath.lineTo(rightTopX, topY)
    wingPath.lineTo(rightBotX, botY)
    wingPath.lineTo(innerBotX, botY)
    wingPath.close()

    drawPath(
        path = wingPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0x18070B12), Color(0x721E528C)),
            startX = innerTopX,
            endX = rightTopX
        )
    )
    drawPath(
        path = wingPath,
        color = HuracanSilverBright.copy(alpha = 0.52f),
        style = Stroke(width = 0.95.dp.toPx())
    )

    // Ícone discreto de bomba de combustível à esquerda do título Benzina / Combustível ativo
    drawMiniFuelPumpIcon(
        x = innerTopX + (10f * scale).dp.toPx(),
        y = h * 0.398f,
        scale = scale,
        color = HuracanSilverBright.copy(alpha = 0.82f)
    )

    // Sub-mostrador 1: Benzina / Combustível (0..50..100%)
    drawWingLinearBarGauge(
        startX = innerTopX + (4f * scale).dp.toPx(),
        endX = w * 0.950f,
        y = h * 0.515f,
        needleFraction = (fuelFillFraction ?: 0.08f).coerceIn(0f, 1f),
        redOnRight = false,
        title = fuelLabel,
        minLabel = "0",
        midLabel = "1/2",
        maxLabel = "1/1",
        titleAbove = true,
        hudWake = hudWake,
        scale = scale,
        hudPaint = hudPaint
    )

    // Ícone discreto de temperatura da água à esquerda do título Temp. Acqua
    drawMiniThermometerIcon(
        x = innerBotX + (10f * scale).dp.toPx(),
        y = h * 0.728f,
        scale = scale,
        color = HuracanSilverBright.copy(alpha = 0.78f)
    )

    // Sub-mostrador 2: Temp. Acqua (130..90..50)
    drawWingLinearBarGauge(
        startX = innerBotX + (2f * scale).dp.toPx(),
        endX = w * 0.946f,
        y = h * 0.650f,
        needleFraction = 0.18f,
        redOnRight = false,
        title = "Temp. Acqua",
        minLabel = "130",
        midLabel = "90",
        maxLabel = "50",
        titleAbove = false,
        hudWake = hudWake,
        scale = scale,
        hudPaint = hudPaint
    )
}

private fun DrawScope.drawWingLinearBarGauge(
    startX: Float,
    endX: Float,
    y: Float,
    needleFraction: Float,
    redOnRight: Boolean,
    title: String,
    minLabel: String,
    midLabel: String,
    maxLabel: String,
    titleAbove: Boolean,
    hudWake: Float,
    scale: Float,
    hudPaint: Paint
) {
    val span = (endX - startX).coerceAtLeast(16f)
    val barCount = 12
    val step = span / barCount
    val upperH = (4.2f * scale).dp.toPx()
    val lowerH = (3.4f * scale).dp.toPx()

    for (i in 0 until barCount) {
        val bx = startX + i * step
        val archLift = sin((i / (barCount - 1f)) * Math.PI).toFloat() * (2.5f * scale).dp.toPx()
        val isHotZone = if (redOnRight) i >= barCount - 3 else i < 3
        val barAlpha = 0.50f + 0.45f * hudWake

        drawLine(
            color = if (isHotZone) HuracanCorsaOrange.copy(alpha = barAlpha) else Color.White.copy(alpha = 0.88f * barAlpha),
            start = Offset(bx, y - archLift),
            end = Offset(bx, y - archLift - upperH),
            strokeWidth = (1.25f * scale).dp.toPx()
        )
        drawLine(
            color = HuracanCorsaRed.copy(alpha = if (isHotZone) 0.94f * barAlpha else 0.44f * barAlpha),
            start = Offset(bx, y - archLift + 1.2.dp.toPx()),
            end = Offset(bx, y - archLift + 1.2.dp.toPx() + lowerH),
            strokeWidth = (1.35f * scale).dp.toPx()
        )
        if (i < barCount - 1) {
            val nextBx = startX + (i + 1) * step
            val nextLift = sin(((i + 1) / (barCount - 1f)) * Math.PI).toFloat() * (2.5f * scale).dp.toPx()
            drawLine(
                color = if (isHotZone) HuracanCorsaOrange.copy(alpha = 0.95f * barAlpha) else Color.White.copy(alpha = 0.86f * barAlpha),
                start = Offset(bx, y - archLift + 0.4.dp.toPx()),
                end = Offset(nextBx, y - nextLift + 0.4.dp.toPx()),
                strokeWidth = (0.9f * scale).dp.toPx()
            )
        }
    }

    // Ponteiro laranja do sub-mostrador
    val clampedF = needleFraction.coerceIn(0f, 1f)
    val nx = startX + span * clampedF
    val nLift = sin(clampedF * Math.PI).toFloat() * (2.5f * scale).dp.toPx()
    drawLine(
        color = HuracanCorsaOrange,
        start = Offset(nx, y - nLift + lowerH + 1.dp.toPx()),
        end = Offset(nx + (1.2f * scale).dp.toPx(), y - nLift - upperH - 1.5.dp.toPx()),
        strokeWidth = (1.6f * scale).dp.toPx(),
        cap = StrokeCap.Round
    )

    // Escala numérica & título
    hudPaint.textSize = (4.4f * scale).sp.toPx()
    val numY = y - upperH - (3.2f * scale).dp.toPx()
    val normalColor = android.graphics.Color.argb(232, 234, 240, 248)
    val hotColor = android.graphics.Color.rgb(255, 68, 28)

    hudPaint.textAlign = Paint.Align.LEFT
    hudPaint.color = if (!redOnRight) hotColor else normalColor
    drawContext.canvas.nativeCanvas.drawText(minLabel, startX, numY, hudPaint)

    hudPaint.textAlign = Paint.Align.CENTER
    hudPaint.color = normalColor
    drawContext.canvas.nativeCanvas.drawText(midLabel, startX + span * 0.5f, numY - (1.8f * scale).dp.toPx(), hudPaint)

    hudPaint.textAlign = Paint.Align.RIGHT
    hudPaint.color = if (redOnRight) hotColor else normalColor
    drawContext.canvas.nativeCanvas.drawText(maxLabel, endX, numY, hudPaint)

    hudPaint.textAlign = Paint.Align.CENTER
    hudPaint.textSize = (4.5f * scale).sp.toPx()
    hudPaint.color = android.graphics.Color.argb(215, 212, 224, 238)
    val titleY = if (titleAbove) numY - (5.6f * scale).dp.toPx() else y + lowerH + (6.8f * scale).dp.toPx()
    drawContext.canvas.nativeCanvas.drawText(title, startX + span * 0.5f, titleY, hudPaint)
}

private fun DrawScope.drawMiniFuelPumpIcon(
    x: Float,
    y: Float,
    scale: Float,
    color: Color
) {
    val s = scale.dp.toPx()
    drawRect(
        color = color,
        topLeft = Offset(x - 2.5f * s, y - 3.5f * s),
        size = Size(4.2f * s, 6.2f * s),
        style = Stroke(width = 0.9f * s)
    )
    drawRect(
        color = color,
        topLeft = Offset(x - 1.6f * s, y - 2.5f * s),
        size = Size(2.4f * s, 2.0f * s)
    )
    drawLine(
        color = color,
        start = Offset(x + 1.8f * s, y - 2.0f * s),
        end = Offset(x + 3.0f * s, y + 1.5f * s),
        strokeWidth = 0.8f * s
    )
}

private fun DrawScope.drawMiniOilCanIcon(
    x: Float,
    y: Float,
    scale: Float,
    color: Color
) {
    val s = scale.dp.toPx()
    drawRect(
        color = color,
        topLeft = Offset(x - 2.5f * s, y - 1.2f * s),
        size = Size(4.6f * s, 2.4f * s),
        style = Stroke(width = 0.85f * s)
    )
    drawLine(
        color = color,
        start = Offset(x + 2.1f * s, y - 0.5f * s),
        end = Offset(x + 4.4f * s, y - 2.2f * s),
        strokeWidth = 0.85f * s
    )
}

private fun DrawScope.drawMiniThermometerIcon(
    x: Float,
    y: Float,
    scale: Float,
    color: Color
) {
    val s = scale.dp.toPx()
    drawLine(
        color = color,
        start = Offset(x, y - 3.2f * s),
        end = Offset(x, y + 1.2f * s),
        strokeWidth = 1.0f * s,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = color,
        radius = 1.4f * s,
        center = Offset(x, y + 1.8f * s)
    )
}

private fun DrawScope.drawHorizonPerspectiveGraphic(
    w: Float,
    h: Float,
    scale: Float,
    hudWake: Float,
    hudPaint: Paint
) {
    val cx = w * 0.50f
    val topY = h * 0.795f
    val botY = h * 0.922f
    val alpha = 0.76f + 0.22f * hudWake

    for (step in 0 until 5) {
        val frac = step / 4f
        val rowY = topY + (botY - topY) * frac
        val halfSpan = (5f + frac * 11.5f) * scale.dp.toPx()
        val barH = (1.35f + frac * 0.85f) * scale.dp.toPx()
        drawLine(
            color = Color.White.copy(alpha = alpha),
            start = Offset(cx - halfSpan, rowY),
            end = Offset(cx - halfSpan * 0.26f, rowY),
            strokeWidth = barH
        )
        drawLine(
            color = Color.White.copy(alpha = alpha),
            start = Offset(cx + halfSpan * 0.26f, rowY),
            end = Offset(cx + halfSpan, rowY),
            strokeWidth = barH
        )
    }

    hudPaint.textSize = (4.8f * scale).sp.toPx()
    hudPaint.color = android.graphics.Color.argb(230, 234, 240, 248)
    hudPaint.textAlign = Paint.Align.CENTER
    drawContext.canvas.nativeCanvas.drawText("0.0", cx, topY - (3.5f * scale).dp.toPx(), hudPaint)
    drawContext.canvas.nativeCanvas.drawText("0.0", cx, botY + (5.8f * scale).dp.toPx(), hudPaint)
    drawContext.canvas.nativeCanvas.drawText("0.0", cx - (20f * scale).dp.toPx(), (topY + botY) * 0.5f, hudPaint)
    drawContext.canvas.nativeCanvas.drawText("0.0", cx + (20f * scale).dp.toPx(), (topY + botY) * 0.5f, hudPaint)
}

private fun DrawScope.drawBezelHardwareButton(
    center: Offset,
    btnWidth: Float,
    btnHeight: Float,
    tiltDeg: Float,
    label: String,
    hudPaint: Paint,
    scale: Float
) {
    val rad = Math.toRadians(tiltDeg.toDouble())
    val cosT = cos(rad).toFloat()
    val sinT = sin(rad).toFloat()
    val hw = btnWidth * 0.5f
    val hh = btnHeight * 0.5f

    val path = Path().apply {
        moveTo(center.x - hw * cosT + hh * sinT, center.y - hw * sinT - hh * cosT)
        lineTo(center.x + hw * cosT + hh * sinT, center.y + hw * sinT - hh * cosT)
        lineTo(center.x + hw * cosT - hh * sinT, center.y + hw * sinT + hh * cosT)
        lineTo(center.x - hw * cosT - hh * sinT, center.y - hw * sinT + hh * cosT)
        close()
    }
    drawPath(path = path, color = Color(0xFF141922))
    drawPath(path = path, color = HuracanSilverMid.copy(alpha = 0.72f), style = Stroke(width = 0.9.dp.toPx()))

    hudPaint.textSize = (4.5f * scale).sp.toPx()
    hudPaint.color = android.graphics.Color.rgb(228, 234, 242)
    hudPaint.textAlign = Paint.Align.CENTER
    val fm = hudPaint.fontMetrics
    drawContext.canvas.nativeCanvas.drawText(label, center.x, center.y - (fm.ascent + fm.descent) * 0.5f, hudPaint)
}
