package com.idepstudio.ziocamstamp.domain.model

/**
 * Active logo watermark configuration using normalized 0..1 canvas coordinates (ADR-004).
 * centerX/centerY represent the normalized center pivot of the logo on the photo canvas.
 */
data class LogoOverlayConfig(
    val enabled: Boolean = false,
    val logoFilePath: String? = null,
    val displayName: String = "",
    val centerX: Float = 0.84f,
    val centerY: Float = 0.14f,
    val widthFraction: Float = 0.18f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 0.92f,
    val locked: Boolean = false,
    val snapGuidesEnabled: Boolean = true
) {
    fun clamped(): LogoOverlayConfig = copy(
        centerX = centerX.coerceIn(0.04f, 0.96f),
        centerY = centerY.coerceIn(0.04f, 0.96f),
        widthFraction = widthFraction.coerceIn(0.06f, 0.65f),
        rotationDegrees = rotationDegrees.coerceIn(-180f, 180f),
        opacity = opacity.coerceIn(0.10f, 1.0f)
    )
}
