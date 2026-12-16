package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Кнопка интерфейса, рисуемая прямо на Canvas. */
public class GameButton {

    public float x, y, w, h;
    public String label = "";
    public String value = "";
    public double cost = -1;
    public String icon = "💰";
    public boolean enabled = true;
    public int baseColor = 0xFF39435A;

    public void set(float x, float y, float w, float h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public boolean hit(float tx, float ty) {
        return tx >= x && tx <= x + w && ty >= y && ty <= y + h;
    }

    public void draw(Canvas c, Paint p, Paint t, float s) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(enabled ? baseColor : 0xFF262C3A);
        c.drawRoundRect(x, y, x + w, y + h, 8 * s, 8 * s, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 1.5f * s));
        p.setColor(enabled ? 0xFF7FD4FF : 0xFF4A5060);
        c.drawRoundRect(x, y, x + w, y + h, 8 * s, 8 * s, p);
        p.setStyle(Paint.Style.FILL);

        t.setTextAlign(Paint.Align.CENTER);
        t.setTextSize(11 * s);
        t.setColor(0xFFFFFFFF);
        c.drawText(label, x + w / 2f, y + 13 * s, t);
        t.setTextSize(10 * s);
        t.setColor(enabled ? 0xFFFFE082 : 0xFF8A90A0);
        String bottom = cost >= 0 ? icon + " " + GameState.fmt(cost) : value;
        c.drawText(bottom, x + w / 2f, y + h - 6 * s, t);
        t.setTextAlign(Paint.Align.LEFT);
    }
}
