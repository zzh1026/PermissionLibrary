package com.zzh.permissionlibrary.PermissionListener;

import android.content.Context;

import com.yanzhenjie.permission.Rationale;
import com.yanzhenjie.permission.RequestExecutor;

import java.util.List;

/**
 * ---------------------------
 * <p>
 * Created by zhaozh on 2017/8/28.
 */

public class RequestRationaleListener implements Rationale<List<String>> {

    private Context mContext;

    public RequestRationaleListener(Context mContext) {
        this.mContext = mContext;
    }

    @Override
    public void showRationale(Context context, List<String> permissions, RequestExecutor executor) {
        // The old rationaleDialog() helper was removed in AndPermission 2.x. Continue by
        // default to preserve the old helper's behavior; apps may replace this class with UI.
        executor.execute();
    }
}
