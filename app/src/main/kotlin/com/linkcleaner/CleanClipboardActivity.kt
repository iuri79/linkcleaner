package com.linkcleaner

import android.app.Activity
import android.os.Bundle
import com.linkcleaner.clipboard.ClipboardCleaner
import com.linkcleaner.widget.Widgets

/**
 * Invisible activity behind the home screen widget.
 *
 * Android 10+ only hands the clipboard to an app that owns the focused window, and a widget tap
 * delivers a broadcast with no window at all - `getPrimaryClip()` simply returns `null` there. The
 * tap therefore opens this fully transparent activity, which does own the focus: it cleans the
 * clipboard, reports the result and finishes before anything is drawn.
 */
class CleanClipboardActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The window is focused only after onCreate() returns, so read the clipboard one frame later.
        window.decorView.post(::cleanAndFinish)
    }

    private fun cleanAndFinish() {
        Widgets.report(this, ClipboardCleaner.clean(this))
        finish()
    }
}