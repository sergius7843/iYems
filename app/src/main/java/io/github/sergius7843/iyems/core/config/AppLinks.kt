package io.github.sergius7843.iyems.core.config

/**
 * Centralized external links for iYems.
 * All repository, release, sponsorship, and support URLs must live exclusively here.
 */
object AppLinks {
    const val GITHUB_REPO_URL = "https://github.com/sergius7843/iYems"
    const val GITHUB_ISSUES_URL = "$GITHUB_REPO_URL/issues/new"
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
    const val GITHUB_RELEASES_API_URL = "https://api.github.com/repos/sergius7843/iYems/releases/latest"

    /**
     * Placeholder for GitHub Sponsors or optional donation page.
     * Set to your live sponsor URL when ready (used in Phase 3 About & Support screen).
     */
    const val SPONSORS_URL = ""

    /**
     * Placeholder for public support contact email address (without "mailto:" prefix).
     * Set to your preferred support email when ready (used in Phase 3 About & Support screen).
     */
    const val CONTACT_EMAIL = ""

    val hasSponsorsUrl: Boolean
        get() = SPONSORS_URL.isNotBlank()

    val hasContactEmail: Boolean
        get() = CONTACT_EMAIL.isNotBlank()
}
