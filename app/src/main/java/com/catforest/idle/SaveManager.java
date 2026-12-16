package com.catforest.idle;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Автосохранение в SharedPreferences. Время хранится в секундах,
 * чтобы по разнице с System.currentTimeMillis()/1000 посчитать офлайн-доход.
 */
public class SaveManager {

    private static final String PREF = "catforest_save";
    private static final String KEY = "state";

    private final SharedPreferences prefs;

    public SaveManager(Context c) {
        prefs = c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public void save(GameState s, long nowSeconds) {
        try {
            JSONObject o = new JSONObject();
            o.put("coins", s.coins);
            o.put("cones", s.goldenCones);
            o.put("treeLevel", s.treeLevel);
            JSONArray arr = new JSONArray();
            for (int i = 0; i < GameState.SLOT_COUNT; i++) arr.put(s.cats[i]);
            o.put("cats", arr);
            o.put("catsBought", s.catsBought);
            o.put("dmg", s.dmgLevel);
            o.put("rate", s.rateLevel);
            o.put("crit", s.critLevel);
            o.put("reward", s.rewardLevel);
            o.put("rat", s.ratLevel);
            o.put("pStart", s.prestigeStartLevel);
            o.put("pMerge", s.prestigeAutoMerge);
            o.put("pRat", s.prestigeRat);
            o.put("pIncome", s.prestigeIncome);
            o.put("taps", s.totalTaps);
            o.put("felled", s.treesFelled);
            o.put("bosses", s.bossesBeaten);
            o.put("savedAt", nowSeconds);
            prefs.edit().putString(KEY, o.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    /** Возвращает время сохранения (в секундах) или 0, если сохранения нет. */
    public long load(GameState s) {
        try {
            String raw = prefs.getString(KEY, null);
            if (raw == null) return 0;
            JSONObject o = new JSONObject(raw);
            s.coins = o.optDouble("coins", 60);
            s.goldenCones = o.optLong("cones", 0);
            s.treeLevel = Math.max(1, o.optInt("treeLevel", 1));
            JSONArray arr = o.optJSONArray("cats");
            if (arr != null) {
                for (int i = 0; i < GameState.SLOT_COUNT; i++) s.cats[i] = arr.optInt(i, 0);
            }
            s.catsBought = o.optInt("catsBought", 0);
            s.dmgLevel = o.optInt("dmg", 0);
            s.rateLevel = o.optInt("rate", 0);
            s.critLevel = o.optInt("crit", 0);
            s.rewardLevel = o.optInt("reward", 0);
            s.ratLevel = o.optInt("rat", 0);
            s.prestigeStartLevel = o.optInt("pStart", 0);
            s.prestigeAutoMerge = o.optInt("pMerge", 0);
            s.prestigeRat = o.optInt("pRat", 0);
            s.prestigeIncome = o.optInt("pIncome", 0);
            s.totalTaps = o.optLong("taps", 0);
            s.treesFelled = o.optLong("felled", 0);
            s.bossesBeaten = o.optLong("bosses", 0);
            return o.optLong("savedAt", 0);
        } catch (Exception e) {
            return 0;
        }
    }

    public void clear() {
        prefs.edit().remove(KEY).apply();
    }
}
