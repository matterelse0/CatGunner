package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * Боевой питомец: крыса с лазерами из глаз.
 * Цикл: бегает у подножия дерева -> заряжается (глаза наливаются красным) ->
 * прожигает ствол лазером серией периодического урона.
 */
public class PetRat {

    public static final int RUN = 0;
    public static final int CHARGE = 1;
    public static final int BEAM = 2;

    public int phase = RUN;
    public double timer = 3;
    public double beamTick;
    public float x, y;
    public int dir = 1;
    public float eyeGlow;

    public void update(float dt, Tree tree, GameState gs, GameView view) {
        if (tree.maxHp <= 0) return;
        float minX = tree.x - tree.radius * 1.7f;
        float maxX = tree.x + tree.radius * 1.7f;
        y = tree.y + tree.radius * 1.55f;
        timer -= dt;
        if (phase != CHARGE) eyeGlow = Math.max(0, eyeGlow - dt * 2);

        switch (phase) {
            case RUN:
                x += dir * 60 * view.S * dt;
                if (x < minX) {
                    x = minX;
                    dir = 1;
                }
                if (x > maxX) {
                    x = maxX;
                    dir = -1;
                }
                if (timer <= 0) {
                    phase = CHARGE;
                    timer = 1.4;
                }
                break;

            case CHARGE:
                eyeGlow = Math.min(1, eyeGlow + dt * 1.2f);
                if (timer <= 0) {
                    phase = BEAM;
                    timer = 2.5;
                    beamTick = 0;
                }
                break;

            case BEAM:
                eyeGlow = 1;
                beamTick -= dt;
                if (beamTick <= 0) {
                    beamTick = 0.15;
                    view.ratBeamHit(gs.ratDps() * 0.15);
                }
                if (timer <= 0) {
                    phase = RUN;
                    timer = 3 + gs.rnd.nextDouble() * 2;
                }
                break;
        }
    }

    public void draw(Canvas c, Paint p, Tree tree, float t, float s) {
        float r = 12 * s;
        float bob = phase == RUN ? (float) -Math.abs(Math.sin(t * 10)) * 2 * s : 0;
        float yy = y + bob;

        p.setStyle(Paint.Style.FILL);

        // хвост
        p.setStrokeWidth(3 * s);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFFE57373);
        c.drawLine(x - dir * r * 1.1f, yy,
                x - dir * r * 2.0f, yy - r * 0.5f + (float) Math.sin(t * 6) * 2 * s, p);

        // тело
        p.setColor(0xFF9E9E9E);
        c.drawOval(x - r, yy - r * 0.7f, x + r, yy + r * 0.7f, p);

        // голова
        float hx = x + dir * r * 0.9f;
        p.setColor(0xFFBDBDBD);
        c.drawCircle(hx, yy - r * 0.2f, r * 0.55f, p);

        // ухо
        p.setColor(0xFFEF9A9A);
        c.drawCircle(hx - dir * r * 0.1f, yy - r * 0.7f, r * 0.22f, p);

        // светящиеся глаза
        int glow = (int) (255 * eyeGlow);
        float er = r * (0.12f + 0.25f * eyeGlow);
        p.setColor((glow << 24) | 0x00FF1744);
        c.drawCircle(hx + dir * r * 0.25f, yy - r * 0.3f, er, p);

        // лазер из глаз
        if (phase == BEAM && tree.maxHp > 0) {
            float ex = hx + dir * r * 0.25f;
            float ey = yy - r * 0.3f;
            float txx = tree.x;
            float tyy = tree.y + tree.radius * 0.45f;
            float pulse = 0.7f + 0.3f * (float) Math.sin(t * 40);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(10 * s * pulse);
            p.setColor(0x66FF1744);
            c.drawLine(ex, ey, txx, tyy, p);
            p.setStrokeWidth(5 * s * pulse);
            p.setColor(0xFFFF1744);
            c.drawLine(ex, ey, txx, tyy, p);
            p.setStrokeWidth(2 * s);
            p.setColor(0xFFFFB3AB);
            c.drawLine(ex, ey, txx, tyy, p);
            p.setStyle(Paint.Style.FILL);
        }
    }
}
