package com.android.calc.helper
import android.graphics.drawable.Drawable

data class TargetApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isSystem: Boolean,
    var selected: Boolean = false,
    var imagePath: String? = null
)
