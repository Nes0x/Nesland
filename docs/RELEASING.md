# Public releases

## Versions and order

| Project | Version | Artifact | Signing |
| --- | --- | --- | --- |
| nesland-island-kit | 1.0.0 | Five Android libraries and matching source | Composite source checkout |
| Nesland | 1.0.1 (4) | Nesland-1.0.1.apk | Existing Nesland production key |
| TaskerIslandIntegration | 1.7.1 (13) | TaskerIslandIntegration-1.7.1.apk | Existing companion key |

The numbers advance the local development builds. Compare the companion code and certificate against the last distributed APK before signing. An overridden VERSION_CODE must remain higher than every previous distribution. Keep the existing pl.nes0x.taskerislandintergration spelling. Debug and Performance share each respective application ID and use the debug key. Keep them private and back up data before any change of signing identity.

## Freeze the source

1. Review all three working trees, including local edits that predate release preparation. Run the wrapper and credential checks. Review Git history, ignored files and generated source archives for credentials, profiles, notification samples and local paths. Never import development history into a new public project without reviewing it.
2. Resolve licensing questions in [the notices](../THIRD_PARTY_NOTICES.md), including the Tasker library, bundled assets and transitive dependencies. Check the resolved runtime graph for both variants to confirm the location features still have no Google Play services dependency. Collect the matching source, wrapper, license files and build instructions for both apps and the Kit. The exact [TaskerPluginLibrary 0.4.10 source JAR](https://repo.maven.apache.org/maven2/com/joaomgcd/taskerpluginlibrary/0.4.10/taskerpluginlibrary-0.4.10-sources.jar) contains 32 Kotlin/Java files matching normalized source at [revision ba80eb1](https://github.com/joaomgcd/TaskerPluginSample/tree/ba80eb174cfef264ad9e77d7481dd040ebd74f8c). A corresponding-source archive overlays those exact files onto the [0.4.10 build scripts and resources](https://github.com/joaomgcd/TaskerPluginSample/tree/5e16316f66516008abbb86431f29dba6c494cc8e), preserves the GPL license, and must accompany signed APK releases. This is source evidence, not a claim of binary reproducibility. Record exact application and Kit commit IDs.
3. After approval, finalize the Kit first. From its clean checkout run `python scripts/pin_consumers.py` to preview and `python scripts/pin_consumers.py --write` to update both local configs. Review both changes. Both apps must pin the same clean 1.0.0 revision. CI requires that exact commit to be available at Nes0x/nesland-island-kit before building either app. While the repositories are private, each consuming repository uses its own read-only Kit deploy key in the ISLAND_KIT_DEPLOY_KEY Actions secret. The Kit needs no Maven publication.
4. Use a sibling layout with Nesland, nesland-island-kit and TaskerIslandIntegration. Install Python 3.11+, JDK 21, SDK platform 37.1 and build tools 36.0.0. Use the checked-in wrapper and one Gradle invocation at a time. In each app verify the pin with `ISLAND_KIT_REQUIRE_PIN=1 python3 scripts/sync_island_kit.py` in Bash. Local development checks without this flag allow a dirty sibling.

## Reproduce the checks

In the Kit run `bash gradlew testDebugUnitTest assembleDebug assembleRelease`. From each application root run these commands in Bash. On Windows use the corresponding gradlew.bat commands. Keep signing environment variables unset.

```sh
bash scripts/verify.sh static
python3 ../nesland-island-kit/scripts/check_locales.py .
bash gradlew :app:testDebugUnitTest :app:assembleDebug
bash gradlew :app:assemblePerformance
bash gradlew :app:assembleRelease
bash gradlew :app:dependencies --configuration releaseRuntimeClasspath
```

For Nesland also compile the instrumented tests with `bash gradlew :app:assembleDebugAndroidTest`. Run connectedDebugAndroidTest on a dedicated test device, then use [the device checklist](RELEASE_AUDIT.md). Regenerate both translation catalogs and inspect the diff. Require green checks for the exact candidate revisions.

## Owner-controlled release

Keep the keystore and recovery copy outside all repositories. Store passwords in a protected secret store. Use the exact existing Nesland production signing identity for updates. Preserve the existing Tasker key. See [Android app signing](https://developer.android.com/studio/publish/app-signing) and the companion release guide. The following example is for the approved offline Nesland signing step only. Let apksigner prompt for passwords.

```sh
zipalign -P 16 -f 4 app/build/outputs/apk/release/app-release-unsigned.apk "$PRIVATE_DIR/aligned.apk"
apksigner sign --ks "$NESLAND_KEYSTORE" --ks-key-alias "$NESLAND_ALIAS" --out "$PRIVATE_DIR/Nesland-1.0.1.apk" "$PRIVATE_DIR/aligned.apk"
apksigner verify --verbose --print-certs "$PRIVATE_DIR/Nesland-1.0.1.apk"
aapt2 dump badging "$PRIVATE_DIR/Nesland-1.0.1.apk"
sha256sum "$PRIVATE_DIR/Nesland-1.0.1.apk"
```

Check package pl.nes0x.nesland, name 1.0.1, code 4, absence of the debuggable flag and the expected certificate fingerprint. Test the exact signed file and a signed upgrade on a separate device before approval. Retain the R8 mapping privately for crash analysis. Keep published APKs immutable.

Use GitHub Releases only after explicit approval. Use stable tags v1.0.1 and v1.7.1 in their respective projects, exact filenames above, checksums, [English release notes](../RELEASE_NOTES.md) and the complete corresponding sources. Validate a fresh install and the stable update check against the actual release. If a candidate fails, hold publication and issue a new version with a higher code after correction.


## Manual GitHub CI and release

[Android CI](../.github/workflows/android.yml) runs static and unit tests on PRs, without APK assembly, automatic merges or Builds on main. [Android Release](../.github/workflows/android-release.yml) only runs when manually dispatched on main. Its modes are build (unsigned artifact), signed-test (signed artifact without publishing), draft, prerelease and stable. The workflow tests the exact commit, bundles corresponding sources and checks package, version, certificate and asset hashes. Keep notes in RELEASE_NOTES.md and update versions before publishing.

Store the existing Nesland production keystore and password as ANDROID_RELEASE_KEYSTORE_BASE64 and ANDROID_RELEASE_KEYSTORE_PASSWORD only in the protected main-only android-release environment after explicit owner authorization. The workflow pins the published certificate SHA-256 5631f98eed098be73c4cca5cdf2bcdd022ec07a38888ea74f050832f6cf6399f. Retain the protected offline backup. Never replace the key or expose it to PR code.

The reviewed [TaskerPluginLibrary corresponding source](third-party/TaskerPluginLibrary-0.4.10-corresponding-source.zip) is included in each source bundle. Keep the GitHub auto-merge setting disabled; merge manually after the required CI check.
