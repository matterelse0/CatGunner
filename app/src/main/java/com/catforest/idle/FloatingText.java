package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Пул всплывающих цифр урона и надписей. */
public class FloatingText {

    public boolean active;
    public float x, y, vy, life, maxLife, size;
    public int color;
    public String text;

    public void set(float x, float y, String text, int color, float size, float life) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
        this.size = size;
        this.life = life;
        this.maxLife = life;
        this.vy = -size * 4.5f;
        active = true;
    }

    public void update(float dt) {
        life -= dt;
        y += vy * dt;
        if (life <= 0) active = false;
    }

    public void draw(Canvas c, Paint p) {
        float a = Math.min(1f, life / maxLife * 2f);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(((int) (a * 255) << 24) | (color & 0x00FFFFFF));
        c.drawText(text, x, y, p);
        p.setTextAlign(Paint.Align.LEFT);
    }
}
