package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

// The app's copy is Russian, including on devices whose system language is English.
@Composable
fun russianPlural(id: Int, count: Int): String {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val resources = remember(context, configuration) {
        val russian = Configuration(configuration).apply { setLocale(Locale.forLanguageTag("ru")) }
        context.createConfigurationContext(russian).resources
    }
    return resources.getQuantityString(id, count, count)
}
