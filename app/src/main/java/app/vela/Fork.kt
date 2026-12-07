package app.vela

/**
 * What makes this build a fork: its own repository and its own signing key.
 *
 * Upstream's APK is signed with a key this build does not carry, so the installer refuses it. The
 * launch-time update check reads upstream's releases, and an offer it makes would download a file
 * that cannot be installed over this build, while it would never see a build of the fork.
 */
object Fork {
    /** This fork's repository. */
    const val REPO = "Coscolete/Vela"

    /**
     * Off until this fork publishes signed releases of its own. Turning it back on needs two
     * things: the release workflow's keystore secrets in this repository, so its APKs install over
     * this build, and the update check pointed at this repository's API. The tag scheme and the
     * parsing in `SelfUpdater` are upstream's, so only the base URL changes.
     */
    const val SKIP_UPDATE_CHECK = true
}
