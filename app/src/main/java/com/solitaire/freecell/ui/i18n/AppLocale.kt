package com.solitaire.freecell.ui.i18n

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class AppLanguage {
    POLISH,
    ENGLISH,
    SYSTEM,
}

val LocalAppResources = staticCompositionLocalOf<Resources> {
    error("LocalAppResources must be provided via ProvideAppLocale")
}

@Composable
fun ProvideAppLocale(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val localizedResources = remember(context, language) {
        when (language) {
            AppLanguage.SYSTEM -> context.resources
            AppLanguage.POLISH -> {
                val config = Configuration(context.resources.configuration)
                config.setLocale(Locale.forLanguageTag("pl"))
                context.createConfigurationContext(config).resources
            }
            AppLanguage.ENGLISH -> {
                val config = Configuration(context.resources.configuration)
                config.setLocale(Locale.ENGLISH)
                context.createConfigurationContext(config).resources
            }
        }
    }

    CompositionLocalProvider(LocalAppResources provides localizedResources) {
        content()
    }
}

@Composable
@ReadOnlyComposable
fun appString(@StringRes id: Int, vararg formatArgs: Any): String {
    val resources = LocalAppResources.current
    return if (formatArgs.isEmpty()) {
        resources.getString(id)
    } else {
        resources.getString(id, *formatArgs)
    }
}
