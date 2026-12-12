package com.box.adbtool.remote;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Looper;

import java.lang.reflect.Method;
import java.util.List;

public class AppLister {
    public static void main(String[] args) {
        try {
            try {
                Looper.prepareMainLooper();
            } catch (Throwable ignored) {
            }

            Class<?> activityThreadClass = Class.forName("android.app.ActivityThread");
            Method systemMain = activityThreadClass.getMethod("systemMain");
            Object activityThread = systemMain.invoke(null);
            Method getSystemContext = activityThreadClass.getMethod("getSystemContext");
            Context context = (Context) getSystemContext.invoke(activityThread);

            PackageManager pm = context.getPackageManager();
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            for (ApplicationInfo info : apps) {
                String pkg = info.packageName != null ? info.packageName : "";
                boolean isSystem = (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                String label = "";
                try {
                    CharSequence cs = pm.getApplicationLabel(info);
                    if (cs != null) {
                        label = cs.toString()
                                .replace('\t', ' ')
                                .replace('\r', ' ')
                                .replace('\n', ' ')
                                .trim();
                    }
                } catch (Throwable ignored) {
                }
                if (label.isEmpty()) {
                    label = pkg;
                }
                System.out.println("APP\t" + pkg + "\t" + (isSystem ? "1" : "0") + "\t" + label);
            }
            System.out.flush();
        } catch (Throwable t) {
            System.err.println("ERR: " + t.getClass().getName() + ": " + t.getMessage());
            System.exit(1);
        }
        System.exit(0);
    }
}
