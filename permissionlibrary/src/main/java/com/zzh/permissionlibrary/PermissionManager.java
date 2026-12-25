package com.zzh.permissionlibrary;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import androidx.core.content.ContextCompat;

import com.yanzhenjie.permission.AndPermission;
import com.zzh.permissionlibrary.PermissionListener.OnPermissionListener;
import com.zzh.permissionlibrary.PermissionListener.RequestRationaleListener;
import com.zzh.permissionlibrary.permissionconfig.Common;
import com.zzh.permissionlibrary.permissionconfig.PermissionInfo;
import com.zzh.permissionlibrary.permissionconfig.PermissionType;
import com.zzh.permissionlibrary.settingdialog.SettingDialog;
import com.zzh.permissionlibrary.suggestdialog.SuggestDialog;
import com.zzh.permissionlibrary.suggestdialog.view.PermissionItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ---------------------------
 * <p>
 * Created by zhaozh on 2017/8/25.
 * <p>
 * Permission的管理类
 */

public class PermissionManager {
    private final Context mContext;
    private static final int DEFAULT_SETTING_DIALOG_REQUESTCODE = 0;

    private PermissionManager(Context mContext) {
        this.mContext = mContext;
    }

    /**
     * 获取创建 一个 permissionManager 的实例对象
     *
     * @param mContext
     * @return PermissionManager
     */
    public static PermissionManager create(Context mContext) {
        return new PermissionManager(mContext);
    }

    /**
     * 获取默认的权限 , 会使用建议弹窗
     *
     * @return
     */
    public SuggestDialog requestNormalPermission(OnPermissionListener listener) {
        return new SuggestDialog.Builder(mContext, this, getNormalPermissions())
                .animStyleId(R.style.PermissionAnimModal)
                .permissionListener(listener)
                .requestCode(Common.REQUESTCODE_NORMAL)
                .build();
    }

    /**
     * 获取某个权限或者某个权限组 , 会使用建议弹窗
     *
     * @return
     */
    public SuggestDialog.Builder requestPermission(int requestCode, PermissionType... permissionTypes) {
        return new SuggestDialog.Builder(mContext, this, getPermissions(permissionTypes))
                .requestCode(requestCode)
                .animStyleId(R.style.PermissionAnimModal);
    }

    /**
     * 获取权限不用弹出建议 , 不适用弹窗
     *
     * @param listener
     * @param permissionTypes
     */
    public void requestPermission(OnPermissionListener listener, int requestCode, PermissionType... permissionTypes) {
        requestPermission(mContext, requestCode, getPermissionArrays(permissionTypes), listener);
    }

    /**
     * 获取某个或某几个权限,不使用 弹窗
     *
     * @param listener
     * @param permissions
     */
    public void requestPermission(OnPermissionListener listener, int requestCode, String... permissions) {
        requestPermission(mContext, requestCode, permissions, listener);
    }

    private List<PermissionItem> getNormalPermissions() {
        return getPermissions(PermissionType.PERMISSIONTYPE_STORAGE,
                PermissionType.PERMISSIONTYPE_LOCATION, PermissionType.PERMISSIONTYPE_CAMERA);
    }

    private static String[] getPermissionArrays(PermissionType... permissionTypes) {
        List<PermissionType> permissions = Arrays.asList(permissionTypes);
        return PermissionInfo.getPermissionArrays(permissions);
    }

    private List<PermissionItem> getPermissions(PermissionType... permissions) {
        List<PermissionType> permissionTypes = Arrays.asList(permissions);
        List<PermissionItem> lists = new ArrayList<>();
        for (PermissionType type : permissionTypes) {
            lists.add(PermissionInfo.getPermissionItem(type));
        }
        return lists;
    }

    /**
     * 请求permission 最终执行的结果
     *
     * @param mContext
     * @param permissionArrays 要请求的权限列表
     */
    public void requestPermission(Context mContext, int requestCode, String[] permissionArrays, OnPermissionListener listener) {
        // AndPermission 2.x replaces requestCode/callback() with runtime() and actions.
        // Keep the public requestCode by forwarding it to the existing listener.
        AndPermission.with(mContext)
                .runtime()
                .permission(permissionArrays)
                .rationale(new RequestRationaleListener(mContext))
                .onGranted(grantPermissions -> {
                    if (listener != null) {
                        listener.onSucceed(requestCode, grantPermissions);
                    }
                })
                .onDenied(deniedPermissions -> {
                    if (listener == null) {
                        return;
                    }
                    if (PermissionManager.hasPermissions(mContext, deniedPermissions)) {
                        listener.onSucceed(requestCode, deniedPermissions);
                    } else {
                        listener.onFailed(requestCode, deniedPermissions);
                    }
                })
                .start();
    }

    /**
     * 展示默认的dialog
     *
     * @param mContext
     */
    public static void showSettingDialog(Context mContext) {
        openApplicationSettings(mContext);
    }

    /**
     * 展示 自定义信息的 dialog
     *
     * @param mActivity
     * @param title
     * @param message
     * @param positiveButtonText
     */
    public static void showSettingDialog(Activity mActivity, String title, String message, String positiveButtonText) {
        // AndPermission 2.x no longer exposes the old configurable dialog. Preserve the
        // method and direct the caller to the app details page; callers own custom UI text.
        openApplicationSettings(mActivity);
    }

    /**
     * 自己自定义dialog
     *
     * @param mContext
     * @return
     */
    public static SettingDialog showCustomSettingDialog(Context mContext) {
        return new SettingDialog(mContext);
    }

    /**
     * 判断权限是否存在
     *
     * @param mContext
     * @param permissionTypes
     * @return
     */
    public static boolean hasPermissions(Context mContext, PermissionType... permissionTypes) {
        return hasPermissions(mContext, getPermissionArrays(permissionTypes));
    }

    public static boolean hasPermissions(Context mContext, String... permissions) {
        return hasPermissions(mContext, Arrays.asList(permissions));
    }

    public static boolean hasPermissions(Context mContext, List<String> permissions) {
        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(mContext, permission)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private static void openApplicationSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", context.getPackageName(), null));
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }
}

