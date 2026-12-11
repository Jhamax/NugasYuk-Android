package app.project.nugaskuy.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.project.nugaskuy.ui.theme.*
import java.io.File

val SEMESTER_OPTIONS = (1..8).map { "Semester $it" }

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
    RED("RED", "Red", LabelRed, LabelRedBg, LabelRed.copy(alpha = 0.22f)),
    PURPLE("PURPLE", "Purple", Color(0xFF8B5CF6), Color(0xFFEDE9FE), Color(0xFF8B5CF6).copy(alpha = 0.22f)),
    PINK("PINK", "Pink", Color(0xFFEC4899), Color(0xFFFCE7F3), Color(0xFFEC4899).copy(alpha = 0.22f)),
    TEAL("TEAL", "Teal", Color(0xFF0D9488), Color(0xFFCCFBF1), Color(0xFF0D9488).copy(alpha = 0.22f)),
    ORANGE("ORANGE", "Orange", Color(0xFFF97316), Color(0xFFFFEDD5), Color(0xFFF97316).copy(alpha = 0.22f));

    companion object {
        fun getStyle(key: String, isDark: Boolean): Pair<Color, Color> {
            val opt = entries.find { it.key == key } ?: BLUE
            return opt.accent to (if (isDark) opt.darkBg else opt.lightBg)
        }
    }
}

@Composable
fun KelasLogoBox(
    iconName: String,
    logoUri: String?,
    warnaLabel: String,
    isDark: Boolean,
    boxSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 12.dp
) {
    val (accent, bg) = KelasColorOption.getStyle(warnaLabel, isDark)
    val bitmap = remember(logoUri) {
        if (!logoUri.isNullOrBlank()) {
            val file = File(logoUri)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
        } else null
    }

    val shape = RoundedCornerShape(cornerRadius)
    val borderStroke = if (bitmap != null) {
        BorderStroke(
            width = 1.5.dp,
            color = if (isDark) accent.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant
        )
    } else null

    Box(
        modifier = Modifier
            .size(boxSize)
            .clip(shape)
            .background(bg)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Logo Kelas",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = KelasIconOption.fromKey(iconName),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}