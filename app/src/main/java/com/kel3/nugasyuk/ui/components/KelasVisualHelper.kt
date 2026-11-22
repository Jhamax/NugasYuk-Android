package com.kel3.nugasyuk.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kel3.nugasyuk.ui.theme.*

enum class KelasIconOption(val key: String, val icon: ImageVector) {
    CODE("CODE", Icons.Rounded.Code),
    DATABASE("DATABASE", Icons.Outlined.Storage),
    BOOK("BOOK", Icons.Outlined.MenuBook),
    EDIT("EDIT", Icons.Outlined.EditNote),
    CALCULATOR("CALCULATOR", Icons.Outlined.Calculate),
    WEB("WEB", Icons.Outlined.Language);

    companion object {
        fun fromKey(key: String): ImageVector =
            entries.find { it.key == key }?.icon ?: CODE.icon
    }
}

enum class KelasColorOption(
    val key: String,
    val label: String,
    val accent: Color,
    val lightBg: Color,
    val darkBg: Color
) {
    BLUE("BLUE", "Blue", LabelBlue, LabelBlueBg, LabelBlue.copy(alpha = 0.22f)),
    GREEN("GREEN", "Green", LabelGreen, LabelGreenBg, LabelGreen.copy(alpha = 0.22f)),
    YELLOW("YELLOW", "Yellow", LabelYellow, LabelYellowBg, LabelYellow.copy(alpha = 0.22f)),
    RED("RED", "Red", LabelRed, LabelRedBg, LabelRed.copy(alpha = 0.22f));

    companion object {
        fun getStyle(key: String, isDark: Boolean): Pair<Color, Color> {
            val opt = entries.find { it.key == key } ?: BLUE
            return opt.accent to (if (isDark) opt.darkBg else opt.lightBg)
        }
    }
}