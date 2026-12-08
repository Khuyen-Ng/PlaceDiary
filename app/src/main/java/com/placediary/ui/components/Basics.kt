package com.placediary.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.placediary.R
import com.placediary.ui.Fmt
import com.placediary.ui.theme.BgMuted
import com.placediary.ui.theme.BgSurface
import com.placediary.ui.theme.BorderDefault
import com.placediary.ui.theme.BrandGroup
import com.placediary.ui.theme.BrandGroupSoft
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.StatusDangerSoft
import com.placediary.ui.theme.StatusStar
import com.placediary.ui.theme.StatusWarningSoft
import com.placediary.ui.theme.TextOnPrimary
import com.placediary.ui.theme.TextSecondary
import java.io.File

val CardShape = RoundedCornerShape(16.dp)
val ControlShape = RoundedCornerShape(16.dp)

@Composable
fun PdIcon(
    @DrawableRes id: Int,
    modifier: Modifier = Modifier,
    tint: Color = TextSecondary,
    size: Dp = 24.dp,
) {
    Icon(painterResource(id), contentDescription = null, modifier = modifier.size(size), tint = tint)
}

enum class ButtonStyle { Primary, Outline, Soft, Danger }

@Composable
fun PdButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: Int? = null,
) {
    val (bg, fg, border) = when (style) {
        ButtonStyle.Primary -> Triple(BrandPrimary, TextOnPrimary, null)
        ButtonStyle.Outline -> Triple(BgSurface, BrandPrimary, BorderDefault)
        ButtonStyle.Soft -> Triple(BrandPrimarySoft, BrandPrimaryDark, null)
        ButtonStyle.Danger -> Triple(StatusDangerSoft, StatusDanger, null)
    }
    val active = enabled && !loading
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(ControlShape)
            .background(if (active || style != ButtonStyle.Primary) bg else BrandPrimary.copy(alpha = 0.45f))
            .then(if (border != null) Modifier.border(1.dp, border, ControlShape) else Modifier)
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = fg, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (leadingIcon != null) PdIcon(leadingIcon, tint = fg, size = 20.dp)
                Text(
                    text,
                    style = PdText.H3.copy(color = if (active) fg else fg.copy(alpha = 0.6f)),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Thẻ trắng viền mảnh dùng khắp app. */
@Composable
fun PdCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    background: Color = BgSurface,
    borderColor: Color = BorderDefault,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(CardShape)
            .background(background)
            .border(BorderStroke(1.dp, borderColor), CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) { content() }
}

enum class ChipKind { Personal, Group, Neutral }

@Composable
fun PdChip(text: String, kind: ChipKind, modifier: Modifier = Modifier) {
    val (bg, fg) = when (kind) {
        ChipKind.Personal -> BrandPrimarySoft to BrandPrimaryDark
        ChipKind.Group -> BrandGroupSoft to BrandGroup
        ChipKind.Neutral -> BgMuted to TextSecondary
    }
    Box(
        modifier = modifier
            .height(22.dp)
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = PdText.CaptionSemiBold.copy(color = fg), maxLines = 1) }
}

@Composable
fun Avatar(name: String, imageUrl: String?, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BrandPrimarySoft),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUrl != null) {
            AsyncImage(model = imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            Text(Fmt.initials(name), style = PdText.CaptionSemiBold.copy(color = BrandPrimaryDark))
        }
    }
}

/** Dãy 5 sao; sao chưa được chấm có màu xám nhạt. */
@Composable
fun StarRow(rating: Int, modifier: Modifier = Modifier, size: Dp = 20.dp, onSelect: ((Int) -> Unit)? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(if (onSelect != null) 12.dp else 2.dp)) {
        for (i in 1..5) {
            val filled = i <= rating
            Box(
                modifier = Modifier
                    .size(size)
                    .then(
                        if (onSelect != null) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(i) } else Modifier,
                    ),
            ) {
                PdIcon(
                    R.drawable.ic_star_filled,
                    tint = if (filled) StatusStar else BgMuted,
                    size = size,
                )
            }
        }
    }
}

/** Ngôi sao vàng nhỏ + điểm, dùng trong thẻ kỷ niệm: ★ 4.8 */
@Composable
fun RatingBadge(rating: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        PdIcon(R.drawable.ic_star_filled, tint = StatusStar, size = 16.dp)
        Text(Fmt.ratingText(rating), style = PdText.BodySemiBold)
    }
}

private val placeholderTints = listOf(
    StatusWarningSoft to StatusStar,
    BrandPrimarySoft to BrandPrimary,
    BrandGroupSoft to BrandGroup,
)

/** Ảnh vuông bo góc; chưa có ảnh thì hiện ô màu nhạt kèm icon ảnh như thiết kế. */
@Composable
fun PhotoThumb(
    path: String?,
    modifier: Modifier = Modifier,
    tintIndex: Int = 0,
    radius: Dp = 12.dp,
    iconSize: Dp = 24.dp,
    url: String? = null,
) {
    val shape = RoundedCornerShape(radius)
    val (bg, fg) = placeholderTints[Math.floorMod(tintIndex, placeholderTints.size)]
    val file = remember(path) { path?.let { File(it).takeIf { f -> f.exists() } } }
    Box(modifier.clip(shape).background(bg), contentAlignment = Alignment.Center) {
        if (file != null || url != null) {
            AsyncImage(
                model = file ?: url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            PdIcon(R.drawable.ic_image, tint = fg, size = iconSize)
        }
    }
}

/** Dòng kỷ niệm dùng ở Home, Nhật ký, Nhóm. */
@Composable
fun MemoryRow(
    title: String,
    chipText: String,
    chipKind: ChipKind,
    dateText: String,
    rating: Int,
    subText: String,
    photoPath: String?,
    tintIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PdCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PhotoThumb(photoPath, Modifier.size(64.dp), tintIndex = tintIndex, radius = 12.dp)
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(title, style = PdText.H3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdChip(chipText, chipKind, Modifier.weight(1f, fill = false))
                    Text(dateText, style = PdText.Caption.copy(color = TextSecondary), maxLines = 1)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RatingBadge(rating)
                    Text(
                        "· $subText",
                        style = PdText.Caption.copy(color = TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PdIcon(R.drawable.ic_chevron_right, size = 20.dp)
        }
    }
}
