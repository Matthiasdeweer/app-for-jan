package lv.kind.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lv.kind.app.R
import lv.kind.app.ui.theme.DisplaySerif
import lv.kind.app.ui.theme.KiNDColors

/**
 * Custom 4-point KiND star icon (secondary rewards/accent mark).
 */
@Composable
fun KiNDStarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = KiNDColors.Orange
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "KiND star" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            cubicTo(cx + w * 0.06f, cy - h * 0.22f, cx + w * 0.22f, cy - h * 0.06f, w, cy)
            cubicTo(cx + w * 0.22f, cy + h * 0.06f, cx + w * 0.06f, cy + h * 0.22f, cx, h)
            cubicTo(cx - w * 0.06f, cy + h * 0.22f, cx - w * 0.22f, cy + h * 0.06f, 0f, cy)
            cubicTo(cx - w * 0.22f, cy - h * 0.06f, cx - w * 0.06f, cy - h * 0.22f, cx, 0f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

/**
 * Complete olive KiND wordmark with the orange four-point star above the lowercase 'i'.
 */
@Composable
fun KiNDWordmark(
    modifier: Modifier = Modifier,
    height: Dp = 32.dp
) {
    Row(
        modifier = modifier.semantics { contentDescription = "KiND KitchenNextDoor logo" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_kind_wordmark),
            contentDescription = "KiND",
            modifier = Modifier.height(height)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Riga",
            fontFamily = DisplaySerif,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = KiNDColors.SecondaryOlive
        )
    }
}
