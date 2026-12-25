package com.fatgoats.tcg.network;

import com.fatgoats.tcg.block.CardDisplayBlock;
import com.fatgoats.tcg.block.CardDisplayBlockEntity;
import com.fatgoats.tcg.data.CardHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SDisplayActionPacket(BlockPos pos, int action, int slot, int source) {
    public static final int TOGGLE_SLOT = 0;   // Insert held card or extract slot card
    public static final int FLIP_SLOT = 1;
    public static final int QUICK_FILL = 2;
    public static final int RETRIEVE_ALL = 3;
    public static final int TOGGLE_LIGHT = 4;
    public static final int CYCLE_SPIN = 5;
    public static final int TOGGLE_BOB = 6;
    public static final int CYCLE_AURA = 7;
    public static final int TOGGLE_LABEL = 8;

    public static void encode(C2SDisplayActionPacket pkt, FriendlyByteBuf buf) {
        buf.writeBlockPos(pkt.pos);
        buf.writeVarInt(pkt.action);
        buf.writeVarInt(pkt.slot);
        buf.writeVarInt(pkt.source);
    }

    public static C2SDisplayActionPacket decode(FriendlyByteBuf buf) {
        return new C2SDisplayActionPacket(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2SDisplayActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || sp.blockPosition().distSqr(pkt.pos) > 100.0) return;
            BlockEntity be = sp.level().getBlockEntity(pkt.pos);
            if (!(be instanceof CardDisplayBlockEntity display)) return;

            switch (pkt.action) {
                case TOGGLE_SLOT -> {
                    if (pkt.slot < 0 || pkt.slot >= display.getSlotCount()) return;
                    ItemStack cur = display.getCard(pkt.slot);
                    if (!cur.isEmpty()) {
                        if (pkt.source!=-1) return;
                        ItemStack out = cur.copy();
                        display.setCard(pkt.slot, ItemStack.EMPTY);
                        if (!sp.getInventory().add(out)) sp.drop(out, false);
                        sp.level().playSound(null, pkt.pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8f, 1.0f);
                    } else {
                        if (pkt.source<0 || pkt.source>=sp.getInventory().getContainerSize()) return;
                        ItemStack selected = sp.getInventory().getItem(pkt.source);
                        if (!CardHelper.isCard(selected) || CardHelper.isTrophyPhoto(selected)) return;
                        display.setCard(pkt.slot,selected);
                        if (!sp.isCreative()) selected.shrink(1);
                        sp.level().playSound(null,pkt.pos,SoundEvents.ITEM_FRAME_ADD_ITEM,SoundSource.BLOCKS,.8f,1.1f);
                    }
                }
                case FLIP_SLOT -> {
                    display.flipCard(pkt.slot);
                    sp.level().playSound(null, pkt.pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8f, 1.1f);
                }
                case QUICK_FILL -> {
                    for (int slot = 0; slot < display.getSlotCount(); slot++) {
                        if (!display.getCard(slot).isEmpty()) continue;
                        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                            ItemStack s = sp.getInventory().getItem(i);
                            if (CardHelper.isCard(s) && !CardHelper.isTrophyPhoto(s)) {
                                display.setCard(slot, s);
                                if (!sp.isCreative()) s.shrink(1);
                                break;
                            }
                        }
                    }
                    sp.level().playSound(null, pkt.pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.9f, 1.2f);
                }
                case RETRIEVE_ALL -> {
                    for (int slot = 0; slot < display.getSlotCount(); slot++) {
                        ItemStack s = display.getCard(slot);
                        if (!s.isEmpty()) {
                            ItemStack copy = s.copy();
                            display.setCard(slot, ItemStack.EMPTY);
                            if (!sp.getInventory().add(copy)) sp.drop(copy, false);
                        }
                    }
                    sp.level().playSound(null, pkt.pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.9f, 0.95f);
                }
                case TOGGLE_LIGHT -> {
                    BlockState state = sp.level().getBlockState(pkt.pos);
                    if (state.hasProperty(CardDisplayBlock.LIT)) {
                        boolean next = !state.getValue(CardDisplayBlock.LIT);
                        sp.level().setBlock(pkt.pos, state.setValue(CardDisplayBlock.LIT, next), 3);
                        sp.level().playSound(null, pkt.pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7f, next ? 1.4f : 0.9f);
                    }
                }
                case CYCLE_SPIN -> {
                    display.cycleSpinMode();
                    sp.level().playSound(null, pkt.pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6f, 1.25f);
                }
                case TOGGLE_BOB -> {
                    display.toggleBobbing();
                    sp.level().playSound(null, pkt.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5f, 1.35f);
                }
                case CYCLE_AURA -> {
                    display.cycleAuraColor();
                    sp.level().playSound(null, pkt.pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.55f, 1.3f);
                }
                case TOGGLE_LABEL -> {
                    display.toggleShowLabel();
                    sp.level().playSound(null, pkt.pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6f, 1.1f);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
