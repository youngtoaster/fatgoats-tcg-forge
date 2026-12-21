package com.fatgoats.tcg.network;

import com.fatgoats.tcg.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2COpenScreenPacket(int kind, CompoundTag payload) {
    public static final int BINDER = 0;
    public static final int INSPECTOR = 1;
    public static final int BOOSTER = 2;
    public static final int GRADING = 3;
    public static final int DUEL = 4;
    public static final int MERCHANT = 5;
    public static final int MULTI_DISPLAY = 6;
    public static final int GRADE_RESULT = 7;
    public static final int CARD_TOOL_PICKER = 8;
    public static final int VENDING = 9;
    public static final int FUSION = 10;
    public static final int GACHA = 11;
    public static final int PRIZE = 12;

    public static S2COpenScreenPacket gachaOrSpecial(int kind, BlockPos pos) {
        CompoundTag t = new CompoundTag();
        t.putInt("X", pos.getX());
        t.putInt("Y", pos.getY());
        t.putInt("Z", pos.getZ());
        return new S2COpenScreenPacket(kind, t);
    }

    public static S2COpenScreenPacket cardToolPicker(int toolKind) {
        CompoundTag t = new CompoundTag();
        t.putInt("ToolKind", toolKind);
        return new S2COpenScreenPacket(CARD_TOOL_PICKER, t);
    }

    public static S2COpenScreenPacket binder() {
        return new S2COpenScreenPacket(BINDER, new CompoundTag());
    }

    public static S2COpenScreenPacket inspector(String cardId, boolean foil, int grade, boolean fromBinder) {
        CompoundTag t = new CompoundTag();
        t.putString("Id", cardId);
        t.putBoolean("Foil", foil);
        t.putInt("Grade", grade);
        t.putBoolean("FromBinder", fromBinder);
        return new S2COpenScreenPacket(INSPECTOR, t);
    }

    public static S2COpenScreenPacket booster(CompoundTag pulls) {
        return new S2COpenScreenPacket(BOOSTER, pulls);
    }

    public static S2COpenScreenPacket grading() {
        return new S2COpenScreenPacket(GRADING, new CompoundTag());
    }

    public static S2COpenScreenPacket gradeResult(String cardId, int grade, boolean foil) {
        CompoundTag t = new CompoundTag();
        t.putString("Id", cardId);
        t.putInt("Grade", grade);
        t.putBoolean("Foil", foil);
        return new S2COpenScreenPacket(GRADE_RESULT, t);
    }

    public static S2COpenScreenPacket duelArena(BlockPos pos) {
        CompoundTag t = new CompoundTag();
        t.putInt("X", pos.getX());
        t.putInt("Y", pos.getY());
        t.putInt("Z", pos.getZ());
        return new S2COpenScreenPacket(DUEL, t);
    }

    public static S2COpenScreenPacket merchant(int entityId) {
        CompoundTag t = new CompoundTag();
        t.putInt("EntityId", entityId);
        return new S2COpenScreenPacket(MERCHANT, t);
    }

    public static S2COpenScreenPacket multiDisplay(BlockPos pos) {
        CompoundTag t = new CompoundTag();
        t.putInt("X", pos.getX());
        t.putInt("Y", pos.getY());
        t.putInt("Z", pos.getZ());
        return new S2COpenScreenPacket(MULTI_DISPLAY, t);
    }

    public static void encode(S2COpenScreenPacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.kind);
        buf.writeNbt(pkt.payload);
    }

    public static S2COpenScreenPacket decode(FriendlyByteBuf buf) {
        int kind = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        return new S2COpenScreenPacket(kind, tag == null ? new CompoundTag() : tag);
    }

    public static void handle(S2COpenScreenPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openScreen(pkt.kind, pkt.payload))
        );
        ctx.get().setPacketHandled(true);
    }
}
