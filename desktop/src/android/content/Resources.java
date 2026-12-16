package android.content;

import android.util.DisplayMetrics;

/** Ресурсы контекста; на десктопе нужны только метрики экрана. */
public class Resources {

    private final DisplayMetrics displayMetrics = new DisplayMetrics();

    public DisplayMetrics getDisplayMetrics() {
        return displayMetrics;
    }
}
