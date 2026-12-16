package android.graphics;

import java.awt.geom.Path2D;

/** Шим Path поверх Path2D. */
public class Path {

    public final Path2D.Float path = new Path2D.Float();

    public void reset() {
        path.reset();
    }

    public void moveTo(float x, float y) {
        path.moveTo(x, y);
    }

    public void lineTo(float x, float y) {
        path.lineTo(x, y);
    }

    public void close() {
        path.closePath();
    }
}
