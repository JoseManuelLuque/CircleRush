package com.pibardoslabs.circlerush.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pibardoslabs.circlerush.R
import com.pibardoslabs.circlerush.ui.theme.PibardosColors
import java.util.Locale

@Composable
fun BrandBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(color = PibardosColors.Ink)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(PibardosColors.Orange.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.9f, size.height * 0.12f),
                radius = size.width * 0.85f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(PibardosColors.Amber.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(size.width * 0.05f, size.height * 0.95f),
                radius = size.width * 0.8f
            )
        )

        val step = 56.dp.toPx()
        val lineColor = PibardosColors.Cream.copy(alpha = 0.05f)
        var x = 0f
        while (x < size.width) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }
}

@Composable
fun BrandHeader(
    titleFirst: String,
    titleAccent: String? = null,
    subtitle: String? = null,
    badge: String = stringResource(R.string.brand_badge)
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val showBadge = maxWidth >= 310.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BrandWordmark()
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = titleFirst.uppercase(Locale.US),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            lineHeight = 30.sp,
                            letterSpacing = (-0.7).sp
                        ),
                        color = PibardosColors.Cream
                    )
                    if (!titleAccent.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = titleAccent.uppercase(Locale.US),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 30.sp,
                                lineHeight = 30.sp,
                                letterSpacing = (-0.7).sp
                            ),
                            color = PibardosColors.Orange
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PibardosColors.MutedDark
                    )
                }
            }

            if (showBadge) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(PibardosColors.Surface.copy(alpha = 0.85f))
                        .border(1.dp, PibardosColors.LineDark, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(PibardosColors.Orange)
                        )
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = PibardosColors.MutedDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandWordmark() {
    val brandText = stringResource(R.string.brand_name).uppercase(Locale.US)
    val labsStart = brandText.indexOf("LABS").coerceAtLeast(0)
    val styledBrand = buildAnnotatedString {
        append(brandText.substring(0, labsStart))
        withStyle(SpanStyle(color = PibardosColors.OrangeBright)) {
            append(brandText.substring(labsStart))
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(PibardosColors.Orange)
        )
        Text(
            text = styledBrand,
            style = MaterialTheme.typography.labelSmall,
            color = PibardosColors.CreamDim
        )
    }
}

@Composable
fun remoteErrorText(code: String?): String {
    return stringResource(
        when (code) {
            "username_invalid" -> R.string.error_username_invalid
            "username_taken" -> R.string.error_username_taken
            "username_reserved" -> R.string.error_username_reserved
            "friend_code_invalid" -> R.string.error_friend_code_invalid
            "friend_not_found" -> R.string.error_friend_not_found
            "cannot_add_self" -> R.string.error_cannot_add_self
            "not_configured" -> R.string.error_not_configured
            "not_authenticated", "auth_error" -> R.string.error_not_authenticated
            "network_error" -> R.string.error_network
            "queued_offline" -> R.string.sync_queued
            "INVALID_POINTS", "TOO_FEW_POINTS", "TOO_MANY_POINTS", "TOO_SMALL",
            "TOO_LARGE", "NOT_A_CIRCLE", "NOT_CLOSED", "INCOMPLETE_CIRCLE",
            "MULTIPLE_LOOPS", "UNSTABLE_DRAWING" -> R.string.error_server_rejected
            else -> R.string.error_network
        }
    )
}

@Composable
fun BrandTag(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = PibardosColors.OrangeBright
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}
