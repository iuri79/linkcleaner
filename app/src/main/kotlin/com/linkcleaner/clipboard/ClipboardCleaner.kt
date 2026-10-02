package com.linkcleaner.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.linkcleaner.core.LinkSanitizer

/** What happened when the clipboard was cleaned. */
sealed interface CleanOutcome {
    /** The clipboard holds nothing, or nothing that can be read as text. */
    data object Empty : CleanOutcome

    /** Text was read, but no YouTube/Instagram link in it carried a referral payload. */
    data object AlreadyClean : CleanOutcome

    /** Text was read and written back with the referral payloads removed. */
    data class Cleaned(val sanitizedLinks: Int, val inspectedLinks: Int) : CleanOutcome

    /** Android refused to hand the clipboard over. */
    data object Denied : CleanOutcome
}

/** Reads the clipboard, sanitizes it through [LinkSanitizer] and writes it back. */
object ClipboardCleaner {

    private const val CLIP_LABEL = "LinkCleaner"

    fun clean(context: Context): CleanOutcome {
        val appContext = context.applicationContext
        val clipboard = appContext.getSystemService(ClipboardManager::class.java)
            ?: return CleanOutcome.Empty

        val text = try {
            clipboard.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(appContext)
                ?.toString()
        } catch (e: RuntimeException) {
            // SecurityException on Android 10+ when the app has no focus, DeadObjectException when
            // the clipboard service is gone: both mean "no clipboard available right now".
            return CleanOutcome.Denied
        }
        if (text.isNullOrEmpty()) return CleanOutcome.Empty

        val result = LinkSanitizer.clean(text)
        if (!result.changed) return CleanOutcome.AlreadyClean

        return try {
            clipboard.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, result.text))
            CleanOutcome.Cleaned(result.sanitizedLinks, result.inspectedLinks)
        } catch (e: RuntimeException) {
            CleanOutcome.Denied
        }
    }
}