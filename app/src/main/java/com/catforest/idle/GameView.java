package com.catforest.idle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.Locale;

/**
 * Игровой цикл, рендеринг и ввод. Один поток, фиксированный шаг по дельте,
 * все объекты (пули, частицы, тексты) берутся из пулов — без аллокаций в кадре.
 */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    public final float S;
    public float W, H;
    public double berserk = 0;
    public double rateBuff = 0;

    private final GameState gs;
    private final SaveManager save;
    private final long savedAt;
    private Thread thread;
    private volatile boolean running;
    private long lastNano;
    private double time;
    private boolean started;
    private boolean laidOut;

    final Tree tree = new Tree();
    private final Cat[] cats = new Cat[GameState.SLOT_COUNT];
    private final PetRat rat = new PetRat();
    private final GoldenCrow crow = new GoldenCrow();

    private final Projectile[] shots = new Projectile[140];
    private int shotPtr;
    private final Particle[] parts = new Particle[260];
    private int partPtr;
    private final FloatingText[] texts = new FloatingText[48];
    private int textPtr;

    private float panelTop, rageBarY, treeCX, treeCY, treeR;
    private final float[] slotX = new float[GameState.SLOT_COUNT];
    private final float[] slotY = new float[GameState.SLOT_COUNT];
    private float slotR;

    private final GameButton btnBuy = new GameButton();
    private final GameButton btnDmg = new GameButton();
    private final GameButton btnRate = new GameButton();
    private final GameButton btnCrit = new GameButton();
    private final GameButton btnReward = new GameButton();
    private final GameButton btnRat = new GameButton();
    private final GameButton btnRage = new GameButton();
    private final GameButton btnPrestige = new GameButton();
    private final GameButton[] prestBtns = new GameButton[4];
    private final GameButton btnClose = new GameButton();
    private final GameButton btnCollect = new GameButton();

    private boolean prestigeOpen;
    private boolean offlineShown;
    private double offlineCoins;
    private long offlineSeconds;

    private double crowTimer = 20;
    private double autoMergeTimer;
    private double saveTimer;
    private double shake;
    private float dragX, dragY;
    private int dragSlot = -1;

    private double coinAccum;
    private double coinTextTimer;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Shader skyShader;
    private Shader rageShader;
    private DashPathEffect dash;

    public GameView(Context ctx) {
        super(ctx);
        getHolder().addCallback(this);
        setFocusable(true);
        S = getResources().getDisplayMetrics().widthPixels / 360f;
        gs = new GameState();
        save = new SaveManager(ctx);
        savedAt = save.load(gs);
        for (int i = 0; i < shots.length; i++) shots[i] = new Projectile();
        for (int i = 0; i < parts.length; i++) parts[i] = new Particle();
        for (int i = 0; i < texts.length; i++) texts[i] = new FloatingText();
        for (int i = 0; i < cats.length; i++) cats[i] = new Cat();
        for (int i = 0; i < prestBtns.length; i++) prestBtns[i] = new GameButton();
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        autoMergeTimer = gs.autoMergePeriod();
    }

    // ---------- жизненный цикл ----------

    public void pause() {
        saveGame();
        running = false;
        if (thread != null) {
            try {
                thread.join();
            } catch (InterruptedException ignored) {
            }
            thread = null;
        }
    }

    public void resume() {
        if (thread != null) return;
        running = true;
        lastNano = System.nanoTime();
        thread = new Thread(this, "game-loop");
        thread.start();
    }

    private void saveGame() {
        for (int i = 0; i < GameState.SLOT_COUNT; i++) gs.cats[i] = cats[i].level;
        save.save(gs, System.currentTimeMillis() / 1000);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (!started) {
            started = true;
            boolean any = false;
            for (int i = 0; i < GameState.SLOT_COUNT; i++) if (gs.cats[i] > 0) any = true;
            if (!any) gs.cats[0] = 1;
            for (int i = 0; i < GameState.SLOT_COUNT; i++) {
                cats[i].set(i, gs.cats[i], slotX[i], slotY[i]);
            }
            if (savedAt > 0) {
                long away = System.currentTimeMillis() / 1000 - savedAt;
                if (away > 60) {
                    offlineSeconds = away;
                    offlineCoins = gs.estimateIncomePerSec() * Math.min(away, 8 * 3600L) * 0.6;
                    offlineShown = true;
                }
            }
        }
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        W = width;
        H = height;
        layout();
        tree.setup(gs, treeCX, treeCY, treeR);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (thread != null) {
            try {
                thread.join();
            } catch (InterruptedException ignored) {
            }
            thread = null;
        }
    }

    // ---------- раскладка ----------

    private void layout() {
        if (W <= 0 || H <= 0) return;
        treeCX = W / 2f;
        treeCY = H * 0.30f;
        treeR = Math.min(W * 0.21f, H * 0.13f);
        panelTop = H - 110 * S;
        rageBarY = panelTop - 20 * S;
        slotR = 16 * S;

        float[] xs = {0.16f, 0.385f, 0.615f, 0.84f};
        for (int i = 0; i < 4; i++) {
            slotX[i] = W * xs[i];
            slotY[i] = rageBarY - 56 * S;
            slotX[i + 4] = W * xs[i];
            slotY[i + 4] = rageBarY - 14 * S;
        }
        for (int i = 0; i < GameState.SLOT_COUNT; i++) {
            cats[i].x = slotX[i];
            cats[i].y = slotY[i];
        }

        float pad = 5 * S;
        float bw = (W - pad * 4) / 3f;
        float bh = 30 * S;
        float y1 = panelTop + 6 * S;
        float y2 = y1 + bh + 4 * S;
        float y3 = y2 + bh + 4 * S;
        btnBuy.set(pad, y1, bw, bh);
        btnDmg.set(pad * 2 + bw, y1, bw, bh);
        btnRate.set(pad * 3 + bw * 2, y1, bw, bh);
        btnCrit.set(pad, y2, bw, bh);
        btnReward.set(pad * 2 + bw, y2, bw, bh);
        btnRat.set(pad * 3 + bw * 2, y2, bw, bh);
        btnRage.set(pad, y3, bw * 2 + pad, bh);
        btnPrestige.set(pad * 3 + bw * 2, y3, bw, bh);

        skyShader = new LinearGradient(0, 0, 0, H,
                0xFF5AB9F5, 0xFFBDE8FF, Shader.TileMode.CLAMP);
        rageShader = new LinearGradient(0, 0, W, 0,
                0xFFFF6D00, 0xFFFF1744, Shader.TileMode.CLAMP);
        dash = new DashPathEffect(new float[]{6 * S, 5 * S}, 0);

        btnCollect.set(W / 2f - 70 * S, (H - 190 * S) / 2f + 116 * S, 140 * S, 40 * S);
        prestLayout();
        laidOut = true;
    }

    private void prestLayout() {
        float ph = 372 * S;
        float px = 20 * S;
        float py = (H - ph) / 2f;
        float bw = W - 80 * S;
        float bh = 48 * S;
        for (int i = 0; i < 4; i++) {
            prestBtns[i].set(px + 20 * S, py + 80 * S + i * (bh + 8 * S), bw, bh);
            prestBtns[i].icon = "🌟";
        }
        btnClose.set(px + (W - 80 * S) / 2f - 50 * S, py + ph - 46 * S, 100 * S, 34 * S);
    }

    // ---------- игровой цикл ----------

    @Override
    public void run() {
        while (running) {
            long now = System.nanoTime();
            float dt = Math.min(0.05f, (now - lastNano) / 1e9f);
            lastNano = now;

            Canvas c = null;
            try {
                c = getHolder().lockCanvas();
                if (c != null) {
                    synchronized (getHolder()) {
                        time += dt;
                        update(dt);
                        drawFrame(c);
                    }
                }
            } finally {
                if (c != null) {
                    try {
                        getHolder().unlockCanvasAndPost(c);
                    } catch (Exception ignored) {
                    }
                }
            }

            long spent = System.nanoTime() - now;
            long wait = 16_000_000 - spent;
            if (wait > 0) {
                try {
                    Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    private void update(float dt) {
        if (!laidOut || tree.maxHp <= 0) return;

        saveTimer += dt;
        if (saveTimer > 30) {
            saveTimer = 0;
            saveGame();
        }
        if (offlineShown) return;

        if (berserk > 0) berserk -= dt;
        if (rateBuff > 0) rateBuff -= dt;
        shake = Math.max(0, shake - dt * 20);

        crowTimer -= dt;
        if (crowTimer <= 0 && !crow.active) {
            crow.spawn(W, S, gs);
            crowTimer = 45 + gs.rnd.nextInt(40);
        }
        crow.update(dt, W);

        if (gs.prestigeAutoMerge > 0) {
            autoMergeTimer -= dt;
            if (autoMergeTimer <= 0) {
                autoMergeTimer = gs.autoMergePeriod();
                tryAutoMerge();
            }
        }

        if (tree.isBoss && tree.hp > 0) {
            tree.bossTime -= dt;
            if (tree.bossTime <= 0) {
                tree.hp = tree.maxHp;
                tree.bossTime = 30;
                addText(treeCX, treeCY - tree.radius * 2.1f, "Босс сбежал!",
                        0xFFFF5252, 14 * S, 1.5f);
            }
        }

        for (Cat cat : cats) cat.update(dt, tree, gs, this);
        rat.update(dt, tree, gs, this);
        for (Projectile shot : shots) if (shot.active) shot.update(dt, this);
        for (Particle pt : parts) if (pt.active) pt.update(dt);
        for (FloatingText ft : texts) if (ft.active) ft.update(dt);

        if (coinAccum > 0) {
            coinTextTimer -= dt;
            if (coinTextTimer <= 0) {
                addText(treeCX + (gs.rnd.nextFloat() - 0.5f) * tree.radius * 1.5f,
                        treeCY, "+" + GameState.fmt(coinAccum), 0xFFFFD54F, 12 * S, 0.9f);
                coinAccum = 0;
                coinTextTimer = 0.6;
            }
        }

        refreshButtons();
    }

    // ---------- бой и экономика ----------

    public void addRage(double v) {
        if (berserk <= 0) gs.addRage(v);
    }

    public void spawnShot(float x, float y, float tx, float ty, float spread,
                          double dmg, boolean crit, int level, boolean fire) {
        Projectile s = shots[shotPtr];
        shotPtr = (shotPtr + 1) % shots.length;
        s.set(x, y, tx, ty, spread, dmg, crit, level, fire, S);
    }

    public void onShotHit(Projectile s) {
        s.active = false;
        boolean killed = tree.damage(s.dmg);
        spawnBurst(s.x, s.y, s.crit);
        if (s.crit) {
            shake = Math.max(shake, 5 * S);
            addText(s.x, s.y - 10 * S, "КРИТ " + GameState.fmt(s.dmg),
                    0xFFFF7043, 13 * S, 0.8f);
        }
        hitTreeCoins(s.dmg);
        if (killed) onTreeKilled();
    }

    public void ratBeamHit(double dmg) {
        if (tree.maxHp <= 0) return;
        boolean killed = tree.damage(dmg);
        hitTreeCoins(dmg);
        for (int i = 0; i < 2; i++) {
            Particle pt = pnext();
            pt.set(tree.x + (gs.rnd.nextFloat() - 0.5f) * tree.radius * 0.5f,
                    tree.y + tree.radius * 0.45f,
                    (gs.rnd.nextFloat() - 0.5f) * 60 * S, -120 * S,
                    (3 + gs.rnd.nextInt(3)) * S, 0.5f,
                    gs.rnd.nextBoolean() ? 0xFFFF6E40 : 0xFFFF1744,
                    -150 * S, 3);
        }
        if (killed) onTreeKilled();
    }

    private void hitTreeCoins(double dmg) {
        double gain = gs.treeReward(tree.level) * dmg / tree.maxHp * 0.8;
        gs.coins += gain;
        coinAccum += gain;
        if (gs.rnd.nextInt(100) < 25) {
            Particle pt = pnext();
            pt.set(tree.x + (gs.rnd.nextFloat() - 0.5f) * tree.radius,
                    tree.y + tree.radius * 0.3f,
                    (gs.rnd.nextFloat() - 0.5f) * 160 * S, -140 * S,
                    5 * S, 0.7f, 0xFFFFD54F, 500 * S, 2);
        }
    }

    private void onTreeKilled() {
        gs.treesFelled++;
        double bonus = gs.treeReward(tree.level) * 0.2;
        gs.coins += bonus;
        addText(treeCX, treeCY - tree.radius * 1.6f,
                "+" + GameState.fmt(bonus) + " 🪙", 0xFFFFD54F, 16 * S, 1.4f);
        gs.addRage(20);
        spawnBurst(treeCX, treeCY, true);
        spawnBurst(treeCX, treeCY - tree.radius, true);

        boolean wasBoss = tree.isBoss;
        int bossLevel = tree.level;
        gs.treeLevel++;
        tree.setup(gs, treeCX, treeCY, treeR);

        if (wasBoss) {
            long cones = 2 + bossLevel / 5L;
            gs.goldenCones += cones;
            gs.bossesBeaten++;
            addText(treeCX, treeCY - tree.radius * 2.1f,
                    "🏆 Босс побеждён! +" + cones + " 🌟", 0xFFFFD54F, 14 * S, 1.8f);
        } else {
            addText(treeCX, treeCY - tree.radius * 2.1f,
                    "Дерево ур." + gs.treeLevel + "!", 0xFF69F0AE, 14 * S, 1.2f);
        }
    }

    private void tapAttack(float tx, float ty) {
        gs.totalTaps++;
        boolean crit = gs.rnd.nextDouble() < gs.critChance();
        double dmg = gs.tapDamage() * (crit ? gs.critMult() : 1);
        addRage(4);
        for (Cat cat : cats) if (cat.level > 0) cat.cooldown = Math.max(0, cat.cooldown - 0.12);
        spawnBurst(tx, ty, crit);
        boolean killed = tree.damage(dmg);
        hitTreeCoins(dmg);
        addText(tx, ty - 14 * S, GameState.fmt(dmg),
                crit ? 0xFFFF7043 : 0xFFFFFFFF, crit ? 14 * S : 11 * S, 0.8f);
        if (crit) shake = Math.max(shake, 5 * S);
        if (killed) onTreeKilled();
    }

    private void buyCat() {
        int empty = -1;
        for (int i = 0; i < GameState.SLOT_COUNT; i++) {
            if (cats[i].level == 0) {
                empty = i;
                break;
            }
        }
        double cost = gs.catCost();
        if (empty < 0 || gs.coins < cost) return;
        gs.coins -= cost;
        gs.catsBought++;
        cats[empty].set(empty, gs.startCatLevel(), slotX[empty], slotY[empty]);
        spawnRing(slotX[empty], slotY[empty], 0xFF80D8FF);
        addText(slotX[empty], slotY[empty] - 30 * S,
                "Кот ур." + gs.startCatLevel(), 0xFF80D8FF, 12 * S, 1f);
    }

    private void tryAutoMerge() {
        for (int lvl = 1; lvl < GameState.MAX_CAT_LEVEL; lvl++) {
            int first = -1;
            for (int i = 0; i < GameState.SLOT_COUNT; i++) {
                if (cats[i].level == lvl) {
                    if (first < 0) {
                        first = i;
                    } else {
                        cats[first].level = 0;
                        cats[i].level = lvl + 1;
                        gs.addRage(25);
                        addText(slotX[i], slotY[i] - 34 * S,
                                "АВТО-МЁРДЖ ур." + (lvl + 1), 0xFF69F0AE, 12 * S, 1.1f);
                        spawnRing(slotX[i], slotY[i], 0xFF69F0AE);
                        return;
                    }
                }
            }
        }
    }

    private void crowReward() {
        if (crow.rewardKind == 0) {
            double c = gs.treeReward(tree.level) * 0.5;
            gs.coins += c;
            addText(crow.x, crow.y, "+" + GameState.fmt(c) + " 🪙 мешок монет!",
                    0xFFFFD54F, 15 * S, 1.5f);
        } else {
            rateBuff = 15;
            addText(crow.x, crow.y, "Скорость x2 на 15с!", 0xFF40C4FF, 15 * S, 1.5f);
        }
        for (int i = 0; i < 8; i++) {
            Particle pt = pnext();
            float ang = (float) (gs.rnd.nextDouble() * Math.PI * 2);
            float sp = (60 + gs.rnd.nextInt(120)) * S;
            pt.set(crow.x, crow.y, (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp,
                    4 * S, 0.6f, 0xFFFFD700, 400 * S, 2);
        }
    }

    private void buyPrestige(int i) {
        double cost;
        switch (i) {
            case 0:
                cost = gs.prestCostStart();
                if (gs.goldenCones >= cost) {
                    gs.goldenCones -= (long) cost;
                    gs.prestigeStartLevel++;
                }
                break;
            case 1:
                if (gs.prestigeAutoMerge >= 5) return;
                cost = gs.prestCostMerge();
                if (gs.goldenCones >= cost) {
                    gs.goldenCones -= (long) cost;
                    gs.prestigeAutoMerge++;
                    autoMergeTimer = gs.autoMergePeriod();
                }
                break;
            case 2:
                cost = gs.prestCostRat();
                if (gs.goldenCones >= cost) {
                    gs.goldenCones -= (long) cost;
                    gs.prestigeRat++;
                }
                break;
            case 3:
                cost = gs.prestCostIncome();
                if (gs.goldenCones >= cost) {
                    gs.goldenCones -= (long) cost;
                    gs.prestigeIncome++;
                }
                break;
        }
    }

    private void collectOffline() {
        gs.coins += offlineCoins;
        offlineShown = false;
        addText(W / 2f, H / 2f, "+" + GameState.fmt(offlineCoins) + " 🪙",
                0xFFFFD54F, 18 * S, 1.6f);
    }

    // ---------- пулы ----------

    private Particle pnext() {
        Particle pt = parts[partPtr];
        partPtr = (partPtr + 1) % parts.length;
        return pt;
    }

    private void spawnBurst(float x, float y, boolean big) {
        int n = big ? 9 : 5;
        for (int i = 0; i < n; i++) {
            Particle pt = pnext();
            float ang = (float) (gs.rnd.nextDouble() * Math.PI * 2);
            float sp = (80 + gs.rnd.nextInt(120)) * S;
            pt.set(x, y, (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp - 80 * S,
                    (2 + gs.rnd.nextInt(3)) * S, 0.4f + gs.rnd.nextFloat() * 0.4f,
                    gs.rnd.nextBoolean() ? 0xFFA1884F : 0xFF8D6E63, 900 * S, 0);
        }
        Particle spark = pnext();
        spark.set(x, y, 0, 0, 10 * S, 0.3f, 0xFFFFFFFF, 0, 4);
    }

    private void spawnRing(float x, float y, int color) {
        Particle pt = pnext();
        pt.set(x, y, 0, 0, 8 * S, 0.4f, color, 0, 4);
    }

    private void addText(float x, float y, String text, int color, float size, float life) {
        FloatingText ft = texts[textPtr];
        textPtr = (textPtr + 1) % texts.length;
        ft.set(x, y, text, color, size, life);
    }

    // ---------- ввод ----------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float tx = e.getX();
        float ty = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                onDown(tx, ty);
                break;
            case MotionEvent.ACTION_MOVE:
                if (dragSlot >= 0) {
                    dragX = tx;
                    dragY = ty;
                }
                break;
            case MotionEvent.ACTION_UP:
                onUp(tx, ty);
                dragSlot = -1;
                break;
        }
        return true;
    }

    private void onDown(float tx, float ty) {
        if (offlineShown) {
            if (btnCollect.hit(tx, ty)) collectOffline();
            return;
        }
        if (prestigeOpen) {
            if (btnClose.hit(tx, ty)) {
                prestigeOpen = false;
                return;
            }
            for (int i = 0; i < 4; i++) {
                if (prestBtns[i].hit(tx, ty) && prestBtns[i].enabled) {
                    buyPrestige(i);
                    return;
                }
            }
            return;
        }

        if (btnRage.hit(tx, ty)) {
            if (btnRage.enabled) {
                berserk = 10;
                gs.rage = 0;
                addText(W / 2f, rageBarY - 30 * S, "🔥 ЯРОСТЬ! БЕРСЕРК!", 0xFFFF1744, 16 * S, 1.5f);
                spawnRing(treeCX, treeCY, 0xFFFF1744);
            }
            return;
        }
        if (btnPrestige.hit(tx, ty)) {
            prestigeOpen = true;
            prestLayout();
            return;
        }
        if (btnBuy.hit(tx, ty)) {
            if (btnBuy.enabled) buyCat();
            return;
        }
        if (btnDmg.hit(tx, ty)) {
            if (btnDmg.enabled) {
                gs.coins -= btnDmg.cost;
                gs.dmgLevel++;
                addText(btnDmg.x + btnDmg.w / 2, btnDmg.y, "Урон x1.5!", 0xFF80D8FF, 11 * S, 0.8f);
            }
            return;
        }
        if (btnRate.hit(tx, ty)) {
            if (btnRate.enabled) {
                gs.coins -= btnRate.cost;
                gs.rateLevel++;
                addText(btnRate.x + btnRate.w / 2, btnRate.y, "Скорость +7%!", 0xFF80D8FF, 11 * S, 0.8f);
            }
            return;
        }
        if (btnCrit.hit(tx, ty)) {
            if (btnCrit.enabled) {
                gs.coins -= btnCrit.cost;
                gs.critLevel++;
                addText(btnCrit.x + btnCrit.w / 2, btnCrit.y, "Крит усилен!", 0xFF80D8FF, 11 * S, 0.8f);
            }
            return;
        }
        if (btnReward.hit(tx, ty)) {
            if (btnReward.enabled) {
                gs.coins -= btnReward.cost;
                gs.rewardLevel++;
                addText(btnReward.x + btnReward.w / 2, btnReward.y, "Награда +40%!", 0xFFFFD54F, 11 * S, 0.8f);
            }
            return;
        }
        if (btnRat.hit(tx, ty)) {
            if (btnRat.enabled) {
                gs.coins -= btnRat.cost;
                gs.ratLevel++;
                addText(btnRat.x + btnRat.w / 2, btnRat.y, "Крыса усилена!", 0xFFEF9A9A, 11 * S, 0.8f);
            }
            return;
        }

        if (crow.hit(tx, ty, S)) {
            crowReward();
            crow.active = false;
            return;
        }

        float dx = tx - tree.x;
        float dy = ty - tree.y;
        float tr = tree.radius * 1.5f;
        if (dx * dx + dy * dy < tr * tr) {
            tapAttack(tx, ty);
            return;
        }

        for (int i = 0; i < GameState.SLOT_COUNT; i++) {
            float ddx = tx - slotX[i];
            float ddy = ty - slotY[i];
            float sr = slotR * 1.3f;
            if (ddx * ddx + ddy * ddy < sr * sr && cats[i].level > 0) {
                dragSlot = i;
                dragX = tx;
                dragY = ty;
                return;
            }
        }
    }

    private void onUp(float tx, float ty) {
        if (dragSlot < 0) return;
        int from = dragSlot;
        int target = -1;
        for (int i = 0; i < GameState.SLOT_COUNT; i++) {
            float ddx = tx - slotX[i];
            float ddy = ty - slotY[i];
            float sr = slotR * 1.5f;
            if (ddx * ddx + ddy * ddy < sr * sr) {
                target = i;
                break;
            }
        }
        if (target < 0 || target == from) return;

        if (cats[target].level == 0) {
            cats[target].level = cats[from].level;
            cats[target].cooldown = Math.min(cats[target].cooldown, 0.3);
            cats[from].level = 0;
            return;
        }
        if (cats[target].level == cats[from].level && cats[from].level < GameState.MAX_CAT_LEVEL) {
            int newLvl = cats[from].level + 1;
            cats[from].level = 0;
            cats[target].level = newLvl;
            gs.addRage(25);
            addText(slotX[target], slotY[target] - 34 * S,
                    "МЁРДЖ → ур." + newLvl, 0xFF69F0AE, 13 * S, 1.2f);
            spawnRing(slotX[target], slotY[target], 0xFF69F0AE);
        } else if (cats[from].level >= GameState.MAX_CAT_LEVEL) {
            addText(slotX[target], slotY[target] - 30 * S, "Максимальный уровень!",
                    0xFFFF8A80, 10 * S, 1f);
        } else {
            addText(slotX[target], slotY[target] - 30 * S, "Нужны коты одного уровня!",
                    0xFFFF8A80, 10 * S, 1f);
        }
    }

    // ---------- отрисовка ----------

    private void drawFrame(Canvas c) {
        c.save();
        if (shake > 0.2f) {
            c.translate((gs.rnd.nextFloat() - 0.5f) * shake, (gs.rnd.nextFloat() - 0.5f) * shake);
        }

        p.setStyle(Paint.Style.FILL);
        p.setShader(skyShader);
        c.drawRect(-20, -20, W + 20, H + 20, p);
        p.setShader(null);

        // солнце
        p.setColor(0xFFFFF59D);
        c.drawCircle(W * 0.85f, H * 0.08f, 26 * S, p);
        p.setColor(0x66FFF176);
        c.drawCircle(W * 0.85f, H * 0.08f, 34 * S, p);

        drawClouds(c);

        // земля
        p.setColor(0xFF8BC34A);
        c.drawRect(-20, H * 0.44f, W + 20, H + 20, p);
        p.setColor(0xFF7CB342);
        for (int i = 0; i < 5; i++) {
            float gy = H * 0.44f + (i + 0.5f) * (H - H * 0.44f - panelTop) / 5f;
            c.drawRect(-20, gy, W + 20, gy + 3 * S, p);
        }

        drawSlots(c);
        tree.draw(c, p, (float) time, gs);

        if (crow.active) crow.draw(c, p, S);

        for (int i = 0; i < GameState.SLOT_COUNT; i++) {
            if (cats[i].level > 0 && i != dragSlot) {
                cats[i].draw(c, p, (float) time, S, berserk > 0);
            }
        }
        if (dragSlot >= 0) {
            int d = dragSlot;
            float ox = cats[d].x, oy = cats[d].y;
            cats[d].x = dragX;
            cats[d].y = dragY;
            c.saveLayerAlpha(dragX - 40 * S, dragY - 60 * S, dragX + 40 * S, dragY + 40 * S, 170, 0);
            cats[d].draw(c, p, (float) time, S, berserk > 0);
            c.restore();
            cats[d].x = ox;
            cats[d].y = oy;
        }

        rat.draw(c, p, tree, (float) time, S);

        for (Projectile shot : shots) if (shot.active) shot.draw(c, p);
        for (Particle pt : parts) if (pt.active) pt.draw(c, p);
        for (FloatingText ft : texts) if (ft.active) ft.draw(c, tp);

        c.restore();

        drawTop(c);
        drawUI(c);

        if (berserk > 0) drawBerserkGlow(c);
        if (prestigeOpen) drawPrestige(c);
        if (offlineShown) drawOffline(c);
    }

    private void drawClouds(Canvas c) {
        p.setColor(0xAAFFFFFF);
        for (int i = 0; i < 3; i++) {
            float cw = (float) ((time * (12 + i * 6) + i * 400) % (W + 300)) - 150;
            float cyw = (60 + i * 55) * S;
            c.drawOval(cw, cyw, cw + 90 * S, cyw + 26 * S, p);
            c.drawCircle(cw + 30 * S, cyw + 4 * S, 18 * S, p);
            c.drawCircle(cw + 55 * S, cyw + 2 * S, 13 * S, p);
        }
    }

    private void drawSlots(Canvas c) {
        for (int i = 0; i < GameState.SLOT_COUNT; i++) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x33000000);
            c.drawCircle(slotX[i], slotY[i] + slotR * 0.9f, slotR * 0.9f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * S);
            p.setColor(cats[i].level > 0 ? 0xFFB0BEC5 : 0x66FFFFFF);
            p.setPathEffect(dash);
            c.drawCircle(slotX[i], slotY[i], slotR, p);
            p.setPathEffect(null);
            if (cats[i].level == 0) {
                tp.setColor(0x88FFFFFF);
                tp.setTextSize(slotR * 0.9f);
                tp.setTextAlign(Paint.Align.CENTER);
                c.drawText("+", slotX[i], slotY[i] + slotR * 0.35f, tp);
                tp.setTextAlign(Paint.Align.LEFT);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void drawTop(Canvas c) {
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(14 * S);
        tp.setColor(0xFFFFFFFF);
        c.drawText("🪙 " + GameState.fmt(gs.coins), W / 2f, 24 * S, tp);
        tp.setColor(0xFFFFD54F);
        c.drawText("🌟 " + gs.goldenCones, W / 2f, 42 * S, tp);
        tp.setColor(0x99FFFFFF);
        tp.setTextSize(9 * S);
        c.drawText("Срублено деревьев: " + gs.treesFelled
                        + "  •  Боссов: " + gs.bossesBeaten
                        + "  •  Тапов: " + gs.totalTaps,
                W / 2f, 58 * S, tp);
        tp.setTextAlign(Paint.Align.LEFT);
    }

    private void drawUI(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xEE141A26);
        c.drawRect(-20, panelTop, W + 20, H + 20, p);
        p.setColor(0xFF7FD4FF);
        c.drawRect(-20, panelTop, W + 20, panelTop + 2 * S, p);

        // полоса ярости
        p.setColor(0x88000000);
        c.drawRoundRect(10 * S, rageBarY, W - 10 * S, rageBarY + 14 * S, 7 * S, 7 * S, p);
        float frac = (float) (gs.rage / 100.0);
        if (frac > 0) {
            p.setShader(rageShader);
            c.drawRoundRect(10 * S, rageBarY, 10 * S + (W - 20 * S) * frac,
                    rageBarY + 14 * S, 7 * S, 7 * S, p);
            p.setShader(null);
        }
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(9 * S);
        tp.setColor(0xFFFFFFFF);
        c.drawText(berserk > 0
                        ? "БЕРСЕРК " + String.format(Locale.US, "%.1f", berserk) + "с"
                        : "ЯРОСТЬ " + (long) gs.rage + "%",
                W / 2f, rageBarY + 10.5f * S, tp);
        tp.setTextAlign(Paint.Align.LEFT);

        btnBuy.draw(c, p, tp, S);
        btnDmg.draw(c, p, tp, S);
        btnRate.draw(c, p, tp, S);
        btnCrit.draw(c, p, tp, S);
        btnReward.draw(c, p, tp, S);
        btnRat.draw(c, p, tp, S);
        btnRage.draw(c, p, tp, S);
        btnPrestige.draw(c, p, tp, S);
    }

    private void drawBerserkGlow(Canvas c) {
        int glow = (int) (90 + 40 * Math.sin(time * 10));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(18 * S);
        p.setColor((glow << 24) | 0x00FF5722);
        c.drawRect(-9 * S, -9 * S, W + 9 * S, H + 9 * S, p);
        p.setStyle(Paint.Style.FILL);
    }

    private void refreshButtons() {
        btnBuy.label = "🐱 Кот ур." + gs.startCatLevel();
        btnBuy.cost = gs.catCost();
        btnBuy.enabled = gs.coins >= btnBuy.cost && hasEmptySlot();

        btnDmg.label = "⚔ Урон " + (gs.dmgLevel + 1);
        btnDmg.cost = gs.dmgCost();
        btnDmg.enabled = gs.coins >= btnDmg.cost;

        btnRate.label = "⚡ Скорость " + (gs.rateLevel + 1);
        btnRate.cost = gs.rateCost();
        btnRate.enabled = gs.coins >= btnRate.cost;

        btnCrit.label = "🎯 Крит " + (gs.critLevel + 1);
        btnCrit.cost = gs.critCost();
        btnCrit.enabled = gs.coins >= btnCrit.cost;

        btnReward.label = "🪙 Награда " + (gs.rewardLevel + 1);
        btnReward.cost = gs.rewardCost();
        btnReward.enabled = gs.coins >= btnReward.cost;

        btnRat.label = "🐀 Крыса ур." + (gs.ratLevel + 1);
        btnRat.cost = gs.ratCost();
        btnRat.enabled = gs.coins >= btnRat.cost;

        btnRage.label = "🔥 ЯРОСТЬ";
        btnRage.cost = -1;
        btnRage.value = berserk > 0 ? "АКТИВНА!" : (long) gs.rage + "%";
        btnRage.enabled = gs.rage >= 100 && berserk <= 0;

        btnPrestige.label = "🌟 Престиж";
        btnPrestige.cost = -1;
        btnPrestige.value = "🌟 " + gs.goldenCones;
        btnPrestige.enabled = true;
    }

    private boolean hasEmptySlot() {
        for (Cat cat : cats) if (cat.level == 0) return true;
        return false;
    }

    private void refreshPrestigeButtons() {
        prestBtns[0].label = "Стартовый уровень кота: " + gs.startCatLevel();
        prestBtns[0].cost = gs.prestCostStart();
        prestBtns[0].enabled = gs.goldenCones >= prestBtns[0].cost;

        boolean mergeMax = gs.prestigeAutoMerge >= 5;
        prestBtns[1].label = mergeMax
                ? "Авто-мердж: МАКСИМУМ"
                : "Авто-мердж каждые " + (long) gs.autoMergePeriod() + "с";
        prestBtns[1].cost = mergeMax ? -1 : gs.prestCostMerge();
        prestBtns[1].enabled = !mergeMax && gs.goldenCones >= prestBtns[1].cost;

        prestBtns[2].label = "Лазеры крысы: x" + (1 + gs.prestigeRat);
        prestBtns[2].cost = gs.prestCostRat();
        prestBtns[2].enabled = gs.goldenCones >= prestBtns[2].cost;

        prestBtns[3].label = "Весь доход: x" + (long) Math.pow(2, gs.prestigeIncome);
        prestBtns[3].cost = gs.prestCostIncome();
        prestBtns[3].enabled = gs.goldenCones >= prestBtns[3].cost;
    }

    private void drawPrestige(Canvas c) {
        refreshPrestigeButtons();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xB3000000);
        c.drawRect(0, 0, W, H, p);

        float ph = 372 * S;
        float px = 20 * S;
        float py = (H - ph) / 2f;
        float pw = W - 40 * S;
        p.setColor(0xFF232B3E);
        c.drawRoundRect(px, py, px + pw, py + ph, 14 * S, 14 * S, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * S);
        p.setColor(0xFFFFD54F);
        c.drawRoundRect(px, py, px + pw, py + ph, 14 * S, 14 * S, p);
        p.setStyle(Paint.Style.FILL);

        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(18 * S);
        tp.setColor(0xFFFFD54F);
        c.drawText("🌟 ПРЕСТИЖ", W / 2f, py + 32 * S, tp);
        tp.setTextSize(12 * S);
        tp.setColor(0xFFFFFFFF);
        c.drawText("Золотые шишки: " + gs.goldenCones, W / 2f, py + 56 * S, tp);
        tp.setTextSize(9 * S);
        tp.setColor(0xFFB0BEC5);
        c.drawText("Постоянные улучшения — не сбрасываются никогда", W / 2f, py + 72 * S, tp);

        for (GameButton b : prestBtns) b.draw(c, p, tp, S);
        btnClose.label = "✕ Закрыть";
        btnClose.cost = -1;
        btnClose.value = "";
        btnClose.enabled = true;
        btnClose.draw(c, p, tp, S);
        tp.setTextAlign(Paint.Align.LEFT);
    }

    private void drawOffline(Canvas c) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xB3000000);
        c.drawRect(0, 0, W, H, p);

        float ph = 190 * S;
        float px = 30 * S;
        float py = (H - ph) / 2f;
        float pw = W - 60 * S;
        p.setColor(0xFF232B3E);
        c.drawRoundRect(px, py, px + pw, py + ph, 14 * S, 14 * S, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * S);
        p.setColor(0xFFFFD54F);
        c.drawRoundRect(px, py, px + pw, py + ph, 14 * S, 14 * S, p);
        p.setStyle(Paint.Style.FILL);

        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(16 * S);
        tp.setColor(0xFFFFFFFF);
        c.drawText("С возвращением!", W / 2f, py + 34 * S, tp);
        long mins = offlineSeconds / 60;
        tp.setTextSize(12 * S);
        tp.setColor(0xFFB0BEC5);
        c.drawText("Вас не было " + (mins / 60) + " ч " + (mins % 60) + " мин",
                W / 2f, py + 58 * S, tp);
        tp.setTextSize(14 * S);
        tp.setColor(0xFFFFD54F);
        c.drawText("Коты заработали: +" + GameState.fmt(offlineCoins) + " 🪙",
                W / 2f, py + 88 * S, tp);

        btnCollect.label = "Забрать";
        btnCollect.cost = -1;
        btnCollect.value = "";
        btnCollect.enabled = true;
        btnCollect.draw(c, p, tp, S);
        tp.setTextAlign(Paint.Align.LEFT);
    }
}
