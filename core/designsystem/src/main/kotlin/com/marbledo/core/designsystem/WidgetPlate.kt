package com.marbledo.core.designsystem

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.ContentScale
import androidx.glance.unit.ColorProvider
import com.marble098.marbledo.core.designsystem.R

/** The radii the two widgets use, each with the drawable that stands in for it on an older phone. */
enum class WidgetCorner(internal val radius: Int, internal val drawable: Int) {
    PLATE(26, R.drawable.widget_plate_26),
    CARD(18, R.drawable.widget_plate_18),
    ROW(14, R.drawable.widget_plate_14),
    PILL(12, R.drawable.widget_plate_12),
    ICON(8, R.drawable.widget_plate_8),
}

/**
 * A filled surface with round corners on every version of Android.
 *
 * `cornerRadius` clips a widget only from Android 12 on. Below it the call does nothing, so the surface
 * is a tinted shape there instead of a square box.
 */
fun GlanceModifier.widgetPlate(color: Color, corner: WidgetCorner): GlanceModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        background(ColorProvider(color)).cornerRadius(corner.radius.dp)
    } else {
        background(ImageProvider(corner.drawable), ContentScale.FillBounds, ColorFilter.tint(ColorProvider(color)))
    }
