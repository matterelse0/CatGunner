package com.catforest.idle;

import java.util.Locale;
import java.util.Random;

/**
 * Все состояние прогресса игры и все формулы экономики в одном месте.
 * Коты хранятся как массив уровней по 8 слотам (0 = пустой слот).
 */
public class GameState {

    public static final int SLOT_COUNT = 8;
    public static final int MAX_CAT_LEVEL = 12;

    public static final String[] WEAPONS = {
            "Рогатка", "Пистолет", "Автомат", "Дробовик", "Ракетница",
            "Плазмоган", "Лазер", "Пулемёт", "Огнемёт", "Тесла",
            "Аннигилятор", "Квант"
    };

    public final Random rnd = new Random();

    public double coins = 60;
    public long goldenCones = 0;
    public int treeLevel = 1;
    public int[] cats = new int[SLOT_COUNT];
    public int catsBought = 0;

    public int dmgLevel;
    public int rateLevel;
    public int critLevel;
    public int rewardLevel;
    public int ratLevel;

    public int prestigeStartLevel;
    public int prestigeAutoMerge;
    public int prestigeRat;
    public int prestigeIncome;

    public double rage = 0;
    public long totalTaps;
    public long treesFelled;
    public long bossesBeaten;

    // ---------- коты ----------

    public double dmgMult() {
        return Math.pow(1.5, dmgLevel);
    }

    public double catDamage(int lvl) {
        return 3.0 * Math.pow(2.1, lvl - 1) * dmgMult();
    }

    public double rateMult() {
        return Math.pow(0.93, rateLevel);
    }

    public double catFireInterval(int lvl) {
        return Math.max(0.12, 1.25 * Math.pow(0.88, lvl - 1) * rateMult());
    }

    public int pellets(int lvl) {
        return (lvl == 4 || lvl == 8 || lvl == 12) ? 3 : 1;
    }

    public double critChance() {
        return Math.min(0.6, 0.05 + 0.03 * critLevel);
    }

    public double critMult() {
        return 2.0 + 0.3 * critLevel;
    }

    public int startCatLevel() {
        return 1 + prestigeStartLevel;
    }

    public double catCost() {
        return 25 * Math.pow(1.7, catsBought);
    }

    // ---------- дерево ----------

    public boolean isBossLevel(int level) {
        return level % 5 == 0;
    }

    public double treeMaxHp(int level) {
        return 60 * Math.pow(1.72, level - 1) * (isBossLevel(level) ? 8 : 1);
    }

    public double rewardMult() {
        return 1 + 0.4 * rewardLevel;
    }

    public double incomeMult() {
        return Math.pow(2, prestigeIncome);
    }

    public double treeReward(int level) {
        return 15 * Math.pow(1.7, level - 1) * rewardMult() * incomeMult();
    }

    public double tapDamage() {
        return 10 * Math.pow(1.7, treeLevel - 1) * (1 + 0.5 * dmgLevel);
    }

    // ---------- апгрейды ----------

    public double dmgCost() {
        return 60 * Math.pow(1.5, dmgLevel) * Math.pow(1.6, treeLevel - 1);
    }

    public double rateCost() {
        return 80 * Math.pow(1.5, rateLevel) * Math.pow(1.6, treeLevel - 1);
    }

    public double critCost() {
        return 120 * Math.pow(1.6, critLevel) * Math.pow(1.6, treeLevel - 1);
    }

    public double rewardCost() {
        return 100 * Math.pow(1.55, rewardLevel) * Math.pow(1.6, treeLevel - 1);
    }

    public double ratCost() {
        return 150 * Math.pow(2.0, ratLevel) * Math.pow(1.6, treeLevel - 1);
    }

    // ---------- крыса ----------

    public double ratDps() {
        return 10 * Math.pow(2.0, ratLevel) * Math.pow(1.7, treeLevel - 1) * (1 + prestigeRat);
    }

    // ---------- престиж ----------

    public double prestCostStart() {
        return 4 * Math.pow(2.0, prestigeStartLevel);
    }

    public double prestCostMerge() {
        return 8 * Math.pow(2.2, prestigeAutoMerge);
    }

    public double prestCostRat() {
        return 6 * Math.pow(2.0, prestigeRat);
    }

    public double prestCostIncome() {
        return 10 * Math.pow(2.5, prestigeIncome);
    }

    public double autoMergePeriod() {
        return 14 - 2 * prestigeAutoMerge;
    }

    // ---------- прочее ----------

    public void addRage(double v) {
        rage = Math.min(100, rage + v);
    }

    /**
     * Оценка дохода в секунду (по текущему дереву) — для расчёта офлайн-дохода.
     */
    public double estimateIncomePerSec() {
        double dps = 0;
        for (int i = 0; i < SLOT_COUNT; i++) {
            int lvl = cats[i];
            if (lvl <= 0) continue;
            double base = catDamage(lvl) * pellets(lvl) / catFireInterval(lvl);
            dps += base * (1 + critChance() * (critMult() - 1));
        }
        dps += ratDps() * 0.7;
        double hp = treeMaxHp(treeLevel);
        if (hp <= 0) return 0;
        return dps / hp * treeReward(treeLevel) * 0.8;
    }

    public static String fmt(double v) {
        if (v < 1000) return String.valueOf((long) v);
        double[] div = {1e3, 1e6, 1e9, 1e12, 1e15};
        String[] suf = {"K", "M", "B", "T", "Q"};
        for (int i = 0; i < div.length; i++) {
            if (v < div[i] * 1000 || i == div.length - 1) {
                double n = v / div[i];
                String body = n < 10
                        ? String.format(Locale.US, "%.1f", n)
                        : String.valueOf((long) n);
                return body + suf[i];
            }
        }
        return String.valueOf((long) v);
    }
}
