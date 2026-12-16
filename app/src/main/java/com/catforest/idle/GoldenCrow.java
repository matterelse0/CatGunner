package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Золотая ворона: периодически пролетает по небу, тап по ней даёт награду. */
public class GoldenCrow {

    public boolean active;
    public float x, y, vx;
    public double t;
    public int rewardKind; // 0 - мешок монет, 1 - бафф скорости x2

    public void spawn(float w, float s, GameState gs) {
        active = true;
        t = 0;
        boolean fromLeft = gs.rnd.nextBoolean();
        x = fromLeft ? -40 * s : w + 40 * s;
        vx = (fromLeft ? 1 : -1) * (110 + gs.rnd.nextInt(50)) * s;
        y = (60 + gs.rnd.nextInt(120)) * s;
        rewardKind = gs.rnd.nextInt(3) == 0 ? 1 : 0;
    }

    public void update(float dt, float w) {
        if (!active) return;
        t += dt;
        x += vx * dt;
        if (x < -80 || x > w + 80) active = false;
    }

    public boolean hit(float px, float py, float s) {
        return active && Math.abs(px - x) < 40 * s && Math.abs(py - y) < 34 * s;
    }

    public void draw(Canvas c, Paint p, float s) {
        float flap = (float) Math.sin(t * 12) * 10 * s;
        float bob = (float) Math.sin(t * 5) * 6 * s;
        float yy = y + bob;
        float hd = vx > 0 ? 1 : -1;

        p.setStyle(Paint.Style.FILL);

        p.setColor(0x44FFD700);
        c.drawCircle(x, yy, 34 * s, p);

        p.setColor(0xFFFFC400);
        c.drawOval(x - 26 * s, yy - 8 * s - flap, x - 4 * s, yy + 2 * s - flap, p);
        c.drawOval(x + 4 * s, yy - 8 * s - flap, x + 26 * s, yy + 2 * s - flap, p);

        p.setColor(0xFFFFD700);
        c.drawCircle(x, yy, 14 * s, p);
        c.drawCircle(x + hd * 12 * s, yy - 6 * s, 8 * s, p);

        p.setColor(0xFF1A1A2E);
        c.drawCircle(x + hd * 15 * s, yy - 8 * s, 1.8f * s, p);

        p.setColor(0xFFFFD54F);
        p.setTextSize(12 * s);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText("🪙", x, yy - 20 * s, p);
        p.setTextAlign(Paint.Align.LEFT);
    }
}
