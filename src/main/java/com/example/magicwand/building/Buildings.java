package com.example.magicwand.building;

import java.util.List;

/** Каталог всех построек. Чтобы добавить новую, создай класс-наследник Building и впиши его сюда. */
public final class Buildings {
    private static final List<Building> ALL = List.of(new PassengerPlane(), new TradingHall(), new Cottage());

    private Buildings() {}

    public static List<Building> all() {
        return ALL;
    }

    public static Building byId(String id) {
        for (Building b : ALL) if (b.id().equals(id)) return b;
        return null;
    }

    public static Building first() {
        return ALL.get(0);
    }
}
