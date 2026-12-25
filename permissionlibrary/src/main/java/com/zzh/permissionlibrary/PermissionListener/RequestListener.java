package com.zzh.permissionlibrary.PermissionListener;

import androidx.annotation.NonNull;

import java.util.List;

/**
 * ---------------------------
 * <p>
 * Created by zhaozh on 2017/8/28.
 */

public class RequestListener {
    private OnPermissionListener listener;
    private int requestCode;

    /**
     * Compatibility adapter for clients that instantiated this formerly public class.
     * PermissionManager itself now uses AndPermission 2.x onGranted/onDenied actions.
     */
    public RequestListener(int requestCode, OnPermissionListener listener) {
        this.requestCode = requestCode;
        this.listener = listener;
    }

    public void onGranted(@NonNull List<String> grantPermissions) {
        if (listener == null) return;
        listener.onSucceed(requestCode, grantPermissions);
    }

    public void onDenied(@NonNull List<String> deniedPermissions) {
        if (listener == null) return;
        listener.onFailed(requestCode, deniedPermissions);
    }
}
