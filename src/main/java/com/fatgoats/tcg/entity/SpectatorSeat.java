package com.fatgoats.tcg.entity;

import com.fatgoats.tcg.block.ColiseumPartBlock;
import com.fatgoats.tcg.block.ColiseumPlan;
import com.fatgoats.tcg.block.ColiseumPlan.Part;
import com.fatgoats.tcg.registry.ModBlocks;
import com.fatgoats.tcg.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A temporary vanilla riding attachment, created only for an occupied seat. */
public final class SpectatorSeat extends Entity {
    public SpectatorSeat(EntityType<? extends SpectatorSeat> type,Level level){
        super(type,level);
        noPhysics=true;
        setNoGravity(true);
        setInvisible(true);
    }

    public static void sit(Level level,BlockPos pos,Player player,Part part){
        if(player.isPassenger() || player.isSpectator() || !player.isAlive()
                || !pos.closerToCenterThan(player.position(),5))return;
        if(!level.getEntitiesOfClass(SpectatorSeat.class,new AABB(pos)).isEmpty()){
            player.displayClientMessage(Component.literal("Seat taken"),true);
            return;
        }
        var target=Vec3.atBottomCenterOf(pos).add(0,.5,0);
        if(!level.noCollision(player,player.getBoundingBox().move(target.subtract(player.position())))){
            player.displayClientMessage(Component.literal("This seat is blocked"),true);
            return;
        }
        var seat=new SpectatorSeat(ModEntities.SPECTATOR_SEAT.get(),level);
        float yaw=Direction.valueOf(part.name()).toYRot();
        // Seat orientation is cardinal, but spectators should look straight at the field.
        for(var chair:ColiseumPlan.SEATS){
            if(chair.part()!=part)continue;
            var core=pos.offset(-chair.x(),-chair.y(),-chair.z());
            if(level.hasChunkAt(core) && level.getBlockState(core).is(ModBlocks.ECLIPSE_ARENA.get())){
                yaw=(float)Math.toDegrees(Math.atan2(chair.x(),-chair.z()));
                break;
            }
        }
        seat.moveTo(pos.getX()+.5,pos.getY()+.04,pos.getZ()+.5,yaw,0);
        if(!level.addFreshEntity(seat))return;
        if(!player.startRiding(seat,true)){seat.discard();return;}
        seat.positionRider(player);
        player.setYRot(yaw);
        player.setYBodyRot(yaw);
        player.setYHeadRot(yaw);
        if(player instanceof net.minecraft.server.level.ServerPlayer sp)
            sp.connection.teleport(player.getX(),player.getY(),player.getZ(),yaw,5);
        player.displayClientMessage(Component.literal("Sneak to stand up"),true);
    }

    @Override public double getPassengersRidingOffset(){return .16;}
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider){
        // Stand on the cushion, clear of fans, risers and the next spectator.
        return Vec3.atBottomCenterOf(blockPosition()).add(0,.5,0);
    }
    @Override public void tick(){
        super.tick();
        if(level().isClientSide)return;
        var state=level().getBlockState(blockPosition());
        if(!isVehicle() || !state.is(ModBlocks.COLISEUM_PART.get()) || !state.getValue(ColiseumPartBlock.PART).seat()){
            ejectPassengers();
            discard();
        }
    }
    @Override protected void defineSynchedData(){}
    @Override protected void readAdditionalSaveData(CompoundTag nbt){}
    @Override protected void addAdditionalSaveData(CompoundTag nbt){}
}
