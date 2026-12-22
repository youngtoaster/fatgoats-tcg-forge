package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.data.FlightSequence.Launch;
import net.minecraft.world.phys.Vec3;

/** A shared world anchor with a viewer-facing basis for the paper, slit, hand and fighter.
 * Pure geometry so the camera transforms can also run in headless tests. */
public record FlightFrame(Vec3 card,Vec3 side,Vec3 right,Vec3 up,Vec3 normal,float yaw,float elevation) {
    public static final float DEPTH=.72f;

    public static FlightFrame at(Launch launch,float lift,Vec3 eye,Vec3 camera) {
        Vec3 forward=Vec3.directionFromRotation(launch.pitch(),launch.yaw());
        Vec3 side=Vec3.directionFromRotation(0,launch.yaw()+90);
        Vec3 card=eye.add(forward.scale(launch.forward(lift)))
                .add(side.scale(launch.lateral(lift))).add(side.cross(forward).scale(launch.height(lift)));

        Vec3 toward=camera.subtract(card);
        float yaw=(float)Math.toDegrees(Math.atan2(toward.x,toward.z));
        float elevation=(float)Math.toDegrees(Math.atan2(toward.y,toward.horizontalDistance()));
        Vec3 normal=Vec3.directionFromRotation(-elevation,-yaw);
        Vec3 right=Vec3.directionFromRotation(0,-yaw-90);
        return new FlightFrame(card,side.scale(launch.side()),right,normal.cross(right),normal,yaw,elevation);
    }

    public Vec3 local(double x,double y,double z) {
        return card.add(right.scale(x)).add(up.scale(y)).add(normal.scale(z*DEPTH));
    }
}
