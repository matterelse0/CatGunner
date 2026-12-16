package android.graphics;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Шим Canvas поверх Graphics2D и BufferedImage.
 * Поддерживает ровно тот набор вызовов, который использует игра.
 */
public class Canvas {

    private final Graphics2D g;
    private final Deque<Object[]> stack = new ArrayDeque<>();

    public Canvas(BufferedImage image) {
        g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public void done() {
        g.dispose();
    }

    public int save() {
        stack.push(new Object[]{g.getTransform(), g.getComposite()});
        return stack.size();
    }

    public void restore() {
        if (stack.isEmpty()) return;
        Object[] st = stack.pop();
        g.setTransform((AffineTransform) st[0]);
        g.setComposite((Composite) st[1]);
    }

    public void translate(float dx, float dy) {
        g.translate(dx, dy);
    }

    public void rotate(float degrees, float px, float py) {
        g.rotate(Math.toRadians(degrees), px, py);
    }

    public void saveLayerAlpha(float l, float t, float r, float b, int alpha, int flags) {
        save();
        float a = Math.max(0f, Math.min(1f, alpha / 255f));
        g.setComposite(AlphaComposite.SrcOver.derive(a));
    }

    public void drawRect(float l, float t, float r, float b, Paint p) {
        shape(new Rectangle2D.Float(l, t, r - l, b - t), p, false);
    }

    public void drawRoundRect(float l, float t, float r, float b, float rx, float ry, Paint p) {
        shape(new RoundRectangle2D.Float(l, t, r - l, b - t,
                Math.max(0, rx * 2), Math.max(0, ry * 2)), p, false);
    }

    public void drawCircle(float cx, float cy, float radius, Paint p) {
        shape(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2), p, false);
    }

    public void drawOval(float l, float t, float r, float b, Paint p) {
        shape(new Ellipse2D.Float(l, t, r - l, b - t), p, false);
    }

    public void drawLine(float x0, float y0, float x1, float y1, Paint p) {
        shape(new Line2D.Float(x0, y0, x1, y1), p, true);
    }

    public void drawPath(Path path, Paint p) {
        shape(path.path, p, false);
    }

    public void drawText(String text, float x, float y, Paint p) {
        g.setPaint(paintOf(p));
        Font font = new Font(Font.SANS_SERIF,
                p.typefaceBold ? Font.BOLD : Font.PLAIN,
                Math.max(1, Math.round(p.textSize)));
        g.setFont(font);
        float w = g.getFontMetrics().stringWidth(text);
        float dx = p.align == Paint.Align.CENTER ? -w / 2f
                : p.align == Paint.Align.RIGHT ? -w : 0f;
        g.drawString(text, x + dx, y);
    }

    private void apply(Paint p) {
        g.setPaint(paintOf(p));
    }

    private java.awt.Paint paintOf(Paint p) {
        if (p.shader instanceof LinearGradient) {
            LinearGradient lg = (LinearGradient) p.shader;
            if (lg.x0 != lg.x1 || lg.y0 != lg.y1) {
                return new GradientPaint(lg.x0, lg.y0, new Color(lg.color0, true),
                        lg.x1, lg.y1, new Color(lg.color1, true));
            }
        }
        return new Color(p.color, true);
    }

    private void shape(Shape s, Paint p, boolean lineOnly) {
        apply(p);
        boolean fill = !lineOnly && p.style != Paint.Style.STROKE;
        boolean stroke = lineOnly || p.style != Paint.Style.FILL;
        if (stroke) {
            float w = Math.max(0.5f, p.strokeWidth);
            if (p.pathEffect instanceof DashPathEffect) {
                DashPathEffect d = (DashPathEffect) p.pathEffect;
                g.setStroke(new BasicStroke(w, capOf(p), BasicStroke.JOIN_MITER, 10f,
                        d.intervals, d.phase));
            } else {
                g.setStroke(new BasicStroke(w, capOf(p), BasicStroke.JOIN_MITER));
            }
            g.draw(s);
        }
        if (fill) {
            g.fill(s);
        }
    }

    private int capOf(Paint p) {
        switch (p.cap) {
            case ROUND:
                return BasicStroke.CAP_ROUND;
            case SQUARE:
                return BasicStroke.CAP_SQUARE;
            default:
                return BasicStroke.CAP_BUTT;
        }
    }
}
