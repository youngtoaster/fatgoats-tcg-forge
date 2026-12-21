package com.fatgoats.tcg.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class AstralGoatEntity extends PathfinderMob {
    @Nullable
    private UUID ownerUUID;
    private float orbitAngle;

    public AstralGoatEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.orbitAngle = level.random.nextFloat() * 6.28f;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.ownerUUID = uuid;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        this.orbitAngle += 0.045f;
        this.fallDistance = 0.0f;

        if (!level().isClientSide && ownerUUID != null && level() instanceof ServerLevel sl) {
            Player owner = sl.getPlayerByUUID(ownerUUID);
            if (owner != null) {
                double targetX = owner.getX() + Math.cos(orbitAngle) * 1.45;
                double targetY = owner.getY() + 1.55 + Math.sin(orbitAngle * 2.0) * 0.22;
                double targetZ = owner.getZ() + Math.sin(orbitAngle) * 1.45;

                Vec3 diff = new Vec3(targetX - getX(), targetY - getY(), targetZ - getZ());
                if (diff.lengthSqr() > 256.0) {
                    moveTo(targetX, targetY, targetZ, owner.getYRot(), 0);
                } else {
                    setDeltaMovement(diff.scale(0.18));
                    float yaw = (float) (Math.atan2(-diff.x, diff.z) * (180.0 / Math.PI));
                    if (diff.horizontalDistanceSqr() > 0.002) setYRot(yaw);
                    yBodyRot = getYRot();
                    yHeadRot = getYRot();
                }

                if (tickCount % 6 == 0) {
                    sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.35, getZ(), 1, 0.18, 0.18, 0.18, 0.005);
                }
                if (tickCount % 40 == 0) {
                    owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 80, 0, true, false, true));
                    owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0, true, false, true));
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUUID != null) tag.putUUID("OwnerUUID", ownerUUID);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OwnerUUID")) ownerUUID = tag.getUUID("OwnerUUID");
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
