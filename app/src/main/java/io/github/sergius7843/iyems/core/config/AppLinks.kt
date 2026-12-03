package io.github.sergius7843.iyems.core.config

import androidx.annotation.StringRes
import io.github.sergius7843.iyems.R

enum class SupportOptionKind {
    EXTERNAL_URL,
    COPYABLE_VALUE
}

data class SupportOption(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val value: String,
    val kind: SupportOptionKind = SupportOptionKind.EXTERNAL_URL
) {
    val isConfigured: Boolean
        get() = value.isNotBlank()
}

/**
 * Centralized external links & modular support options for iYems.
 * All repository, release, sponsorship, and contact URLs must live exclusively here.
 */
object AppLinks {
    const val GITHUB_REPO_URL = "https://github.com/sergius7843/iYems"
    const val GITHUB_ISSUES_URL = "$GITHUB_REPO_URL/issues/new"
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
    const val GITHUB_RELEASES_API_URL = "https://api.github.com/repos/sergius7843/iYems/releases/latest"

    /**
     * Placeholder for GitHub Sponsors or optional donation page.
     * Set to your live sponsor URL when ready (e.g. "https://github.com/sponsors/sergius7843").
     */
    const val SPONSORS_URL = ""

    /**
     * Placeholder for public support contact email address (without "mailto:" prefix).
     * Set to your preferred support email when ready.
     */
    const val CONTACT_EMAIL = ""

    val hasSponsorsUrl: Boolean
        get() = SPONSORS_URL.isNotBlank()

    val hasContactEmail: Boolean
        get() = CONTACT_EMAIL.isNotBlank()

    /**
     * Modular support methods rendered dynamically by AboutSupportScreen.
     * Add additional SupportOption entries (URLs or copyable values) here without changing UI code.
     */
    val supportOptions: List<SupportOption>
        get() = listOf(
            SupportOption(
                id = "github_sponsors",
                titleRes = R.string.about_sponsors_title,
                descriptionRes = R.string.about_sponsors_desc,
                value = SPONSORS_URL,
                kind = SupportOptionKind.EXTERNAL_URL
            )
        )
}
