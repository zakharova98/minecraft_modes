package com.example.magicwand.map;

/**
 * Общая метка на карте.
 * kind: 0 - метка игрока, 1 - постройка из каталога (создаётся автоматически).
 * color: 0..7 - индекс цвета (см. клиентский список цветов).
 */
public record Waypoint(int id, int kind, String dimension, int x, int y, int z, int color, String owner, String name) {}
