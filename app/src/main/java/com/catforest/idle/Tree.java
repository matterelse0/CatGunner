package com.catforest.idle;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

import java.util.Locale;

/**
 * Дерево-гигант. Каждые 10 уровней меняет стадию: обычный дуб -> золотое древо -> кибер-древо.
 * Каждый 5-й уровень — босс с таймером 30 секунд.
 * Вся графика процедурная, градиенты кэшируются, чтобы не мусорить в кадре.
 */
public class Tree {

    public double hp, maxHp;
    public int level = 1;
    public boolean isBoss;
    public double bossTime;
    public float x, y, radius;
    public float shake;

    private final Path tmp = new Path();
    private LinearGradient trunkShader;
    private int shaderStage = -1;
    private float shaderX = Float.MIN_VALUE;

    private static final String[] STAGE_NAMES = {"Дуб", "Золотое древо", "Кибер-древо"};

    public void setup(GameState gs, float cx, float cy, float r) {
        level = gs.treeLevel;
        isBoss = gs.isBossLevel(level);
        maxHp = gs.treeMaxHp(level);
        hp = maxHp;
        bossTime = isBoss ? 30 : 0;
        x = cx;
        y = cy;
        radius = isBoss ? r * 1.25f : r;
        shake = 0;
    }

    /** Возвращает true, если дерево срублено. */
    public boolean damage(double amount) {
        hp -= amount;
        shake = Math.min(8f, shake + (float) Math.max(1.5, Math.log10(amount + 1) * 2));
        return hp <= 0;
    }

    public int stage() {
        return ((level - 1) / 10) % 3;
    }

    public String displayName() {
        if (isBoss) {
            return ((level / 5) % 2 == 1 ? "Древний Энт" : "Меха-Секвойя") + " ур." + level;
        }
        return STAGE_NAMES[stage()] + " ур." + level;
    }

    private void ensureShader(int stage) {
        if (shaderStage == stage && trunkShader != null && shaderX == x) return;
        shaderStage = stage;
        shaderX = x;
        int top, bot;
        if (stage == 2) {
            top = 0xFF90A4AE;
            bot = 0xFF546E7A;
        } else if (stage == 1) {
            top = 0xFFA1744B;
            bot = 0xFF5D4037;
        } else {
            top = 0xFF8D6E63;
            bot = 0xFF5D4037;
        }
        trunkShader = new LinearGradient(
                x - radius * 0.3f, 0, x + radius * 0.3f, 0, top, bot, Shader.TileMode.CLAMP);
    }

