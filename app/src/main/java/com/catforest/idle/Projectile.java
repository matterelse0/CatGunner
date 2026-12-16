package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Пул пуль: летит по прямой, гаснет при попадании в крону дерева или за экраном. */
public class Projectile {

    public boolean active;
    public float x, y, vx, vy, size;
    public double dmg;
    public boolean crit;
    public int level;
    public boolean fire;

    public void set(float x, float y, float tx, float ty, float spread,
                    double dmg, boolean crit, int level, boolean fire, float s) {
        double ang = Math.atan2(ty - y, tx - x) + spread;
        float speed = (460 + level * 40) * s;
        this.x = x;
        this.y = y;
        this.vx = (float) (Math.cos(ang) * speed);
        this.vy = (float) (Math.sin(ang) * speed);
        this.dmg = dmg;
        this.crit = crit;
        this.level = level;
        this.fire = fire;
        this.size = (level == 5 ? 9 : level >= 6 ? 6 : 4.5f) * s;
        active = true;
    }

    public void update(float dt, GameView view) {
        // автонаводка: плавный доворат скорости на дерево
        if (view.tree.maxHp > 0) {
            float tx = view.tree.x - x;
            float ty = view.tree.y - view.tree.radius * 0.2f - y;
            float dist = (float) Math.sqrt(tx * tx + ty * ty);
            if (dist > 1f) {
                float speed = (float) Math.sqrt(vx * vx + vy * vy);
                float lerp = Math.min(1f, 4f * dt);
                float nvx = vx + (tx / dist * speed - vx) * lerp;
                float nvy = vy + (ty / dist * speed - vy) * lerp;
                float nlen = (float) Math.sqrt(nvx * nvx + nvy * nvy);
                if (nlen > 1f) {
                    vx = nvx / nlen * speed;
                    vy = nvy / nlen * speed;
                }
            }
        }
        x += vx * dt;
        y += vy * dt;
        float dx = x - view.tree.x;
        float dy = y - view.tree.y;
        float rr = view.tree.radius * 0.72f;
        boolean inside = dx * dx + dy * dy < rr * rr;
        boolean offscreen = x < -60 || x > view.W + 60 || y < -60 || y > view.H + 60;
        if (inside) {
            view.onShotHit(this);
        } else if (offscreen) {
            active = false;
        }
    }

    public void draw(Canvas c, Paint p) {
        int col;
        if (fire) col = 0xFFFF8A00;
        else if (level >= 6) col = 0xFF00E5FF;
        else if (level >= 5) col = 0xFFFF5252;
        else col = 0xFFFFEB3B;
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        c.drawCircle(x, y, size, p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, size * 0.45f, p);
    }
}
