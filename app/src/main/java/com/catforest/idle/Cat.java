package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * Кот-стрелок. Уровень определяет оружие (1..12), урон и интервал стрельбы.
 * Стреляет строго вверх, в дерево. Все цвета уровней посчитаны один раз в статике.
 */
public class Cat {

    public int level; // 0 = пустой слот
    public int slot;
    public float x, y;
    public float homeX, homeY;
    public float targetX, targetY;
    public double wanderTimer;
    public double cooldown;
    public float recoil, muzzle;

    private static final int[] BODY = new int[13];
    private static final int[] WEAPON = new int[13];
    private static final Path EAR = new Path();

    static {
        float[] hsv = new float[3];
        for (int l = 1; l <= 12; l++) {
            hsv[0] = (l * 47f) % 360f;
            hsv[1] = 0.55f;
            hsv[2] = 0.95f;
            BODY[l] = Color.HSVToColor(hsv);
        }
        WEAPON[1] = 0xFF9E9E9E;
        WEAPON[2] = 0xFF8BC34A;
        WEAPON[3] = 0xFFFFC107;
        WEAPON[4] = 0xFFFF7043;
        WEAPON[5] = 0xFFEF5350;
        WEAPON[6] = 0xFF40C4FF;
        WEAPON[7] = 0xFFFF5252;
        WEAPON[8] = 0xFF7C4DFF;
        WEAPON[9] = 0xFFFF6E40;
        WEAPON[10] = 0xFF18FFFF;
        WEAPON[11] = 0xFFE040FB;
        WEAPON[12] = 0xFF00E5FF;
    }

    public void set(int slot, int level, float x, float y) {
        this.slot = slot;
        this.level = level;
        this.x = x;
        this.y = y;
        this.homeX = x;
        this.homeY = y;
        this.targetX = x;
        this.targetY = y;
        this.wanderTimer = Math.random() * 2;
        this.cooldown = 0.4 + Math.random() * 0.4;
        recoil = 0;
        muzzle = 0;
    }

    public void update(float dt, Tree tree, GameState gs, GameView view) {
        recoil = Math.max(0, recoil - dt * 5);
        muzzle = Math.max(0, muzzle - dt * 6);
        if (level <= 0 || tree.maxHp <= 0) return;
        wander(dt, gs, view);
        if (tree.hp <= 0) return;
        cooldown -= dt;
        if (cooldown > 0) return;

        double interval = gs.catFireInterval(level);
        if (view.berserk > 0) interval /= 3;
        if (view.rateBuff > 0) interval /= 2;
        cooldown = interval;
        shoot(tree, gs, view);
        muzzle = 1;
        recoil = 1;
        view.addRage(1.5);
    }

    /** Кот сам бродит вокруг своего слота, между делом не переставая стрелять. */
    private void wander(float dt, GameState gs, GameView view) {
        wanderTimer -= dt;
        float dx = targetX - x;
        float dy = targetY - y;
        float dist2 = dx * dx + dy * dy;
        if (wanderTimer <= 0 || dist2 < 9f) {
            wanderTimer = 1.0 + gs.rnd.nextDouble() * 2.2;
            float rx = (gs.rnd.nextFloat() - 0.5f) * 84f * view.S;
            float ry = (gs.rnd.nextFloat() - 0.5f) * 40f * view.S;
            targetX = homeX + rx;
            targetY = homeY + ry;
            dx = targetX - x;
            dy = targetY - y;
            dist2 = dx * dx + dy * dy;
        }
        float dist = (float) Math.sqrt(dist2);
        if (dist > 1f) {
            float step = 26 * view.S * dt;
            float k = Math.min(1f, step / dist);
            x += dx * k;
            y += dy * k;
        }
    }

    private void shoot(Tree tree, GameState gs, GameView view) {
        float tx = tree.x;
        float ty = tree.y - tree.radius * 0.2f;
        double dmg = gs.catDamage(level);
        int pel = gs.pellets(level);
        boolean fire = view.berserk > 0;
        for (int i = 0; i < pel; i++) {
            boolean crit = gs.rnd.nextDouble() < gs.critChance();
            double d = dmg / pel * (crit ? gs.critMult() : 1);
            if (pel > 1) d *= 0.7;
            float spread = pel > 1 ? (i - 1) * 0.14f : 0;
            view.spawnShot(x, y - 14 * view.S, tx, ty, spread, d, crit, level, fire);
        }
    }

