import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

val studyJniLibs = layout.buildDirectory.dir("generated/studyJniLibs")

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.upspa.mobile.ffi"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    buildTypes {
        create("study") {
            initWith(getByName("debug"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    sourceSets {
        // Generated bindings land here; see scripts/generate_mobile_bindings.sh.
        getByName("main").java.srcDirs("src/main/java", "src/main/generated")
        // Built .so artifacts land here; see docs/mobile-ffi-contract.md.
        getByName("main").jniLibs.setSrcDirs(emptyList<String>())
        getByName("debug").jniLibs.srcDir("src/main/jniLibs")
        getByName("release").jniLibs.srcDir("src/main/jniLibs")
        getByName("study").jniLibs.setSrcDirs(listOf(studyJniLibs))
    }
}

dependencies {
    implementation(libs.jna) { artifact { type = "aar" } }
    testImplementation(libs.junit)
    testImplementation(libs.jna)
    testImplementation(libs.org.json)
}

// ---------------------------------------------------------------------------------------------
// Host (JVM) native library for unit tests.
//
// JVM unit tests run on the build machine, not on a device, so they need the *host* build of
// libupspa_mobile_ffi (.so / .dylib / .dll), not the Android jniLibs. This builds it with the
// workspace's pinned toolchain inputs (--locked) and points JNA at it, so
// `./gradlew :ffi:testDebugUnitTest` works on a clean checkout with only `cargo` on PATH.
// ---------------------------------------------------------------------------------------------
val repoRoot: File = rootDir.parentFile.parentFile
val cargoTargetDir: File = System.getenv("CARGO_TARGET_DIR")?.let(::File) ?: repoRoot.resolve("target")
val hostLibDir: File = cargoTargetDir.resolve("release")

// Shared, read-only conformance corpus. Override with -PupspaVectorCorpus=/path/to/copy.json
// to point the conformance test at a (for example, deliberately corrupted) temporary copy.
val vectorCorpus: File = providers.gradleProperty("upspaVectorCorpus")
    .map { File(it) }
    .getOrElse(repoRoot.resolve("test-vectors/compatibility-profile-v1/vectors.json"))

val cargoBuildHost = tasks.register<Exec>("cargoBuildHost") {
    description = "Builds the host cdylib of upspa-mobile-ffi for JVM unit tests."
    workingDir = repoRoot
    commandLine("cargo", "build", "--locked", "--release", "-p", "upspa-mobile-ffi")
    inputs.dir(repoRoot.resolve("crates/upspa-mobile-ffi/src"))
    inputs.dir(repoRoot.resolve("crates/upspa-core/src"))
    inputs.file(repoRoot.resolve("Cargo.lock"))
    outputs.dir(hostLibDir)
}

tasks.withType<Test>().configureEach {
    dependsOn(cargoBuildHost)
    inputs.file(vectorCorpus)
    systemProperty("jna.library.path", hostLibDir.absolutePath)
    systemProperty("upspa.vectorCorpus", vectorCorpus.absolutePath)
    testLogging {
        events("passed", "failed", "skipped")
        // FULL so assertion messages are visible (SHORT prints only the exception type and line).
        // Assertion messages in these tests carry vector IDs only, never secret values.
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = true
    }
}

// ---------------------------------------------------------------------------------------------
// Android native packaging (API 26). Required for study; opt-in otherwise.
// Requires cargo-ndk and NDK r27c via ANDROID_NDK_HOME or <sdk>/ndk/<version>.
// ---------------------------------------------------------------------------------------------
val upspaNdkVersion = "27.2.12479018"
val androidAbis = listOf("x86_64", "arm64-v8a")
val ndkHome: String = System.getenv("ANDROID_NDK_HOME")
    ?: android.sdkDirectory.resolve("ndk/$upspaNdkVersion").absolutePath

fun registerNativeBuild(name: String, jniLibsDir: File) = tasks.register<Exec>(name) {
    description = "Builds libupspa_mobile_ffi.so for Android $androidAbis (API 26)."
    group = "build"
    workingDir = repoRoot
    environment("ANDROID_NDK_HOME", ndkHome)
    commandLine(
        listOf("cargo", "ndk") + androidAbis.flatMap { listOf("-t", it) } +
            listOf("-P", "26", "-o", jniLibsDir.absolutePath, "build", "--locked", "--release", "-p", "upspa-mobile-ffi")
    )
    // Cargo decides freshness: its fingerprints cover sources, every manifest and profile,
    // Cargo.lock and the toolchain. A partial Gradle input list here once hid a profile change.
    outputs.upToDateWhen { false }
    outputs.files(androidAbis.map { jniLibsDir.resolve("$it/libupspa_mobile_ffi.so") })
    doFirst {
        val props = File(ndkHome, "source.properties")
        if (!props.isFile) throw GradleException("NDK not found at $ndkHome (set ANDROID_NDK_HOME)")
        val rev = props.readLines().firstOrNull { it.startsWith("Pkg.Revision") }?.substringAfter("=")?.trim()
        if (rev != upspaNdkVersion) throw GradleException("NDK $rev found, expected $upspaNdkVersion")
    }
}

val cargoBuildAndroid = registerNativeBuild("cargoBuildAndroid", projectDir.resolve("src/main/jniLibs"))
val cargoBuildStudy = registerNativeBuild("cargoBuildStudy", studyJniLibs.get().asFile)
val nativeInEveryBuild = providers.gradleProperty("upspaAndroidNative").orNull == "true"
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }.configureEach {
    if (name == "mergeStudyJniLibFolders") {
        dependsOn(cargoBuildStudy)
    } else if (nativeInEveryBuild) {
        dependsOn(cargoBuildAndroid)
    }
}

// AARs carry native libraries under jni/<abi>/, APKs under lib/<abi>/. Returns null when the
// library sits at the location required for the archive type, otherwise the reason.
fun nativeLibProblem(artifact: File, abis: List<String>): String? {
    val dir = when (artifact.extension.lowercase()) {
        "aar" -> "jni"
        "apk" -> "lib"
        else -> return "unsupported artifact type (expected .aar or .apk): ${artifact.name}"
    }
    val required = abis.map { "$dir/$it/libupspa_mobile_ffi.so" }
    val libs = ZipFile(artifact).use { z: ZipFile ->
        z.entries().asSequence().map { it.name }.filter { it.endsWith(".so") }.toList()
    }
    val missing = required - libs.toSet()
    return if (missing.isEmpty()) null else "MISSING $missing in ${artifact.name}; native entries: $libs"
}

tasks.register("verifyAndroidNative") {
    description = "Checks Android AAR/APK packaging for $androidAbis. -PupspaArtifact=<path>"
    group = "verification"
    val artifactPath = providers.gradleProperty("upspaArtifact")
        .orElse(layout.buildDirectory.file("outputs/aar/ffi-debug.aar").map { it.asFile.absolutePath })
    doLast {
        val given = File(artifactPath.get())
        val artifact = if (given.isAbsolute) given else rootDir.resolve(given.path)
        if (!artifact.isFile) throw GradleException("artifact not found: $artifact")
        val problem = nativeLibProblem(artifact, androidAbis)
        if (problem != null) throw GradleException(problem)
        logger.lifecycle("OK: ${artifact.name} carries libupspa_mobile_ffi.so for $androidAbis")
    }
}

tasks.register("verifyAndroidNativeSelfTest") {
    description = "Controls for verifyAndroidNative: valid, missing-library and wrong-location fixtures for AAR and APK."
    group = "verification"
    val fixtureDir = layout.buildDirectory.dir("tmp/verifyAndroidNativeSelfTest")
    doLast {
        val dir = fixtureDir.get().asFile
        dir.deleteRecursively()
        dir.mkdirs()
        val libraries = androidAbis.map { "$it/libupspa_mobile_ffi.so" }
        // fixture name, native entries, expected to be accepted
        val cases = listOf(
            Triple("valid.aar", libraries.map { "jni/$it" }, true),
            Triple("missing.aar", emptyList<String>(), false),
            Triple("missing-arm64.aar", listOf("jni/${libraries.first()}"), false),
            Triple("wrong-location.aar", libraries.map { "lib/$it" }, false),
            Triple("valid.apk", libraries.map { "lib/$it" }, true),
            Triple("missing.apk", emptyList<String>(), false),
            Triple("missing-x86.apk", listOf("lib/${libraries.last()}"), false),
            Triple("wrong-location.apk", libraries.map { "jni/$it" }, false),
        )
        val failures = mutableListOf<String>()
        for ((name, entries, shouldPass) in cases) {
            val fixture = dir.resolve(name)
            ZipOutputStream(fixture.outputStream()).use { z: ZipOutputStream ->
                z.putNextEntry(ZipEntry("placeholder.txt"))
                z.closeEntry()
                for (entry in entries) {
                    z.putNextEntry(ZipEntry(entry))
                    z.write(byteArrayOf(0))
                    z.closeEntry()
                }
            }
            val accepted = nativeLibProblem(fixture, androidAbis) == null
            logger.lifecycle("control $name: ${if (accepted) "accepted" else "rejected"}, expected ${if (shouldPass) "accepted" else "rejected"}")
            if (accepted != shouldPass) failures += name
        }
        if (failures.isNotEmpty()) throw GradleException("verifyAndroidNative controls failed: $failures")
    }
}

// ---------------------------------------------------------------------------------------------
// Emulator smoke test: runs the existing MobileContractTest on a device through the packaged
// jniLibs .so and generated bindings. Run with -PupspaAndroidNative=true and a class filter.
// ---------------------------------------------------------------------------------------------
android {
    defaultConfig { testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    sourceSets { getByName("androidTest").java.srcDirs(layout.buildDirectory.dir("generated/deviceSmoke").get().asFile) }
}
dependencies {
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.org.json)
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}

// DEX before version 040 (API < 30) rejects spaces in method names, so the host test cannot be
// dexed as written for minSdk 26. Copy it for device runs with backtick names made camelCase.
val generateDeviceSmoke = tasks.register<Copy>("generateDeviceSmoke") {
    description = "Copies MobileContractTest for on-device runs with DEX-safe test names."
    from("src/test/java") { include("com/upspa/mobile/ffi/MobileContractTest.kt") }
    into(layout.buildDirectory.dir("generated/deviceSmoke"))
    filter { line: String ->
        Regex("fun `([^`]+)`").replace(line) { m ->
            "fun " + m.groupValues[1].split(Regex("[^A-Za-z0-9]+")).filter { it.isNotEmpty() }
                .mapIndexed { i, w -> if (i == 0) w.lowercase() else w.replaceFirstChar { c -> c.uppercase() } }
                .joinToString("")
        }
    }
}
tasks.matching { it.name == "compileDebugAndroidTestKotlin" }.configureEach { dependsOn(generateDeviceSmoke) }
