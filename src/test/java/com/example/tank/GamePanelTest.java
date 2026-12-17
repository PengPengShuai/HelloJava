package com.example.tank;

import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GamePanelTest {
    @Test
    void everyGameStateCanBeRenderedWithoutExceptions() {
        GameWorld world = new GameWorld(new Random(5));
        GamePanel panel = new GamePanel(world, false);
        panel.setSize(GamePanel.PANEL_WIDTH, GamePanel.PANEL_HEIGHT);

        BufferedImage image = new BufferedImage(GamePanel.PANEL_WIDTH,
            GamePanel.PANEL_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        int baseline = -1;
        for (GameState state : GameState.values()) {
            world.state = state;
            world.gameOverReason = state == GameState.GAME_OVER ? "基地被摧毁" : "";
            Graphics2D graphics = image.createGraphics();
            try {
                panel.paint(graphics);
            } finally {
                graphics.dispose();
            }
            int checksum = pixelChecksum(image);
            assertNotEquals(0, checksum);
            if (baseline < 0) {
                baseline = checksum;
            } else {
                assertTrue(checksum != 0 && baseline != 0);
            }
        }
    }

    private static int pixelChecksum(BufferedImage image) {
        int hash = 1;
        for (int y = 0; y < image.getHeight(); y += 11) {
            for (int x = 0; x < image.getWidth(); x += 11) {
                hash = 31 * hash + image.getRGB(x, y);
            }
        }
        return hash;
    }
}
