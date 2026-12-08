package com.example.magicwand.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Сервер -> клиент: полный список общих меток и построек.
 * Одна строка на метку: id|kind|dim|x|y|z|color|owner|name.
 */
public record WaypointSyncPayload(String text) implements CustomPacketPayload {

    public static final Type<WaypointSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("magicwand", "waypoint_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WaypointSyncPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(500_000), WaypointSyncPayload::text,
            WaypointSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }
}
