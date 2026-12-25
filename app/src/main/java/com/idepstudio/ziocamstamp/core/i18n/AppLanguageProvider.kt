package com.idepstudio.ziocamstamp.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.idepstudio.ziocamstamp.domain.model.AppLanguage
import java.util.Locale

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ID }

@Composable
fun tr(id: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.EN) en else id

@Composable
fun currentAppLocale(): Locale = LocalAppLanguage.current.locale
