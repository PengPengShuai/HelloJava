package com.example.tank;

import java.awt.geom.Rectangle2D;

/**
 * 飞行中的炮弹。坐标保存的是炮弹中心点。
 */
final class Bullet {
    static final double RADIUS = 4.0;

    double x;
    double y;
    final Direction direction;
    final double speed;
    final boolean fromPlayer;
    boolean removed;

    Bullet(double x, double y, Direction direction, double speed, boolean fromPlayer) {
        this.x = x;
        this.y = y;
        this.direction = direction;
        this.speed = speed;
        this.fromPlayer = fromPlayer;
    }

    Rectangle2D.Double bounds() {
        return new Rectangle2D.Double(x - RADIUS, y - RADIUS, RADIUS * 2, RADIUS * 2);
    }
}
