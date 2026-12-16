package com.catforest.desktop;

import android.content.Context;
import android.util.DisplayMetrics;
import com.catforest.idle.GameView;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Десктоп-запуск игры: то же самое GameView из Android-проекта,
 * но в JFrame с мышью вместо тача. Прогресс хранится в ~/.catforest_desktop/.
 */
public class DesktopLauncher {

    private static final int WIDTH = 405;
    private static final int HEIGHT = 780;

    public static void main(String[] args) {
        System.setProperty("sun.java2d.d3d", "false");
        SwingUtilities.invokeLater(DesktopLauncher::createAndShow);
    }

    private static void createAndShow() {
        Context context = new Context();
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        dm.widthPixels = WIDTH;
        dm.heightPixels = HEIGHT;

        final GameView gameView = new GameView(context);
        gameView.setPreferredSize(new Dimension(WIDTH, HEIGHT));

        JFrame frame = new JFrame("Cat Forest: Idle Gunner — desktop");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                gameView.pause();
                System.exit(0);
            }
        });
        frame.add(gameView);
        frame.setResizable(false);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        gameView.surfaceCreated(gameView.getHolder());
        gameView.surfaceChanged(gameView.getHolder(), 0, WIDTH, HEIGHT);
        gameView.resume();
    }
}
