package com.magiii.televipnext.features.media;

import com.magiii.televipnext.Class.ClassLoad;
import com.magiii.televipnext.Class.ClassNames;
import com.magiii.televipnext.Configs.ConfigManager;
import com.magiii.televipnext.base.BaseMethodHook;
import com.magiii.televipnext.logging.Logger;
import com.magiii.televipnext.obfuscate.Obfuscate;
import com.magiii.televipnext.xposed.XposedCompat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class DefaultVideoSpeed {
    private static final float SPEED = 1.5f;
    private static boolean installed = false;

    public static synchronized void init() {
        if (installed) return;
        try {
            Class<?> cls = ClassLoad.getClass(ClassNames.PHOTO_VIEWER);
            if (cls == null) return;
            final Field speed = field(cls, "currentVideoSpeed");
            final Field player = field(cls, "videoPlayer");
            XposedCompat.hookAllMethods(
                    cls,
                    Obfuscate.getMethodName("PhotoViewer", "preparePlayer"),
                    new BaseMethodHook() {
                        @Override
                        protected void afterMethod(MethodHookParam param) {
                            if (ConfigManager.defaultVideoSpeed == null
                                    || !ConfigManager.defaultVideoSpeed.isEnable()) return;
                            try {
                                // Telegram saves only non-1x speeds, so keep any other value.
                                if (Math.abs(speed.getFloat(param.thisObject) - 1f) > 0.001f) return;
                                Object vp = player.get(param.thisObject);
                                if (vp == null) return;
                                Method set = vp.getClass().getMethod(
                                        Obfuscate.getMethodName("VideoPlayer", "setPlaybackSpeed"), float.class);
                                speed.setFloat(param.thisObject, SPEED);
                                set.invoke(vp, SPEED);
                                refreshIcon(param.thisObject);
                            } catch (Throwable t) {
                                Logger.e(t);
                            }
                        }
                    });
            installed = true;
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static Field field(Class<?> cls, String name) throws NoSuchFieldException {
        Field f = cls.getDeclaredField(Obfuscate.getFieldName("PhotoViewer", name));
        f.setAccessible(true);
        return f;
    }

    private static void refreshIcon(Object viewer) {
        for (Method m : viewer.getClass().getDeclaredMethods()) {
            if (!m.getName().equals("setMenuItemIcon")) continue;
            try {
                m.setAccessible(true);
                if (m.getParameterTypes().length == 2) m.invoke(viewer, false, true);
                else if (m.getParameterTypes().length == 1) m.invoke(viewer, false);
            } catch (Throwable ignored) {
            }
            return;
        }
    }
}
