package com.example.tank;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.util.LinkedHashSet;
import java.util.Random;
import java.util.Set;

/**
 * 坦克大战的 Swing 画布：负责绘制、键盘输入和定时刷新。
 */
public final class GamePanel extends JPanel {
    static final int PANEL_WIDTH = 920;
    static final int PANEL_HEIGHT = 680;
    static final int FIELD_X = 24;
    static final int FIELD_Y = 40;
    static final int HUD_X = 656;
    static final int HUD_Y = 40;
    static final int HUD_WIDTH = 240;
    static final int HUD_HEIGHT = 600;

    private static final Color BG_TOP = new Color(7, 13, 26);
    private static final Color BG_BOTTOM = new Color(15, 23, 42);
    private static final Color FIELD_BG = new Color(10, 19, 32);
    private static final Color CARD_BG = new Color(15, 25, 43, 235);
    private static final Color CARD_BORDER = new Color(51, 70, 96);
    private static final Color TEXT = new Color(241, 245, 249);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);
    private static final Color ACCENT_CYAN = new Color(56, 189, 248);
    private static final Color ACCENT_GOLD = new Color(250, 204, 21);
    private static final Color ACCENT_RED = new Color(248, 113, 113);
    private static final Color ACCENT_GREEN = new Color(74, 222, 128);
    private static final Color KEY_BG = new Color(30, 41, 59);
    private static final Color KEY_BORDER = new Color(71, 85, 105);

    private static final Font FONT_UI = new Font("Microsoft YaHei UI", Font.PLAIN, 14);
    private static final Font FONT_UI_BOLD = new Font("Microsoft YaHei UI", Font.BOLD, 14);
    private static final Font FONT_TITLE = new Font("Microsoft YaHei UI", Font.BOLD, 36);
    private static final Font FONT_OVERLAY_TITLE = new Font("Microsoft YaHei UI", Font.BOLD, 46);
    private static final Font FONT_OVERLAY_SUB = new Font("Microsoft YaHei UI", Font.PLAIN, 19);
    private static final Font FONT_OVERLAY_HINT = new Font("Microsoft YaHei UI", Font.BOLD, 17);
    private static final Font FONT_MONO = new Font("Consolas", Font.BOLD, 26);
    private static final Font FONT_MONO_SMALL = new Font("Consolas", Font.BOLD, 10);
    private static final Font FONT_LABEL = new Font("Microsoft YaHei UI", Font.PLAIN, 14);
    private static final Font FONT_SMALL = new Font("Microsoft YaHei UI", Font.BOLD, 12);
    private static final Font FONT_KEY = new Font("Consolas", Font.BOLD, 12);
    private static final Font FONT_DESC = new Font("Microsoft YaHei UI", Font.PLAIN, 13);

    private static final int[] KEY_BINDINGS = {
        KeyEvent.VK_UP, KeyEvent.VK_W,
        KeyEvent.VK_RIGHT, KeyEvent.VK_D,
        KeyEvent.VK_DOWN, KeyEvent.VK_S,
        KeyEvent.VK_LEFT, KeyEvent.VK_A
    };

    final GameWorld world;
    final Timer timer;
    private final Set<Integer> pressedKeys = new LinkedHashSet<>();

    public GamePanel() {
        this(new GameWorld(new Random()), true);
    }

    GamePanel(GameWorld world, boolean startTimer) {
        this.world = world;
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setBackground(BG_TOP);
        setDoubleBuffered(true);
        setFocusable(true);
        installKeyBindings();
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                clearInputs();
            }
        });
        timer = new Timer(16, e -> {
            world.update();
            repaint();
        });
        timer.setCoalesce(true);
        if (startTimer) {
            timer.start();
        }
    }

    private void installKeyBindings() {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        for (int keyCode : KEY_BINDINGS) {
            bind(inputMap, actionMap, KeyStroke.getKeyStroke(keyCode, 0, false), () -> {
                pressedKeys.remove(keyCode);
                pressedKeys.add(keyCode);
                world.setPlayerDirection(currentDirection());
            });
            bind(inputMap, actionMap, KeyStroke.getKeyStroke(keyCode, 0, true), () -> {
                pressedKeys.remove(keyCode);
                world.setPlayerDirection(currentDirection());
            });
        }

        bind(inputMap, actionMap, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, false), () -> {
            if (world.getState() == GameState.PLAYING) {
                world.setPlayerFiring(true);
            } else {
                world.primaryAction();
            }
        });
        bind(inputMap, actionMap, KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, true), () -> {
            world.setPlayerFiring(false);
        });
        bind(inputMap, actionMap, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0, false),
            world::primaryAction);
        bind(inputMap, actionMap, KeyStroke.getKeyStroke(KeyEvent.VK_P, 0, false),
            world::togglePause);
        bind(inputMap, actionMap, KeyStroke.getKeyStroke(KeyEvent.VK_R, 0, false), () -> {
            world.restart();
            clearInputs();
        });
    }

    private static void bind(InputMap inputMap, ActionMap actionMap, KeyStroke stroke,
                             Runnable action) {
        inputMap.put(stroke, stroke.toString());
        actionMap.put(stroke.toString(), new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private static Direction directionForKey(int keyCode) {
        return switch (keyCode) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> Direction.UP;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> Direction.RIGHT;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> Direction.DOWN;
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> Direction.LEFT;
            default -> null;
        };
    }

    private Direction currentDirection() {
        Direction direction = null;
        for (int keyCode : pressedKeys) {
            Direction candidate = directionForKey(keyCode);
            if (candidate != null) {
                direction = candidate;
            }
        }
        return direction;
    }

    private void clearInputs() {
        pressedKeys.clear();
        world.setPlayerDirection(null);
        world.setPlayerFiring(false);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            g.setPaint(new GradientPaint(0, 0, BG_TOP, 0, PANEL_HEIGHT, BG_BOTTOM));
            g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
            drawBackdrop(g);
            drawField(g);
            drawHud(g);
            drawOverlay(g);
        } finally {
            g.dispose();
        }
    }

    private void drawBackdrop(Graphics2D g) {
        g.setColor(new Color(56, 189, 248, 10));
        for (int x = 0; x <= PANEL_WIDTH; x += 32) {
            g.fillRect(x, 0, 1, PANEL_HEIGHT);
        }
        for (int y = 0; y <= PANEL_HEIGHT; y += 32) {
            g.fillRect(0, y, PANEL_WIDTH, 1);
        }
        g.setColor(new Color(56, 189, 248, 35));
        g.setFont(FONT_MONO_SMALL);
        g.drawString("JAVA 21 / SWING ARCADE", FIELD_X + 2, 24);
        g.drawString("FIELD 15 x 15  //  60 FPS", FIELD_X + GameWorld.FIELD_WIDTH - 208, 24);
    }

    private void drawField(Graphics2D g) {
        Graphics2D f = (Graphics2D) g.create();
        try {
            f.clipRect(FIELD_X, FIELD_Y, GameWorld.FIELD_WIDTH, GameWorld.FIELD_HEIGHT);
            f.setColor(FIELD_BG);
            f.fillRect(FIELD_X, FIELD_Y, GameWorld.FIELD_WIDTH, GameWorld.FIELD_HEIGHT);

            f.setColor(new Color(255, 255, 255, 8));
            for (int col = 1; col < GameWorld.COLS; col++) {
                int x = FIELD_X + col * GameWorld.TILE_SIZE;
                f.fillRect(x, FIELD_Y, 1, GameWorld.FIELD_HEIGHT);
            }
            for (int row = 1; row < GameWorld.ROWS; row++) {
                int y = FIELD_Y + row * GameWorld.TILE_SIZE;
                f.fillRect(FIELD_X, y, GameWorld.FIELD_WIDTH, 1);
            }

            drawTerrain(f);

            for (Tank enemy : world.enemies) {
                if (enemy.alive) {
                    drawTank(f, enemy);
                }
            }
            if (world.player != null && world.player.alive) {
                drawTank(f, world.player);
            }
            drawBullets(f);
            drawExplosions(f);
        } finally {
            f.dispose();
        }

        g.setColor(new Color(56, 189, 248, 80));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(FIELD_X - 4, FIELD_Y - 4,
            GameWorld.FIELD_WIDTH + 8, GameWorld.FIELD_HEIGHT + 8, 10, 10);
        g.setColor(new Color(226, 232, 240, 180));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(FIELD_X - 1, FIELD_Y - 1,
            GameWorld.FIELD_WIDTH + 2, GameWorld.FIELD_HEIGHT + 2, 4, 4);
    }

    private void drawTerrain(Graphics2D g) {
        for (int row = 0; row < GameWorld.ROWS; row++) {
            for (int col = 0; col < GameWorld.COLS; col++) {
                Terrain terrain = world.tiles[row][col];
                if (terrain == Terrain.EMPTY) {
                    continue;
                }
                int x = FIELD_X + col * GameWorld.TILE_SIZE;
                int y = FIELD_Y + row * GameWorld.TILE_SIZE;
                switch (terrain) {
                    case BRICK -> drawBrick(g, x, y);
                    case STEEL -> drawSteel(g, x, y);
                    case BASE -> drawBase(g, x, y);
                    default -> {
                        // EMPTY 已在上方跳过。
                    }
                }
            }
        }
    }

    private static void drawBrick(Graphics2D g, int x, int y) {
        g.setColor(new Color(58, 30, 26));
        g.fillRoundRect(x + 1, y + 1, 38, 38, 4, 4);
        Color brickA = new Color(180, 83, 55);
        Color brickB = new Color(203, 104, 69);
        Color highlight = new Color(238, 158, 120);
        for (int row = 0; row < 4; row++) {
            int brickY = y + 2 + row * 9;
            for (int col = 0; col < 2; col++) {
                int brickX = x + 2 + col * 19;
                g.setColor((row + col) % 2 == 0 ? brickA : brickB);
                g.fillRoundRect(brickX, brickY, 17, 7, 2, 2);
                g.setColor(highlight);
                g.drawLine(brickX + 1, brickY + 1, brickX + 15, brickY + 1);
            }
        }
    }

    private static void drawSteel(Graphics2D g, int x, int y) {
        g.setPaint(new GradientPaint(x + 2, y + 2, new Color(226, 232, 240),
            x + 38, y + 38, new Color(100, 116, 139)));
        g.fillRoundRect(x + 1, y + 1, 38, 38, 5, 5);
        g.setColor(new Color(71, 85, 105));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(x + 3, y + 3, 34, 34, 4, 4);
        g.setColor(new Color(248, 250, 252, 190));
        g.drawLine(x + 6, y + 7, x + 32, y + 7);
        g.drawLine(x + 7, y + 8, x + 7, y + 32);
        g.setColor(new Color(51, 65, 85));
        g.drawLine(x + 8, y + 33, x + 33, y + 33);
        g.drawLine(x + 33, y + 8, x + 33, y + 32);
        g.setColor(new Color(148, 163, 184));
        g.fillRoundRect(x + 14, y + 14, 12, 12, 3, 3);
        g.setColor(new Color(226, 232, 240, 180));
        g.fillRoundRect(x + 16, y + 16, 8, 3, 2, 2);
    }

    private void drawBase(Graphics2D g, int x, int y) {
        if (world.baseAlive) {
            g.setColor(new Color(68, 47, 23));
            g.fillRoundRect(x + 2, y + 2, 36, 36, 8, 8);
            g.setColor(ACCENT_GOLD);
            g.setStroke(new BasicStroke(2.2f));
            g.drawRoundRect(x + 3, y + 3, 34, 34, 8, 8);
            g.setColor(new Color(254, 240, 138));
            g.fillPolygon(star(x + 20, y + 20, 14.0, 6.2));
            g.setColor(new Color(245, 158, 11));
            g.setStroke(new BasicStroke(1f));
            g.drawPolygon(star(x + 20, y + 20, 14.0, 6.2));
        } else {
            g.setColor(new Color(33, 41, 55));
            g.fillRoundRect(x + 2, y + 2, 36, 36, 8, 8);
            g.setColor(new Color(127, 29, 29));
            g.setStroke(new BasicStroke(4f));
            g.drawLine(x + 10, y + 10, x + 30, y + 30);
            g.drawLine(x + 30, y + 10, x + 10, y + 30);
            g.setColor(new Color(248, 113, 113));
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(x + 3, y + 3, 34, 34, 8, 8);
        }
    }

    private static Polygon star(double centerX, double centerY, double outer, double inner) {
        int[] xs = new int[10];
        int[] ys = new int[10];
        for (int i = 0; i < 10; i++) {
            double radius = i % 2 == 0 ? outer : inner;
            double angle = -Math.PI / 2.0 + i * Math.PI / 5.0;
            xs[i] = (int) Math.round(centerX + Math.cos(angle) * radius);
            ys[i] = (int) Math.round(centerY + Math.sin(angle) * radius);
        }
        return new Polygon(xs, ys, 10);
    }

    private void drawTank(Graphics2D g, Tank tank) {
        Palette palette = paletteFor(tank);
        Color body = tank.hitFlash > 0 ? Color.WHITE : palette.body;
        Color bright = tank.hitFlash > 0 ? Color.WHITE : palette.bright;
        Color dark = palette.dark;

        // 阴影不随炮塔旋转。
        g.setColor(new Color(0, 0, 0, 75));
        g.fillOval(FIELD_X + (int) Math.round(tank.x) + 3,
            FIELD_Y + (int) Math.round(tank.y) + 5, Tank.SIZE - 6, Tank.SIZE - 5);

        Graphics2D t = (Graphics2D) g.create();
        try {
            t.translate(FIELD_X + tank.centerX(), FIELD_Y + tank.centerY());
            t.rotate(Math.toRadians(tank.direction.ordinal() * 90.0));
            if (tank.player && tank.shieldTicks > 0 && (world.ticks / 4) % 2 == 0) {
                t.setComposite(AlphaComposite.SrcOver.derive(0.64f));
            }

            // 左右履带和履带纹。
            t.setColor(dark);
            t.fillRoundRect(-16, -15, 7, 30, 4, 4);
            t.fillRoundRect(9, -15, 7, 30, 4, 4);
            t.setColor(alpha(bright, 105));
            for (int ty = -12; ty <= 10; ty += 5) {
                t.fillRect(-15, ty, 5, 1);
                t.fillRect(10, ty, 5, 1);
            }

            // 炮管、车体、炮塔。
            t.setColor(dark);
            t.fillRoundRect(-3, -20, 6, 18, 2, 2);
            t.setColor(bright);
            t.fillRoundRect(-1, -19, 2, 15, 1, 1);

            t.setColor(dark);
            t.fillRoundRect(-11, -14, 22, 28, 6, 6);
            t.setColor(body);
            t.fillRoundRect(-9, -13, 18, 26, 4, 4);
            t.setColor(bright);
            t.fillRoundRect(-7, -11, 14, 3, 2, 2);

            t.setColor(dark);
            t.fillOval(-8, -10, 16, 16);
            t.setColor(body);
            t.fillOval(-6, -8, 12, 12);
            t.setColor(bright);
            t.fillOval(-3, -6, 5, 5);
        } finally {
            t.dispose();
        }

        double screenCenterX = FIELD_X + tank.centerX();
        double screenCenterY = FIELD_Y + tank.centerY();

        if (tank.shieldTicks > 0) {
            double pulse = Math.sin(world.ticks * 0.28) * 1.8;
            int radius = (int) Math.round(19.5 + pulse);
            g.setColor(new Color(103, 232, 249, 175));
            g.setStroke(new BasicStroke(1.8f));
            g.drawOval((int) Math.round(screenCenterX) - radius,
                (int) Math.round(screenCenterY) - radius, radius * 2, radius * 2);
        }

        if (!tank.player && tank.kind == EnemyKind.ARMOR) {
            int startX = FIELD_X + (int) Math.round(tank.x) + 4;
            int pipY = FIELD_Y + (int) Math.round(tank.y) - 6;
            for (int i = 0; i < tank.maxHealth; i++) {
                g.setColor(i < tank.health ? ACCENT_GREEN : new Color(51, 65, 85));
                g.fillRoundRect(startX + i * 9, pipY, 7, 3, 2, 2);
            }
        }
    }

    private static Palette paletteFor(Tank tank) {
        if (tank.player) {
            return new Palette(new Color(245, 158, 11), new Color(254, 240, 138),
                new Color(120, 53, 15));
        }
        return switch (tank.kind) {
            case BASIC -> new Palette(new Color(239, 68, 68), new Color(252, 165, 165),
                new Color(127, 29, 29));
            case FAST -> new Palette(new Color(56, 189, 248), new Color(186, 230, 253),
                new Color(7, 89, 133));
            case POWER -> new Palette(new Color(192, 132, 252), new Color(243, 232, 255),
                new Color(88, 28, 135));
            case ARMOR -> new Palette(new Color(74, 222, 128), new Color(220, 252, 231),
                new Color(22, 101, 52));
        };
    }

    private void drawBullets(Graphics2D g) {
        for (Bullet bullet : world.bullets) {
            if (bullet.removed) {
                continue;
            }
            int x = FIELD_X + (int) Math.round(bullet.x);
            int y = FIELD_Y + (int) Math.round(bullet.y);
            if (bullet.fromPlayer) {
                g.setColor(new Color(253, 224, 71, 55));
                g.fillOval(x - 10, y - 10, 20, 20);
                g.setColor(new Color(250, 204, 21));
                g.fillOval(x - 5, y - 5, 10, 10);
                g.setColor(new Color(255, 251, 235));
                g.fillOval(x - 2, y - 2, 4, 4);
            } else {
                g.setColor(new Color(248, 113, 113, 60));
                g.fillOval(x - 9, y - 9, 18, 18);
                g.setColor(new Color(251, 146, 60));
                g.fillOval(x - 5, y - 5, 10, 10);
                g.setColor(new Color(255, 241, 242));
                g.fillOval(x - 2, y - 2, 4, 4);
            }
        }
    }

    private void drawExplosions(Graphics2D g) {
        for (Explosion explosion : world.explosions) {
            double p = explosion.progress();
            double radius = explosion.size * (0.25 + 0.75 * p);
            int alpha = (int) Math.round(230 * (1.0 - p));
            if (alpha <= 0) {
                continue;
            }
            int x = FIELD_X + (int) Math.round(explosion.x);
            int y = FIELD_Y + (int) Math.round(explosion.y);
            int r = (int) Math.round(radius);

            g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha / 255f * 0.42f)));
            g.setColor(p < 0.45 ? new Color(251, 146, 60) : new Color(239, 68, 68));
            g.fillOval(x - r, y - r, r * 2, r * 2);
            g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, alpha / 255f * 0.85f)));
            g.setColor(p < 0.55 ? new Color(253, 224, 71) : new Color(251, 146, 60));
            g.fillOval(x - r * 2 / 3, y - r * 2 / 3, r * 4 / 3, r * 4 / 3);
            g.setColor(new Color(255, 251, 235, Math.min(255, alpha)));
            int core = Math.max(2, r / 4);
            g.fillOval(x - core, y - core, core * 2, core * 2);
            g.setColor(new Color(254, 240, 138, Math.min(255, alpha)));
            g.setStroke(new BasicStroke(1.4f));
            int ring = (int) Math.round(r * 1.15);
            g.drawOval(x - ring, y - ring, ring * 2, ring * 2);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    private void drawHud(Graphics2D g) {
        g.setColor(CARD_BG);
        g.fillRoundRect(HUD_X, HUD_Y, HUD_WIDTH, HUD_HEIGHT, 18, 18);
        g.setColor(CARD_BORDER);
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(HUD_X, HUD_Y, HUD_WIDTH, HUD_HEIGHT, 18, 18);

        g.setColor(ACCENT_CYAN);
        g.setFont(FONT_MONO_SMALL);
        g.drawString("JAVA 21 · ARCADE", HUD_X + 18, HUD_Y + 26);
        g.setColor(TEXT);
        g.setFont(FONT_TITLE);
        g.drawString("坦克大战", HUD_X + 16, HUD_Y + 69);
        g.setColor(TEXT_MUTED);
        g.setFont(FONT_SMALL);
        g.drawString("TANK BATTLE", HUD_X + 19, HUD_Y + 92);

        int cardX = HUD_X + 12;
        int cardW = HUD_WIDTH - 24;
        int y = HUD_Y + 116;
        drawStatCard(g, cardX, y, cardW, "关卡", "STAGE", world.getLevel() + " / " + GameWorld.MAX_LEVEL,
            ACCENT_CYAN, FONT_MONO);
        y += 70;
        drawStatCard(g, cardX, y, cardW, "得分", "SCORE", String.format("%06d", world.getScore()),
            ACCENT_GOLD, FONT_MONO);
        y += 70;
        drawStatCard(g, cardX, y, cardW, "剩余生命", "LIVES",
            world.getLives() + " / " + GameWorld.STARTING_LIVES, ACCENT_GREEN, FONT_MONO);
        y += 70;
        drawStatCard(g, cardX, y, cardW, "剩余敌军", "ENEMIES", String.valueOf(world.getEnemiesRemaining()),
            ACCENT_RED, FONT_MONO);
        y += 70;

        int controlsY = y + 4;
        int controlsH = HUD_Y + HUD_HEIGHT - 12 - controlsY;
        g.setColor(new Color(9, 17, 31, 220));
        g.fillRoundRect(cardX, controlsY, cardW, controlsH, 12, 12);
        g.setColor(new Color(41, 56, 80));
        g.drawRoundRect(cardX, controlsY, cardW, controlsH, 12, 12);
        g.setColor(TEXT);
        g.setFont(FONT_UI_BOLD);
        g.drawString("操作说明", cardX + 14, controlsY + 25);
        g.setFont(FONT_SMALL);
        g.setColor(stateColor(world.getState()));
        drawRight(g, stateLabel(world.getState()), cardX + cardW - 14, controlsY + 25);

        int rowX = cardX + 14;
        int rowY = controlsY + 48;
        String[][] rows = {
            {"↑ ↓ ← →", "移动（或 WASD）"},
            {"SPACE", "发射炮弹"},
            {"ENTER", "开始 / 确认"},
            {"P", "暂停 / 继续"},
            {"R", "重新开始"}
        };
        for (String[] row : rows) {
            drawKeyCap(g, rowX, rowY + 15, row[0]);
            g.setFont(FONT_DESC);
            g.setColor(new Color(203, 213, 225));
            g.drawString(row[1], rowX + 92, rowY + 15);
            rowY += 21;
        }
    }

    private static void drawStatCard(Graphics2D g, int x, int y, int width,
                                     String label, String subtitle, String value,
                                     Color accent, Font valueFont) {
        int height = 62;
        g.setColor(new Color(15, 27, 47, 235));
        g.fillRoundRect(x, y, width, height, 12, 12);
        g.setColor(new Color(42, 60, 86));
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(x, y, width, height, 12, 12);
        g.setColor(accent);
        g.fillRoundRect(x, y + 14, 3, height - 28, 3, 3);

        g.setFont(FONT_LABEL);
        g.setColor(TEXT_MUTED);
        g.drawString(label, x + 16, y + 25);
        g.setFont(FONT_MONO_SMALL);
        g.setColor(alpha(accent, 200));
        g.drawString(subtitle, x + 16, y + 46);

        g.setFont(valueFont);
        g.setColor(TEXT);
        FontMetrics metrics = g.getFontMetrics();
        int baseline = y + (height + metrics.getAscent() - metrics.getDescent()) / 2 - 2;
        drawRight(g, value, x + width - 14, baseline);
    }

    private static void drawKeyCap(Graphics2D g, int x, int baseline, String label) {
        g.setFont(FONT_KEY);
        FontMetrics metrics = g.getFontMetrics();
        int width = Math.max(32, metrics.stringWidth(label) + 16);
        int top = baseline - metrics.getAscent() - 3;
        int height = metrics.getHeight() + 2;
        g.setColor(KEY_BG);
        g.fillRoundRect(x, top, width, height, 5, 5);
        g.setColor(KEY_BORDER);
        g.drawRoundRect(x, top, width, height, 5, 5);
        g.setColor(new Color(226, 232, 240));
        g.drawString(label, x + (width - metrics.stringWidth(label)) / 2, baseline);
    }

    private void drawOverlay(Graphics2D g) {
        GameState state = world.getState();
        if (state == GameState.PLAYING) {
            return;
        }
        int left = FIELD_X;
        int top = FIELD_Y;
        int width = GameWorld.FIELD_WIDTH;
        int height = GameWorld.FIELD_HEIGHT;
        int center = left + width / 2;

        g.setColor(new Color(3, 8, 20, state == GameState.PAUSED ? 155 : 205));
        g.fillRect(left, top, width, height);

        switch (state) {
            case READY -> {
                g.setColor(new Color(250, 204, 21, 40));
                g.fillOval(center - 150, top + 104, 300, 300);
                drawCentered(g, "坦克大战", center, top + 246, FONT_OVERLAY_TITLE, ACCENT_GOLD);
                drawCentered(g, "守住基地 · 消灭所有敌军", center, top + 302,
                    FONT_OVERLAY_SUB, TEXT);
                drawCentered(g, "3 个关卡  ·  4 种敌军  ·  1 个基地", center, top + 344,
                    FONT_UI, TEXT_MUTED);
                boolean bright = (System.currentTimeMillis() / 550) % 2 == 0;
                drawCentered(g, "按 ENTER 或 SPACE 开始", center, top + 432,
                    FONT_OVERLAY_HINT, bright ? ACCENT_CYAN : alpha(ACCENT_CYAN, 150));
                drawCentered(g, "操作：方向键 / WASD 移动 · SPACE 开火 · P 暂停 · R 重开",
                    center, top + 530, FONT_UI, new Color(148, 163, 184));
            }
            case PAUSED -> {
                drawCentered(g, "游戏暂停", center, top + 276, FONT_OVERLAY_TITLE, ACCENT_CYAN);
                drawCentered(g, "按 P 或 ENTER 继续战斗", center, top + 342,
                    FONT_OVERLAY_SUB, TEXT);
            }
            case LEVEL_CLEARED -> {
                drawCentered(g, "第 " + world.getLevel() + " 关完成！", center, top + 264,
                    FONT_OVERLAY_TITLE, ACCENT_GOLD);
                drawCentered(g, "本关奖励 +" + (300 * world.getLevel()) + " 分", center, top + 322,
                    FONT_OVERLAY_SUB, ACCENT_GREEN);
                drawCentered(g, "按 ENTER 进入下一关", center, top + 398,
                    FONT_OVERLAY_HINT, ACCENT_CYAN);
            }
            case GAME_OVER -> {
                drawCentered(g, "任务失败", center, top + 264, FONT_OVERLAY_TITLE, ACCENT_RED);
                drawCentered(g, world.getGameOverReason(), center, top + 322,
                    FONT_OVERLAY_SUB, TEXT);
                drawCentered(g, "最终得分  " + String.format("%06d", world.getScore()) + "  ·  到达第 "
                    + world.getLevel() + " 关", center, top + 366, FONT_UI, TEXT_MUTED);
                drawCentered(g, "按 ENTER 或 R 重新开始", center, top + 440,
                    FONT_OVERLAY_HINT, ACCENT_CYAN);
            }
            case VICTORY -> {
                g.setColor(new Color(250, 204, 21, 35));
                g.fillOval(center - 170, top + 104, 340, 340);
                drawCentered(g, "胜利！", center, top + 254, FONT_OVERLAY_TITLE, ACCENT_GOLD);
                drawCentered(g, "你成功守住了基地，击退了全部敌军！", center, top + 314,
                    FONT_OVERLAY_SUB, TEXT);
                drawCentered(g, "最终得分  " + String.format("%06d", world.getScore()),
                    center, top + 368, FONT_OVERLAY_HINT, ACCENT_GREEN);
                drawCentered(g, "按 ENTER 再玩一次", center, top + 446,
                    FONT_OVERLAY_HINT, ACCENT_CYAN);
            }
            default -> {
                // PLAYING 已在开头返回。
            }
        }
    }

    private static String stateLabel(GameState state) {
        return switch (state) {
            case READY -> "准备出发";
            case PLAYING -> "战斗中";
            case PAUSED -> "已暂停";
            case LEVEL_CLEARED -> "过关";
            case GAME_OVER -> "任务失败";
            case VICTORY -> "胜利";
        };
    }

    private static Color stateColor(GameState state) {
        return switch (state) {
            case READY, PAUSED -> ACCENT_CYAN;
            case PLAYING -> ACCENT_GREEN;
            case LEVEL_CLEARED, VICTORY -> ACCENT_GOLD;
            case GAME_OVER -> ACCENT_RED;
        };
    }

    private static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
            Math.max(0, Math.min(255, alpha)));
    }

    private static void drawCentered(Graphics2D g, String text, float centerX, float baseline,
                                     Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        int width = g.getFontMetrics().stringWidth(text);
        g.drawString(text, Math.round(centerX - width / 2.0f), Math.round(baseline));
    }

    private static void drawRight(Graphics2D g, String text, float rightX, float baseline) {
        int width = g.getFontMetrics().stringWidth(text);
        g.drawString(text, Math.round(rightX - width), Math.round(baseline));
    }

    private record Palette(Color body, Color bright, Color dark) {
    }
}
