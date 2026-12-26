package com.swe401.readymy.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.swe401.readymy.data.model.NearbyPlace

/**
 * Implicit Intents. Each function asks Android to open another app: a browser or YouTube, the phone dialler,
 * a maps app, or the share sheet. If no app can handle the request, a short message is shown instead of a crash.
 * Assignment brief, Task 1a: Implicit Intent.
 */
object Intents {
    private const val NO_APP = "No app found to open this"

    fun openUrl(ctx: Context, url: String) = launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    fun dial999(ctx: Context) = launch(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:999")))

    fun searchNearby(ctx: Context, place: NearbyPlace) =
        launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place.query))))

    fun shareText(ctx: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        launch(ctx, Intent.createChooser(send, null))
    }

    private fun launch(ctx: Context, intent: Intent) {
        try {
            ctx.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(ctx, NO_APP, Toast.LENGTH_SHORT).show()
        }
    }
}
