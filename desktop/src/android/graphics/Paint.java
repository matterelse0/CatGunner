package android.graphics;

/** Шим Paint поверх java.awt для десктоп-порта. */
public class Paint {

    public static final int ANTI_ALIAS_FLAG = 1;

    public enum Style { FILL, STROKE, FILL_AND_STROKE }
    public enum Align { LEFT, CENTER, RIGHT }
    public enum Cap { BUTT, ROUND, SQUARE }

    public Style style = Style.FILL;
    public int color = 0xFF000000;
    public float strokeWidth = 1f;
    public Cap cap = Cap.BUTT;
    public Align align = Align.LEFT;
    public float textSize = 12f;
    public boolean typefaceBold = false;
    public Shader shader;
    public PathEffect pathEffect;

    public Paint() {
    }

    public Paint(int flags) {
    }

    public void setStyle(Style s) {
        style = s;
    }

    public void setColor(int c) {
        color = c;
    }

    public void setStrokeWidth(float w) {
        strokeWidth = w;
    }

    public void setStrokeCap(Cap c) {
        cap = c;
    }

    public void setTextSize(float s) {
        textSize = s;
    }

    public void setTextAlign(Align a) {
        align = a;
    }

    public void setTypeface(Typeface t) {
        typefaceBold = t != null && t.bold;
    }

    public void setPathEffect(PathEffect e) {
        pathEffect = e;
    }

    public void setShader(Shader s) {
        shader = s;
    }
}
