package io.github.yueaohan23_hue.fuckxiaobudianad;

import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/**
 * 摇一摇跳转广告：广告 SDK 靠注册加速度计等传感器判断晃动。
 * 这里在 registerListener 上把它拦掉，返回 true 让 SDK 以为注册成功。
 *
 * 只拦广告 SDK / 名字里带 shake 的监听器，不动 App 自己的计步传感器。
 */
public final class ShakeGuard {
    private static final int[] SHAKE_SENSOR_TYPES = {
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_LINEAR_ACCELERATION,
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_GAME_ROTATION_VECTOR
    };

    public static void install() {
        XposedBridge.hookAllMethods(SensorManager.class, "registerListener", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (RemoteSettings.sensorAll() && motionSensor(param.args)) {
                    param.setResult(Boolean.TRUE);
                    RemoteSettings.hit("sensor");
                    HookLog.i("blocked motion sensor (all): " + describe(param.args));
                    return;
                }
                if (!RemoteSettings.shake()) return;
                if (!shakeRelated(param.args)) return;
                param.setResult(Boolean.TRUE);
                RemoteSettings.hit("shake");
                HookLog.i("blocked shake sensor registration: " + describe(param.args));
            }
        });
        HookLog.i("ShakeGuard installed");
    }

    private static boolean motionSensor(Object[] args) {
        if (args == null) return false;
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof Sensor && isShakeSensor(((Sensor) args[i]).getType())) return true;
        }
        return false;
    }

    private static boolean shakeRelated(Object[] args) {
        if (args == null) return false;
        Sensor sensor = null;
        Object listener = null;
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof Sensor) sensor = (Sensor) args[i];
            else if (args[i] instanceof SensorEventListener) listener = args[i];
        }
        if (sensor != null && !isShakeSensor(sensor.getType())) return false;

        if (listener != null) {
            String name = listener.getClass().getName();
            if (AdPolicy.sdkClass(name) || name.toLowerCase().contains("shake")) return true;
        }
        return AdPolicy.sdkCaller();
    }

    private static boolean isShakeSensor(int type) {
        for (int i = 0; i < SHAKE_SENSOR_TYPES.length; i++) {
            if (SHAKE_SENSOR_TYPES[i] == type) return true;
        }
        return false;
    }

    private static String describe(Object[] args) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg instanceof Sensor) {
                text.append("sensor=").append(((Sensor) arg).getName()).append(' ');
            } else if (arg instanceof SensorEventListener) {
                text.append("listener=").append(arg.getClass().getName()).append(' ');
            } else {
                text.append(arg).append(' ');
            }
        }
        return text.toString().trim();
    }

    private ShakeGuard() {
    }
}
