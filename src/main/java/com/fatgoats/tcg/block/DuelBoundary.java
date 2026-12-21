package com.fatgoats.tcg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The live board extends well beyond its anchor. Never place temporary blocks in a player's build. */
public final class DuelBoundary {
    private DuelBoundary() {}

    public static AABB field(BlockPos pos) {
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
        return new AABB(x - 2.64, pos.getY(), z - 3.04, x + 2.64, pos.getY() + 1.6, z + 3.04);
    }

    /** Resolve the shortest unobstructed way out, preserving motion along the edge and gravity. */
    public static void keepOutside(Entity entity, AABB area) {
        if (!(entity instanceof LivingEntity) || entity.isSpectator() || entity.noPhysics || entity.isPassenger()) return;
        AABB box = entity.getBoundingBox();
        if (!box.intersects(area)) return;
        Vec3 best = null;
        for (Vec3 offset : new Vec3[]{
                new Vec3(area.minX - box.maxX - 0.002, 0, 0),
                new Vec3(area.maxX - box.minX + 0.002, 0, 0),
                new Vec3(0, 0, area.minZ - box.maxZ - 0.002),
                new Vec3(0, 0, area.maxZ - box.minZ + 0.002)}) {
            if (best != null && best.lengthSqr() <= offset.lengthSqr()) continue;
            if (entity.level().noCollision(entity, box.expandTowards(offset).deflate(1e-6))) best = offset;
        }
        if (best == null) return;
        Vec3 out = entity.position().add(best);
        if (entity instanceof ServerPlayer player) player.teleportTo(out.x, out.y, out.z);
        else entity.setPos(out);
        Vec3 speed = entity.getDeltaMovement();
        entity.setDeltaMovement(best.x == 0 ? speed.x : 0, speed.y, best.z == 0 ? speed.z : 0);
        if (entity instanceof Mob mob && !entity.level().isClientSide) mob.getNavigation().stop();
    }
}