    public void draw(Canvas c, Paint p, float t, float s, boolean berserk) {
        float r = 15 * s;
        float bob = (float) Math.sin(t * 4 + slot * 1.7f) * 1.6f * s;
        float cx = x;
        float cy = y + bob - recoil * 4 * s;
        int body = BODY[Math.max(1, Math.min(12, level))];
        int weapon = WEAPON[Math.max(1, Math.min(12, level))];
        int outline = 0xFF1A1A2E;

        p.setStyle(Paint.Style.FILL);

        // тень
        p.setColor(0x33000000);
        c.drawOval(x - r, y + r * 0.7f, x + r, y + r * 1.1f, p);

        // тело
        p.setColor(body);
        c.drawCircle(cx, cy + r * 0.55f, r * 0.55f, p);
        stroke(c, p, cx, cy + r * 0.55f, r * 0.55f, outline, 2 * s);

        // голова
        p.setColor(body);
        c.drawCircle(cx, cy - r * 0.3f, r * 0.62f, p);
        stroke(c, p, cx, cy - r * 0.3f, r * 0.62f, outline, 2 * s);

        // уши
        EAR.reset();
        EAR.moveTo(cx - r * 0.5f, cy - r * 0.6f);
        EAR.lineTo(cx - r * 0.72f, cy - r * 1.25f);
        EAR.lineTo(cx - r * 0.08f, cy - r * 0.85f);
        EAR.close();
        EAR.moveTo(cx + r * 0.5f, cy - r * 0.6f);
        EAR.lineTo(cx + r * 0.72f, cy - r * 1.25f);
        EAR.lineTo(cx + r * 0.08f, cy - r * 0.85f);
        EAR.close();
        p.setColor(body);
        c.drawPath(EAR, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * s);
        p.setColor(outline);
        c.drawPath(EAR, p);
        p.setStyle(Paint.Style.FILL);

        // морда
        p.setColor(0xFF1A1A2E);
        c.drawCircle(cx - r * 0.22f, cy - r * 0.35f, r * 0.09f, p);
        c.drawCircle(cx + r * 0.22f, cy - r * 0.35f, r * 0.09f, p);
        p.setColor(0xFFFF8A80);
        c.drawCircle(cx, cy - r * 0.18f, r * 0.07f, p);

        // оружие (ствол направлен вверх, к дереву)
        float wtop = cy - r * 1.5f;
        p.setColor(0xFF37474F);
        c.drawRoundRect(cx - r * 0.14f, wtop, cx + r * 0.14f, cy - r * 0.2f,
                r * 0.1f, r * 0.1f, p);
        p.setColor(weapon);
        c.drawRoundRect(cx - r * 0.09f, wtop + r * 0.15f, cx + r * 0.09f, cy - r * 0.45f,
                r * 0.08f, r * 0.08f, p);

        // дульная вспышка
        if (muzzle > 0) {
            p.setColor(0xFFFFF176);
            c.drawCircle(cx, wtop, r * (0.25f + 0.25f * muzzle), p);
            p.setColor(0xFFFF9800);
            c.drawCircle(cx, wtop, r * 0.18f * muzzle, p);
        }

        // номер уровня на теле
        p.setColor(0xFFFFFFFF);
        p.setTextSize(r * 0.55f);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(String.valueOf(level), cx, cy + r * 0.75f, p);
        p.setTextAlign(Paint.Align.LEFT);

        // аура берсерка
        if (berserk) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFF5722);
            p.setStrokeWidth(2.5f * s);
            c.drawCircle(cx, cy, r * 1.15f, p);
            p.setStyle(Paint.Style.FILL);
        }
    }

    private static void stroke(Canvas c, Paint p, float cx, float cy, float r, int color, float w) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setColor(color);
        c.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.FILL);
    }
}
