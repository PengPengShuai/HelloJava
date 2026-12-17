package com.example.tank;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameWorldTest {
    private static GameWorld newWorld(long seed) {
        return new GameWorld(new Random(seed));
    }

    private static GameWorld quietPlayingWorld(long seed) {
        GameWorld world = newWorld(seed);
        world.primaryAction();
        // Keep one enemy queued but disable active slots so no enemy appears
        // and the level cannot be considered cleared during isolated rule tests.
        world.enemiesToSpawn = 1;
        world.activeEnemyLimit = 0;
        world.enemies.clear();
        return world;
    }

    @Test
    void initialStateWaitsForPlayerAndHasExpectedDefaults() {
        GameWorld world = newWorld(1);

        assertEquals(GameState.READY, world.getState());
        assertEquals(1, world.getLevel());
        assertEquals(0, world.getScore());
        assertEquals(3, world.getLives());
        assertTrue(world.isBaseAlive());
        assertTrue(world.player.alive);
        assertEquals(GameWorld.spawnX(GameWorld.PLAYER_SPAWN_COL), world.player.x);
        assertEquals(GameWorld.spawnY(GameWorld.ROWS - 1), world.player.y);
        assertEquals(Terrain.BASE, world.tileAt(14, 7));
        assertEquals(8, world.getEnemiesRemaining());
        assertTrue(world.enemies.isEmpty());
    }

    @Test
    void allLevelMapsAreWellFormedAndHaveOpenSpawns() {
        assertEquals(GameWorld.MAX_LEVEL, GameWorld.LEVEL_MAPS.length + 1,
            "third level reuses the first map with harder enemies");

        for (String[] map : GameWorld.LEVEL_MAPS) {
            assertEquals(GameWorld.ROWS, map.length);
            int bases = 0;
            int bricks = 0;
            int steel = 0;
            for (String row : map) {
                assertEquals(GameWorld.COLS, row.length(), "map row must be 15 tiles wide");
                for (char tile : row.toCharArray()) {
                    if (tile == 'E') {
                        bases++;
                    } else if (tile == 'B') {
                        bricks++;
                    } else if (tile == 'S') {
                        steel++;
                    }
                }
            }
            assertEquals(1, bases);
            assertEquals('E', map[14].charAt(7));
            assertTrue(bricks > 10);
            assertTrue(steel > 0);
            assertTrue(GameWorld.LEVEL_MAPS[0][0].charAt(4) == '.');
            assertEquals('.', map[14].charAt(GameWorld.PLAYER_SPAWN_COL));
            for (int spawnCol : GameWorld.ENEMY_SPAWN_COLS) {
                assertEquals('.', map[0].charAt(spawnCol));
            }
        }
    }

    @Test
    void pauseFreezesSimulationAndRestartResetsEverything() {
        GameWorld world = newWorld(7);
        world.primaryAction();
        assertEquals(GameState.PLAYING, world.getState());
        world.update();
        assertEquals(1, world.enemies.size());

        world.togglePause();
        assertEquals(GameState.PAUSED, world.getState());
        int ticks = world.ticks;
        int bullets = world.bullets.size();
        double playerX = world.player.x;
        world.setPlayerDirection(Direction.RIGHT);
        world.setPlayerFiring(true);
        world.update();
        assertEquals(ticks, world.ticks);
        assertEquals(bullets, world.bullets.size());
        assertEquals(playerX, world.player.x);

        world.togglePause();
        assertEquals(GameState.PLAYING, world.getState());
        world.score = 1234;
        world.level = 3;
        world.lives = 1;
        world.restart();

        assertEquals(GameState.PLAYING, world.getState());
        assertEquals(1, world.getLevel());
        assertEquals(0, world.getScore());
        assertEquals(3, world.getLives());
        assertTrue(world.isBaseAlive());
        assertTrue(world.player.alive);
        assertTrue(world.bullets.isEmpty());
        assertEquals(8, world.getEnemiesRemaining());
    }

    @Test
    void playerMovesInRequestedDirectionAndStopsAtFieldEdge() {
        GameWorld world = quietPlayingWorld(1);
        double startX = world.player.x;
        double startY = world.player.y;

        world.setPlayerDirection(Direction.UP);
        world.update();
        assertEquals(startY - world.player.speed, world.player.y, 1e-9);
        assertEquals(startX, world.player.x, 1e-9);
        assertEquals(Direction.UP, world.player.direction);

        double afterUpY = world.player.y;
        world.setPlayerDirection(Direction.RIGHT);
        world.update();
        assertEquals(startX + world.player.speed, world.player.x, 1e-9);
        assertEquals(afterUpY, world.player.y, 1e-9);
        assertEquals(Direction.RIGHT, world.player.direction);

        world.setPlayerDirection(Direction.LEFT);
        for (int i = 0; i < 150; i++) {
            world.update();
        }
        assertTrue(world.player.x >= 0);
        assertTrue(world.player.x < world.player.speed);
        assertTrue(world.player.y >= 0);
        assertTrue(world.player.x + Tank.SIZE <= GameWorld.FIELD_WIDTH);
        assertTrue(world.player.y + Tank.SIZE <= GameWorld.FIELD_HEIGHT);
    }

    @Test
    void playerCanFireButCooldownAndActiveBulletLimitApply() {
        GameWorld world = quietPlayingWorld(11);
        world.setPlayerFiring(true);
        world.update();

        assertEquals(1, countPlayerBullets(world));
        assertTrue(world.player.fireCooldown > 0);
        int cooldown = world.player.fireCooldown;
        world.update();
        assertEquals(1, countPlayerBullets(world));
        assertEquals(cooldown - 1, world.player.fireCooldown);

        for (int i = 0; i < 240; i++) {
            world.update();
            assertTrue(countPlayerBullets(world) <= GameWorld.MAX_PLAYER_BULLETS);
        }
        assertTrue(world.bullets.stream().anyMatch(bullet -> !bullet.removed && bullet.fromPlayer));
    }

    private static int countPlayerBullets(GameWorld world) {
        return (int) world.bullets.stream()
            .filter(bullet -> !bullet.removed && bullet.fromPlayer)
            .count();
    }

    @Test
    void bricksAreDestroyedButSteelSurvivesOrdinaryBullets() {
        GameWorld world = quietPlayingWorld(1);
        assertEquals(Terrain.BRICK, world.tileAt(13, 6));
        world.bullets.add(new Bullet(6 * GameWorld.TILE_SIZE + 20,
            13 * GameWorld.TILE_SIZE + 20, Direction.UP, GameWorld.PLAYER_BULLET_SPEED, true));
        world.update();
        assertEquals(Terrain.EMPTY, world.tileAt(13, 6));
        assertTrue(world.bullets.isEmpty());

        assertEquals(Terrain.STEEL, world.tileAt(3, 7));
        world.bullets.add(new Bullet(7 * GameWorld.TILE_SIZE + 20,
            3 * GameWorld.TILE_SIZE + 20, Direction.DOWN, GameWorld.PLAYER_BULLET_SPEED, true));
        world.update();
        assertEquals(Terrain.STEEL, world.tileAt(3, 7));
        assertTrue(world.bullets.isEmpty());
    }

    @Test
    void destroyingBaseEndsTheGame() {
        GameWorld world = quietPlayingWorld(3);
        world.bullets.add(new Bullet(GameWorld.BASE_CENTER_X, GameWorld.BASE_CENTER_Y,
            Direction.UP, GameWorld.PLAYER_BULLET_SPEED, true));
        world.update();

        assertFalse(world.isBaseAlive());
        assertEquals(GameState.GAME_OVER, world.getState());
        assertTrue(world.getGameOverReason().contains("基地"));
    }

    @Test
    void killingEnemiesAddsScoreAndArmorNeedsThreeHits() {
        GameWorld world = quietPlayingWorld(5);
        Tank basic = Tank.enemy(EnemyKind.BASIC, 10 * GameWorld.TILE_SIZE + 4,
            10 * GameWorld.TILE_SIZE + 4);
        basic.shieldTicks = 0;
        basic.aiTicks = 1000;
        basic.fireCooldown = 1000;
        world.enemies.add(basic);
        world.bullets.add(new Bullet(basic.centerX(), basic.centerY(), Direction.UP,
            GameWorld.PLAYER_BULLET_SPEED, true));
        world.update();
        assertFalse(basic.alive);
        assertEquals(EnemyKind.BASIC.score, world.getScore());
        assertTrue(world.enemies.isEmpty());

        Tank armor = Tank.enemy(EnemyKind.ARMOR, 10 * GameWorld.TILE_SIZE + 4,
            8 * GameWorld.TILE_SIZE + 4);
        armor.shieldTicks = 0;
        armor.aiTicks = 1000;
        armor.fireCooldown = 1000;
        world.enemies.add(armor);
        for (int hit = 1; hit <= 3; hit++) {
            world.bullets.add(new Bullet(armor.centerX(), armor.centerY(), Direction.UP,
                GameWorld.PLAYER_BULLET_SPEED, true));
            world.update();
            if (hit < 3) {
                assertTrue(armor.alive);
                assertEquals(3 - hit, armor.health);
            }
        }
        assertFalse(armor.alive);
        assertEquals(EnemyKind.BASIC.score + EnemyKind.ARMOR.score, world.getScore());
        assertTrue(world.enemies.isEmpty());
    }

    @Test
    void playerLosesLifeThenRespawnsAndThirdHitEndsGame() {
        GameWorld world = quietPlayingWorld(9);
        for (int hit = 1; hit <= 3; hit++) {
            world.player.shieldTicks = 0;
            world.bullets.add(new Bullet(world.player.centerX(), world.player.centerY(),
                Direction.UP, 4.5, false));
            world.update();
            assertEquals(3 - hit, world.getLives());
            assertFalse(world.player.alive);
            if (hit < 3) {
                assertEquals(GameState.PLAYING, world.getState());
                for (int i = 0; i < 100; i++) {
                    world.update();
                }
                assertTrue(world.player.alive);
                assertTrue(world.player.shieldTicks > 0);
            } else {
                assertEquals(GameState.GAME_OVER, world.getState());
                assertTrue(world.getGameOverReason().contains("生命"));
            }
        }
    }

    @Test
    void clearingThreeLevelsLeadsToVictoryAndCanRestart() {
        GameWorld world = quietPlayingWorld(2);
        world.enemiesToSpawn = 0;
        world.update();
        assertEquals(GameState.LEVEL_CLEARED, world.getState());
        assertEquals(300, world.getScore());

        world.primaryAction();
        assertEquals(GameState.PLAYING, world.getState());
        assertEquals(2, world.getLevel());
        assertEquals(10, world.getEnemiesRemaining());
        world.enemiesToSpawn = 0;
        world.enemies.clear();
        world.update();
        assertEquals(GameState.LEVEL_CLEARED, world.getState());
        assertEquals(300 + 600, world.getScore());

        world.primaryAction();
        assertEquals(3, world.getLevel());
        assertEquals(GameState.PLAYING, world.getState());
        world.enemiesToSpawn = 0;
        world.enemies.clear();
        world.update();
        assertEquals(GameState.VICTORY, world.getState());

        world.primaryAction();
        assertEquals(GameState.PLAYING, world.getState());
        assertEquals(1, world.getLevel());
        assertEquals(0, world.getScore());
        assertEquals(3, world.getLives());
    }

    @Test
    void enemiesSpawnAutomaticallyDuringPlay() {
        GameWorld world = newWorld(42);
        world.primaryAction();
        world.update();
        assertEquals(1, world.enemies.size());
        assertEquals(7, world.enemiesToSpawn);
        assertEquals(8, world.getEnemiesRemaining());
        Tank enemy = world.enemies.get(0);
        assertTrue(enemy.alive);
        assertTrue(enemy.shieldTicks > 0);
        assertTrue(enemy.fireCooldown > 0);

        for (int i = 0; i < 400; i++) {
            world.update();
            assertTrue(world.enemies.size() <= world.activeEnemyLimit);
            assertTrue(world.getEnemiesRemaining() >= 0);
        }
        assertTrue(world.enemies.size() >= 2, "more enemies should join the battle");
    }

    @Test
    void longRandomInputStressTestKeepsStateConsistent() {
        GameWorld world = newWorld(2026);
        world.primaryAction();
        world.setPlayerFiring(true);
        Direction[] directions = Direction.values();
        for (int tick = 0; tick < 6000; tick++) {
            if (tick % 37 == 0) {
                world.setPlayerDirection(directions[(tick / 37) % directions.length]);
            }
            if (tick % 211 == 0) {
                world.togglePause();
            }
            world.update();
            assertTrue(world.player.x >= 0);
            assertTrue(world.player.y >= 0);
            assertTrue(world.player.x + Tank.SIZE <= GameWorld.FIELD_WIDTH);
            assertTrue(world.player.y + Tank.SIZE <= GameWorld.FIELD_HEIGHT);
            assertTrue(world.enemies.size() <= world.activeEnemyLimit);
            assertTrue(world.bullets.size() < 200);
            if (world.getState() == GameState.LEVEL_CLEARED) {
                world.primaryAction();
            } else if (world.getState() == GameState.GAME_OVER
                || world.getState() == GameState.VICTORY) {
                world.restart();
            } else if (world.getState() == GameState.PAUSED) {
                world.togglePause();
            }
        }
    }
}
