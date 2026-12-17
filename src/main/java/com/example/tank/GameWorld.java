package com.example.tank;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * 坦克大战的完整游戏规则：地图、移动、敌军 AI、射击、碰撞和关卡流程。
 * 不依赖 Swing，方便单独测试。
 */
public final class GameWorld {
    public static final int COLS = 15;
    public static final int ROWS = 15;
    public static final int TILE_SIZE = 40;
    public static final int FIELD_WIDTH = COLS * TILE_SIZE;
    public static final int FIELD_HEIGHT = ROWS * TILE_SIZE;
    public static final int MAX_LEVEL = 3;
    public static final double BASE_CENTER_X = 7 * TILE_SIZE + TILE_SIZE / 2.0;
    public static final double BASE_CENTER_Y = 14 * TILE_SIZE + TILE_SIZE / 2.0;

    static final int STARTING_LIVES = 3;
    static final int PLAYER_SPAWN_COL = 4;
    static final int[] ENEMY_SPAWN_COLS = {0, 7, 14};
    static final int PLAYER_FIRE_COOLDOWN = 18;
    static final int MAX_PLAYER_BULLETS = 2;
    static final double PLAYER_BULLET_SPEED = 7.2;
    static final double PLAYER_BASE_SPEED = 2.15;

    /*
     * B = 砖墙（可击毁）, S = 钢墙（普通炮弹无法击毁）, E = 基地。
     * 地图 A 是“双通道”，地图 B 是“十字堡垒”，第三关重新使用地图 A 并加强敌军。
     */
    static final String[][] LEVEL_MAPS = {
        {
            "...............",
            "..BB.......BB..",
            "..BB..BBB..BB..",
            "......BSB......",
            ".SS...BBB...SS.",
            "...BB.....BB...",
            "..BB..S.S..BB..",
            "......S.S......",
            "..BB..S.S..BB..",
            "...BB.....BB...",
            ".SS...BBB...SS.",
            "......BSB......",
            "..BB..BBB..BB..",
            "......BBB......",
            "......BEB......"
        },
        {
            "...............",
            "..SS.......SS..",
            "..SS..BBB..SS..",
            "......B.B......",
            ".BBBB.B.B.BBBB.",
            "...............",
            "..SS.BBBBB.SS..",
            "....B.....B....",
            "..SS.BBBBB.SS..",
            "...............",
            ".BBBB.B.B.BBBB.",
            "......B.B......",
            "..SS..BBB..SS..",
            "......BBB......",
            "......BEB......"
        }
    };

    static final int[][] ENEMY_WEIGHTS = {
        {65, 25, 10, 0},
        {40, 25, 20, 15},
        {25, 25, 25, 25}
    };

    final Random random;
    final Terrain[][] tiles = new Terrain[ROWS][COLS];
    final List<Tank> enemies = new ArrayList<>();
    final List<Bullet> bullets = new ArrayList<>();
    final List<Explosion> explosions = new ArrayList<>();

    Tank player;
    GameState state = GameState.READY;
    int level = 1;
    int score;
    int lives = STARTING_LIVES;
    int enemiesToSpawn;
    int activeEnemyLimit;
    int spawnCooldown;
    int nextSpawnPoint;
    int ticks;
    int playerRespawnTicks;
    boolean baseAlive = true;
    boolean playerFiring;
    Direction playerDirection;
    String gameOverReason = "";

    public GameWorld(Random random) {
        this.random = Objects.requireNonNull(random, "random");
        loadLevel(1);
    }

    /**
     * Enter/空格的主操作：开始、继续、下一关或重新开始。
     */
    public void primaryAction() {
        switch (state) {
            case READY, PAUSED -> state = GameState.PLAYING;
            case LEVEL_CLEARED -> {
                level++;
                loadLevel(level);
                state = GameState.PLAYING;
            }
            case GAME_OVER, VICTORY -> restart();
            default -> {
                // PLAYING 状态下无需处理。
            }
        }
    }

