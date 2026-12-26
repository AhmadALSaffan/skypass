package com.skypass.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.DarkStatusBar
import com.skypass.core.designsystem.theme.SkypassColors
import com.skypass.core.designsystem.theme.SkypassTheme

/** The big dark panel at the top of a screen. A step lighter than the page in the dark theme. */
val SkypassColors.panel: Color get() = if (isDark) surface else board

/** The pinned bar over a [BoardPanel]: back, title, and an optional action. Runs under the clock. */
@Composable
fun BoardTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val colors = SkypassTheme.colors
    DarkStatusBar(true)
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.panel)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconCircleButton(SkypassIcons.ArrowLeft, "Back", onBack, container = colors.boardRaised, tint = colors.onBoard)
        Text(
            title,
            style = SkypassTheme.typography.topBar,
            color = colors.onBoard,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (action != null) action() else Spacer(Modifier.size(44.dp))
    }
}

/** The rest of the dark panel, rounded at the bottom. It scrolls with the page. */
@Composable
fun BoardPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(SkypassTheme.colors.panel, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

/** Darkens the bottom of a photo so white text reads on it. */
fun Modifier.photoScrim(from: Float = 0.35f): Modifier = drawWithContent {
    drawContent()
    drawRect(Brush.verticalGradient(from to Color.Transparent, 1f to Color(0xE0101114)))
}

/** A photo that drifts a little slower than its frame as the page scrolls. The frame must clip. */
fun Modifier.scrollParallax(): Modifier = composed {
    // -1 at the top of the window, 1 at the bottom.
    var place by remember { mutableFloatStateOf(0f) }
    onGloballyPositioned {
        val height = it.findRootCoordinates().size.height
        if (height > 0) place = ((it.positionInRoot().y + it.size.height / 2f) / height * 2f - 1f).coerceIn(-1f, 1f)
    }.graphicsLayer {
        scaleX = 1.16f
        scaleY = 1.16f
        translationY = -place * size.height * 0.075f
    }
}

/** A small dark tag for a fact on a photo. */
@Composable
fun PhotoTag(text: String, modifier: Modifier = Modifier, container: Color = SkypassTheme.colors.accent, content: Color = SkypassTheme.colors.onAccent) {
    Box(modifier.background(container, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 5.dp)) {
        Text(text, style = SkypassTheme.typography.labelSm, color = content, maxLines = 1)
    }
}
