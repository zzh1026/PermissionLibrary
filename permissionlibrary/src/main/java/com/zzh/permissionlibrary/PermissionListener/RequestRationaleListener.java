package com.zzh.permissionlibrary.PermissionListener;

import android.app.Activity;
import android.content.Context;

import androidx.core.app.ActivityCompat;

/**
 * ---------------------------
 * <p>
 * Created by zhaozh on 2017/8/28.
 */

public class RequestRationaleListener {

    /**
     * Retained for source compatibility with the former listener type. The native implementation
     * receives the Activity when checking a rationale, so this context is not stored.
     */
    public RequestRationaleListener(Context context) {
    }

    public RequestRationaleListener() {
    }

    /**
     * Reports whether Android recommends explaining at least one requested permission before
     * showing the system dialog again. The library does not display a rationale UI itself.
     */
    public boolean shouldShowRationale(Activity activity, String[] permissions) {
        for (String permission : permissions) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
                return true;
            }
        }
        return false;
    }
}
