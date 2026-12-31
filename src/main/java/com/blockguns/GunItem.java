package com.blockguns;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class GunItem extends Item {
    public enum Type { GRAVITY, FREEZE, FIRE }
    private final Type type;

    public GunItem(Type type, Properties p) { super(p); this.type = type; }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(level instanceof ServerLevel world) || !(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        switch (type) {
            case GRAVITY -> {
                if (Effects.release(player, player.isShiftKeyDown())) { sound(world, player, SoundEvents.BEACON_DEACTIVATE); break; }
                LivingEntity t = aim(world, player, 24);
                if (t != null) { Effects.grab(player, t); sound(world, player, SoundEvents.BEACON_ACTIVATE); }
            }
            case FREEZE -> {
                for (LivingEntity t : world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16), e -> e != player && e.isAlive())) {
                    Effects.freeze(t, 160);
                    beam(world, player, t.getBoundingBox().getCenter(), ParticleTypes.SNOWFLAKE);
                }
                sound(world, player, SoundEvents.GLASS_BREAK);
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 100);
            }
            case FIRE -> {
                LivingEntity t = aim(world, player, 24);
                Vec3 end = t != null ? t.getBoundingBox().getCenter() : player.getEyePosition().add(player.getLookAngle().scale(12));
                beam(world, player, end, ParticleTypes.FLAME);
                if (t != null) {
                    t.igniteForSeconds(6);
                    t.hurtServer(world, world.damageSources().inFire(), 4);
                }
                sound(world, player, SoundEvents.FIRECHARGE_USE);
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 10);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static LivingEntity aim(ServerLevel world, ServerPlayer p, double range) {
        Vec3 from = p.getEyePosition();
        Vec3 to = from.add(p.getLookAngle().scale(range));
        to = world.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, from, to, p.getBoundingBox().expandTowards(to.subtract(from)).inflate(1),
                (Entity e) -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(), from.distanceToSqr(to));
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    static void beam(ServerLevel world, ServerPlayer p, Vec3 end, ParticleOptions particle) {
        Vec3 start = p.getEyePosition().add(p.getLookAngle()).add(0, -0.3, 0);
        Vec3 d = end.subtract(start);
        int steps = (int) (d.length() * 3) + 1;
        for (int i = 0; i <= steps; i++) {
            Vec3 v = start.add(d.scale((double) i / steps));
            world.sendParticles(particle, v.x, v.y, v.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }

    private static void sound(ServerLevel world, ServerPlayer p, SoundEvent s) {
        world.playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 1, 1.4f);
    }
}
