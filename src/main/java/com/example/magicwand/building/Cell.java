package com.example.magicwand.building;

/**
 * Один блок постройки в ЛОКАЛЬНЫХ координатах.
 * x - вправо (от игрока, смотрящего вперёд), y - вверх, z - вперёд.
 * block - id ванильного блока без "minecraft:" ("air" = убрать блок).
 * mod - особенность: "", "bed_foot", "bed_head", "face_fwd", "face_back", "face_left", "face_right".
 */
public record Cell(int x, int y, int z, String block, String mod) {}
