package com.fatgoats.tcg.item;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CSpectacleShowPacket;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

/**
 * The 4 flashy animated items introduced in v12.0.0 Grand Spectacle:
 *  #3  AirdropFlareItem   (calls down a glowing parachute Golden TCG Supply Crate!)
 *  #5  ScratchTicketItem  (3-panel coin-scratch minigame with 1st/3rd-person foil flakes!)
 *  #13 MeteorBeaconItem   (summons a blazing Cosmic Card Meteor crashing from the sky!)
 *  #14 CardDroneItem      (toggleable orbiting brass-and-cyan Holo-Drone displaying your card!)
 */
public final class SpectacleItems {
    private static final Random RNG = new Random();

    /** #3 TCG Supply Airdrop Flare */
    public static class AirdropFlareItem extends Item {
        public AirdropFlareItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                Vec3 land = sp.position().add(sp.getLookAngle().multiply(4.0, 0, 4.0));
                ModNetwork.sendToTrackingAndSelf(sp, new S2CSpectacleShowPacket(
                        S2CSpectacleShowPacket.KIND_AIRDROP, land.x, land.y, land.z,
                        0xFFD966, 0, sp.getId(), "SUPPLY CRATE!", ""));
                sl.sendParticles(ParticleTypes.FIREWORK, land.x, land.y + 1.0, land.z, 26, 0.3, 1.8, 0.3, 0.12);
                sl.playSound(null, land.x, land.y, land.z, SoundEvents.RAID_HORN.get(), SoundSource.PLAYERS, 1.0f, 1.35f);