    public void togglePause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
        } else if (state == GameState.PAUSED) {
            state = GameState.PLAYING;
        }
    }

    public void restart() {
        level = 1;
        score = 0;
        lives = STARTING_LIVES;
        loadLevel(1);
        state = GameState.PLAYING;
    }

    public void setPlayerDirection(Direction direction) {
        playerDirection = direction;
    }

    public void setPlayerFiring(boolean firing) {
        playerFiring = firing;
    }

    /**
     * 执行一帧游戏逻辑。GamePanel 以约 60 FPS 调用，测试中可直接调用。
     */
    public void update() {
        if (state == GameState.PAUSED) {
            return;
        }
        updateExplosions();
        if (state != GameState.PLAYING) {
            return;
        }

        ticks++;
        updatePlayerRespawn();
        updateEnemySpawner();
        updatePlayer();
        if (state != GameState.PLAYING) {
            return;
        }
        updateEnemies();
        if (state != GameState.PLAYING) {
            return;
        }
        updateBullets();

        enemies.removeIf(enemy -> !enemy.alive);
        bullets.removeIf(bullet -> bullet.removed);

        if (state == GameState.PLAYING) {
            checkLevelCleared();
        }
    }

    void loadLevel(int newLevel) {
        level = newLevel;
        bullets.clear();
        enemies.clear();
        explosions.clear();

        String[] map = LEVEL_MAPS[(level - 1) % LEVEL_MAPS.length];
        boolean foundBase = false;
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Terrain terrain = switch (map[row].charAt(col)) {
                    case 'B' -> Terrain.BRICK;
                    case 'S' -> Terrain.STEEL;
                    case 'E' -> Terrain.BASE;
                    default -> Terrain.EMPTY;
                };
                tiles[row][col] = terrain;
                if (terrain == Terrain.BASE) {
                    foundBase = true;
                }
            }
        }
        if (!foundBase) {
            throw new IllegalStateException("Level map has no base");
        }

        baseAlive = true;
        player = Tank.player(spawnX(PLAYER_SPAWN_COL), spawnY(ROWS - 1));
        player.speed = PLAYER_BASE_SPEED;
        player.shieldTicks = 150;
        playerDirection = null;
        playerFiring = false;
        playerRespawnTicks = 0;

        enemiesToSpawn = 6 + level * 2;
        activeEnemyLimit = 3 + level;
        spawnCooldown = 0;
        nextSpawnPoint = 0;
        ticks = 0;
        gameOverReason = "";
    }

    private void updateExplosions() {
        for (Explosion explosion : explosions) {
            explosion.update();
        }
        explosions.removeIf(Explosion::finished);
    }

    private void updatePlayerRespawn() {
        if (player.alive || lives <= 0) {
            return;
        }
        if (playerRespawnTicks > 0) {
            playerRespawnTicks--;
        }
        if (playerRespawnTicks > 0) {
            return;
        }
        double respawnX = spawnX(PLAYER_SPAWN_COL);
        double respawnY = spawnY(ROWS - 1);
        if (!canOccupy(respawnX, respawnY, player)) {
            playerRespawnTicks = 15;
            return;
        }
        player.resetAt(respawnX, respawnY);
        addExplosion(player.centerX(), player.centerY(), 34, 18);
    }

    private void updatePlayer() {
        if (!player.alive) {
            return;
        }
        if (player.shieldTicks > 0) {
            player.shieldTicks--;
        }
        if (player.hitFlash > 0) {
            player.hitFlash--;
        }
        if (player.fireCooldown > 0) {
            player.fireCooldown--;
        }

        if (playerDirection != null) {
            moveTank(player, playerDirection);
        }
        if (playerFiring && player.fireCooldown <= 0
            && countPlayerBullets() < MAX_PLAYER_BULLETS) {
            fire(player);
        }
    }

    private int countPlayerBullets() {
        int count = 0;
        for (Bullet bullet : bullets) {
            if (!bullet.removed && bullet.fromPlayer) {
                count++;
            }
        }
        return count;
    }

    private void updateEnemySpawner() {
        if (enemiesToSpawn <= 0 || enemies.size() >= activeEnemyLimit) {
            return;
        }
        if (spawnCooldown > 0) {
            spawnCooldown--;
            return;
        }

        for (int attempt = 0; attempt < ENEMY_SPAWN_COLS.length; attempt++) {
            int point = (nextSpawnPoint + attempt) % ENEMY_SPAWN_COLS.length;
            double x = spawnX(ENEMY_SPAWN_COLS[point]);
            double y = spawnY(0);
            if (!canOccupy(x, y, null)) {
                continue;
            }

            Tank enemy = Tank.enemy(pickEnemyKind(), x, y);
            enemy.shieldTicks = 40;
            enemy.aiTicks = 18 + random.nextInt(30);
            enemy.fireCooldown = 35 + random.nextInt(50);
            enemies.add(enemy);
            enemiesToSpawn--;
            nextSpawnPoint = (point + 1) % ENEMY_SPAWN_COLS.length;
            spawnCooldown = Math.max(55, 135 - level * 15);
            addExplosion(enemy.centerX(), enemy.centerY(), 32, 18);
            return;
        }
    }

    private EnemyKind pickEnemyKind() {
        int roll = random.nextInt(100);
        int[] weights = ENEMY_WEIGHTS[(level - 1) % ENEMY_WEIGHTS.length];
        int cumulative = 0;
        EnemyKind[] kinds = EnemyKind.values();
        for (int i = 0; i < kinds.length; i++) {
            cumulative += weights[i];
            if (roll < cumulative) {
                return kinds[i];
            }
        }
        return EnemyKind.BASIC;
    }

    private void updateEnemies() {
        for (Tank enemy : enemies) {
            if (!enemy.alive) {
                continue;
            }
            if (enemy.shieldTicks > 0) {
                enemy.shieldTicks--;
            }
            if (enemy.hitFlash > 0) {
                enemy.hitFlash--;
            }
            if (enemy.fireCooldown > 0) {
                enemy.fireCooldown--;
            }
            enemy.aiTicks--;

            if (enemy.aiTicks <= 0) {
                enemy.direction = chooseEnemyDirection(enemy);
                int minThinking = enemy.kind == EnemyKind.FAST ? 18 : 30;
                int spread = enemy.kind == EnemyKind.FAST ? 28 : 42;
                enemy.aiTicks = minThinking + random.nextInt(spread);
            }

            boolean moved = moveTank(enemy, enemy.direction);
            if (!moved) {
                enemy.aiTicks = 0;
                if (enemy.fireCooldown <= 0) {
                    fire(enemy);
                }
            } else if (enemy.fireCooldown <= 0 && shouldEnemyFire(enemy)) {
                fire(enemy);
            }
        }
    }

    private Direction chooseEnemyDirection(Tank enemy) {
        List<Direction> candidates = new ArrayList<>();

        if (random.nextInt(100) < 78) {
            double targetX = BASE_CENTER_X;
            double targetY = BASE_CENTER_Y;
            if (player != null && player.alive && random.nextInt(100) < 32) {
                targetX = player.centerX();
                targetY = player.centerY();
            }
            double dx = targetX - enemy.centerX();
            double dy = targetY - enemy.centerY();
            Direction horizontal = dx >= 0 ? Direction.RIGHT : Direction.LEFT;
            Direction vertical = dy >= 0 ? Direction.DOWN : Direction.UP;
            if (Math.abs(dx) > Math.abs(dy)) {
                candidates.add(horizontal);
                candidates.add(vertical);
            } else {
                candidates.add(vertical);
                candidates.add(horizontal);
            }
        }
        if (random.nextInt(100) < 35) {
            candidates.add(0, enemy.direction);
        }

        List<Direction> shuffled = new ArrayList<>(List.of(Direction.values()));
        Collections.shuffle(shuffled, random);
        candidates.addAll(shuffled);

        for (Direction candidate : new LinkedHashSet<>(candidates)) {
            if (canMove(enemy, candidate)) {
                return candidate;
            }
        }
        return enemy.direction;
    }

    private boolean shouldEnemyFire(Tank enemy) {
        if (isAimedAt(enemy, player) || (baseAlive && isAimedAtBase(enemy))) {
            return true;
        }
        return random.nextDouble() < 0.035;
    }

    private boolean isAimedAt(Tank shooter, Tank target) {
        if (target == null || !target.alive) {
            return false;
        }
        return isAimedAtPoint(shooter, target.centerX(), target.centerY());
    }

    private boolean isAimedAtBase(Tank shooter) {
        return isAimedAtPoint(shooter, BASE_CENTER_X, BASE_CENTER_Y);
    }

    private boolean isAimedAtPoint(Tank shooter, double targetX, double targetY) {
        double dx = targetX - shooter.centerX();
        double dy = targetY - shooter.centerY();
        double tolerance = TILE_SIZE * 0.55;
        return switch (shooter.direction) {
            case UP -> dy < -10 && Math.abs(dx) <= tolerance;
            case DOWN -> dy > 10 && Math.abs(dx) <= tolerance;
            case LEFT -> dx < -10 && Math.abs(dy) <= tolerance;
            case RIGHT -> dx > 10 && Math.abs(dy) <= tolerance;
        };
    }

    private boolean canMove(Tank tank, Direction direction) {
        return canOccupy(tank.x + direction.dx * tank.speed,
            tank.y + direction.dy * tank.speed, tank);
    }

    private boolean moveTank(Tank tank, Direction direction) {
        if (!tank.alive) {
            return false;
        }
        tank.direction = direction;
        double nextX = tank.x + direction.dx * tank.speed;
        double nextY = tank.y + direction.dy * tank.speed;
        if (!canOccupy(nextX, nextY, tank)) {
            return false;
        }
        tank.x = nextX;
        tank.y = nextY;
        return true;
    }

    /**
     * 判断 32x32 的坦克盒是否可以放在指定位置。
     * ignore 为正在移动的坦克本身，允许其从当前位置移开。
     */
    private boolean canOccupy(double x, double y, Tank ignore) {
        if (x < 0 || y < 0 || x + Tank.SIZE > FIELD_WIDTH || y + Tank.SIZE > FIELD_HEIGHT) {
            return false;
        }
        Rectangle2D.Double area = new Rectangle2D.Double(x, y, Tank.SIZE, Tank.SIZE);

        int minCol = Math.max(0, (int) Math.floor(x / TILE_SIZE));
        int maxCol = Math.min(COLS - 1, (int) Math.floor((x + Tank.SIZE - 0.001) / TILE_SIZE));
        int minRow = Math.max(0, (int) Math.floor(y / TILE_SIZE));
        int maxRow = Math.min(ROWS - 1, (int) Math.floor((y + Tank.SIZE - 0.001) / TILE_SIZE));
        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                if (tiles[row][col] != Terrain.EMPTY) {
                    return false;
                }
            }
        }

        if (player != ignore && player != null && player.alive && area.intersects(player.bounds())) {
            return false;
        }
        for (Tank enemy : enemies) {
            if (enemy != ignore && enemy.alive && area.intersects(enemy.bounds())) {
                return false;
            }
        }
        return true;
    }

    private void fire(Tank tank) {
        if (!tank.alive) {
            return;
        }
        double offset = Tank.SIZE / 2.0 + Bullet.RADIUS + 1.0;
        double bulletX = tank.centerX() + tank.direction.dx * offset;
        double bulletY = tank.centerY() + tank.direction.dy * offset;
        double bulletSpeed = tank.player ? PLAYER_BULLET_SPEED : tank.kind.bulletSpeed;
        bullets.add(new Bullet(bulletX, bulletY, tank.direction, bulletSpeed, tank.player));

        if (tank.player) {
            tank.fireCooldown = PLAYER_FIRE_COOLDOWN;
        } else {
            tank.fireCooldown = tank.kind.minFireDelay
                + random.nextInt(tank.kind.maxFireDelay - tank.kind.minFireDelay + 1);
        }
    }

    private void updateBullets() {
        for (Bullet bullet : bullets) {
            if (bullet.removed) {
                continue;
            }
            bullet.x += bullet.direction.dx * bullet.speed;
            bullet.y += bullet.direction.dy * bullet.speed;
            if (bullet.x < -Bullet.RADIUS || bullet.y < -Bullet.RADIUS
                || bullet.x > FIELD_WIDTH + Bullet.RADIUS
                || bullet.y > FIELD_HEIGHT + Bullet.RADIUS) {
                bullet.removed = true;
            }
        }

        // 玩家炮弹可以拦截迎面飞来的敌军炮弹。
        for (int i = 0; i < bullets.size(); i++) {
            Bullet first = bullets.get(i);
            if (first.removed) {
                continue;
            }
            for (int j = i + 1; j < bullets.size(); j++) {
                Bullet second = bullets.get(j);
                if (second.removed || first.fromPlayer == second.fromPlayer) {
                    continue;
                }
                if (first.bounds().intersects(second.bounds())) {
                    first.removed = true;
                    second.removed = true;
                    addExplosion((first.x + second.x) / 2.0, (first.y + second.y) / 2.0, 22, 10);
                    break;
                }
            }
        }

        for (Bullet bullet : bullets) {
            if (bullet.removed) {
                continue;
            }
            if (resolveTerrainHit(bullet)) {
                continue;
            }
            if (bullet.fromPlayer) {
                for (Tank enemy : enemies) {
                    if (enemy.alive && bullet.bounds().intersects(enemy.bounds())) {
                        bullet.removed = true;
                        damageEnemy(enemy, bullet.x, bullet.y);
                        break;
                    }
                }
            } else if (player != null && player.alive
                && bullet.bounds().intersects(player.bounds())) {
                bullet.removed = true;
                damagePlayer(bullet.x, bullet.y);
            }
        }
    }

    private boolean resolveTerrainHit(Bullet bullet) {
        Rectangle2D.Double bounds = bullet.bounds();
        int minCol = Math.max(0, (int) Math.floor(bounds.getMinX() / TILE_SIZE));
        int maxCol = Math.min(COLS - 1, (int) Math.floor((bounds.getMaxX() - 0.001) / TILE_SIZE));
        int minRow = Math.max(0, (int) Math.floor(bounds.getMinY() / TILE_SIZE));
        int maxRow = Math.min(ROWS - 1, (int) Math.floor((bounds.getMaxY() - 0.001) / TILE_SIZE));

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                Terrain terrain = tiles[row][col];
                if (terrain == Terrain.EMPTY) {
                    continue;
                }
                Rectangle2D.Double tileBounds = new Rectangle2D.Double(
                    col * TILE_SIZE, row * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                if (!bounds.intersects(tileBounds)) {
                    continue;
                }

                bullet.removed = true;
                double tileCenterX = col * TILE_SIZE + TILE_SIZE / 2.0;
                double tileCenterY = row * TILE_SIZE + TILE_SIZE / 2.0;
                switch (terrain) {
                    case BRICK -> {
                        tiles[row][col] = Terrain.EMPTY;
                        addExplosion(tileCenterX, tileCenterY, 30, 14);
                    }
                    case STEEL -> addExplosion(bullet.x, bullet.y, 16, 8);
                    case BASE -> destroyBase();
                    default -> {
                        // 不会到达。
                    }
                }
                return true;
            }
        }
        return false;
    }

    private void damageEnemy(Tank enemy, double hitX, double hitY) {
        if (enemy.shieldTicks > 0) {
            addExplosion(hitX, hitY, 16, 8);
            return;
        }
        enemy.health--;
        enemy.hitFlash = 6;
        addExplosion(hitX, hitY, 16, 8);
        if (enemy.health <= 0) {
            enemy.alive = false;
            score += enemy.kind.score;
            addExplosion(enemy.centerX(), enemy.centerY(), 46, 26);
            addExplosion(enemy.centerX() + 10, enemy.centerY() - 8, 28, 20);
        }
    }

    private void damagePlayer(double hitX, double hitY) {
        if (player.shieldTicks > 0) {
            addExplosion(hitX, hitY, 16, 8);
            return;
        }
        addExplosion(player.centerX(), player.centerY(), 52, 28);
        player.alive = false;
        player.health = 0;
        lives--;
        if (lives <= 0) {
            lives = 0;
            state = GameState.GAME_OVER;
            gameOverReason = "所有生命已耗尽";
        } else {
            playerRespawnTicks = 80;
        }
    }

    private void destroyBase() {
        if (!baseAlive) {
            return;
        }
        baseAlive = false;
        addExplosion(BASE_CENTER_X, BASE_CENTER_Y, 76, 42);
        addExplosion(BASE_CENTER_X - 14, BASE_CENTER_Y - 10, 42, 30);
        addExplosion(BASE_CENTER_X + 15, BASE_CENTER_Y - 4, 38, 24);
        state = GameState.GAME_OVER;
        gameOverReason = "基地被摧毁";
    }

    private void checkLevelCleared() {
        if (enemiesToSpawn > 0 || !enemies.isEmpty()) {
            return;
        }
        if (level >= MAX_LEVEL) {
            state = GameState.VICTORY;
        } else {
            score += 300 * level;
            state = GameState.LEVEL_CLEARED;
        }
        playerFiring = false;
    }

    private void addExplosion(double x, double y, int size, int maxAge) {
        explosions.add(new Explosion(x, y, size, maxAge));
    }

    static double spawnX(int col) {
        return col * TILE_SIZE + (TILE_SIZE - Tank.SIZE) / 2.0;
    }

    static double spawnY(int row) {
        return row * TILE_SIZE + (TILE_SIZE - Tank.SIZE) / 2.0;
    }

    public GameState getState() {
        return state;
    }

    public int getLevel() {
        return level;
    }

    public int getScore() {
        return score;
    }

    public int getLives() {
        return lives;
    }

    public boolean isBaseAlive() {
        return baseAlive;
    }

    public String getGameOverReason() {
        return gameOverReason;
    }

    public int getEnemiesRemaining() {
        int active = 0;
        for (Tank enemy : enemies) {
            if (enemy.alive) {
                active++;
            }
        }
        return enemiesToSpawn + active;
    }

    public Terrain tileAt(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) {
            return Terrain.EMPTY;
        }
        return tiles[row][col];
    }
}
