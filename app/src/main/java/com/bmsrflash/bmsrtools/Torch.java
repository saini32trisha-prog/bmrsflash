package com.bmsrflash.bmsrtools;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;

/** Drives the camera LED: steady light and blink patterns. */
@SuppressWarnings("deprecation")
final class Torch {
    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Camera camera;            // Android 5.x
    private SurfaceTexture texture;   // Android 5.x
    private String cameraId;          // Android 6+
    private Runnable pattern;

    Torch(Context c) { context = c.getApplicationContext(); }

    boolean steady(boolean on) { stopPattern(); return set(on); }

    /** durations = on, off, on, off... in ms; repeats until release(). */
    boolean blink(long[] durations) {
        stopPattern();
        if (!set(true)) return false;
        pattern = new Runnable() {
            int i = 0;
            @Override public void run() {
                set(i % 2 == 0);
                handler.postDelayed(this, durations[i]);
                i = (i + 1) % durations.length;
            }
        };
        pattern.run();
        return true;
    }

    void release() {
        stopPattern();
        set(false);
        if (camera != null) { camera.release(); camera = null; texture.release(); }
    }

    private void stopPattern() {
        if (pattern != null) handler.removeCallbacks(pattern);
        pattern = null;
    }

    private boolean set(boolean on) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                CameraManager m = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
                if (cameraId == null) {
                    for (String id : m.getCameraIdList()) {
                        Boolean flash = m.getCameraCharacteristics(id)
                                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                        if (flash != null && flash) { cameraId = id; break; }
                    }
                }
                if (cameraId == null) return false;
                m.setTorchMode(cameraId, on);
            } else {
                if (camera == null) {
                    if (!on) return true;
                    camera = Camera.open();
                    if (camera == null) return false;
                    texture = new SurfaceTexture(0);
                    camera.setPreviewTexture(texture);
                    camera.startPreview();
                }
                Camera.Parameters p = camera.getParameters();
                p.setFlashMode(on ? Camera.Parameters.FLASH_MODE_TORCH
                        : Camera.Parameters.FLASH_MODE_OFF);
                camera.setParameters(p);
            }
            return true;
        } catch (Exception e) {
            return false; // no flash, or camera in use by another app
        }
    }

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String[] CODES = {
        ".-","-...","-.-.","-..",".","..-.","--.","....","..",".---","-.-",".-..","--",
        "-.","---",".--.","--.-",".-.","...","-","..-","...-",".--","-..-","-.--","--..",
        "-----",".----","..---","...--","....-",".....","-....","--...","---..","----."};

    /** Converts text to on/off timings. Empty if nothing can be encoded. */
    static long[] morse(String text) {
        final long unit = 200;
        List<Long> out = new ArrayList<>();
        for (char ch : text.toUpperCase(java.util.Locale.ROOT).toCharArray()) {
            if (ch == ' ') {
                if (!out.isEmpty()) out.set(out.size() - 1, 7 * unit);
                continue;
            }
            int i = LETTERS.indexOf(ch);
            if (i < 0) continue;
            for (char s : CODES[i].toCharArray()) {
                out.add(s == '.' ? unit : 3 * unit);
                out.add(unit);
            }
            out.set(out.size() - 1, 3 * unit);
        }
        if (!out.isEmpty()) out.set(out.size() - 1, 7 * unit);
        long[] result = new long[out.size()];
        for (int i = 0; i < result.length; i++) result[i] = out.get(i);
        return result;
    }
}
