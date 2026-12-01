package com.example.magicwand;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Еда или напиток, который после употребления даёт свой эффект. */
public class EffectFoodItem extends Item {

    private final Holder<MobEffect> effect;
    private final int durationTicks;
    private final int amplifier;

    public EffectFoodItem(Properties properties, Holder<MobEffect> effect, int durationTicks, int amplifier) {
        super(properties);
        this.effect = effect;
        this.durationTicks = durationTicks;
        this.amplifier = amplifier;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (level instanceof ServerLevel) {
            entity.addEffect(new MobEffectInstance(effect, durationTicks, amplifier));
        }
        return result;
    }
}
