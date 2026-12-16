package android.view;

import android.graphics.Canvas;

/** Шим SurfaceHolder c Callback-интерфейсом как в Android SDK. */
public interface SurfaceHolder {

    void addCallback(Callback cb);

    Canvas lockCanvas();

    void unlockCanvasAndPost(Canvas canvas);

    interface Callback {
        void surfaceCreated(SurfaceHolder holder);

        void surfaceChanged(SurfaceHolder holder, int format, int width, int height);

        void surfaceDestroyed(SurfaceHolder holder);
    }
}
