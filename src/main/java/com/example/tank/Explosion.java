package com.example.tank;

/**
 * 纯视觉的爆炸粒子，不影响游戏判定。
 */
final class Explosion {
    final double x;
    final double y;
    final int size;
    final int maxAge;
    int age;

    Explosion(double x, double y, int size, int maxAge) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.maxAge = maxAge;
    }

    void update() {
        age++;
    }

    boolean finished() {
        return age >= maxAge;
    }

    double progress() {
        return Math.min(1.0, age / (double) maxAge);
    }
}
