package com.ben10;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.joml.Vector3f;

public class OmnitrixItem extends Item {
    public OmnitrixItem(Settings settings) {
        super(settings);
    }

    public static Alien selected(ItemStack stack) {
        int v = stack.getOrDefault(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(1)).value();
        Alien[] all = Alien.values();
        return all[Math.floorMod(v - 1, all.length)];
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity sp)) return TypedActionResult.success(stack);
        Alien active = Transformations.get(sp);
        if (user.isSneaking()) {
            if (active != null) {
                Transformations.revert(sp, false);
            } else {
                Alien next = selected(stack).next();
                stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(next.ordinal() + 1));
                sp.sendMessage(Text.literal("Omnitrix: " + next.title).withColor(next.color), true);
                sp.getServerWorld().playSound(null, sp.getBlockPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.8f, 1.6f);
            }
        } else if (active != null) {
            Transformations.ability(sp, active);
            sp.getItemCooldownManager().set(this, 60);
        } else {
            Transformations.transform(sp, selected(stack));
        }
        return TypedActionResult.success(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (selected && world instanceof ServerWorld sw && world.getTime() % 4 == 0) {
            Alien a = selected(stack);
            Vector3f c = new Vector3f(((a.color >> 16) & 255) / 255f, ((a.color >> 8) & 255) / 255f, (a.color & 255) / 255f);
            sw.spawnParticles(new DustParticleEffect(c, 0.8f), entity.getX(), entity.getY() + 1.1, entity.getZ(), 1, 0.35, 0.4, 0.35, 0);
        }
        super.inventoryTick(stack, world, entity, slot, selected);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }
}
