package com.example.tank;

import java.awt.geom.Rectangle2D;

/**
 * 玩家坦克和敌军坦克共用的数据和碰撞盒。
 */
final class Tank {
    static final int SIZE = 32;

    final boolean player;
    final EnemyKind kind;
    double x;
    double y;
    Direction direction;
    double speed;
    int health;
    int maxHealth;
    int shieldTicks;
    int fireCooldown;
    int hitFlash;
    int aiTicks;
    boolean alive = true;

    private Tank(boolean player, EnemyKind kind, double x, double y) {
        this.player = player;
        this.kind = kind;
        this.x = x;
        this.y = y;
    }

    static Tank player(double x, double y) {
        Tank tank = new Tank(true, null, x, y);
        tank.speed = 2.15;
        tank.direction = Direction.UP;
        tank.health = 1;
        tank.maxHealth = 1;
        return tank;
    }

    static Tank enemy(EnemyKind kind, double x, double y) {
        Tank tank = new Tank(false, kind, x, y);
        tank.speed = kind.speed;
        tank.direction = Direction.DOWN;
        tank.health = kind.maxHealth;
        tank.maxHealth = kind.maxHealth;
        return tank;
    }

    Rectangle2D.Double bounds() {
        return new Rectangle2D.Double(x, y, SIZE, SIZE);
    }

    double centerX() {
        return x + SIZE / 2.0;
    }

    double centerY() {
        return y + SIZE / 2.0;
    }

    void resetAt(double newX, double newY) {
        x = newX;
        y = newY;
        direction = Direction.UP;
        health = maxHealth;
        shieldTicks = 150;
        fireCooldown = 0;
        hitFlash = 0;
        alive = true;
    }
}
