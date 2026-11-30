package com.upspa.mobile.study

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.upspa.mobile.BuildConfig
import com.upspa.mobile.autofill.STUDY_FIXTURE_LABEL
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import com.upspa.mobile.autofill.STUDY_FIXTURE_PACKAGE
import com.upspa.mobile.autofill.hasVerifiedFixtureForms
import com.upspa.mobile.autofill.matchesStudyFixtureSigner
import com.upspa.mobile.autofill.studyFixtureSigner

internal data class StudyAppCandidate(
    val label: String,
    val origin: String,
    val launcherPackage: String,
    val launcherClass: String,
)

private val fixture = StudyAppCandidate(
    STUDY_FIXTURE_LABEL,
    STUDY_FIXTURE_ORIGIN,
    STUDY_FIXTURE_PACKAGE,
    "$STUDY_FIXTURE_PACKAGE.FixtureMenuActivity",
)

/** Checks only the preapproved fixture package and leaves the profile untouched. */
internal fun discoverStudyApps(context: Context, savedOrigins: Collection<String>): List<StudyAppCandidate> {
    if (!BuildConfig.STUDY_BUILD || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return emptyList()
    val packages = context.packageManager
    val installed = try {
        installedStudyFixture(
            savedOrigins,
            BuildConfig.STUDY_FIXTURE_CERT_SHA256,
            packages::studyFixtureSigner,
            packages::hasFixtureLaunchRoute,
            packages::hasVerifiedFixtureForms,
        )
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: SecurityException) {
        null
    }
    return listOfNotNull(installed)
}

/** Rechecks the exact signed route at the time of launch and sends no account data to it. */
internal fun launchStudyApp(context: Context, app: StudyAppCandidate): Boolean {
    if (discoverStudyApps(context, emptyList()).singleOrNull() != app) return false
    // Keep the fixture in its own task so the UpSPA launcher returns to the vault.
    val intent = fixtureLauncherIntent()
        .setComponent(ComponentName(app.launcherPackage, app.launcherClass))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal fun installedStudyFixture(
    savedOrigins: Collection<String>,
    expectedSigner: String,
    readSigner: () -> String?,
    hasLaunchRoute: () -> Boolean,
    hasVerifiedForms: (String) -> Boolean,
): StudyAppCandidate? {
    if (fixture.origin in savedOrigins || expectedSigner.isEmpty()) return null
    val signer = readSigner() ?: return null
    if (!matchesStudyFixtureSigner(expectedSigner, signer) || !hasLaunchRoute() || !hasVerifiedForms(signer)) {
        return null
    }
    return fixture
}

private fun fixtureLauncherIntent() = Intent(Intent.ACTION_MAIN)
    .addCategory(Intent.CATEGORY_LAUNCHER)
    .setPackage(fixture.launcherPackage)

@Suppress("DEPRECATION")
private fun PackageManager.hasFixtureLaunchRoute(): Boolean = queryIntentActivities(fixtureLauncherIntent(), 0)
    .count { resolved ->
        val activity = resolved.activityInfo ?: return@count false
        matchesStudyFixtureLauncher(
            activity.packageName,
            activity.name,
            activity.targetActivity,
            activity.enabled && activity.applicationInfo.enabled,
            activity.exported,
        )
    } == 1

internal fun matchesStudyFixtureLauncher(
    packageName: String,
    className: String,
    aliasTarget: String?,
    enabled: Boolean,
    exported: Boolean,
): Boolean = packageName == fixture.launcherPackage && className == fixture.launcherClass &&
    aliasTarget == null && enabled && exported
