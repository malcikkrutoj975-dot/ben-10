package com.ben10;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Transformations {
    private record Active(Alien alien, int endTick) {}

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static final int DURATION = 1200;   // 60 s
    private static final int RECHARGE = 200;    // 10 s

    private Transformations() {}

    public static Alien get(PlayerEntity p) {
        Active a = ACTIVE.get(p.getUuid());
        return a == null ? null : a.alien();
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Transformations::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUuid()));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClient() && get(player) == Alien.HEATBLAST) entity.setOnFireFor(6);
            return ActionResult.PASS;
        });
    }

    private static DustParticleEffect dust(int rgb, float size) {
        return new DustParticleEffect(new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f), size);
    }

    private static void sound(ServerWorld w, BlockPos p, SoundEvent s, float vol, float pitch) {
        w.playSound(null, p, s, SoundCategory.PLAYERS, vol, pitch);
    }

    public static void transform(ServerPlayerEntity p, Alien alien) {
        ServerWorld w = p.getServerWorld();
        int now = p.server.getTicks();
        ACTIVE.put(p.getUuid(), new Active(alien, now + DURATION));
        for (StatusEffectInstance ef : alien.effects()) p.addStatusEffect(ef);
        double x = p.getX(), y = p.getY(), z = p.getZ();
        for (int i = 0; i < 60; i++) {
            double a = i * 0.45, h = i * 0.035;
            w.spawnParticles(dust(0x33FF44, 1.6f), x + Math.cos(a) * 1.1, y + h, z + Math.sin(a) * 1.1, 1, 0, 0, 0, 0);
            w.spawnParticles(dust(0x33FF44, 1.6f), x + Math.cos(a + Math.PI) * 1.1, y + h, z + Math.sin(a + Math.PI) * 1.1, 1, 0, 0, 0, 0);
        }
        w.spawnParticles(ParticleTypes.FLASH, x, y + 1, z, 1, 0, 0, 0, 0);
        w.spawnParticles(ParticleTypes.END_ROD, x, y + 1, z, 60, 0.4, 0.8, 0.4, 0.25);
        w.spawnParticles(dust(alien.color, 2.2f), x, y + 1, z, 80, 0.5, 0.9, 0.5, 0.1);
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(p.getPos());
            bolt.setCosmetic(true);
            w.spawnEntity(bolt);
        }
        sound(w, p.getBlockPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 1f, 1.5f);
        sound(w, p.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.6f, 1.2f);
        p.sendMessage(Text.literal("It's hero time!  " + alien.title.toUpperCase()).withColor(alien.color), true);
    }

    public static void revert(ServerPlayerEntity p, boolean timedOut) {
        Active a = ACTIVE.remove(p.getUuid());
        if (a == null) return;
        for (StatusEffectInstance ef : a.alien().effects()) p.removeStatusEffect(ef.getEffectType());
        ServerWorld w = p.getServerWorld();
        w.spawnParticles(dust(0xFF2020, 1.8f), p.getX(), p.getY() + 1, p.getZ(), 70, 0.5, 0.9, 0.5, 0.1);
        w.spawnParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.7, 0.4, 0.05);
        sound(w, p.getBlockPos(), SoundEvents.BLOCK_BEACON_DEACTIVATE, 1f, 1.4f);
        p.getItemCooldownManager().set(BenTenMod.OMNITRIX, timedOut ? RECHARGE : 40);
        p.sendMessage(Text.literal(timedOut ? "Omnitrix timed out - recharging..." : "Back to human").withColor(0xFF5050), true);
    }

    private static void tick(MinecraftServer s) {
        if (ACTIVE.isEmpty()) return;
        int t = s.getTicks();
        for (ServerPlayerEntity p : s.getPlayerManager().getPlayerList()) {
            Active a = ACTIVE.get(p.getUuid());
            if (a == null) continue;
            if (!p.isAlive()) { ACTIVE.remove(p.getUuid()); continue; }
            if (t >= a.endTick()) { revert(p, true); continue; }
            if (t % 20 == 0) for (StatusEffectInstance ef : a.alien().effects()) p.addStatusEffect(ef);
            fx(p, a.alien(), t);
            int left = a.endTick() - t;
            if (left <= 200 && t % 20 == 0) {
                p.getServerWorld().spawnParticles(dust(0xFF2020, 1.2f), p.getX(), p.getY() + 2.1, p.getZ(), 6, 0.3, 0.1, 0.3, 0);
                sound(p.getServerWorld(), p.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 0.6f, 2f);
                p.sendMessage(Text.literal("Omnitrix timeout in " + (left / 20 + 1) + "s").withColor(0xFF5050), true);
            }
        }
    }

    private static void fx(ServerPlayerEntity p, Alien a, int t) {
        if (t % 2 != 0) return;
        ServerWorld w = p.getServerWorld();
        double x = p.getX(), y = p.getY(), z = p.getZ();
        switch (a) {
            case HEATBLAST -> {
                w.spawnParticles(ParticleTypes.FLAME, x, y + 1, z, 5, 0.3, 0.6, 0.3, 0.03);
                w.spawnParticles(ParticleTypes.SMALL_FLAME, x, y + 2.1, z, 3, 0.15, 0.1, 0.15, 0.04);
                if (t % 10 == 0) w.spawnParticles(ParticleTypes.LAVA, x, y + 1, z, 1, 0.3, 0.3, 0.3, 0);
            }
            case FOUR_ARMS -> {
                w.spawnParticles(dust(0xE03030, 1.2f), x, y + 1, z, 3, 0.35, 0.6, 0.35, 0);
                w.spawnParticles(ParticleTypes.CRIT, x, y + 1.2, z, 2, 0.4, 0.5, 0.4, 0.05);
            }
            case XLR8 -> {
                w.spawnParticles(ParticleTypes.CLOUD, x, y + 0.1, z, 3, 0.2, 0.05, 0.2, 0.01);
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, 4, 0.4, 0.6, 0.4, 0.2);
                w.spawnParticles(dust(0x3A8CFF, 1.1f), x, y + 0.9, z, 3, 0.3, 0.5, 0.3, 0);
            }
            case DIAMONDHEAD -> {
                w.spawnParticles(ParticleTypes.END_ROD, x, y + 1, z, 2, 0.4, 0.7, 0.4, 0.01);
                w.spawnParticles(dust(0x7FFFE8, 1.0f), x, y + 1, z, 3, 0.4, 0.7, 0.4, 0);
            }
            case GHOSTFREAK -> {
                w.spawnParticles(ParticleTypes.SOUL, x, y + 1, z, 3, 0.4, 0.7, 0.4, 0.02);
                w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y + 1, z, 2, 0.3, 0.6, 0.3, 0.02);
                w.spawnParticles(dust(0xB060FF, 1.0f), x, y + 1, z, 2, 0.4, 0.6, 0.4, 0);
            }
        }
    }

    public static void ability(ServerPlayerEntity p, Alien a) {
        ServerWorld w = p.getServerWorld();
        Vec3d look = p.getRotationVec(1f);
        Vec3d eye = p.getEyePos();
        BlockPos bp = p.getBlockPos();
        switch (a) {
            case HEATBLAST -> {
                for (int i = -1; i <= 1; i++) {
                    Vec3d d = look.rotateY(i * 0.2f);
                    SmallFireballEntity fb = new SmallFireballEntity(w, p, d.multiply(1.3));
                    fb.setPosition(p.getX() + d.x, p.getEyeY() - 0.2, p.getZ() + d.z);
                    w.spawnEntity(fb);
                }
                w.spawnParticles(ParticleTypes.FLAME, eye.x + look.x, eye.y + look.y, eye.z + look.z, 40, 0.3, 0.3, 0.3, 0.1);
                sound(w, bp, SoundEvents.ENTITY_BLAZE_SHOOT, 1f, 0.8f);
            }
            case FOUR_ARMS -> {
                Box box = p.getBoundingBox().expand(6, 2, 6);
                for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, box, x -> x != p && x.isAlive())) {
                    e.damage(w.getDamageSources().playerAttack(p), 10f);
                    Vec3d dir = e.getPos().subtract(p.getPos()).multiply(1, 0, 1).normalize();
                    e.addVelocity(dir.x * 1.2, 0.9, dir.z * 1.2);
                    e.velocityModified = true;
                }
                for (int i = 0; i < 48; i++) {
                    double ang = i * Math.PI / 24;
                    w.spawnParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(ang) * 3, p.getY() + 0.1, p.getZ() + Math.sin(ang) * 3, 1, 0, 0.05, 0, 0.1);
                    w.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.getX() + Math.cos(ang) * 5, p.getY() + 0.1, p.getZ() + Math.sin(ang) * 5, 1, 0, 0.05, 0, 0.02);
                }
                w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0);
                sound(w, bp, SoundEvents.BLOCK_ANVIL_LAND, 1.2f, 0.5f);
                sound(w, bp, SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1.2f, 0.6f);
            }
            case XLR8 -> {
                p.setVelocity(look.multiply(3.0).add(0, 0.1, 0));
                p.velocityModified = true;
                p.fallDistance = 0;
                for (int i = 0; i < 25; i++) {
                    Vec3d q = p.getPos().add(0, 1, 0).add(look.multiply(i * 0.2));
                    w.spawnParticles(dust(0x3A8CFF, 1.3f), q.x, q.y, q.z, 2, 0.1, 0.2, 0.1, 0);
                    w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y, q.z, 1, 0.1, 0.1, 0.1, 0.1);
                }
                sound(w, bp, SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.8f);
            }
            case DIAMONDHEAD -> {
                Set<LivingEntity> hit = new HashSet<>();
                for (int i = 1; i <= 24; i++) {
                    Vec3d q = eye.add(look.multiply(i * 0.8));
                    if (!w.getBlockState(BlockPos.ofFloored(q)).isAir()) break;
                    w.spawnParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 2, 0.1, 0.1, 0.1, 0.02);
                    w.spawnParticles(dust(0x7FFFE8, 1.4f), q.x, q.y, q.z, 3, 0.15, 0.15, 0.15, 0);
                    for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, new Box(q, q).expand(1.0), x -> x != p && x.isAlive())) {
                        if (hit.add(e)) e.damage(w.getDamageSources().playerAttack(p), 9f);
                    }
                }
                sound(w, bp, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 1.5f);
                sound(w, bp, SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.5f, 1f);
            }
            case GHOSTFREAK -> {
                Vec3d end = eye.add(look.multiply(9));
                BlockHitResult hr = w.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
                Vec3d dest = hr.getType() == HitResult.Type.MISS ? end : hr.getPos().subtract(look.multiply(0.7));
                w.spawnParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 40, 0.3, 0.6, 0.3, 0.1);
                p.requestTeleport(dest.x, dest.y - p.getStandingEyeHeight(), dest.z);
                p.fallDistance = 0;
                w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, dest.x, dest.y, dest.z, 40, 0.3, 0.6, 0.3, 0.1);
                w.spawnParticles(ParticleTypes.REVERSE_PORTAL, dest.x, dest.y, dest.z, 40, 0.3, 0.6, 0.3, 0.2);
                sound(w, bp, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1f, 0.6f);
            }
        }
    }
}