    public void draw(Canvas c, Paint p, float t, GameState gs) {
        float s = radius;
        int stage = stage();
        float sway = (float) Math.sin(t * 1.3) * s * 0.02f;
        float hit = shake;
        shake = Math.max(0, shake - 0.6f);
        float ox = sway + (float) Math.sin(t * 60) * hit;

        int leafMain, leafDark, leafOutline, trunkDark;
        if (stage == 0) {
            leafMain = 0xFF66BB6A;
            leafDark = 0xFF2E7D32;
            leafOutline = 0xFF1B5E20;
            trunkDark = 0xFF4E342E;
        } else if (stage == 1) {
            leafMain = 0xFFFFD54F;
            leafDark = 0xFFFFA000;
            leafOutline = 0xFFE65100;
            trunkDark = 0xFF4E342E;
        } else {
            leafMain = 0xFF4DD0E1;
            leafDark = 0xFF0097A7;
            leafOutline = 0xFF006064;
            trunkDark = 0xFF37474F;
        }

        p.setShader(null);
        p.setStyle(Paint.Style.FILL);

        // тень под деревом
        p.setColor(0x33000000);
        c.drawOval(x - s * 0.9f, y + s * 1.45f, x + s * 0.9f, y + s * 1.7f, p);

        // ствол
        ensureShader(stage);
        p.setShader(trunkShader);
        c.drawRoundRect(x - s * 0.26f + ox, y - s * 0.1f, x + s * 0.26f + ox, y + s * 1.6f,
                s * 0.12f, s * 0.12f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(leafOutline);
        c.drawRoundRect(x - s * 0.26f + ox, y - s * 0.1f, x + s * 0.26f + ox, y + s * 1.6f,
                s * 0.12f, s * 0.12f, p);
        p.setStyle(Paint.Style.FILL);

        // корни
        p.setColor(trunkDark);
        c.drawCircle(x - s * 0.3f + ox, y + s * 1.45f, s * 0.16f, p);
        c.drawCircle(x + s * 0.3f + ox, y + s * 1.45f, s * 0.16f, p);

        // неоновые линии кибер-стадии
        if (stage == 2) {
            p.setColor(0xFF18FFFF);
            p.setStrokeWidth(Math.max(2f, s * 0.04f));
            c.drawLine(x - s * 0.18f, y + s * 0.2f, x + s * 0.18f, y + s * 0.35f, p);
            c.drawLine(x + s * 0.15f, y + s * 0.6f, x - s * 0.15f, y + s * 0.8f, p);
            c.drawLine(x - s * 0.18f, y + s * 1.0f, x + s * 0.18f, y + s * 1.15f, p);
            p.setStyle(Paint.Style.FILL);
        }

        // крона
        float[][] blobs = {
                {0, -0.85f, 0.60f}, {-0.55f, -0.45f, 0.46f}, {0.55f, -0.45f, 0.46f},
                {-0.3f, -0.15f, 0.42f}, {0.3f, -0.15f, 0.42f}
        };
        p.setColor(leafOutline);
        for (float[] b : blobs) {
            c.drawCircle(x + ox + b[0] * s, y + b[1] * s, b[2] * s + 3, p);
        }
        p.setColor(leafDark);
        for (float[] b : blobs) {
            c.drawCircle(x + ox + b[0] * s, y + b[1] * s, b[2] * s, p);
        }
        p.setColor(leafMain);
        for (float[] b : blobs) {
            c.drawCircle(x + ox + b[0] * s - b[2] * s * 0.12f,
                    y + b[1] * s - b[2] * s * 0.15f, b[2] * s * 0.82f, p);
        }

        // искры золотой стадии
        if (stage == 1) {
            for (int i = 0; i < 3; i++) {
                float tw = (float) Math.abs(Math.sin(t * 3 + i * 2.1f));
                p.setColor(((int) (200 * tw) << 24) | 0xFFFFFFF0);
                c.drawCircle(x + ox + (i - 1) * s * 0.4f, y - s * (0.5f + 0.25f * i),
                        3 * s * tw + 1, p);
            }
        }

        // босс: рога, глаза, злая аура
        if (isBoss) {
            tmp.reset();
            tmp.moveTo(x - s * 0.55f, y - s * 0.95f);
            tmp.lineTo(x - s * 0.95f, y - s * 1.45f);
            tmp.lineTo(x - s * 0.45f, y - s * 1.2f);
            tmp.close();
            tmp.moveTo(x + s * 0.55f, y - s * 0.95f);
            tmp.lineTo(x + s * 0.95f, y - s * 1.45f);
            tmp.lineTo(x + s * 0.45f, y - s * 1.2f);
            tmp.close();
            p.setColor(0xFF4E342E);
            c.drawPath(tmp, p);

            float pulse = 0.7f + 0.3f * (float) Math.sin(t * 6);
            p.setColor(0xFF222222);
            c.drawCircle(x - s * 0.13f, y + s * 0.2f, s * 0.09f, p);
            c.drawCircle(x + s * 0.13f, y + s * 0.2f, s * 0.09f, p);
            p.setColor(((int) (255 * pulse) << 24) | 0xFFFFEB3B);
            c.drawCircle(x - s * 0.13f, y + s * 0.2f, s * 0.055f, p);
            c.drawCircle(x + s * 0.13f, y + s * 0.2f, s * 0.055f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2f, s * 0.03f));
            p.setColor(0xFF3E2723);
            c.drawLine(x - s * 0.24f, y + s * 0.06f, x - s * 0.04f, y + s * 0.12f, p);
            c.drawLine(x + s * 0.24f, y + s * 0.06f, x + s * 0.04f, y + s * 0.12f, p);
            p.setStyle(Paint.Style.FILL);
        }

        // полоса здоровья
        float bw = s * 2.2f;
        float bh = Math.max(8f, s * 0.14f);
        float bx = x - bw / 2;
        float by = y - s * 2.05f;
        p.setColor(0xAA000000);
        c.drawRoundRect(bx - 2, by - 2, bx + bw + 2, by + bh + 2, bh / 2, bh / 2, p);
        float frac = (float) Math.max(0, hp / maxHp);
        p.setColor(frac > 0.5f ? 0xFF66BB6A : frac > 0.25f ? 0xFFFFCA28 : 0xFFEF5350);
        c.drawRoundRect(bx, by, bx + bw * frac, by + bh, bh / 2, bh / 2, p);

        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(Math.max(11f, s * 0.16f));
        c.drawText((isBoss ? "💀 " : "") + displayName(), x, by - 6, p);
        if (isBoss) {
            p.setColor(0xFFFF5252);
            c.drawText("⏱ " + String.format(Locale.US, "%.1f", Math.max(0, bossTime)) + "с",
                    x, by + bh + 16, p);
        }
        p.setTextAlign(Paint.Align.LEFT);
    }
}
