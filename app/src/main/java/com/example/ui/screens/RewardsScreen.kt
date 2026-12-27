package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ReferralEntity
import com.example.data.local.UserEntity
import com.example.data.security.SecurityUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassOutlineButton
import com.example.ui.components.GlowButton
import com.example.ui.components.StatusPill
import com.example.ui.localization.LuxoraStrings
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraElectricBlue
import com.example.ui.theme.LuxoraObsidian
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraViolet
import com.example.ui.theme.LuxoraWhite
import com.example.ui.theme.StatusSuccess

@Composable
fun RewardsScreen(
    user: UserEntity,
    referrals: List<ReferralEntity>,
    strings: LuxoraStrings
) {
    val context = LocalContext.current
    val referralLink = "https://luxoranexus.app/join?ref=${user.referralCode}"
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_rewards_hero_1798340733833)
    } else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.rewardsTitle, style = MaterialTheme.typography.headlineMedium, color = LuxoraWhite)
            }

            // Hero artwork card
            item {
                val shape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(shape)
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(LuxoraCyan.copy(alpha = 0.6f), LuxoraViolet.copy(alpha = 0.6f))),
                            shape
                        )
                ) {
                    AsyncImage(
                        model = R.drawable.img_rewards_hero_1798340733833,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LuxoraObsidian.copy(alpha = 0.85f), LuxoraObsidian.copy(alpha = 0.15f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = strings.rewardsHeroHeadline,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = LuxoraWhite,
                            modifier = Modifier.fillMaxWidth(0.62f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.rewardsHeroSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LuxoraTextSecondary,
                            modifier = Modifier.fillMaxWidth(0.60f)
                        )
                    }
                }
            }

            // Referral Statistics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(strings.totalInvited, referrals.size.toString(), LuxoraElectricBlue, Modifier.weight(1f))
                    StatTile(
                        strings.qualifiedLabel,
                        referrals.count { it.status == "QUALIFIED" || it.status == "REWARDED" }.toString(),
                        StatusSuccess,
                        Modifier.weight(1f)
                    )
                    StatTile(
                        strings.earnedLabel,
                        SecurityUtils.formatInrCompact(user.rewardBalancePaise),
                        LuxoraCyan,
                        Modifier.weight(1f)
                    )
                }
            }

            // Referral Code & Share Actions
            item {
                GlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.yourReferralCode, style = MaterialTheme.typography.labelLarge, color = LuxoraTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LuxoraObsidian.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, LuxoraCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = user.referralCode,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    letterSpacing = 2.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = LuxoraCyan
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = referralLink,
                                style = MaterialTheme.typography.labelMedium,
                                color = LuxoraTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassOutlineButton(
                            text = strings.copyCode,
                            icon = Icons.Rounded.ContentCopy,
                            onClick = { copyToClipboard(context, "Referral Code", user.referralCode, strings.copiedToast) },
                            modifier = Modifier.weight(1f),
                            testTag = "copy_referral_code_btn"
                        )
                        GlowButton(
                            text = strings.shareLink,
                            icon = Icons.Rounded.Share,
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join Luxora Nexus sandbox rewards with my referral code ${user.referralCode}: $referralLink"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, strings.shareLink))
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "share_referral_link_btn"
                        )
                    }
                }
            }

            // Transparent Rules Compliance Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.transparentRulesTitle, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    listOf(strings.transparentRule1, strings.transparentRule2, strings.transparentRule3).forEach { rule ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LuxoraCyan,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(rule, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                        }
                    }
                }
            }

            item {
                Text(strings.referralHistoryTitle, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
            }

            if (referrals.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = LuxoraTextSecondary, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.noReferralsYet, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(strings.noReferralsTip, style = MaterialTheme.typography.bodyMedium, color = LuxoraTextSecondary)
                        }
                    }
                }
            } else {
                items(referrals, key = { it.id }) { ref ->
                    GlassCard(cornerRadius = 16.dp, padding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = LuxoraCyan, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(ref.referredEmailMasked, style = MaterialTheme.typography.titleMedium, color = LuxoraWhite)
                                    Text(SecurityUtils.formatShortDate(ref.createdAtMs), style = MaterialTheme.typography.labelMedium, color = LuxoraTextSecondary)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+${SecurityUtils.formatInr(ref.rewardPaise)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusSuccess
                                )
                                StatusPill(status = ref.status)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    GlassCard(cornerRadius = 16.dp, padding = PaddingValues(12.dp), modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = accent)
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = LuxoraTextSecondary)
        }
    }
}
