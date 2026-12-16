package android.view;

import android.content.Context;
import android.content.Resources;
import android.graphics.Canvas;

import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Panel;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Шим SurfaceView: AWT-панель с back-buffer.
 * Мышь транслируется в MotionEvent -> onTouchEvent, как тач на телефоне.
 */
public class SurfaceView extends Panel {

    private final SurfaceHolderImpl holder = new SurfaceHolderImpl();
    private final List<SurfaceHolder.Callback> callbacks = new ArrayList<>();
    private final Context context;
    private BufferedImage backBuffer;

    public SurfaceView(Context context) {
        this.context = context;
        setFocusable(true);
        setBackground(new java.awt.Color(0x141A26));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                touch(MotionEvent.obtain(MotionEvent.ACTION_DOWN, e.getX(), e.getY()));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                touch(MotionEvent.obtain(MotionEvent.ACTION_UP, e.getX(), e.getY()));
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                touch(MotionEvent.obtain(MotionEvent.ACTION_MOVE, e.getX(), e.getY()));
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int w = Math.max(1, getWidth());
                int h = Math.max(1, getHeight());
                for (SurfaceHolder.Callback cb : callbacks) {
                    cb.surfaceChanged(holder, 0, w, h);
                }
            }
        });
    }

    private void touch(MotionEvent event) {
        SwingUtilities.invokeLater(() -> onTouchEvent(event));
    }

    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    public SurfaceHolder getHolder() {
        return holder;
    }

    public Resources getResources() {
        return context.getResources();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(405, 780);
    }

    @Override
    public void paint(Graphics g) {
        if (backBuffer != null) {
            g.drawImage(backBuffer, 0, 0, null);
        }
        Toolkit.getDefaultToolkit().sync();
    }

    @Override
    public void update(Graphics g) {
        paint(g);
    }

    private final class SurfaceHolderImpl implements SurfaceHolder {

        @Override
        public void addCallback(SurfaceHolder.Callback cb) {
            callbacks.add(cb);
        }

        @Override
        public Canvas lockCanvas() {
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            if (backBuffer == null || backBuffer.getWidth() != w || backBuffer.getHeight() != h) {
                BufferedImage old = backBuffer;
                backBuffer = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                if (old != null) {
                    Graphics g = backBuffer.getGraphics();
                    g.drawImage(old, 0, 0, null);
                    g.dispose();
                }
            }
            return new Canvas(backBuffer);
        }

        @Override
        public void unlockCanvasAndPost(Canvas canvas) {
            if (canvas != null) canvas.done();
            repaint();
        }

        void notifyCreated() {
            for (SurfaceHolder.Callback cb : callbacks) {
                cb.surfaceCreated(this);
            }
        }

        void notifyDestroyed() {
            for (SurfaceHolder.Callback cb : callbacks) {
                cb.surfaceDestroyed(this);
            }
        }
    }
}
