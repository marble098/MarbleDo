package com.marbledo.core.designsystem

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.text.TextUtils
import android.view.View

/**
 * True when the launcher lays its rows out from right to left. A widget is drawn there, in the language
 * of the phone, and the app may be set to another one: only when the two differ do rows and alignment
 * have to be turned around. Turning them on a Persian phone as well made a Persian widget left to right.
 */
fun hostReadsRightToLeft(context: Context): Boolean {
    val own = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Resources.getSystem() already carries the language of the app here.
        runCatching { context.getSystemService(LocaleManager::class.java)?.systemLocales?.takeIf { !it.isEmpty }?.get(0) }.getOrNull()
    } else {
        null
    }
    val locale = own ?: Resources.getSystem().configuration.locales.takeIf { !it.isEmpty }?.get(0) ?: return false
    return TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL
}
