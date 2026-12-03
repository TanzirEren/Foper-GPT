# Foper — Java Photos & Videos Permission Helper

Foper is a pure-Java Android project with no third-party libraries. GitHub Actions builds an installable APK and exports the app's `classes.dex` for manual testing/integration.

## Build with GitHub Actions

1. Create a GitHub repository and upload the contents of the `Foper/` folder to its root.
2. Push the files to the `main` or `master` branch, or open **Actions → Build Foper → Run workflow**.
3. Open the completed workflow run.
4. Under **Artifacts**, download **Foper-build**.

The workflow uses the current Node 24-compatible GitHub Actions releases, JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3, and Android SDK 35. Java source/target compatibility uses the valid Gradle constant `JavaVersion.VERSION_1_8` (not the invalid `JavaVersion.VERSION_8`). The Android SDK setup step uses `android-actions/setup-android@v4`; do not add the retired standalone SDK package named `tools`.

The artifact contains:

- `Foper-debug.apk` — installable test app.
- `Foper-classes.dex` — compiled DEX. The helper class is `com.foper.inject.FoperMediaPermission`.

Build configuration: Java 17 for Gradle, Java source compatibility 8, Gradle 8.9, Android Gradle Plugin 8.7.3, compile/target SDK 35, minimum SDK 21. The project uses only the Android SDK.

## Fix for `Failed to find package 'tools'`

The old workflow used `android-actions/setup-android@v3`. Its SDK setup attempted to install the obsolete package `tools`, which Google no longer publishes. That causes `sdkmanager` to fail before Gradle starts. The corrected workflow upgrades to `android-actions/setup-android@v4`, which installs the current command-line tools and `platform-tools` without requesting the obsolete package. It then installs only `platforms;android-35` and `build-tools;35.0.0`.

The Node.js 20 deprecation warnings are also addressed by updating checkout, setup-java, setup-gradle, Android SDK setup, and upload-artifact actions to Node 24-compatible releases.

## Helper behavior

Call `FoperMediaPermission.request(Activity)` once from the launch Activity. If media permission is already granted, it does nothing. Otherwise it displays a non-cancelable explanation dialog:

- **Allow** opens the Android runtime permission prompt.
- **Exit** closes the current app task using `finishAffinity()`.

On Android 14+ for apps targeting API 34+, selected-media permission is treated as an accepted grant. This stops the explanation dialog from appearing again, but selected-media access is limited to the items the user selected. The helper does not access or transmit photos/videos itself.

The helper selects the permission model using both the device Android version and the host app's target SDK:

- Android 13+ with target SDK 33+: `READ_MEDIA_IMAGES` and `READ_MEDIA_VIDEO`.
- Android 14+ with target SDK 34+: also requests `READ_MEDIA_VISUAL_USER_SELECTED`.
- Older Android versions, or host apps still targeting SDK 32 or lower: `READ_EXTERNAL_STORAGE`.

## Integrating into a target APK with MT Manager

Only modify an APK you own or are authorized to modify. Requesting permission does not itself read files; the host app still needs a legitimate feature and must respect the user's choice.

### 1. Add manifest permissions

Open the target APK's decoded/binary manifest in MT Manager and add these entries inside `<manifest>`, above `<application>`:

```xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
<uses-permission android:name="android.permission.READ_MEDIA_VISUAL_USER_SELECTED" />
```

Do not add `maxSdkVersion="32"` to `READ_EXTERNAL_STORAGE` if the target app still targets SDK 32 or lower and you need to support that legacy target on Android 13+. For an app that targets SDK 33 or newer, the conventional declaration is `READ_EXTERNAL_STORAGE` with `android:maxSdkVersion="32"`.

### 2. Add the DEX

1. Open `Foper-debug.apk` in MT Manager and extract `classes.dex` (or use `Foper-classes.dex` from the Actions artifact).
2. In the target APK, keep its existing `classes.dex` unchanged.
3. Add the Foper DEX as `classes2.dex`. If that filename already exists, use the next unused number, such as `classes3.dex`.
4. Do not overwrite an existing DEX file.

The exported DEX also contains Foper's small demo Activity. The helper class has no dependency on that Activity or on Foper resources; the injected class used by the hook is `com.foper.inject.FoperMediaPermission`.

### 3. Add the Smali hook

Find the target app's launcher Activity and its existing `onCreate` method. Add this one instruction **after the Activity's existing `invoke-super` call**, preferably after its `setContentView` call:

```smali
invoke-static {p0}, Lcom/foper/inject/FoperMediaPermission;->request(Landroid/app/Activity;)V
```

Do not create a second `onCreate` method and do not replace the Activity's existing method. Add the instruction inside the existing method, where `p0` is the Activity instance. The same hook works in an Activity subclass such as `AppCompatActivity` because it is also an `Activity`.

Add the hook to only one launch Activity. Adding it to every Activity can show more than one dialog while navigating through the app.

### 4. Rebuild and test

Rebuild and sign the modified APK, then install it. Android permissions are granted per app package. If permission has already been granted, the helper's explanation dialog is skipped. If the user grants only selected photos/videos on Android 14+, access remains limited to those selected items.

## Important limitations

- A DEX file cannot modify `AndroidManifest.xml`; manifest permission declarations are mandatory.
- The host app's target SDK affects which permission model Android uses. The helper handles the legacy target-SDK branch, but the target APK must actually declare the relevant permissions.
- This is not a way to bypass Android's permission system. Android displays and controls the actual runtime permission prompt.
- The helper does not implement media browsing, file access, file copying, or uploads.
- Repacking an APK changes its signature. An already-installed original app may need to be uninstalled before installing a differently signed modified build; uninstalling can delete that app's local data.
