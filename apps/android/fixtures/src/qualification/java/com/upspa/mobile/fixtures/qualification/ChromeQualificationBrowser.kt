package com.upspa.mobile.fixtures.qualification

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

internal const val CHROME_PACKAGE = "com.android.chrome"
private const val CHROME_SIGNER = "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83"
private const val MIN_CHROME_VERSION = 135

internal fun isQualificationChrome(packageName: String, signer: String?, majorVersion: Int?): Boolean =
    packageName == CHROME_PACKAGE && signer == CHROME_SIGNER && majorVersion != null && majorVersion >= MIN_CHROME_VERSION

@Suppress("DEPRECATION")
internal fun hasQualificationChrome(packages: PackageManager, component: ComponentName): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || component.packageName != CHROME_PACKAGE) return false
    return try {
        val installed = packages.getPackageInfo(CHROME_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
        val signer = installed.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.let {
            MessageDigest.getInstance("SHA-256").digest(it).joinToString("") { byte -> "%02x".format(byte) }
        }
        val version = installed.versionName?.substringBefore('.')?.toIntOrNull()
        if (!isQualificationChrome(installed.packageName, signer, version)) return false
        val activity = packages.getActivityInfo(component, 0)
        activity.packageName == CHROME_PACKAGE && activity.name == component.className &&
            activity.enabled && activity.applicationInfo.enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal fun qualificationOriginEvidence(scheme: String?, domain: String?, expectedHost: String): OriginEvidence {
    // DNS and scheme case folding use ASCII. Unicode look-alikes are outside scope.
    if (scheme != null && (scheme.length > 5 || scheme.any { it.code > 127 })) return OriginEvidence.OUTSIDE_SCOPE
    if (domain != null && (domain.length > expectedHost.length + 6 || domain.any { it.code > 127 })) {
        return OriginEvidence.OUTSIDE_SCOPE
    }
    return originEvidence(scheme, domain, expectedHost)
}
