package com.linkcleaner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linkcleaner.clipboard.CleanOutcome
import com.linkcleaner.clipboard.ClipboardCleaner
import com.linkcleaner.widget.Widgets
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            LinkCleanerTheme {
                CleanClipboardScreen()
            }
        }
    }
}

@Composable
internal fun CleanClipboardScreen() {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppMark()
            Spacer(Modifier.height(48.dp))
            Button(
                onClick = {
                    val message = when (val outcome = ClipboardCleaner.clean(context)) {
                        is CleanOutcome.Cleaned -> context.resources.getQuantityString(
                            R.plurals.cleaned_links,
                            outcome.sanitizedLinks,
                            outcome.sanitizedLinks,
                        )

                        CleanOutcome.AlreadyClean -> context.getString(R.string.snackbar_nothing_to_clean)
                        CleanOutcome.Empty -> context.getString(R.string.snackbar_clipboard_empty)
                        CleanOutcome.Denied -> context.getString(R.string.snackbar_clipboard_denied)
                    }
                    coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                    Widgets.resetAll(context)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.height(60.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.clean_clipboard),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** The app icon, exactly as it shows up on the launcher and on the widget. */
@Composable
private fun AppMark() {
    Box(
        modifier = Modifier
            .size(150.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(Brush.linearGradient(listOf(AppIconStart, AppIconEnd))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(150.dp),
        )
    }
}

private val AppIconStart = Color(0xFF1B2A4A)
private val AppIconEnd = Color(0xFF0F3D3A)

@Composable
internal fun LinkCleanerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Color(0xFF0E7A5F),
            onPrimary = Color.White,
            background = Color(0xFFF5F7F8),
        ),
        content = content,
    )
}
