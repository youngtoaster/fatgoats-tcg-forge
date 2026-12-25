package com.fatgoats.tcg.network;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.SleeveApplication;
import com.fatgoats.tcg.item.RelicStaffItem;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.Random;
import java.util.function.Supplier;

/**
 * Shared server-validated packet for all 6 interactive inventory card pickers:
 *   0 = Card Minting Cream (+1 grade on PSA 1-9)
 *   1 = Holographic Foil Spray (coat un-foiled card in Foil)
 *   2 = Card Cracker (de-slab graded card back to raw for re-grading!)
 *   3 = Card Sleeve (protect raw card so grading never rolls below PSA 5!)
 *   4 = Binder Bomb / Card Duplicator (clone exact copy incl. foil, grade & sleeve!)
 *   5 = Elemental Relic Staff (socket/swap chosen card into held staff!)
 */
public record C2SUseCardToolPacket(int toolKind, int invSlot) {
    public static final int RESTORER = 0;
    public static final int FOIL_SPRAY = 1;
    public static final int CRACKER = 2;
    public static final int SLEEVE = 3;
    public static final int DUPLICATOR = 4;
    public static final int STAFF_SOCKET = 5;

    private static final Random RNG = new Random();

    public static void encode(C2SUseCardToolPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.toolKind);
        buf.writeVarInt(p.invSlot);
    }

    public static C2SUseCardToolPacket decode(FriendlyByteBuf buf) {
        return new C2SUseCardToolPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2SUseCardToolPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !(sp.level() instanceof ServerLevel sl)) return;
            if (pkt.invSlot < 0 || pkt.invSlot >= sp.getInventory().getContainerSize()) return;
            ItemStack target = sp.getInventory().getItem(pkt.invSlot);
            if (!CardHelper.isCard(target) || CardHelper.isTrophyPhoto(target)) return;
            CardDefinition def = CardHelper.getDef(target);
            if (def == null) return;

            switch (pkt.toolKind) {
                case RESTORER -> {
                    int oldG = CardHelper.getGrade(target);
                    if (oldG < 1 || oldG >= 10) return;
                    if (!sp.isCreative() && !consume(sp, ModItems.CARD_RESTORER.get())) return;
                    int newG = oldG + 1;
                    ItemStack one = target.getCount() > 1 ? CardHelper.takeOne(target) : target;
                    CardHelper.setGrade(one, newG);
                    if (one != target && !sp.getInventory().add(one)) sp.drop(one, false);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, sp.getX(), sp.getY() + 1.2, sp.getZ(), 24, 0.4, 0.4, 0.4, 0.1);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.35f);
                    sp.displayClientMessage(Component.literal("✦ Restored " + def.name() + ": PSA " + oldG + " → PSA " + newG + "!").withStyle(ChatFormatting.GREEN), true);
                }
                case FOIL_SPRAY -> {
                    if (CardHelper.isFoil(target)) return;
                    if (!sp.isCreative() && !consume(sp, ModItems.FOIL_SPRAY.get())) return;
                    ItemStack one = target.getCount() > 1 ? CardHelper.takeOne(target) : target;
                    CardHelper.setFoil(one, true);
                    if (one != target && !sp.getInventory().add(one)) sp.drop(one, false);
                    target = one;
                    sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.setFoil(def.id()));
                    CapabilityEvents.sync(sp);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 28, 0.45, 0.45, 0.45, 0.14);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.45f);
                    sp.displayClientMessage(Component.literal("✦ FOIL COATED: " + def.name() + "!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
                case CRACKER -> {
                    int oldG = CardHelper.getGrade(target);
                    if (oldG <= 0) return;
                    if (!sp.isCreative() && !consume(sp, ModItems.CARD_CRACKER.get())) return;
                    boolean foil = CardHelper.isFoil(target);
                    ItemStack rawReward = target.copy();
                    rawReward.setCount(1);
                    CardHelper.setGrade(rawReward, 0);
                    target.shrink(1);

                    // Launch Thor's Hammer 3rd-person de-slab cinematic within arm's reach so player physically bashes the slab!
                    float yaw = sp.getYRot();
                    double rad = Math.toRadians(yaw);
                    double ax = sp.getX() - Math.sin(rad) * 1.65;
                    double ay = sp.getY() + 2.35;
                    double az = sp.getZ() + Math.cos(rad) * 1.65;

                    com.fatgoats.tcg.quest.CrackerShowManager.start(sl, sp, ax, ay, az, def.name(), oldG, rawReward);
                    ModNetwork.sendToTrackingAndSelf(sp, new S2CCrackerShowPacket(
                            sp.getId(), ax, ay, az, yaw, def.id(), foil, oldG
                    ));
                }
                case SLEEVE -> {
                    int color = 1 + RNG.nextInt(4);
                    boolean foil = CardHelper.isFoil(target);
                    int slot = SleeveApplication.apply(sp.getInventory(), pkt.invSlot, color, sp.isCreative());
                    if (slot < 0) {
                        String reason = switch (slot) {
                            case SleeveApplication.NO_SPACE -> "Free one inventory slot for the protected card.";
                            case SleeveApplication.MISSING_TOOL -> "You need a Card Protector Sleeve.";
                            default -> "Choose a raw, unprotected card.";
                        };
                        sp.displayClientMessage(Component.literal(reason).withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    sp.inventoryMenu.broadcastChanges();
                    ModNetwork.sendToTrackingAndSelf(sp, new S2CSleeveShowPacket(
                            sp.getId(), def.id(), foil, color, pkt.invSlot, slot));
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7f, 1.3f);
                }
                case DUPLICATOR -> {
                    if (!sp.isCreative() && !consume(sp, ModItems.CARD_DUPLICATOR.get())) return;
                    ItemStack clone = target.copy();
                    clone.setCount(1);
                    if (!sp.getInventory().add(clone)) sp.drop(clone, false);
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.2, sp.getZ(), 42, 0.55, 0.55, 0.55, 0.25);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.35f);
                    sp.displayClientMessage(Component.literal("✦ CLONED " + def.name() + "! Exact copy created!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                }
                case STAFF_SOCKET -> {
                    ItemStack staff = sp.getMainHandItem().getItem() instanceof RelicStaffItem ? sp.getMainHandItem()
                            : (sp.getOffhandItem().getItem() instanceof RelicStaffItem ? sp.getOffhandItem() : ItemStack.EMPTY);
                    if (staff.isEmpty()) return;
                    // Return previous socketed card if any!
                    CardDefinition prev = RelicStaffItem.getSocketedDef(staff);
                    if (prev != null) {
                        var tag = staff.getOrCreateTag();
                        ItemStack ret = CardHelper.createStack(prev, tag.getBoolean(RelicStaffItem.TAG_FOIL), tag.getInt(RelicStaffItem.TAG_GRADE));
                        CardHelper.setSleeve(ret,tag.getInt("SocketSleeve"));
                        CardHelper.setPrestige(ret, tag.getInt("SocketPrestige"));
                        CardHelper.setFinish(ret, RelicStaffItem.getSocketedFinish(staff));
                        if (!sp.getInventory().add(ret)) sp.drop(ret, false);
                    }
                    RelicStaffItem.socketCard(staff, def, CardHelper.isFoil(target), CardHelper.getGrade(target), CardHelper.getFinish(target));
                    staff.getOrCreateTag().putInt("SocketSleeve",CardHelper.getSleeve(target));
                    staff.getOrCreateTag().putInt("SocketPrestige", CardHelper.getPrestige(target));
                    if (!sp.isCreative()) target.shrink(1);
                    sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.3, sp.getZ(), 32, 0.4, 0.5, 0.4, 0.25);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.35f);
                    sp.displayClientMessage(Component.literal("✦ Socketed " + def.name() + " into your Elemental Relic Staff!").withStyle(s -> s.withColor(def.element().rgb)), true);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static boolean consume(ServerPlayer sp, Item item) {
        if (!C2SBinderActionPacket.consumeItem(sp, item, 1)) {
            sp.displayClientMessage(Component.literal("Missing required tool item!").withStyle(ChatFormatting.RED), true);
            return false;
        }
        return true;
    }
}
