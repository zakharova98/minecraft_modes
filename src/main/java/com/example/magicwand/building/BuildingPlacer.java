package com.example.magicwand.building;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Превращает локальные блоки постройки в реальные блоки мира.
 * Локальная система: вперёд = направление взгляда игрока, вправо = справа от него.
 */
public final class BuildingPlacer {
    private BuildingPlacer() {}

    public record Cost(Item item, int count) {}

    public static BlockPos toWorld(BlockPos origin, Direction facing, int x, int y, int z) {
        Direction right = facing.getClockWise();
        return origin.offset(
                right.getStepX() * x + facing.getStepX() * z,
                y,
                right.getStepZ() * x + facing.getStepZ() * z);
    }

    /** Поворот относительно эталона, в котором "вперёд" = SOUTH. */
    private static Rotation rotationFor(Direction facing) {
        return switch (facing) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private static Direction localDirection(String mod) {
        return switch (mod) {
            case "face_back" -> Direction.NORTH;
            case "face_left" -> Direction.EAST;
            case "face_right" -> Direction.WEST;
            default -> Direction.SOUTH; // face_fwd
        };
    }

    public static Block blockOf(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:" + id));
    }

    public static Item itemOf(String blockId) {
        return blockOf(blockId).asItem();
    }

    private static BlockState withFacing(BlockState state, Direction direction) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, direction);
        }
        return state;
    }

    private static BlockState stateFor(Cell cell, Rotation rotation) {
        BlockState state = blockOf(cell.block()).defaultBlockState();
        String mod = cell.mod();
        if (mod.equals("bed_foot") || mod.equals("bed_head")) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                    .setValue(BlockStateProperties.BED_PART, mod.equals("bed_head") ? BedPart.HEAD : BedPart.FOOT);
        } else if (mod.startsWith("face_")) {
            state = withFacing(state, localDirection(mod));
        }
        return state.rotate(rotation);
    }

    public static void place(ServerLevel level, BlockPos origin, Direction facing, List<Cell> cells) {
        Rotation rotation = rotationFor(facing);
        for (Cell cell : cells) {
            BlockPos pos = toWorld(origin, facing, cell.x(), cell.y(), cell.z());
            level.setBlock(pos, stateFor(cell, rotation), 3);
        }
    }

    /** Стоимость стадии в предметах. Строки с пустыми предметами пропускаются. */
    public static List<Cost> costs(Building building, int stage) {
        List<Cost> result = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : building.cost(stage).entrySet()) {
            Item item = itemOf(entry.getKey());
            if (item == Items.AIR) continue;
            result.add(new Cost(item, entry.getValue()));
        }
        return result;
    }

    public static String itemName(Item item) {
        return item.getName(new ItemStack(item)).getString();
    }

    public static List<String> costLines(Building building, int stage) {
        List<String> lines = new ArrayList<>();
        for (Cost cost : costs(building, stage)) {
            int stacks = (cost.count() + 63) / 64;
            lines.add("- " + cost.count() + " x " + itemName(cost.item()) + (stacks > 1 ? " (" + stacks + " ст.)" : ""));
        }
        return lines;
    }
}
