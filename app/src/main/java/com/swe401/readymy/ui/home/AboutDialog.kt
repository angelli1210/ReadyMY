package com.swe401.readymy.ui.home
import android.app.Activity
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Content
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.showPixel
import com.swe401.readymy.ui.common.stickerDialog

/** About ReadyMY: what the app is, in a few lines. The photo credits the licences require are one tap away. */
fun Activity.showAbout() {
    val version = packageManager.getPackageInfo(packageName, 0).versionName
    stickerDialog()
        .setTitle("About ReadyMY")
        .setMessage(
            """
            |ReadyMY $version
            |
            |Disaster preparedness for Malaysian secondary school students. Learn what to do before, during and after haze, floods, landslides, fires and earthquakes, then test yourself with short quizzes.
            |
            |Everything works offline.
            |Emergency: 999 (mobile 112) · BOMBA 994
            """.trimMargin()
        )
        .setNeutralButton("Photo credits") { _, _ -> showCredits() }
        .setPositiveButton("Close", null)
        .showPixel()
}

/** Author, licence and source for each photo (required by CC BY / CC BY-SA), then the art, fonts and icons. */
private fun Activity.showCredits() {
    val muted = ForegroundColorSpan(color(R.color.muted))
    val text = buildSpannedString {
        Content.photoCredits.forEachIndexed { i, c ->
            if (i > 0) append("\n\n")
            bold { append(photoName(resources.getResourceEntryName(c.photo))) }
            append("\n${c.author} · ${c.licence} · cropped and resized\n")
            inSpans(RelativeSizeSpan(0.85f), ForegroundColorSpan(color(R.color.muted))) { append(c.sourceUrl) }
        }
        append("\n\n")
        bold { append("Pixel art") }
        append("\nKenyalang, go-bag items, places and Kuala Lumpur scenes were made for ReadyMY.\n\n")
        bold { append("Fonts and icons") }
        inSpans(muted) { append("\nJersey 10 and DM Sans: SIL Open Font License 1.1\nMaterial Symbols Rounded: Apache License 2.0") }
    }
    stickerDialog()
        .setTitle("Photo credits")
        .setMessage(text)
        .setPositiveButton("Close", null)
        .showPixel()
}

/** "photo_hero_haze" becomes "Haze, header photo"; "photo_fire_during" becomes "Fire, during"; "photo_haze_api" becomes "Haze, API card". */
private fun photoName(entry: String): String {
    val words = entry.removePrefix("photo_").split('_')
    return if (words.first() == "hero") "${words.drop(1).joinToString(" ").replaceFirstChar { it.uppercase() }}, header photo"
    else "${words.first().replaceFirstChar { it.uppercase() }}, " +
        words.drop(1).joinToString(" ") { if (it == "api") "API card" else it }
}
