package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdBannerEntity
import com.example.data.BannerNetworkType
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineCarbon
import kotlinx.coroutines.delay

/**
 * Reusable carousel banner item model supporting text promotions, verified clickable links,
 * and future Google AdSense / Monetag ad slot integration.
 */
data class CarouselBannerItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val ctaText: String = "Visit Site",
    val clickUrl: String = "",
    val badgeLabel: String = "SPONSORED",
    val adUnitOrZoneId: String = "",
    val accentColorHex: String = "#25D366"
)

fun AdBannerEntity.toCarouselBannerItem(): CarouselBannerItem {
    val network = BannerNetworkType.fromString(networkType)
    return CarouselBannerItem(
        id = id,
        title = title,
        subtitle = subtitle,
        ctaText = ctaText.ifBlank { "Visit Site" },
        clickUrl = clickUrl,
        badgeLabel = network.badgeLabel,
        adUnitOrZoneId = adUnitOrZoneId,
        accentColorHex = accentColorHex
    )
}

/**
 * Reusable AutoCarouselBanner composable for the top of the user dashboard.
 * Automatically cycles slides with smooth transitions, pauses while the user drags,
 * displays verified clickable HTTPS links (e.g. https://sigmaxgemini.xo.je), and carries
 * slot metadata ready for AdSense / Monetag ad network integration.
 */
@Composable
fun AutoCarouselBanner(
    items: List<CarouselBannerItem>,
    onItemClick: (CarouselBannerItem) -> Unit,
    modifier: Modifier = Modifier,
    autoScrollIntervalMs: Long = 4_200L
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(items.size, pagerState.isScrollInProgress, autoScrollIntervalMs) {
        if (items.size > 1 && !pagerState.isScrollInProgress) {
            delay(autoScrollIntervalMs)
            val nextPage = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("auto_carousel_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = items[page]
            val accent = remember(item.accentColorHex) {
                runCatching { Color(android.graphics.Color.parseColor(item.accentColorHex)) }
                    .getOrDefault(Color(0xFF25D366))
            }
            val isWebsiteLink = item.clickUrl.contains("sigmaxgemini.xo.je", ignoreCase = true)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = item.clickUrl.isNotBlank()) {
                        onItemClick(item)
                    }
                    .testTag("carousel_banner_slide_${item.id}"),
                shape = RoundedCornerShape(18.dp),
                color = CarbonSurface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.24f),
                                    CarbonSurface,
                                    ObsidianBg
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isWebsiteLink) Icons.Default.Language else Icons.Default.Campaign,
                            contentDescription = "Banner highlight",
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.20f)
                            ) {
                                Text(
                                    text = if (isWebsiteLink) "OFFICIAL SITE" else item.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (item.adUnitOrZoneId.isNotBlank()) {
                                Text(
                                    text = "Ad Slot Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.subtitle.isNotBlank()) {
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (item.clickUrl.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.ctaText.ifBlank { "Visit" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ObsidianBg
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open banner link",
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (active) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) Color(0xFF25D366) else OutlineCarbon)
                    )
                }
            }
        }
    }
}
