package com.example.tank;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * 坦克大战启动入口。
 *
 * 运行方式：
 *   mvn compile
 *   java -cp target/classes com.example.tank.TankGame
 */
public final class TankGame {
    private TankGame() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(TankGame::createAndShow);
    }

    private static void createAndShow() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 使用 Swing 默认外观仍然可以正常运行。
        }

        JFrame frame = new JFrame("坦克大战 · Java 21");
        GamePanel panel = new GamePanel();
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setResizable(false);
        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                panel.timer.stop();
            }
        });
        frame.setVisible(true);
        panel.requestFocusInWindow();
    }
}
