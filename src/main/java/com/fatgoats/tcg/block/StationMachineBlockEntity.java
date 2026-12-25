package com.fatgoats.tcg.block;

import com.fatgoats.tcg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Animated state holder for BOTH the 3D Gacha Machine AND 3D Vending Stand!
 * Syncs live coin inserts (with actor UUID so 1st-person, 3rd-person & nearby players see it!),
 * crank spins, gantry dispenses, card sales & prize labels to ALL nearby players!
 */
public class StationMachineBlockEntity extends BlockEntity {
    public static final int ANIM_IDLE = 0;
    public static final int ANIM_GACHA = 1;
    public static final int ANIM_BUY_PACK = 2;
    public static final int ANIM_BUY_GOD = 3;
    public static final int ANIM_SELL_CARD = 4;
    public static final int ANIM_FUSION = 5;

    /** Duration (ms) of the player coin-insert / card-slide intro before the machine activates. */
    public static final long COIN_INSERT_MS = 780L;

    private int animKind = ANIM_IDLE;
    private int animSeq = 0;
    private int prizeColor = 0xF5D07A;
    private String prizeLabel = "";
    private String prizeCardId = "";
    private boolean prizeFoil = false;
    @Nullable
    private UUID actorUuid = null;
    private long clientAnimStartMs = 0L;
    private int seenSeq = 0;

    public StationMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STATION_MACHINE.get(), pos, state);
    }

    public void triggerAnim(int kind, int color, String label, String cardId) {
        triggerAnim(kind, color, label, cardId, false, null);
    }

    public void triggerAnim(int kind, int color, String label, String cardId, boolean foil, @Nullable UUID actor) {
        this.animKind = kind;
        this.prizeColor = color;
        this.prizeLabel = label == null ? "" : label;
        this.prizeCardId = cardId == null ? "" : cardId;
        this.prizeFoil = foil;
        this.actorUuid = actor;
        this.animSeq++;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public int getAnimKind() { return animKind; }
    public int getAnimSeq() { return animSeq; }
    public int getPrizeColor() { return prizeColor; }
    public String getPrizeLabel() { return prizeLabel; }
    public String getPrizeCardId() { return prizeCardId; }
    public boolean isPrizeFoil() { return prizeFoil; }
    @Nullable public UUID getActorUuid() { return actorUuid; }

    public long getClientAnimElapsedMs() {
        if (animKind == ANIM_IDLE || clientAnimStartMs == 0L) return Long.MAX_VALUE;
        return System.currentTimeMillis() - clientAnimStartMs;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("AnimKind", animKind);
        tag.putInt("AnimSeq", animSeq);
        tag.putInt("PrizeCol", prizeColor);
        tag.putString("PrizeLabel", prizeLabel);
        tag.putString("PrizeCard", prizeCardId);
        tag.putBoolean("PrizeFoil", prizeFoil);
        if (actorUuid != null) tag.putUUID("ActorUuid", actorUuid);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        animKind = tag.getInt("AnimKind");
        int nextSeq = tag.getInt("AnimSeq");
        prizeColor = tag.getInt("PrizeCol");
        prizeLabel = tag.getString("PrizeLabel");
        prizeCardId = tag.getString("PrizeCard");
        prizeFoil = tag.getBoolean("PrizeFoil");
        actorUuid = tag.hasUUID("ActorUuid") ? tag.getUUID("ActorUuid") : null;
        if (nextSeq != seenSeq) {
            seenSeq = nextSeq;
            animSeq = nextSeq;
            if (animKind != ANIM_IDLE) {
                clientAnimStartMs = System.currentTimeMillis();
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        // Tall 2-block arcade cabinets + floating dispense labels, flying coins & capsule bursts
        return new AABB(worldPosition).inflate(2.2, 2.5, 2.2);
    }
}
