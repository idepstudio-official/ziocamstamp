package com.idepstudio.ziocamstamp.rendering.timestamp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.exifinterface.media.ExifInterface
import com.idepstudio.ziocamstamp.domain.model.ActivityBadgeStyle
import com.idepstudio.ziocamstamp.domain.model.CameraFilterOption
import com.idepstudio.ziocamstamp.domain.model.FormattedTimestampBlock
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampOverlayConfig
import com.idepstudio.ziocamstamp.domain.model.TimestampPosition
import java.io.File
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

data class RenderedPhotoInfo(
    val width: Int,
    val height: Int
)

/**
 * Deterministic, full-resolution, authentic field-camera timestamp renderer.
 * Designed to look like real professional documentation photography — crisp typography,
 * subtle matte scrim + hairline accent, proportional scaling, zero gimmicky/AI styling.
 */
@Singleton
class StampedPhotoRenderer @Inject constructor(
    private val filterProcessor: CameraFilterProcessor
) {

    fun renderAndCompress(
        sourceFile: File,
        outputStream: OutputStream,
        block: FormattedTimestampBlock,
        config: TimestampOverlayConfig,
        mirrorHorizontal: Boolean,
        jpegQuality: Int,
        mapCardBitmap: Bitmap? = null,
        logoConfig: LogoOverlayConfig? = null,
        targetAspectRatio: Float? = null,
        cameraFilter: CameraFilterOption = CameraFilterOption.NONE
    ): RenderedPhotoInfo {
        val orientedBitmap = decodeOrientedBitmap(sourceFile, mirrorHorizontal)
            ?: error("Gagal mendekode gambar hasil kamera")

        val rawBitmap = if (targetAspectRatio != null && targetAspectRatio > 0f) {
            cropToAspectRatio(orientedBitmap, targetAspectRatio)
        } else {
            orientedBitmap
        }

        val mutableBitmap = if (rawBitmap.isMutable && rawBitmap.config == Bitmap.Config.ARGB_8888) {
            rawBitmap
        } else {
            val copy = rawBitmap.copy(Bitmap.Config.ARGB_8888, true)
            rawBitmap.recycle()
            copy
        }

        try {
            filterProcessor.applyInPlace(mutableBitmap, cameraFilter)
            val canvas = Canvas(mutableBitmap)
            drawAuthenticTimestamp(
                canvas = canvas,
                canvasWidth = mutableBitmap.width,
                canvasHeight = mutableBitmap.height,
                block = block,
                config = config,
                mapCardBitmap = mapCardBitmap
            )
            if (config.showTrustWatermark) {
                drawRightEdgeTrustWatermark(
                    canvas = canvas,
                    canvasWidth = mutableBitmap.width,
                    canvasHeight = mutableBitmap.height
                )
            }
            if (logoConfig != null && logoConfig.enabled && !logoConfig.logoFilePath.isNullOrBlank()) {
                drawLogoOverlay(
                    canvas = canvas,
                    canvasWidth = mutableBitmap.width,
                    canvasHeight = mutableBitmap.height,
                    logoConfig = logoConfig.clamped()
                )
            }

            val ok = mutableBitmap.compress(
                Bitmap.CompressFormat.JPEG,
                jpegQuality.coerceIn(75, 100),
                outputStream
            )
            if (!ok) error("Gagal mengompres hasil foto bertimestamp")

            return RenderedPhotoInfo(
                width = mutableBitmap.width,
                height = mutableBitmap.height
            )
        } finally {
            mutableBitmap.recycle()
        }
    }

    private fun decodeOrientedBitmap(file: File, mirrorHorizontal: Boolean): Bitmap? {
        val exif = runCatching { ExifInterface(file.absolutePath) }.getOrNull()
        val orientation = exif?.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        ) ?: ExifInterface.ORIENTATION_NORMAL

        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
        if (mirrorHorizontal) {
            matrix.postScale(-1f, 1f)
        }

        if (matrix.isIdentity) return decoded

        val transformed = Bitmap.createBitmap(
            decoded,
            0,
            0,
            decoded.width,
            decoded.height,
            matrix,
            true
        )
        if (transformed !== decoded) {
            decoded.recycle()
        }
        return transformed
    }

    private fun cropToAspectRatio(source: Bitmap, targetWidthOverHeight: Float): Bitmap {
        val srcW = source.width
        val srcH = source.height
        val srcRatio = srcW.toFloat() / max(1, srcH).toFloat()
        if (kotlin.math.abs(srcRatio - targetWidthOverHeight) < 0.015f) return source

        val cropW: Int
        val cropH: Int
        if (srcRatio > targetWidthOverHeight) {
            cropH = srcH
            cropW = (srcH * targetWidthOverHeight).toInt().coerceIn(1, srcW)
        } else {
            cropW = srcW
            cropH = (srcW / targetWidthOverHeight).toInt().coerceIn(1, srcH)
        }
        val left = ((srcW - cropW) / 2).coerceAtLeast(0)
        val top = ((srcH - cropH) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(source, left, top, cropW, cropH)
        if (cropped !== source) source.recycle()
        return cropped
    }

    private fun drawAuthenticTimestamp(
        canvas: Canvas,
        canvasWidth: Int,
        canvasHeight: Int,
        block: FormattedTimestampBlock,
        config: TimestampOverlayConfig,
        mapCardBitmap: Bitmap? = null
    ) {
        val shortEdge = min(canvasWidth, canvasHeight).toFloat()
        val margin = shortEdge * 0.028f
        val primaryTextSize = (shortEdge * 0.034f).coerceIn(26f, 152f)
        val secondaryTextSize = primaryTextSize * 0.74f
        val monoTextSize = primaryTextSize * 0.68f
        val shadowRadius = max(2f, primaryTextSize * 0.09f)
        val shadowOffset = max(1f, primaryTextSize * 0.04f)

        val padH = if (config.showScrimBackground || mapCardBitmap != null) primaryTextSize * 0.52f else 0f
        val padV = if (config.showScrimBackground || mapCardBitmap != null) primaryTextSize * 0.46f else 0f
        val accentBarWidth = if (config.showAccentBar) max(3.5f, shortEdge * 0.0046f) else 0f
        val accentGap = if (config.showAccentBar) primaryTextSize * 0.40f else 0f

        val mapGap = if (mapCardBitmap != null) primaryTextSize * 0.48f else 0f
        val mapSide = if (mapCardBitmap != null) (shortEdge * 0.21f).coerceIn(140f, 640f) else 0f
        val maxBoxWidth = canvasWidth - margin * 2f
        val maxContentWidth = (maxBoxWidth - padH * 2f - mapSide - mapGap - accentBarWidth - accentGap)
            .coerceAtLeast(shortEdge * 0.36f)

        val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.WHITE
            textSize = primaryTextSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(shadowRadius, 0f, shadowOffset, Color.argb(190, 0, 0, 0))
        }

        val secondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.argb(238, 245, 245, 245)
            textSize = secondaryTextSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            setShadowLayer(shadowRadius, 0f, shadowOffset, Color.argb(185, 0, 0, 0))
        }

        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.argb(220, 232, 232, 232)
            textSize = monoTextSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            setShadowLayer(shadowRadius, 0f, shadowOffset, Color.argb(185, 0, 0, 0))
        }

        val modePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.rgb(245, 196, 0)
            textSize = monoTextSize * 0.85f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.08f
            setShadowLayer(shadowRadius, 0f, shadowOffset, Color.argb(180, 0, 0, 0))
        }

        // Build wrapped visual lines with their paints
        val visualLines = mutableListOf<Pair<String, Paint>>()

        if (block.modeTag != null) {
            visualLines += block.modeTag to modePaint
        }

        visualLines += block.primaryDateTimeLine to primaryPaint

        block.addressLine?.let { addr ->
            wrapText(addr, secondaryPaint, maxContentWidth).forEach { line ->
                visualLines += line to secondaryPaint
            }
        }

        block.telemetryLine?.let { tel ->
            wrapText(tel, monoPaint, maxContentWidth).forEach { line ->
                visualLines += line to monoPaint
            }
        }

        block.weatherLine?.let { weather ->
            visualLines += "__WEATHER__$weather" to monoPaint
        }

        block.metadataLine?.let { meta ->
            wrapText(meta, secondaryPaint, maxContentWidth).forEach { line ->
                visualLines += line to secondaryPaint
            }
        }

        block.noteLine?.let { note ->
            wrapText(note, secondaryPaint, maxContentWidth).forEach { line ->
                visualLines += line to secondaryPaint
            }
        }

        val lineGap = primaryTextSize * 0.26f

        var maxLineW = 0f
        var totalTextH = 0f
        val metricsList = visualLines.mapIndexed { idx, (text, paint) ->
            val w = paint.measureText(text)
            if (w > maxLineW) maxLineW = w
            val fm = paint.fontMetrics
            val h = fm.descent - fm.ascent
            totalTextH += h
            if (idx < visualLines.lastIndex) totalTextH += lineGap
            Triple(text, paint, fm)
        }

        val contentHeight = max(totalTextH, mapSide)
        val boxWidth = (padH * 2f + mapSide + mapGap + accentBarWidth + accentGap + maxLineW)
            .coerceAtMost(maxBoxWidth)
        val boxHeight = padV * 2f + contentHeight

        val isRight = config.position == TimestampPosition.BOTTOM_RIGHT ||
            config.position == TimestampPosition.TOP_RIGHT
        val isTop = config.position == TimestampPosition.TOP_LEFT ||
            config.position == TimestampPosition.TOP_RIGHT

        val boxLeft = if (isRight) canvasWidth - margin - boxWidth else margin
        val boxTop = if (isTop) margin else canvasHeight - margin - boxHeight
        val boxRect = RectF(boxLeft, boxTop, boxLeft + boxWidth, boxTop + boxHeight)

        // Optional Activity / Purpose Capsule cleanly anchored above the card (5 styles + custom opacity)
        val activityTitle = block.activityLabel
        if (!activityTitle.isNullOrBlank()) {
            drawActivityPurposeCapsule(
                canvas = canvas,
                activityLabel = activityTitle,
                compactTime = block.compactTimeBadge,
                badgeStyle = config.activityBadgeStyle,
                badgeOpacity = config.activityBadgeOpacity.coerceIn(0.35f, 1.0f),
                anchorLeft = boxLeft,
                anchorRight = boxRect.right,
                anchorTop = boxRect.top,
                anchorBottom = boxRect.bottom,
                isRightAligned = isRight,
                placeBelow = isTop,
                primaryTextSize = primaryTextSize
            )
        }

        // Unified matte dark card backing
        if (config.showScrimBackground || mapCardBitmap != null) {
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(138, 10, 10, 10)
                style = Paint.Style.FILL
            }
            val radius = max(8f, shortEdge * 0.012f)
            canvas.drawRoundRect(boxRect, radius, radius, scrimPaint)
        }

        // Unified Map thumbnail on the left inside the same card
        val textStartLeft = if (mapCardBitmap != null) {
            val mapTop = boxRect.top + padV + (contentHeight - mapSide) / 2f
            val mapLeft = boxRect.left + padH
            val mapDest = RectF(mapLeft, mapTop, mapLeft + mapSide, mapTop + mapSide)
            val mapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(mapCardBitmap, null, mapDest, mapPaint)
            mapDest.right + mapGap
        } else {
            boxRect.left + padH
        }

        // Crisp hairline ZioCamStamp yellow vertical accent bar
        if (config.showAccentBar) {
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(245, 196, 0)
                style = Paint.Style.FILL
            }
            val barRect = RectF(
                textStartLeft,
                boxRect.top + padV,
                textStartLeft + accentBarWidth,
                boxRect.bottom - padV
            )
            canvas.drawRoundRect(barRect, accentBarWidth / 2f, accentBarWidth / 2f, barPaint)
        }

        // Render text lines vertically centered alongside map thumbnail
        var currentTop = boxRect.top + padV + (contentHeight - totalTextH) / 2f
        val textX = textStartLeft + accentBarWidth + accentGap
        metricsList.forEachIndexed { idx, (rawText, paint, fm) ->
            val baseline = currentTop - fm.ascent
            if (rawText.startsWith("__WEATHER__")) {
                val cleanWeather = rawText.removePrefix("__WEATHER__")
                val iconSize = (fm.descent - fm.ascent) * 0.92f
                val centerY = currentTop + (fm.descent - fm.ascent) / 2f
                drawThermometerVectorIcon(canvas, textX + iconSize * 0.4f, centerY, iconSize)
                drawWeatherVectorIcon(canvas, textX + iconSize * 1.45f, centerY, iconSize, block.weatherCode)
                canvas.drawText(cleanWeather, textX + iconSize * 2.25f, baseline, paint)
            } else {
                canvas.drawText(rawText, textX, baseline, paint)
            }
            currentTop += (fm.descent - fm.ascent)
            if (idx < metricsList.lastIndex) currentTop += lineGap
        }
    }

    /**
     * Draws one of 5 selectable Activity & Time badge styles cleanly above (or below) the card,
     * honoring the user's chosen transparency (opacity 35%..100%).
     */
    private fun drawActivityPurposeCapsule(
        canvas: Canvas,
        activityLabel: String,
        compactTime: String,
        badgeStyle: ActivityBadgeStyle,
        badgeOpacity: Float,
        anchorLeft: Float,
        anchorRight: Float,
        anchorTop: Float,
        anchorBottom: Float,
        isRightAligned: Boolean,
        placeBelow: Boolean,
        primaryTextSize: Float
    ) {
        val alphaInt = (badgeOpacity.coerceIn(0.35f, 1f) * 255f).toInt().coerceIn(80, 255)
        val displayLabel = if (badgeStyle == ActivityBadgeStyle.MINIMAL_TAG) {
            activityLabel.uppercase()
        } else {
            activityLabel
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textSize = primaryTextSize * 0.86f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = when (badgeStyle) {
                ActivityBadgeStyle.CLASSIC_PILL, ActivityBadgeStyle.SOLID_YELLOW -> Color.rgb(15, 15, 18)
                ActivityBadgeStyle.DARK_PRO -> Color.rgb(245, 196, 0)
                ActivityBadgeStyle.GLASS_OUTLINE, ActivityBadgeStyle.MINIMAL_TAG -> Color.WHITE
            }
            alpha = alphaInt
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textSize = primaryTextSize * 1.02f
            typeface = Typeface.create(
                if (badgeStyle == ActivityBadgeStyle.GLASS_OUTLINE) Typeface.MONOSPACE else Typeface.SANS_SERIF,
                Typeface.BOLD
            )
            color = when (badgeStyle) {
                ActivityBadgeStyle.CLASSIC_PILL -> Color.rgb(18, 35, 76)
                ActivityBadgeStyle.SOLID_YELLOW -> Color.rgb(245, 196, 0)
                ActivityBadgeStyle.DARK_PRO, ActivityBadgeStyle.GLASS_OUTLINE, ActivityBadgeStyle.MINIMAL_TAG -> Color.WHITE
            }
            alpha = alphaInt
        }

        val innerPadH = primaryTextSize * 0.42f
        val innerPadV = primaryTextSize * 0.24f
        val outerPad = primaryTextSize * 0.16f
        val gapBetween = primaryTextSize * 0.34f
        val leftBarW = if (badgeStyle == ActivityBadgeStyle.MINIMAL_TAG) max(4f, primaryTextSize * 0.14f) else 0f
        val dotW = if (badgeStyle == ActivityBadgeStyle.GLASS_OUTLINE) primaryTextSize * 0.36f else 0f

        val labelFm = labelPaint.fontMetrics
        val timeFm = timePaint.fontMetrics
        val labelW = labelPaint.measureText(displayLabel)
        val timeW = if (compactTime.isNotBlank()) timePaint.measureText(compactTime) else 0f
        val contentH = max(labelFm.descent - labelFm.ascent, timeFm.descent - timeFm.ascent)

        val pillH = contentH + innerPadV * 2f
        val labelBoxW = labelW + innerPadH * 2f + leftBarW + dotW
        val timeExtraW = when {
            timeW <= 0f -> 0f
            badgeStyle == ActivityBadgeStyle.SOLID_YELLOW -> gapBetween + timeW + innerPadH * 1.6f
            else -> gapBetween + timeW + innerPadH
        }
        val totalW = outerPad + labelBoxW + timeExtraW + outerPad
        val totalH = pillH + outerPad * 2f
        val gapFromCard = primaryTextSize * 0.32f

        val capLeft = if (isRightAligned) anchorRight - totalW else anchorLeft
        val capTop = if (placeBelow) anchorBottom + gapFromCard else (anchorTop - gapFromCard - totalH).coerceAtLeast(12f)
        val outerRect = RectF(capLeft, capTop, capLeft + totalW, capTop + totalH)
        val outerRadius = when (badgeStyle) {
            ActivityBadgeStyle.MINIMAL_TAG -> totalH * 0.16f
            ActivityBadgeStyle.GLASS_OUTLINE -> totalH * 0.48f
            else -> totalH * 0.24f
        }

        val outerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = when (badgeStyle) {
                ActivityBadgeStyle.CLASSIC_PILL -> Color.argb((244 * badgeOpacity).toInt(), 255, 255, 255)
                ActivityBadgeStyle.DARK_PRO -> Color.argb((225 * badgeOpacity).toInt(), 14, 14, 18)
                ActivityBadgeStyle.SOLID_YELLOW -> Color.argb((245 * badgeOpacity).toInt(), 245, 196, 0)
                ActivityBadgeStyle.GLASS_OUTLINE -> Color.argb((165 * badgeOpacity).toInt(), 12, 14, 18)
                ActivityBadgeStyle.MINIMAL_TAG -> Color.argb((205 * badgeOpacity).toInt(), 10, 10, 14)
            }
            setShadowLayer(primaryTextSize * 0.16f, 0f, primaryTextSize * 0.05f, Color.argb(110, 0, 0, 0))
        }
        canvas.drawRoundRect(outerRect, outerRadius, outerRadius, outerBgPaint)

        // Optional outer border for DARK_PRO and GLASS_OUTLINE
        if (badgeStyle == ActivityBadgeStyle.DARK_PRO || badgeStyle == ActivityBadgeStyle.GLASS_OUTLINE) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(2f, primaryTextSize * 0.055f)
                color = if (badgeStyle == ActivityBadgeStyle.DARK_PRO) {
                    Color.argb((210 * badgeOpacity).toInt(), 245, 196, 0)
                } else {
                    Color.argb((200 * badgeOpacity).toInt(), 255, 255, 255)
                }
            }
            canvas.drawRoundRect(outerRect, outerRadius, outerRadius, strokePaint)
        }

        val labelStartX: Float
        val timeStartX: Float
        when (badgeStyle) {
            ActivityBadgeStyle.CLASSIC_PILL -> {
                val yellowRect = RectF(
                    outerRect.left + outerPad,
                    outerRect.top + outerPad,
                    outerRect.left + outerPad + labelBoxW,
                    outerRect.bottom - outerPad
                )
                val yellowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alphaInt, 245, 196, 0)
                }
                canvas.drawRoundRect(yellowRect, outerRadius * 0.78f, outerRadius * 0.78f, yellowPaint)
                labelStartX = yellowRect.left + innerPadH
                timeStartX = yellowRect.right + gapBetween
            }
            ActivityBadgeStyle.DARK_PRO -> {
                val innerRect = RectF(
                    outerRect.left + outerPad,
                    outerRect.top + outerPad,
                    outerRect.left + outerPad + labelBoxW,
                    outerRect.bottom - outerPad
                )
                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((65 * badgeOpacity).toInt(), 245, 196, 0)
                }
                canvas.drawRoundRect(innerRect, outerRadius * 0.75f, outerRadius * 0.75f, innerPaint)
                labelStartX = innerRect.left + innerPadH
                timeStartX = innerRect.right + gapBetween
            }
            ActivityBadgeStyle.SOLID_YELLOW -> {
                labelStartX = outerRect.left + outerPad + innerPadH
                val timeChipLeft = outerRect.left + outerPad + labelBoxW + gapBetween * 0.5f
                if (timeW > 0f) {
                    val darkChip = RectF(
                        timeChipLeft,
                        outerRect.top + outerPad,
                        outerRect.right - outerPad,
                        outerRect.bottom - outerPad
                    )
                    val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(alphaInt, 15, 15, 18)
                    }
                    canvas.drawRoundRect(darkChip, outerRadius * 0.75f, outerRadius * 0.75f, darkPaint)
                }
                timeStartX = timeChipLeft + innerPadH * 0.75f
            }
            ActivityBadgeStyle.GLASS_OUTLINE -> {
                val dotR = primaryTextSize * 0.14f
                val dotCx = outerRect.left + outerPad + innerPadH * 0.75f + dotR
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alphaInt, 245, 196, 0)
                }
                canvas.drawCircle(dotCx, outerRect.centerY(), dotR, dotPaint)
                labelStartX = dotCx + dotR + primaryTextSize * 0.24f
                timeStartX = outerRect.left + outerPad + labelBoxW + gapBetween * 0.6f
            }
            ActivityBadgeStyle.MINIMAL_TAG -> {
                val barRect = RectF(
                    outerRect.left + outerPad * 1.1f,
                    outerRect.top + outerPad * 1.3f,
                    outerRect.left + outerPad * 1.1f + leftBarW,
                    outerRect.bottom - outerPad * 1.3f
                )
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alphaInt, 245, 196, 0)
                }
                canvas.drawRoundRect(barRect, leftBarW / 2f, leftBarW / 2f, barPaint)
                labelStartX = barRect.right + innerPadH * 0.75f
                timeStartX = outerRect.left + outerPad + labelBoxW + gapBetween * 0.55f
            }
        }

        val labelBaseline = outerRect.centerY() - (labelFm.ascent + labelFm.descent) / 2f
        canvas.drawText(displayLabel, labelStartX, labelBaseline, labelPaint)

        if (timeW > 0f) {
            val timeBaseline = outerRect.centerY() - (timeFm.ascent + timeFm.descent) / 2f
            canvas.drawText(compactTime, timeStartX, timeBaseline, timePaint)
        }
    }

    /**
     * Draws the clean vertical right-edge "ZioCamStamp Verified" shield trust badge watermark
     * (rotated -90°, subtle crisp white, no random code).
     */
    private fun drawRightEdgeTrustWatermark(
        canvas: Canvas,
        canvasWidth: Int,
        canvasHeight: Int
    ) {
        val shortEdge = min(canvasWidth, canvasHeight).toFloat()
        val textSizePx = (shortEdge * 0.022f).coerceIn(18f, 68f)
        val text = "Time Verified"

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            textSize = textSizePx
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.04f
            setShadowLayer(max(2f, textSizePx * 0.14f), 0f, 1f, Color.argb(170, 0, 0, 0))
        }
        val fm = textPaint.fontMetrics
        val textW = textPaint.measureText(text)
        val iconSize = textSizePx * 1.05f
        val iconGap = textSizePx * 0.36f
        val totalLen = iconSize + iconGap + textW

        val rightEdgeMargin = shortEdge * 0.024f
        val anchorX = canvasWidth - rightEdgeMargin - (fm.descent - fm.ascent) * 0.45f
        val anchorY = canvasHeight * 0.42f + totalLen / 2f

        canvas.save()
        canvas.translate(anchorX, anchorY)
        canvas.rotate(-90f)

        // Draw crisp vector Verified Shield icon at x = 0..iconSize
        val shieldCx = iconSize * 0.5f
        val shieldCy = 0f
        val r = iconSize * 0.46f
        val shieldPath = Path().apply {
            moveTo(shieldCx, shieldCy - r)
            lineTo(shieldCx + r * 0.85f, shieldCy - r * 0.55f)
            lineTo(shieldCx + r * 0.85f, shieldCy + r * 0.12f)
            quadTo(shieldCx + r * 0.72f, shieldCy + r * 0.78f, shieldCx, shieldCy + r)
            quadTo(shieldCx - r * 0.72f, shieldCy + r * 0.78f, shieldCx - r * 0.85f, shieldCy + r * 0.12f)
            lineTo(shieldCx - r * 0.85f, shieldCy - r * 0.55f)
            close()
        }
        val shieldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 245, 196, 0)
            style = Paint.Style.STROKE
            strokeWidth = max(2f, textSizePx * 0.11f)
            strokeJoin = Paint.Join.ROUND
            setShadowLayer(max(2f, textSizePx * 0.12f), 0f, 1f, Color.argb(150, 0, 0, 0))
        }
        canvas.drawPath(shieldPath, shieldStroke)

        // Checkmark inside shield
        val checkPath = Path().apply {
            moveTo(shieldCx - r * 0.34f, shieldCy + r * 0.02f)
            lineTo(shieldCx - r * 0.06f, shieldCy + r * 0.32f)
            lineTo(shieldCx + r * 0.42f, shieldCy - r * 0.24f)
        }
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = max(2f, textSizePx * 0.11f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(checkPath, checkPaint)

        // Text right after shield icon
        val baseline = -(fm.ascent + fm.descent) / 2f
        canvas.drawText(text, iconSize + iconGap, baseline, textPaint)

        canvas.restore()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines += current.toString()
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }

    private fun drawThermometerVectorIcon(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 196, 0)
            style = Paint.Style.STROKE
            strokeWidth = max(2f, size * 0.13f)
            strokeCap = Paint.Cap.ROUND
        }
        val bulbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 196, 0)
            style = Paint.Style.FILL
        }
        val topY = cy - size * 0.38f
        val bulbY = cy + size * 0.28f
        canvas.drawLine(cx, topY, cx, bulbY, stemPaint)
        canvas.drawCircle(cx, bulbY, size * 0.18f, bulbPaint)
    }

    private fun drawWeatherVectorIcon(canvas: Canvas, cx: Float, cy: Float, size: Float, code: Int?) {
        val yellowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 196, 0)
            style = Paint.Style.FILL
        }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 196, 0)
            style = Paint.Style.STROKE
            strokeWidth = max(1.8f, size * 0.1f)
            strokeCap = Paint.Cap.ROUND
        }

        when (code) {
            0 -> {
                // Crisp sun circle + rays
                val r = size * 0.22f
                canvas.drawCircle(cx, cy, r, yellowPaint)
                for (angle in 0 until 360 step 45) {
                    val rad = Math.toRadians(angle.toDouble())
                    val x1 = cx + (r * 1.35f * kotlin.math.cos(rad)).toFloat()
                    val y1 = cy + (r * 1.35f * kotlin.math.sin(rad)).toFloat()
                    val x2 = cx + (r * 1.85f * kotlin.math.cos(rad)).toFloat()
                    val y2 = cy + (r * 1.85f * kotlin.math.sin(rad)).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, strokePaint)
                }
            }
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99 -> {
                // Cloud + rain drops
                canvas.drawCircle(cx - size * 0.14f, cy - size * 0.06f, size * 0.18f, whitePaint)
                canvas.drawCircle(cx + size * 0.08f, cy - size * 0.12f, size * 0.21f, whitePaint)
                canvas.drawCircle(cx + size * 0.24f, cy - size * 0.04f, size * 0.15f, whitePaint)
                val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(96, 165, 250)
                    strokeWidth = max(1.8f, size * 0.11f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx - size * 0.12f, cy + size * 0.16f, cx - size * 0.18f, cy + size * 0.34f, dropPaint)
                canvas.drawLine(cx + size * 0.10f, cy + size * 0.16f, cx + size * 0.04f, cy + size * 0.34f, dropPaint)
            }
            else -> {
                // Clean cloud
                canvas.drawCircle(cx - size * 0.14f, cy, size * 0.19f, whitePaint)
                canvas.drawCircle(cx + size * 0.06f, cy - size * 0.08f, size * 0.22f, whitePaint)
                canvas.drawCircle(cx + size * 0.24f, cy + size * 0.02f, size * 0.16f, whitePaint)
            }
        }
    }

    private fun drawMapCardOverlay(
        canvas: Canvas,
        canvasWidth: Int,
        canvasHeight: Int,
        mapCard: Bitmap,
        timestampPosition: TimestampPosition
    ) {
        val shortEdge = min(canvasWidth, canvasHeight).toFloat()
        val margin = shortEdge * 0.036f
        val targetW = (shortEdge * 0.30f).coerceAtMost(canvasWidth * 0.42f)
        val aspect = mapCard.width.toFloat() / max(1, mapCard.height).toFloat()
        val targetH = targetW / aspect

        // Place map card on opposite horizontal corner from timestamp so they never collide
        val left = when (timestampPosition) {
            TimestampPosition.BOTTOM_LEFT, TimestampPosition.TOP_LEFT -> canvasWidth - margin - targetW
            TimestampPosition.BOTTOM_RIGHT, TimestampPosition.TOP_RIGHT -> margin
        }
        val top = when (timestampPosition) {
            TimestampPosition.BOTTOM_LEFT, TimestampPosition.BOTTOM_RIGHT -> canvasHeight - margin - targetH
            TimestampPosition.TOP_LEFT, TimestampPosition.TOP_RIGHT -> margin
        }

        val dest = RectF(left, top, left + targetW, top + targetH)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(mapCard, null, dest, paint)
    }

    private fun drawLogoOverlay(
        canvas: Canvas,
        canvasWidth: Int,
        canvasHeight: Int,
        logoConfig: LogoOverlayConfig
    ) {
        val logoPath = logoConfig.logoFilePath ?: return
        val logoFile = File(logoPath)
        if (!logoFile.exists()) return

        val logoBitmap = BitmapFactory.decodeFile(logoFile.absolutePath) ?: return
        try {
            val targetW = canvasWidth * logoConfig.widthFraction
            val aspect = logoBitmap.width.toFloat() / max(1, logoBitmap.height).toFloat()
            val targetH = targetW / aspect

            val cx = canvasWidth * logoConfig.centerX
            val cy = canvasHeight * logoConfig.centerY

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (logoConfig.opacity * 255).toInt().coerceIn(0, 255)
            }

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(logoConfig.rotationDegrees)
            val dest = RectF(-targetW / 2f, -targetH / 2f, targetW / 2f, targetH / 2f)
            canvas.drawBitmap(logoBitmap, null, dest, paint)
            canvas.restore()
        } finally {
            logoBitmap.recycle()
        }
    }
}
