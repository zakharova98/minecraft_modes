package com.example.magicwand;

import java.util.function.Supplier;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class FlashlightItem extends Item {

    private final Supplier<Item> nextState;
    private final boolean turnsOn;

    public FlashlightItem(Properties properties, Supplier<Item> nextState, boolean turnsOn) {
        super(properties);
        this.nextState = nextState;
        this.turnsOn = turnsOn;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel) {
            player.setItemInHand(hand, new ItemStack(nextState.get()));
            level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK,
                    SoundSource.PLAYERS, 0.6F, turnsOn ? 1.3F : 0.8F);
        }
        return InteractionResult.SUCCESS;
    }
}
