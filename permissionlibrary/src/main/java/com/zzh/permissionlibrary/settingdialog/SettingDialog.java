package com.zzh.permissionlibrary.settingdialog;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;


/**
 * ---------------------------
 * <p>
 * Created by zhaozh on 2017/8/29.
 * <p>
 * 自定义的 没权限提示配置的 dailog 管理
 */

public class SettingDialog implements SettingEventCallback {
    private final Context context;

    public SettingDialog(Context mContext) {
        context = mContext;
    }

    @Override
    public void execute() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", context.getPackageName(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    @Override
    public void cancel() {
        // Retained for source compatibility; there is no pending request to cancel in 2.x.
    }
}
