package com.example.magicwand.airliner;

import com.example.magicwand.building.Building;
import com.example.magicwand.building.BuildingPlacer;
import com.example.magicwand.building.BuildingSites;
import com.example.magicwand.building.Buildings;
import com.example.magicwand.schematics.SchematicCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Чертёж-каталог построек.
 * ПКМ по воздуху - листать каталог (Shift - назад).
 * ПКМ по блоку - начать постройку: этот блок становится левым задним углом, постройка идёт вперёд и вправо.
 * ПКМ по любому блоку уже начатой постройки - построить следующий этап.
 */
public class AirlinerBlueprintItem extends Item {
    public AirlinerBlueprintItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            Building building = SchematicCatalog.cycle(serverPlayer, player.isShiftKeyDown() ? -1 : 1);
            describe(serverPlayer, building);
        }
        return InteractionResult.SUCCESS;
    }

    private static void describe(ServerPlayer player, Building building) {
        player.sendSystemMessage(Component.literal("§6[Каталог] " + building.name()
                + " §7(" + building.width() + "x" + building.length() + "x" + building.height() + ")"));
        player.sendSystemMessage(Component.literal("§7" + building.description()));
        StringBuilder stages = new StringBuilder("§7Этапы: ");
        for (int i = 0; i < building.stages(); i++) {
            if (i > 0) stages.append(", ");
            stages.append(i + 1).append(") ").append(building.stageNames()[i]);
        }
        player.sendSystemMessage(Component.literal(stages.toString()));
        player.sendSystemMessage(Component.literal("§7ПКМ по земле: кликнутый блок = левый задний угол, постройка идёт вперёд и вправо. Материалы: /schematics info"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.PASS;

        String dimension = serverLevel.dimension().toString();
        BlockPos clicked = context.getClickedPos();

        Building building;
        BlockPos origin;
        Direction facing;
        int done;

        BuildingSites.Site site = BuildingSites.findContaining(dimension, clicked);
        if (site != null) {
            building = Buildings.byId(site.buildingId());
            if (building == null) {
                player.sendSystemMessage(Component.literal("§cЭта постройка неизвестна каталогу: " + site.buildingId()));
                return InteractionResult.FAIL;
            }
            origin = site.origin();
            facing = site.facing();
            done = site.stage();
        } else {
            building = SchematicCatalog.selected(player);
            origin = clicked.above();
            facing = context.getHorizontalDirection();
            done = 0;
            if (BuildingSites.overlaps(dimension, building, origin, facing)) {
                player.sendSystemMessage(Component.literal("§cЗдесь пересечение с другой постройкой. Выбери другое место."));
                return InteractionResult.FAIL;
            }
        }

        if (done >= building.stages()) {
            player.sendSystemMessage(Component.literal("§a" + building.name() + " уже полностью построена."));
            return InteractionResult.SUCCESS;
        }

        int next = done + 1;
        List<BuildingPlacer.Cost> costs = BuildingPlacer.costs(building, next);
        boolean creative = player.getAbilities().instabuild;
        if (!creative && !hasAll(player.getInventory(), costs)) {
            player.sendSystemMessage(Component.literal("§cНе хватает материалов для этапа " + next + " (" + building.stageNames()[next - 1] + "). Нужно:"));
            for (BuildingPlacer.Cost cost : costs) {
                int have = count(player.getInventory(), cost.item());
                if (have < cost.count()) {
                    player.sendSystemMessage(Component.literal("§7- " + cost.count() + " x " + BuildingPlacer.itemName(cost.item()) + " (есть " + have + ")"));
                }
            }
            return InteractionResult.FAIL;
        }

        if (!creative) consume(player.getInventory(), costs);
        BuildingPlacer.place(serverLevel, origin, facing, building.cells(next));
        BuildingSites.record(dimension, origin, facing, building.id(), next);

        player.sendSystemMessage(Component.literal("§aГотово: этап " + next + "/" + building.stages() + " — " + building.stageNames()[next - 1] + "."));
        if (next < building.stages()) {
            player.sendSystemMessage(Component.literal("§7Для следующего этапа нажми чертежом на любой блок этой постройки."));
        } else {
            player.sendSystemMessage(Component.literal("§a" + building.name() + " готова! Жителей нужно привести и поселить в ячейки у рабочих блоков."));
        }
        return InteractionResult.SUCCESS;
    }

    private static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static boolean hasAll(Inventory inventory, List<BuildingPlacer.Cost> costs) {
        for (BuildingPlacer.Cost cost : costs) if (count(inventory, cost.item()) < cost.count()) return false;
        return true;
    }

    private static void consume(Inventory inventory, List<BuildingPlacer.Cost> costs) {
        for (BuildingPlacer.Cost cost : costs) {
            int remaining = cost.count();
            for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.is(cost.item())) continue;
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
        }
    }
}
