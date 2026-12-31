package com.blockguns;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class Effects {
    private static final Map<ServerPlayer, LivingEntity> HELD = new HashMap<>();
    private static final Map<LivingEntity, Integer> FROZEN = new HashMap<>();

    static void grab(ServerPlayer p, LivingEntity t) { HELD.put(p, t); }

    static boolean release(ServerPlayer p, boolean throwIt) {
        LivingEntity t = HELD.remove(p);
        if (t == null) return false;
        t.setDeltaMovement(throwIt ? p.getLookAngle().scale(2.5) : Vec3.ZERO);
        t.hurtMarked = true;
        t.fallDistance = 0;
        return true;
    }

    static void freeze(LivingEntity t, int ticks) {
        FROZEN.put(t, ticks);
        t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 10));
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 10));
    }

    static void tick() {
        HELD.entrySet().removeIf(e -> {
            ServerPlayer p = e.getKey();
            LivingEntity t = e.getValue();
            if (!p.isAlive() || p.hasDisconnected() || !t.isAlive() || p.level() != t.level()
                    || !p.getMainHandItem().is(BlockGuns.GRAVITY)) return true;
            Vec3 goal = p.getEyePosition().add(p.getLookAngle().scale(4)).add(0, -t.getBbHeight() / 2, 0);
            t.setDeltaMovement(goal.subtract(t.position()).scale(0.4));
            t.hurtMarked = true;
            t.fallDistance = 0;
            GunItem.beam((ServerLevel) p.level(), p, t.getBoundingBox().getCenter(), ParticleTypes.END_ROD);
            return false;
        });
        FROZEN.entrySet().removeIf(e -> {
            LivingEntity t = e.getKey();
            int left = e.getValue() - 1;
            e.setValue(left);
            if (left <= 0 || !t.isAlive()) return true;
            t.setDeltaMovement(0, Math.min(0, t.getDeltaMovement().y), 0);
            t.hurtMarked = true;
            t.setTicksFrozen(t.getTicksRequiredToFreeze());
            if (left % 5 == 0) ((ServerLevel) t.level()).sendParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getY() + 1, t.getZ(), 8, 0.4, 0.8, 0.4, 0);
            return false;
        });
    }

    static void clear() { HELD.clear(); FROZEN.clear(); }
}
