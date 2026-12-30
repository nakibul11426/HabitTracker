package com.nakibul.hassan.habitbuilder.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons used in the design. Outlines come from the Lucide icon set (ISC licence). */
object AppIcons {
    val Bell: ImageVector by lazy { lineIcon("Bell", "M10.268 21a2 2 0 0 0 3.464 0M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326") }
    val Moon: ImageVector by lazy { lineIcon("Moon", "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z") }
    val Check: ImageVector by lazy { lineIcon("Check", "M20 6 9 17l-5-5", 2.2f) }
    val Book: ImageVector by lazy { lineIcon("Book", "M12 7v14M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z") }
    val ChevronRight: ImageVector by lazy { lineIcon("ChevronRight", "m9 18 6-6-6-6") }
    val ChevronLeft: ImageVector by lazy { lineIcon("ChevronLeft", "m15 18-6-6 6-6") }
    val ChevronDown: ImageVector by lazy { lineIcon("ChevronDown", "m6 9 6 6 6-6") }
    val ChevronUp: ImageVector by lazy { lineIcon("ChevronUp", "m18 15-6-6-6 6") }
    val Close: ImageVector by lazy { lineIcon("Close", "M18 6 6 18M6 6l12 12") }
    val Search: ImageVector by lazy { lineIcon("Search", "M11 4a7 7 0 1 0 0 14a7 7 0 0 0 0 -14M20 20l-4 -4", 2f) }
    val Plus: ImageVector by lazy { lineIcon("Plus", "M5 12h14M12 5v14", 2.2f) }
    val Minus: ImageVector by lazy { lineIcon("Minus", "M5 12h14", 2.2f) }
    val Pulse: ImageVector by lazy { lineIcon("Pulse", "M22 12h-4l-3 9L9 3l-3 9H2") }
    val Drop: ImageVector by lazy { lineIcon("Drop", "M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z") }
    val Pencil: ImageVector by lazy { lineIcon("Pencil", "M17 3a2.85 2.85 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z") }
    val Flame: ImageVector by lazy { lineIcon("Flame", "M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.072-2.143-.224-4.054 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.153.433-2.294 1-3a2.5 2.5 0 0 0 2.5 2.5z") }
    val Calendar: ImageVector by lazy { lineIcon("Calendar", "M8 2v4M16 2v4M3 10h18M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z") }
    val Chart: ImageVector by lazy { lineIcon("Chart", "M6 20v-6M12 20V4M18 20V10") }
    val Gear: ImageVector by lazy { lineIcon("Gear", "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6") }
    val Download: ImageVector by lazy { lineIcon("Download", "M12 15V3M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5") }
    val Upload: ImageVector by lazy { lineIcon("Upload", "M12 3v12M17 8l-5-5-5 5M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4") }
    val Trash: ImageVector by lazy { lineIcon("Trash", "M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2") }
    val Pause: ImageVector by lazy { lineIcon("Pause", "M8 5v14M16 5v14") }
    val Archive: ImageVector by lazy { lineIcon("Archive", "M3 4h18v4H3zM5 8v11a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V8M10 12h4") }
    val List: ImageVector by lazy { lineIcon("List", "M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01") }
    val More: ImageVector by lazy { lineIcon("More", "M5 12h.01M12 12h.01M19 12h.01", 3f) }
    val Sun: ImageVector by lazy { lineIcon("Sun", "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M6.3 17.7l-1.4 1.4M19.1 4.9l-1.4 1.4") }
    val Sound: ImageVector by lazy { lineIcon("Sound", "M11 5 6 9H2v6h4l5 4V5ZM15.5 8.5a5 5 0 0 1 0 7M19 5a10 10 0 0 1 0 14") }
    val Clock: ImageVector by lazy { lineIcon("Clock", "M22 12a10 10 0 1 1-20 0a10 10 0 1 1 20 0M12 6v6l4 2") }
    val Repeat: ImageVector by lazy { lineIcon("Repeat", "m17 2 4 4-4 4M3 11v-1a4 4 0 0 1 4-4h14M7 22l-4-4 4-4M21 13v1a4 4 0 0 1-4 4H3") }
    val Message: ImageVector by lazy { lineIcon("Message", "M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z") }
    val Phone: ImageVector by lazy { lineIcon("Phone", "M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2zM12 18h.01") }
    val BellRinging: ImageVector by lazy { lineIcon("BellRinging", "M10 5a2 2 0 0 1 4 0a7 7 0 0 1 4 6v3a4 4 0 0 0 2 3h-16a4 4 0 0 0 2 -3v-3a7 7 0 0 1 4 -6M9 17v1a3 3 0 0 0 6 0v-1M21 6.727a11.05 11.05 0 0 0 -2.794 -3.727M3 6.727a11.05 11.05 0 0 1 2.792 -3.727") }
}

fun lineIcon(name: String, path: String, stroke: Float = 1.8f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = stroke,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