                // Drop rich supply loot crate payload right where the crate touches down!
                ItemStack[] loot = {
                        new ItemStack(ModItems.BOOSTER_PACK.get(), 2),
                        new ItemStack(ModItems.CHAOS_PACK.get(), 1),
                        new ItemStack(ModItems.GOD_PACK.get(), RNG.nextDouble() < 0.35 ? 1 : 0),
                        new ItemStack(ModItems.FOIL_SPRAY.get(), RNG.nextDouble() < 0.5 ? 1 : 0)
                };
                for (ItemStack drop : loot) {
                    if (drop.isEmpty()) continue;
                    ItemEntity ie = new ItemEntity(sl, land.x, land.y + 1.4, land.z, drop);
                    ie.setDeltaMovement((RNG.nextDouble() - 0.5) * 0.25, 0.35, (RNG.nextDouble() - 0.5) * 0.25);
                    sl.addFreshEntity(ie);
                }
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.addShards(120));
                CapabilityEvents.sync(sp);
                sp.displayClientMessage(Component.literal("✦ AIRDROP INBOUND! +120◆ & Supply Packs!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Right-click to call a Parachute TCG Supply Crate!").withStyle(ChatFormatting.GOLD));
        }
    }

    /** #5 Lucky Scratch-Off Ticket (3 progressive coin scratches!) */
    public static class ScratchTicketItem extends Item {
        public ScratchTicketItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide && hand == InteractionHand.MAIN_HAND) {
                int sc = stack.hasTag() ? Math.min(2, stack.getTag().getInt("Scratched")) : 0;
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.fatgoats.tcg.client.render.ScratchTicketHandAnim.trigger(sc));
            }
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                CompoundTag tag = stack.getOrCreateTag();
                int stage = tag.getInt("Scratched") + 1;
                tag.putInt("Scratched", stage);
                sl.playSound(null, sp.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8f, 1.4f + stage * 0.2f);
                sl.sendParticles(ParticleTypes.CRIT, sp.getX(), sp.getY() + 1.2, sp.getZ(), 10, 0.25, 0.25, 0.25, 0.08);
                sp.swing(hand, true);

                if (stage < 3) {
                    sp.displayClientMessage(Component.literal("✦ Scratched panel " + stage + "/3 — scratch again!").withStyle(ChatFormatting.YELLOW), true);
                } else {
                    double r = RNG.nextDouble();
                    String msg;
                    if (r < 0.08) {
                        give(sp, new ItemStack(ModItems.GOD_PACK.get(), 1));
                        msg = "JACKPOT! GOD PACK!";
                    } else if (r < 0.25) {
                        give(sp, new ItemStack(ModItems.GOLDEN_SLAB.get(), 1));
                        msg = "WINNER! GOLDEN SLAB!";
                    } else if (r < 0.50) {
                        give(sp, new ItemStack(ModItems.FOIL_SPRAY.get(), 1));
                        msg = "WINNER! FOIL SPRAY!";
                    } else if (r < 0.78) {
                        int sAmt = 80 + RNG.nextInt(120);
                        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.addShards(sAmt));
                        CapabilityEvents.sync(sp);
                        msg = "WINNER! +" + sAmt + "◆!";
                    } else {
                        give(sp, new ItemStack(ModItems.BOOSTER_PACK.get(), 1));
                        msg = "WINNER! BOOSTER PACK!";
                    }
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, sp.getX(), sp.getY() + 1.3, sp.getZ(), 32, 0.4, 0.4, 0.4, 0.16);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.35f);
                    sp.displayClientMessage(Component.literal("✦ SCRATCH TICKET: " + msg).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                    stack.shrink(1);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            int sc = s.hasTag() ? s.getTag().getInt("Scratched") : 0;
            tip.add(Component.literal("Panels scratched: " + sc + "/3 · Right-click to coin-scratch!").withStyle(ChatFormatting.AQUA));
        }
    }

    /** #13 Cosmic Card Meteor Beacon */
    public static class MeteorBeaconItem extends Item {
        public MeteorBeaconItem(Properties p) { super(p); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                Vec3 land = sp.position().add(sp.getLookAngle().multiply(5.5, 0, 5.5));
                ModNetwork.sendToTrackingAndSelf(sp, new S2CSpectacleShowPacket(
                        S2CSpectacleShowPacket.KIND_METEOR, land.x, land.y, land.z,
                        0xFF9654, 0, sp.getId(), "COSMIC METEOR!", ""));
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) { bolt.moveTo(land.x, land.y, land.z); bolt.setVisualOnly(true); sl.addFreshEntity(bolt); }
                sl.playSound(null, land.x, land.y, land.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0f, 0.75f);

                // Guaranteed Mythic/Secret card + 150◆ from the star core!
                boolean sec = RNG.nextDouble() < 0.35;
                CardRarity r = sec ? CardRarity.SECRET_RARE : CardRarity.MYTHIC_RARE;
                var pool = ModCards.ALL.stream().filter(c -> c.rarity() == r).toList();
                CardDefinition def = pool.isEmpty() ? ModCards.ALL.get(0) : pool.get(RNG.nextInt(pool.size()));
                ItemStack card = CardHelper.createStack(def, true, 0);
                give(sp, card);
                sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                    d.unlock(def.id());
                    d.setFoil(def.id());
                    d.addShards(150);
                });
                CapabilityEvents.sync(sp);
                sp.displayClientMessage(Component.literal("✦ METEOR CORE: FOIL " + def.name() + " + 150◆!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal("Calls down a blazing Cosmic Card Meteor!").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** #14 Orbiting Card Holo-Drone (toggle active companion + projects your offhand/favorite card!) */
    public static class CardDroneItem extends Item {
        public static final String TAG_ACTIVE = "DroneActive";
        public static final String TAG_CARD = "DroneCard";

        public CardDroneItem(Properties p) { super(p); }

        @Override
        public boolean isFoil(ItemStack stack) {
            return stack.hasTag() && stack.getTag().getBoolean(TAG_ACTIVE);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
            if (level.isClientSide || !(entity instanceof ServerPlayer sp) || level.getGameTime() % 4 != 0) return;
            if (!stack.hasTag() || !stack.getTag().getBoolean(TAG_ACTIVE)) return;
            // Real magnetic pickup radius (5.5 blocks) for dropped cards, packs & items!
            net.minecraft.world.phys.AABB box = sp.getBoundingBox().inflate(5.5, 3.0, 5.5);
            for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, box, e -> !e.hasPickUpDelay() && e.isAlive())) {
                Vec3 dir = sp.position().add(0, 0.8, 0).subtract(ie.position());
                double dist = dir.length();
                if (dist > 0.35 && dist < 5.5) {
                    ie.setDeltaMovement(ie.getDeltaMovement().add(dir.normalize().scale(0.16)));
                    ie.hasImpulse = true;
                }
            }
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                ItemStack off = sp.getOffhandItem();
                CompoundTag tag = stack.getOrCreateTag();
                if (CardHelper.isCard(off)) {
                    CardDefinition def = CardHelper.getDef(off);
                    if (def != null) {
                        tag.putString(TAG_CARD, def.id());
                        tag.putBoolean(TAG_ACTIVE, true);
                        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.55f);
                        sp.displayClientMessage(Component.literal("✦ Holo-Drone projecting: " + def.name() + "!").withStyle(ChatFormatting.AQUA), true);
                        ModNetwork.sendToTrackingAndSelf(sp, new S2CSpectacleShowPacket(
                                S2CSpectacleShowPacket.KIND_DRONE_ROLL, sp.getX(), sp.getY() + 1.8, sp.getZ(),
                                def.rarity().rgb, 0, sp.getId(), def.name(), def.id()));
                        return InteractionResultHolder.sidedSuccess(stack, false);
                    }
                }
                boolean next = !tag.getBoolean(TAG_ACTIVE);
                tag.putBoolean(TAG_ACTIVE, next);
                sl.playSound(null, sp.blockPosition(), next ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                        SoundSource.PLAYERS, 0.7f, next ? 1.5f : 1.0f);
                sp.displayClientMessage(Component.literal(next ? "✦ Card Holo-Drone: ONLINE" : "Card Holo-Drone: STANDBY")
                        .withStyle(next ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
                if (next) {
                    String cid = tag.getString(TAG_CARD);
                    if (cid.isEmpty() && !ModCards.ALL.isEmpty()) cid = ModCards.ALL.get(0).id();
                    ModNetwork.sendToTrackingAndSelf(sp, new S2CSpectacleShowPacket(
                            S2CSpectacleShowPacket.KIND_DRONE_ROLL, sp.getX(), sp.getY() + 1.8, sp.getZ(),
                            0x63F3E1, 0, sp.getId(), "ONLINE", cid));
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
            boolean on = s.hasTag() && s.getTag().getBoolean(TAG_ACTIVE);
            tip.add(Component.literal(on ? "Status: ORBITING · Offhand a card to project!" : "Right-click to deploy orbiting Holo-Drone!")
                    .withStyle(on ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        }
    }

    private static void give(ServerPlayer sp, ItemStack s) {
        if (!sp.getInventory().add(s)) sp.drop(s, false);
    }

    private SpectacleItems() {}
}
