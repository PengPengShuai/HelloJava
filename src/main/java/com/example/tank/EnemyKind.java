package com.example.tank;

/**
 * 四种敌军坦克，速度、血量、火力节奏和分数各不相同。
 */
public enum EnemyKind {
    BASIC(1.15, 1, 4.4, 85, 150, 100),
    FAST(1.70, 1, 4.8, 110, 170, 200),
    POWER(1.25, 1, 5.6, 50, 100, 300),
    ARMOR(0.95, 3, 4.5, 70, 135, 400);

    final double speed;
    final int maxHealth;
    final double bulletSpeed;
    final int minFireDelay;
    final int maxFireDelay;
    final int score;

    EnemyKind(double speed, int maxHealth, double bulletSpeed,
              int minFireDelay, int maxFireDelay, int score) {
        this.speed = speed;
        this.maxHealth = maxHealth;
        this.bulletSpeed = bulletSpeed;
        this.minFireDelay = minFireDelay;
        this.maxFireDelay = maxFireDelay;
        this.score = score;
    }
}
