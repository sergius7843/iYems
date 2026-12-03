package io.github.sergius7843.iyems.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sergius7843.iyems.BuildConfig
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.config.AppLinks
import io.github.sergius7843.iyems.core.config.SupportOptionKind
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.core.util.DeviceInfoHelper
import io.github.sergius7843.iyems.core.util.UpdateCheckResult
import io.github.sergius7843.iyems.core.util.UpdateChecker
import kotlinx.coroutines.launch

@Composable
fun AboutSupportScreen(
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = IYemsTheme.colors
    val cardShape = RoundedCornerShape(16.dp)

    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }

    val browserErrorMsg = stringResource(R.string.about_browser_error)
    val sponsorsNotConfiguredMsg = stringResource(R.string.about_sponsors_not_configured)
    val copiedMsg = stringResource(R.string.about_copy_toast)
    val emailUnavailableMsg = stringResource(R.string.about_contact_email_unavailable)
    val emailSubject = stringResource(R.string.about_email_subject, BuildConfig.VERSION_NAME)

    fun openUrlSafely(url: String) {
        if (!DeviceInfoHelper.openExternalUrl(context, url)) {
            onShowMessage(browserErrorMsg)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back_cd),
                    tint = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.about_title),
                style = IYemsTextStyles.PlayerTitle,
                color = colors.textPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = bottomContentPadding + 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Identity Header Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.hairlineBorder, cardShape)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceHighlight)
                        .border(1.dp, colors.hairlineBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(R.string.app_name),
                        tint = colors.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = IYemsTextStyles.ScreenTitle,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.about_version_label, BuildConfig.VERSION_NAME),
                    style = IYemsTextStyles.TabularCounter,
                    color = colors.accent
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.about_tagline),
                    style = IYemsTextStyles.SongRowSubtitle,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.background)
                        .border(1.dp, colors.hairlineBorder, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.about_privacy_badge),
                        style = IYemsTextStyles.TechnicalMeta,
                        color = colors.textMuted
                    )
                }
            }

            // Support the Project (modular options driven by AppLinks.supportOptions)
            Column {
                Text(
                    text = stringResource(R.string.about_section_support).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.hairlineBorder, cardShape)
                ) {
                    Text(
                        text = stringResource(R.string.about_support_desc),
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
                    )

                    AppLinks.supportOptions.forEach { option ->
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = colors.hairlineBorder,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        AboutActionRow(
                            icon = Icons.Rounded.Favorite,
                            trailingIcon = if (option.kind == SupportOptionKind.COPYABLE_VALUE) {
                                Icons.Rounded.ContentCopy
                            } else {
                                Icons.AutoMirrored.Rounded.OpenInNew
                            },
                            title = stringResource(option.titleRes),
                            subtitle = stringResource(option.descriptionRes),
                            accentIcon = true,
                            onClick = {
                                when (option.kind) {
                                    SupportOptionKind.EXTERNAL_URL -> {
                                        if (option.isConfigured) {
                                            openUrlSafely(option.value)
                                        } else {
                                            onShowMessage(sponsorsNotConfiguredMsg)
                                            openUrlSafely(AppLinks.GITHUB_REPO_URL)
                                        }
                                    }

                                    SupportOptionKind.COPYABLE_VALUE -> {
                                        if (option.isConfigured) {
                                            clipboard.setText(AnnotatedString(option.value))
                                            onShowMessage(copiedMsg)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Feedback & Contact
            Column {
                Text(
                    text = stringResource(R.string.about_section_feedback).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.hairlineBorder, cardShape)
                ) {
                    AboutActionRow(
                        icon = Icons.Rounded.BugReport,
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        title = stringResource(R.string.about_report_bug_title),
                        subtitle = stringResource(R.string.about_report_bug_desc),
                        onClick = { openUrlSafely(DeviceInfoHelper.buildBugReportUrl()) }
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colors.hairlineBorder,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    AboutActionRow(
                        icon = Icons.Rounded.Lightbulb,
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        title = stringResource(R.string.about_suggest_feature_title),
                        subtitle = stringResource(R.string.about_suggest_feature_desc),
                        onClick = { openUrlSafely(DeviceInfoHelper.buildFeatureRequestUrl()) }
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colors.hairlineBorder,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    AboutActionRow(
                        icon = Icons.Rounded.Email,
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        title = stringResource(R.string.about_contact_email_title),
                        subtitle = stringResource(R.string.about_contact_email_desc),
                        onClick = {
                            val emailIntent = DeviceInfoHelper.createSupportEmailIntent(emailSubject)
                            if (emailIntent == null) {
                                onShowMessage(emailUnavailableMsg)
                            } else {
                                val launched = runCatching {
                                    context.startActivity(emailIntent)
                                    true
                                }.getOrDefault(false)
                                if (!launched) {
                                    onShowMessage(emailUnavailableMsg)
                                }
                            }
                        }
                    )
                }
            }

            // Manual Updates & Source Code
            Column {
                Text(
                    text = stringResource(R.string.about_section_updates).uppercase(),
                    style = IYemsTextStyles.SectionLabel,
                    color = colors.textMuted,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.hairlineBorder, cardShape)
                ) {
                    // Manual Check for Updates row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isCheckingUpdates) {
                                scope.launch {
                                    isCheckingUpdates = true
                                    updateResult = UpdateChecker.checkLatestRelease()
                                    isCheckingUpdates = false
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.about_check_updates_title),
                                style = IYemsTextStyles.SongRowTitle,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isCheckingUpdates) {
                                    stringResource(R.string.about_checking_updates)
                                } else {
                                    stringResource(R.string.about_check_updates_desc)
                                },
                                style = IYemsTextStyles.SongRowSubtitle,
                                color = colors.textSecondary
                            )
                        }
                        if (isCheckingUpdates) {
                            Spacer(modifier = Modifier.width(10.dp))
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Inline Update Status Result
                    val res = updateResult
                    if (res != null && !isCheckingUpdates) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.background)
                                .border(1.dp, colors.hairlineBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val statusText = when (res) {
                                is UpdateCheckResult.UpToDate -> stringResource(
                                    R.string.about_update_up_to_date,
                                    res.currentVersion
                                )

                                is UpdateCheckResult.UpdateAvailable -> stringResource(
                                    R.string.about_update_available,
                                    res.latestVersion
                                )

                                UpdateCheckResult.NoReleasesYet -> stringResource(R.string.about_update_no_releases)
                                UpdateCheckResult.Error -> stringResource(R.string.about_update_error)
                            }
                            Text(
                                text = statusText,
                                style = IYemsTextStyles.TabularCounter,
                                color = when (res) {
                                    is UpdateCheckResult.UpdateAvailable -> colors.accent
                                    UpdateCheckResult.Error -> colors.dangerSoft
                                    else -> colors.textSecondary
                                },
                                modifier = Modifier.weight(1f)
                            )

                            if (res is UpdateCheckResult.UpdateAvailable) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.accent)
                                        .clickable { openUrlSafely(res.releaseUrl) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.about_update_download),
                                        style = IYemsTextStyles.SongRowSubtitle.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.onAccent
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = colors.hairlineBorder,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    AboutActionRow(
                        icon = Icons.Rounded.Code,
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        title = stringResource(R.string.about_source_code_title),
                        subtitle = stringResource(R.string.about_source_code_desc),
                        onClick = { openUrlSafely(AppLinks.GITHUB_REPO_URL) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    trailingIcon: ImageVector,
    title: String,
    subtitle: String,
    accentIcon: Boolean = false,
    onClick: () -> Unit
) {
    val colors = IYemsTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (accentIcon) colors.accent else colors.textSecondary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IYemsTextStyles.SongRowTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = IYemsTextStyles.SongRowSubtitle,
                color = colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(17.dp)
        )
    }
}
