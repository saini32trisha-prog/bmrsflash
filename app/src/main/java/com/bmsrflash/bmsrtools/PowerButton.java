package com.bmsrflash.bmsrtools;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Large glowing round power button. */
final class PowerButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean on;

    PowerButton(Context c) {
        super(c);
        setClickable(true);
        setFocusable(true);
        setOn(false);
    }

    void setOn(boolean value) {
        on = value;
        setContentDescription(on ? "Turn flashlight off" : "Turn flashlight on");
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy) * 0.66f;
        paint.setStyle(Paint.Style.FILL);
        if (on) {
            paint.setShader(new RadialGradient(cx, cy, r * 1.5f,
                    new int[]{0x99FFC940, 0x33FFC940, 0x00FFC940},
                    new float[]{0.55f, 0.75f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r * 1.5f, paint);
        }
        paint.setShader(new LinearGradient(cx, cy - r, cx, cy + r,
                on ? 0xFFFFE08A : 0xFF232A3D, on ? 0xFFFFAE1F : 0xFF12172A,
                Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r * 0.025f);
        paint.setColor(on ? 0xFFFFF1C2 : Ui.LINE);
        canvas.drawCircle(cx, cy, r, paint);

        // power symbol
        paint.setColor(on ? Ui.BG : Ui.ACCENT);
        paint.setStrokeWidth(r * 0.09f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float s = r * 0.34f;
        canvas.drawArc(new RectF(cx - s, cy - s, cx + s, cy + s), -55, 290, false, paint);
        canvas.drawLine(cx, cy - s * 1.25f, cx, cy - s * 0.2f, paint);
    }
}
