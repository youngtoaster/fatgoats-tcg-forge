package com.fatgoats.tcg.block;

import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public enum DisplayType {
    STAND(1, 0.72f, true, false, false),
    WALL(1, 0.72f, false, false, false),
    GLASS_CASE(1, 0.56f, true, true, false),
    HOLOGRAM(1, 0.58f, true, false, true),
    SLAB_STAND(1, 0.68f, true, false, false),
    MULTI_CASE(4, 0.36f, true, true, false),
    BINDER(4, 0.32f, false, false, false),
    HALL_OF_FAME(1, 0.72f, true, true, true);

    public final int slotCount;
    public final float cardScale;
    public final boolean rotatesWithBlock;
    public final boolean hasGlassDome;
    public final boolean isHologram;

    DisplayType(int slotCount, float cardScale, boolean rotatesWithBlock, boolean hasGlassDome, boolean isHologram) {
        this.slotCount = slotCount;
        this.cardScale = cardScale;
        this.rotatesWithBlock = rotatesWithBlock;
        this.hasGlassDome = hasGlassDome;
        this.isHologram = isHologram;
    }

    public VoxelShape shape(net.minecraft.core.Direction facing) {
        return switch (this) {
            case STAND, SLAB_STAND -> Shapes.box(0.125, 0.0, 0.125, 0.875, 0.92, 0.875);
            case GLASS_CASE -> Shapes.box(0.125, 0.0, 0.125, 0.875, 1.0, 0.875);
            case HOLOGRAM -> Shapes.box(0.125, 0.0, 0.125, 0.875, 1.12, 0.875);
            case WALL -> switch (facing) {
                case NORTH -> Shapes.box(0.1, 0.08, 0.78, 0.9, 0.98, 1.0);
                case SOUTH -> Shapes.box(0.1, 0.08, 0.0, 0.9, 0.98, 0.22);
                case WEST -> Shapes.box(0.78, 0.08, 0.1, 1.0, 0.98, 0.9);
                case EAST -> Shapes.box(0.0, 0.08, 0.1, 0.22, 0.98, 0.9);
                default -> Shapes.box(0.1, 0.08, 0.78, 0.9, 0.98, 1.0);
            };
            case MULTI_CASE -> Shapes.box(0.04, 0.0, 0.04, 0.96, 1.0, 0.96);
            case BINDER -> Shapes.box(0.06, 0.0, 0.06, 0.94, 0.65, 0.94);
            case HALL_OF_FAME -> Shapes.box(0.06, 0.0, 0.06, 0.94, 1.52, 0.94);
        };
    }
}
