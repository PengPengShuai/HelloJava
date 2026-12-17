package com.example.tank;

/**
 * 地图格子。除 EMPTY 外都会阻挡坦克，也会拦截子弹。
 */
public enum Terrain {
    EMPTY,
    BRICK,
    STEEL,
    BASE
}
