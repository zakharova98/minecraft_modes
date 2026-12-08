package com.example.magicwand.airliner;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Поэтапная постройка лайнера. Нос самолёта направлен в +Z. */
public final class AirlinerBuilder {
    private AirlinerBuilder() {}

    // Маркер хранится в панели кабины пилотов, поэтому прогресс переживает перезаход и перезапуск мира.
    private static final BlockPos MARKER = new BlockPos(0, 4, 40);

    public record Cost(Item item, int count) {}

    /** Получает блок по-ванильному ID, не завися от наличия поля-константы в mappings. */
    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(
                Identifier.parse("minecraft:" + id)
        );
    }

    private static BlockState state(String id) {
        return block(id).defaultBlockState();
    }

    private static Item blockItem(String id) {
        return block(id).asItem();
    }

    public static int getStage(ServerLevel level, BlockPos origin) {
        BlockState state = level.getBlockState(origin.offset(MARKER));
        if (state.is(Blocks.REDSTONE_BLOCK)) return 1;
        if (state.is(Blocks.TARGET)) return 2;
        if (state.is(Blocks.OBSERVER)) return 3;
        if (state.is(Blocks.DISPENSER)) return 4;
        if (state.is(Blocks.DROPPER)) return 5;
        if (state.is(Blocks.BEDROCK)) return 6;
        return 0;
    }

    public static Cost[] costsFor(int nextStage) {
        return switch (nextStage) {
            case 1 -> new Cost[]{new Cost(blockItem("white_concrete"), 256), new Cost(Items.SMOOTH_QUARTZ, 64), new Cost(Items.GLASS, 32)};
            case 2 -> new Cost[]{new Cost(blockItem("white_concrete"), 192), new Cost(blockItem("blue_concrete"), 32), new Cost(Items.IRON_INGOT, 64)};
            case 3 -> new Cost[]{new Cost(Items.IRON_INGOT, 96), new Cost(Items.IRON_BLOCK, 16), new Cost(blockItem("gray_concrete"), 32)};
            case 4 -> new Cost[]{new Cost(Items.SMOOTH_QUARTZ, 128), new Cost(Items.GLASS, 32), new Cost(Items.SEA_LANTERN, 24), new Cost(blockItem("blue_carpet"), 32), new Cost(Items.BARREL, 12), new Cost(Items.CHEST, 8), new Cost(blockItem("red_bed"), 4)};
            case 5 -> new Cost[]{new Cost(Items.LECTERN, 4), new Cost(Items.COMPOSTER, 4), new Cost(Items.BLAST_FURNACE, 4), new Cost(Items.SMITHING_TABLE, 4), new Cost(Items.IRON_TRAPDOOR, 32)};
            default -> new Cost[0];
        };
    }

    public static void buildStage(ServerLevel level, BlockPos o, int stage) {
        switch (stage) {
            case 1 -> buildFuselage(level, o);
            case 2 -> buildWingsAndTail(level, o);
            case 3 -> buildEnginesAndLandingGear(level, o);
            case 4 -> buildBaseInterior(level, o);
            case 5 -> buildTradingHall(level, o);
        }
        BlockState marker = switch (stage) {
            case 1 -> Blocks.REDSTONE_BLOCK.defaultBlockState();
            case 2 -> Blocks.TARGET.defaultBlockState();
            case 3 -> Blocks.OBSERVER.defaultBlockState();
            case 4 -> Blocks.DISPENSER.defaultBlockState();
            default -> Blocks.BEDROCK.defaultBlockState();
        };
        put(level, o, MARKER.getX(), MARKER.getY(), MARKER.getZ(), marker);
    }

    private static void buildFuselage(ServerLevel level, BlockPos o) {
        BlockState white = state("white_concrete");
        BlockState blue = state("blue_concrete");
        BlockState floor = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();
        final double cy = 4.0;
        // Круглая труба: стенка толщиной 1 блок, закрытая крыша и пол, сужение к носу и хвосту.
        for (int z = -46; z <= 46; z++) {
            double taper = Math.min(1.0, Math.min((z + 48) / 9.0, (48 - z) / 9.0));
            double outer = Math.max(1.6, 5.5 * taper);
            double inner = outer - 1.0;
            int reach = (int) Math.ceil(outer);
            for (int x = -reach; x <= reach; x++) {
                for (int y = (int) Math.floor(cy - outer); y <= (int) Math.ceil(cy + outer); y++) {
                    double d2 = x * x + (y - cy) * (y - cy);
                    if (d2 > outer * outer) continue;
                    if (d2 >= inner * inner) {
                        put(level, o, x, y, z, (y == 3 && Math.abs(z) < 39) ? blue : white);
                    } else if (y <= 1) {
                        put(level, o, x, y, z, floor);
                    }
                }
            }
        }
        // Окна по бортам.
        for (int z = -34; z <= 34; z += 3) {
            put(level, o, -5, 5, z, glass);
            put(level, o, 5, 5, z, glass);
        }
        // Освещение под потолком.
        for (int z = -40; z <= 40; z += 8) put(level, o, 0, 8, z, Blocks.SEA_LANTERN.defaultBlockState());
        // Входы с обоих бортов: проём 2x1 и ступенька снаружи.
        for (int side : new int[]{-1, 1}) {
            put(level, o, side * 5, 1, 30, floor);
            put(level, o, side * 5, 2, 30, Blocks.AIR.defaultBlockState());
            put(level, o, side * 5, 3, 30, Blocks.AIR.defaultBlockState());
        }
    }

    private static void buildWingsAndTail(ServerLevel level, BlockPos o) {
        for (int z = -10; z <= 12; z++) {
            int half = 6 + (12 - Math.abs(z)) * 2;
            for (int x = -half; x <= half; x++) {
                if (Math.abs(x) <= 5) continue; // крыло не проходит через салон
                put(level, o, x, 3, z, state("white_concrete"));
                if (Math.abs(x) > 7 && Math.abs(x) % 5 == 0)
                    put(level, o, x, 4, z, state("blue_concrete"));
            }
        }
        for (int y = 4; y <= 15; y++) {
            int half = Math.max(1, (16-y)/2);
            for (int x = -half; x <= half; x++) put(level, o, x, y, -43, state("white_concrete"));
        }
        for (int x = -12; x <= 12; x++) if (Math.abs(x) > 5) put(level, o, x, 4, -39, state("blue_concrete"));
    }

    private static void buildEnginesAndLandingGear(ServerLevel level, BlockPos o) {
        for (int side : new int[]{-1, 1}) {
            int cx = side * 13;
            for (int z = -5; z <= 5; z++) for (int x = -2; x <= 2; x++) for (int y = -2; y <= 1; y++) {
                if (x*x + y*y <= 5) put(level, o, cx+x, y+1, z, state("white_concrete"));
            }
            put(level, o, cx, 1, 5, state("gray_concrete"));
            put(level, o, cx, -2, 0, Blocks.IRON_BLOCK.defaultBlockState());
            put(level, o, cx, -3, 0, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
        for (int x : new int[]{-3, 3}) {
            put(level, o, x, -1, -28, Blocks.IRON_BLOCK.defaultBlockState());
            put(level, o, x, -2, -28, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
    }

    private static void buildBaseInterior(ServerLevel level, BlockPos o) {
        for (int z = -36; z <= -20; z += 4) {
            put(level, o, -3, 2, z, Blocks.CHEST.defaultBlockState());
            put(level, o, 3, 2, z, Blocks.BARREL.defaultBlockState());
        }
        // Кровать = две половины (ножная + головная), иначе жители её не занимают.
        for (int z = -34; z <= -22; z += 6) {
            BlockState foot = state("red_bed")
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                    .setValue(BlockStateProperties.BED_PART, BedPart.FOOT);
            put(level, o, -2, 2, z, foot);
            put(level, o, -2, 2, z + 1, foot.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        }
        for (int z = -38; z <= 38; z += 6) {
            put(level, o, -4, 2, z, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            put(level, o, 4, 2, z, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        }
        for (int z = -40; z <= 40; z += 8) put(level, o, 0, 8, z, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static void buildTradingHall(ServerLevel level, BlockPos o) {
        BlockState[] stations = {
            Blocks.LECTERN.defaultBlockState(), Blocks.COMPOSTER.defaultBlockState(),
            Blocks.BLAST_FURNACE.defaultBlockState(), Blocks.SMITHING_TABLE.defaultBlockState()
        };
        for (int i = 0; i < 4; i++) {
            int z = 2 + i * 8;
            booth(level, o, -3, z, stations[i]);
            booth(level, o, 3, z, stations[i]);
        }
        // Дополнительные торговые кабинки с рабочими местами.
        for (int i = 0; i < 4; i++) {
            int z = -6 - i * 7;
            booth(level, o, -3, z, stations[i]);
            booth(level, o, 3, z, stations[i]);
        }
    }

    private static void booth(ServerLevel level, BlockPos o, int x, int z, BlockState workstation) {
        put(level, o, x, 2, z, workstation);
        put(level, o, x, 3, z, state("white_concrete"));
        put(level, o, x, 4, z, state("white_concrete"));
        put(level, o, x, 2, z+1, state("blue_carpet"));
        put(level, o, x, 5, z, Blocks.SEA_LANTERN.defaultBlockState());
        put(level, o, x + (x < 0 ? 1 : -1), 2, z, Blocks.IRON_TRAPDOOR.defaultBlockState());
    }

    private static void put(ServerLevel level, BlockPos origin, int x, int y, int z, BlockState state) {
        level.setBlock(origin.offset(x, y, z), state, 3);
    }
}
