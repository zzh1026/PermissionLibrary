package com.zzh.permissionlib;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;

import com.zzh.permissionlibrary.PermissionManager;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // Forward results for requests initiated by PermissionManager.
        PermissionManager.onRequestPermissionsResult(this, requestCode, permissions, grantResults);
    }
}
