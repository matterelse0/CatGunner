package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * Пул частиц. Типы:
 * 0 - щепка (вращающийся прямоугольник), 1 - искра, 2 - монета,
 * 3 - огонь/дым (всплывает), 4 - расширяющееся кольцо.
 */
public class Particle {

    public boolean active;
    public float x, y, vx, vy, size, life, maxLife, gravity, rot, vr;
    public int color;
    public int type;

    public void set(float x, float y, float vx, float vy, float size, float life,
                    int color, float gravity, int type) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.size = size;
        this.life = life;
        this.maxLife = life;
        this.color = color;
        this.gravity = gravity;
        this.type = type;
        this.rot = (float) (Math.random() * 6.28);
        this.vr = (float) (Math.random() - 0.5) * 10;
        active = true;
    }

    public boolean update(float dt) {
        life -= dt;
        if (life <= 0) {
            active = false;
            return false;
        }
        vy += gravity * dt;
        x += vx * dt;
        y += vy * dt;
        rot += vr * dt;
        return true;
    }

    public void draw(Canvas c, Paint p) {
        float a = Math.min(1f, life / maxLife * 1.5f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(((int) (a * 255) << 24) | (color & 0x00FFFFFF));
        switch (type) {
            case 0:
                c.save();
                c.rotate(rot, x, y);
                c.drawRect(x - size, y - size * 0.5f, x + size, y + size * 0.5f, p);
                c.restore();
                break;
            case 4:
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3);
                float rad = size * (1 + 3 * (1 - life / maxLife));
                c.drawCircle(x, y, rad, p);
                p.setStyle(Paint.Style.FILL);
                break;
            default:
                c.drawCircle(x, y, size * Math.max(0.2f, life / maxLife), p);
                break;
        }
    }
}
