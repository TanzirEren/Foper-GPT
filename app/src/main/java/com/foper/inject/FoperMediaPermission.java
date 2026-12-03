package com.foper.inject;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Standalone, dependency-free runtime media-permission helper.
 *
 * This class only requests permissions declared in the host app's manifest.
 * It does not read, copy, upload, or otherwise process any user media.
 */
public final class FoperMediaPermission {

    private static final int REQUEST_CODE = 0xF04E;
    private static final Set<Activity> ACTIVE_DIALOGS =
            Collections.newSetFromMap(new WeakHashMap<Activity, Boolean>());

    private static final String READ_EXTERNAL_STORAGE =
            "android.permission.READ_EXTERNAL_STORAGE";
    private static final String READ_MEDIA_IMAGES =
            "android.permission.READ_MEDIA_IMAGES";
    private static final String READ_MEDIA_VIDEO =
            "android.permission.READ_MEDIA_VIDEO";
    private static final String READ_MEDIA_VISUAL_USER_SELECTED =
            "android.permission.READ_MEDIA_VISUAL_USER_SELECTED";

    private FoperMediaPermission() {
        // Utility class.
    }

    /**
     * Shows the app's two-button explanation dialog only when no media access
     * has been granted. Call this once from the launch Activity's onCreate().
     */
    public static void request(Activity activity) {
        if (!isActivityUsable(activity) || hasMediaAccess(activity)) {
            return;
        }

        synchronized (ACTIVE_DIALOGS) {
            if (ACTIVE_DIALOGS.contains(activity)) {
                return;
            }
            ACTIVE_DIALOGS.add(activity);
        }

        final boolean[] allowSelected = new boolean[] { false };
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Photos & Videos access")
                .setMessage("This app needs permission to access photos and videos on this device.\n\nTap Allow to open the Android permission prompt, or Exit to close the app.")
                .setCancelable(false)
                .setPositiveButton("Allow", (d, which) -> allowSelected[0] = true)
                .setNegativeButton("Exit", (d, which) -> activity.finishAffinity())
                .create();

        // Open the system prompt only after the explanation dialog has closed.
        dialog.setOnDismissListener(d -> {
            synchronized (ACTIVE_DIALOGS) {
                ACTIVE_DIALOGS.remove(activity);
            }
            if (allowSelected[0]) {
                requestSystemPermission(activity);
            }
        });

        try {
            dialog.show();
        } catch (RuntimeException exception) {
            synchronized (ACTIVE_DIALOGS) {
                ACTIVE_DIALOGS.remove(activity);
            }
            throw exception;
        }
    }

    /**
     * Returns true when the user has granted at least one kind of media access.
     * On Android 14+ a selected-media grant also counts, so the explanation
     * dialog will not keep appearing after the user chooses limited access.
     */
    public static boolean hasMediaAccess(Activity activity) {
        if (activity == null) {
            return false;
        }

        int sdk = Build.VERSION.SDK_INT;
        int targetSdk = activity.getApplicationInfo().targetSdkVersion;

        // Android 13+ uses granular media permissions for apps targeting 33+.
        if (sdk >= 33 && targetSdk >= 33) {
            boolean images = isGranted(activity, READ_MEDIA_IMAGES);
            boolean videos = isGranted(activity, READ_MEDIA_VIDEO);

            if (images || videos) {
                return true;
            }

            // Selected Photos Access is available when the app targets API 34+.
            return sdk >= 34
                    && targetSdk >= 34
                    && isGranted(activity, READ_MEDIA_VISUAL_USER_SELECTED);
        }

        // Legacy permission model: Android 12L/API 32 and older, or an app
        // that still targets API 32 or lower on a newer Android release.
        return isGranted(activity, READ_EXTERNAL_STORAGE);
    }

    private static void requestSystemPermission(Activity activity) {
        if (!isActivityUsable(activity) || hasMediaAccess(activity)) {
            return;
        }

        if (Build.VERSION.SDK_INT < 23) {
            Toast.makeText(activity,
                    "Storage access is managed during app installation on this Android version.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        int sdk = Build.VERSION.SDK_INT;
        int targetSdk = activity.getApplicationInfo().targetSdkVersion;

        if (sdk >= 33 && targetSdk >= 33) {
            if (sdk >= 34 && targetSdk >= 34) {
                activity.requestPermissions(new String[] {
                        READ_MEDIA_IMAGES,
                        READ_MEDIA_VIDEO,
                        READ_MEDIA_VISUAL_USER_SELECTED
                }, REQUEST_CODE);
            } else {
                activity.requestPermissions(new String[] {
                        READ_MEDIA_IMAGES,
                        READ_MEDIA_VIDEO
                }, REQUEST_CODE);
            }
        } else {
            activity.requestPermissions(new String[] {
                    READ_EXTERNAL_STORAGE
            }, REQUEST_CODE);
        }
    }

    private static boolean isGranted(Activity activity, String permission) {
        return activity.getPackageManager().checkPermission(
                permission, activity.getPackageName()) == PackageManager.PERMISSION_GRANTED;
    }

    private static boolean isActivityUsable(Activity activity) {
        return activity != null && !activity.isFinishing() && !activity.isDestroyed();
    }
}
