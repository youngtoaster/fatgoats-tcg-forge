package com.fatgoats.tcg.block;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardElement;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.registry.ModBlockEntities;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Random;
import java.util.UUID;

/**
 * Unified persistent & synced BlockEntity for all 10 animated diegetic TCG arcade/collector objects!
 * Handles server-side prize delivery, countdowns (Auction Podium), safe card storage (Vault/Trade/
 * Appraisal/Rack), combat hit tracking (Holo Dummy), and full multiplayer-synced animation triggers.
 */
public class ArcadeObjectBlockEntity extends BlockEntity {
    public static final int ANIM_IDLE = 0;
    public static final int ANIM_CLAW_NUDGE = 1;
    public static final int ANIM_CLAW_DROP = 2;
    public static final int ANIM_WHEEL_SPIN = 3;
    public static final int ANIM_TRADE_SWAP = 4;
    public static final int ANIM_VAULT_TOGGLE = 5;
    public static final int ANIM_FOIL_INFUSE = 6;
    public static final int ANIM_AUCTION_BID = 7;
    public static final int ANIM_AUCTION_SOLD = 8;
    public static final int ANIM_DUMMY_HIT = 9;
    public static final int ANIM_RACK_BUY = 10;
    public static final int ANIM_APPRAISE = 11;
    public static final int ANIM_RIP_PACK = 12;

    public static final int VAULT_MAX_SLOTS = 8;
    public static final int RACK_MAX_PACKS = 12;
    public static final long HAND_INTRO_MS = 600L;

    private static final Random RNG = new Random();

    // Synced animation header
    private int animKind = ANIM_IDLE;
    private int animSeq = 0;
    private int prizeColor = 0xFFD966;
    private String prizeLabel = "";
    private String prizeCardId = "";
    private boolean prizeFoil = false;
    private int prizeGrade = 0;
    private boolean outcomeSuccess = true;
    @Nullable private UUID actorUuid = null;
    private long clientAnimStartMs = 0L;
    private int seenSeq = 0;

    // Persistent per-object state payload (synced to clients for live 3D rendering!)
    private CompoundTag stateTag = new CompoundTag();

    // Pending server action timer (for crisp reveal delivery or auction settlement)
    private long auctionEndTick = 0L;

    public ArcadeObjectBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCADE_OBJECT.get(), pos, state);
    }

    public ArcadeObjectType getObjectType() {
        if (getBlockState().getBlock() instanceof ArcadeObjectBlock b) return b.getType();
        return ArcadeObjectType.CLAW_MACHINE;
    }

    public void syncNow() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void triggerAnim(int kind, int color, String label, String cardId, boolean foil, int grade, boolean success, @Nullable UUID actor) {
        this.animKind = kind;
        this.prizeColor = color;
        this.prizeLabel = label == null ? "" : label;
        this.prizeCardId = cardId == null ? "" : cardId;
        this.prizeFoil = foil;
        this.prizeGrade = grade;
        this.outcomeSuccess = success;
        this.actorUuid = actor;
        this.animSeq++;
        syncNow();
    }

    // ── Getters ──
    public int getAnimKind() { return animKind; }
    public int getAnimSeq() { return animSeq; }
    public int getPrizeColor() { return prizeColor; }
    public String getPrizeLabel() { return prizeLabel; }
    public String getPrizeCardId() { return prizeCardId; }
    public boolean isPrizeFoil() { return prizeFoil; }
    public int getPrizeGrade() { return prizeGrade; }
    public boolean isOutcomeSuccess() { return outcomeSuccess; }
    @Nullable public UUID getActorUuid() { return actorUuid; }
    public CompoundTag getStateTag() { return stateTag; }

    public long getClientAnimElapsedMs() {
        if (animKind == ANIM_IDLE || clientAnimStartMs == 0L) return Long.MAX_VALUE;
        return System.currentTimeMillis() - clientAnimStartMs;
    }

    // ── Server Tick (handles Auction countdown & gavel slam!) ──
    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcadeObjectBlockEntity be) {
        if (level.isClientSide || !(level instanceof ServerLevel sl)) return;
        if (be.getObjectType() == ArcadeObjectType.AUCTION_PODIUM && be.auctionEndTick > 0L) {
            long now = sl.getGameTime();
            if (now >= be.auctionEndTick) {
                be.settleAuction(sl);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  1. CLAW MACHINE — Joystick Nudge (3×3 grid) + Grab/Slip Drop!
    // ═══════════════════════════════════════════════════════════════════════════
    public void clawNudge(ServerPlayer sp, ServerLevel sl, int dx, int dz) {
        int gx = Math.max(0, Math.min(2, stateTag.getInt("ClawX") + dx));
        int gz = Math.max(0, Math.min(2, stateTag.getInt("ClawZ") + dz));
        stateTag.putInt("ClawX", gx);
        stateTag.putInt("ClawZ", gz);
        sl.playSound(null, worldPosition, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7f, 1.35f);
        triggerAnim(ANIM_CLAW_NUDGE, 0x62D6F5, "POS " + (gx + 1) + "," + (gz + 1), "", false, 0, true, sp.getUUID());
    }

    public void clawDrop(ServerPlayer sp, ServerLevel sl) {
        int cost = 45;
        if (!chargeShards(sp, cost)) {
            deny(sp, sl, "Need " + cost + "◆ to drop the claw!");
            return;
        }
        int gx = stateTag.getInt("ClawX");
        int gz = stateTag.getInt("ClawZ");
        // Center & front-right sweet spots have higher grab rate!
        double winChance = ((gx == 1 && gz == 1) ? 0.68 : 0.52);
        boolean won = RNG.nextDouble() < winChance;
        if (won) {
            double r = RNG.nextDouble();
            ItemStack prize;
            if (r < 0.08) prize = new ItemStack(ModItems.GOD_PACK.get(), 1);
            else if (r < 0.22) prize = new ItemStack(ModItems.GOLDEN_SLAB.get(), 1);
            else if (r < 0.40) prize = new ItemStack(ModItems.CHAOS_PACK.get(), 1);
            else if (r < 0.58) prize = new ItemStack(ModItems.FOIL_SPRAY.get(), 1);
            else if (r < 0.76) prize = new ItemStack(ModItems.CARD_SLEEVE.get(), 1);
            else prize = new ItemStack(ModItems.BOOSTER_PACK.get(), 1);

            String name = prize.getHoverName().getString();
            int col = prize.is(ModItems.GOD_PACK.get()) || prize.is(ModItems.GOLDEN_SLAB.get()) ? 0xFFD966 : 0xF08CE8;
            giveOrDrop(sp, prize);
            sl.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, 22, 0.35, 0.35, 0.35, 0.14);
            sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.85f, 1.3f);
            sp.displayClientMessage(Component.literal("✦ CLAW WON: " + name + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            triggerAnim(ANIM_CLAW_DROP, col, name, "", false, 0, true, sp.getUUID());
        } else {
            sl.playSound(null, worldPosition, SoundEvents.ANVIL_FALL, SoundSource.BLOCKS, 0.45f, 1.6f);
            sp.displayClientMessage(Component.literal("So close! The claw slipped — try again!").withStyle(ChatFormatting.YELLOW), true);
            triggerAnim(ANIM_CLAW_DROP, 0xFF6B6B, "SLIPPED!", "", false, 0, false, sp.getUUID());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  2. WHEEL OF GOATS — 8-Wedge Spinning Game-Show Fortune Wheel!
    // ═══════════════════════════════════════════════════════════════════════════
    public static final String[] WHEEL_LABELS = {
            "BOOSTER", "+100◆", "FOIL SPRAY", "BUST", "CHAOS", "+250◆", "GOD PACK", "+50◆"
    };
    public static final int[] WHEEL_COLORS = {
            0x62D6F5, 0x7CE08A, 0xF08CE8, 0xE05252, 0xC084FC, 0xFFD966, 0xFF9654, 0x63F3E1
    };

    public void spinWheel(ServerPlayer sp, ServerLevel sl) {
        int cost = 50;
        if (!chargeShards(sp, cost)) {
            deny(sp, sl, "Need " + cost + "◆ to spin the Wheel of Goats!");
            return;
        }
        int wedge = pickWeightedWheel();
        stateTag.putInt("WheelWedge", wedge);
        stateTag.putString("WheelWinner", sp.getName().getString());
        String lbl = WHEEL_LABELS[wedge];
        switch (wedge) {
            case 0 -> giveOrDrop(sp, new ItemStack(ModItems.BOOSTER_PACK.get(), 1));
            case 1 -> grantShards(sp, 100);
            case 2 -> giveOrDrop(sp, new ItemStack(ModItems.FOIL_SPRAY.get(), 1));
            case 4 -> giveOrDrop(sp, new ItemStack(ModItems.CHAOS_PACK.get(), 1));
            case 5 -> grantShards(sp, 250);
            case 6 -> giveOrDrop(sp, new ItemStack(ModItems.GOD_PACK.get(), 1));
            case 7 -> grantShards(sp, 50);
            default -> {} // BUST
        }
        boolean won = (wedge != 3);
        sl.playSound(null, worldPosition, won ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.VILLAGER_NO,
                SoundSource.BLOCKS, 0.85f, won ? 1.25f : 0.9f);
        if (won) {
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, 28, 0.4, 0.4, 0.4, 0.16);
            sp.displayClientMessage(Component.literal("✦ WHEEL OF GOATS: " + lbl + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        } else {
            sp.displayClientMessage(Component.literal("Ouch! Landed on BUST!").withStyle(ChatFormatting.RED), true);
        }
        triggerAnim(ANIM_WHEEL_SPIN, WHEEL_COLORS[wedge], lbl, "", false, 0, won, sp.getUUID());
    }

    private int pickWeightedWheel() {
        double r = RNG.nextDouble();
        if (r < 0.04) return 6; // God Pack 4%
        if (r < 0.12) return 5; // +250 Shards 8%
        if (r < 0.24) return 4; // Chaos Pack 12%
        if (r < 0.36) return 2; // Foil Spray 12%
        if (r < 0.52) return 1; // +100 Shards 16%
        if (r < 0.70) return 0; // Booster Pack 18%
        if (r < 0.84) return 7; // +50 Shards 14%
        return 3;               // BUST 16%
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  3. DIEGETIC TRADE TABLE — Two-Sided Glass Table + LOCK Buttons!
    // ═══════════════════════════════════════════════════════════════════════════
    public void tradeInteract(ServerPlayer sp, ServerLevel sl, int side, boolean lockBtn, ItemStack held) {
        String keyPrefix = (side == 0) ? "A" : "B";
        String ownerKey = keyPrefix + "Uuid";
        String nameKey = keyPrefix + "Name";
        String cardKey = keyPrefix + "Card";
        String lockKey = keyPrefix + "Lock";

        UUID curOwner = stateTag.hasUUID(ownerKey) ? stateTag.getUUID(ownerKey) : null;
        if (curOwner != null && !curOwner.equals(sp.getUUID())) {
            // Check if owner walked away or disconnected (>16 blocks away)
            ServerPlayer other = sl.getServer().getPlayerList().getPlayer(curOwner);
            if (other != null && other.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5) < 256) {
                deny(sp, sl, "That side belongs to " + stateTag.getString(nameKey) + "!");
                return;
            }
            // Release stale side & drop card back if online
            ItemStack stale = stateTag.contains(cardKey) ? ItemStack.of(stateTag.getCompound(cardKey)) : ItemStack.EMPTY;
            if (!stale.isEmpty()) {
                if (other != null) giveOrDrop(other, stale);
                else Containers.dropItemStack(sl, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, stale);
            }
            stateTag.remove(cardKey);
            stateTag.remove(lockKey);
            curOwner = null;
        }

        if (lockBtn) {
            if (curOwner == null || !stateTag.contains(cardKey)) {
                deny(sp, sl, "Place a card on your side before locking!");
                return;
            }
            boolean next = !stateTag.getBoolean(lockKey);
            stateTag.putBoolean(lockKey, next);
            sl.playSound(null, worldPosition, next ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.WOODEN_BUTTON_CLICK_OFF,
                    SoundSource.BLOCKS, 0.75f, next ? 1.5f : 0.9f);
            if (stateTag.getBoolean("ALock") && stateTag.getBoolean("BLock")) {
                executeTradeSwap(sl);
            } else {
                syncNow();
            }
            return;
        }

        // Placing or taking back a card resets BOTH locks for safety!
        stateTag.putBoolean("ALock", false);
        stateTag.putBoolean("BLock", false);

        if (stateTag.contains(cardKey)) {
            ItemStack existing = ItemStack.of(stateTag.getCompound(cardKey));
            giveOrDrop(sp, existing);
            stateTag.remove(cardKey);
            stateTag.remove(ownerKey);
            stateTag.remove(nameKey);
            sl.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7f, 1.1f);
            sp.displayClientMessage(Component.literal("Retrieved card from Trade Table.").withStyle(ChatFormatting.GRAY), true);
            syncNow();
        } else if (CardHelper.isCard(held) && !CardHelper.isTrophyPhoto(held)) {
            ItemStack one = held.split(1);
            stateTag.put(cardKey, one.serializeNBT());
            stateTag.putUUID(ownerKey, sp.getUUID());
            stateTag.putString(nameKey, sp.getName().getString());
            sl.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1.25f);
            sp.displayClientMessage(Component.literal("Placed card on Side " + keyPrefix + " — slap LOCK when ready!").withStyle(ChatFormatting.AQUA), true);
            syncNow();
        } else {
            deny(sp, sl, "Hold a FatGoats card to place on the Trade Table!");
        }
    }

    private void executeTradeSwap(ServerLevel sl) {
        UUID aId = stateTag.hasUUID("AUuid") ? stateTag.getUUID("AUuid") : null;
        UUID bId = stateTag.hasUUID("BUuid") ? stateTag.getUUID("BUuid") : null;
        ItemStack cardA = stateTag.contains("ACard") ? ItemStack.of(stateTag.getCompound("ACard")) : ItemStack.EMPTY;
        ItemStack cardB = stateTag.contains("BCard") ? ItemStack.of(stateTag.getCompound("BCard")) : ItemStack.EMPTY;
        ServerPlayer pA = aId != null ? sl.getServer().getPlayerList().getPlayer(aId) : null;
        ServerPlayer pB = bId != null ? sl.getServer().getPlayerList().getPlayer(bId) : null;
        if (aId != null && !cardB.isEmpty()) com.fatgoats.tcg.quest.PendingDelivery.give(sl.getServer(), aId, cardB);
        else if (!cardB.isEmpty()) Containers.dropItemStack(sl, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, cardB);
        if (bId != null && !cardA.isEmpty()) com.fatgoats.tcg.quest.PendingDelivery.give(sl.getServer(), bId, cardA);
        else if (!cardA.isEmpty()) Containers.dropItemStack(sl, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, cardA);

        CardDefinition da = CardHelper.getDef(cardA);
        stateTag = new CompoundTag();
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, worldPosition.getX() + 0.5, worldPosition.getY() + 1.25, worldPosition.getZ() + 0.5, 32, 0.45, 0.35, 0.45, 0.2);
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.4f);
        if (pA != null) pA.displayClientMessage(Component.literal("✦ TRADE COMPLETE!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
        if (pB != null) pB.displayClientMessage(Component.literal("✦ TRADE COMPLETE!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
        triggerAnim(ANIM_TRADE_SWAP, 0x7CE08A, "TRADE COMPLETE!", da != null ? da.id() : "", false, 0, true, aId);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  4. CARD VAULT SAFE — Armored Owner-Locked 8-Slot 3D Slab Safe!
    // ═══════════════════════════════════════════════════════════════════════════
    public boolean canAccessVault(UUID uuid) {
        return !stateTag.hasUUID("OwnerUuid") || stateTag.getUUID("OwnerUuid").equals(uuid);
    }

    public void vaultInteract(ServerPlayer sp, ServerLevel sl, ItemStack held, boolean toggleDoor) {
        if (!stateTag.hasUUID("OwnerUuid")) {
            stateTag.putUUID("OwnerUuid", sp.getUUID());
            stateTag.putString("OwnerName", sp.getName().getString());
        } else if (!stateTag.getUUID("OwnerUuid").equals(sp.getUUID())) {
            deny(sp, sl, "Locked! Belongs to " + stateTag.getString("OwnerName") + "!");
            return;
        }
        boolean isOpen = stateTag.getBoolean("VaultOpen");
        ListTag items = stateTag.getList("VaultItems", Tag.TAG_COMPOUND);

        if (toggleDoor || (!isOpen)) {
            boolean next = !isOpen;
            stateTag.putBoolean("VaultOpen", next);
            sl.playSound(null, worldPosition, next ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.9f, next ? 0.85f : 0.7f);
            sl.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.45f, next ? 1.5f : 0.8f);
            triggerAnim(ANIM_VAULT_TOGGLE, 0xFFD966, next ? "UNLOCKED" : "LOCKED", "", false, 0, next, sp.getUUID());
            return;
        }

        // Door is open — deposit held card or withdraw top card!
        if (CardHelper.isCard(held)) {
            if (items.size() >= VAULT_MAX_SLOTS) {
                deny(sp, sl, "Vault is full (8/8)! Right-click empty-handed to withdraw.");
                return;
            }
            items.add(held.split(1).serializeNBT());
            stateTag.put("VaultItems", items);
            sl.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.BLOCKS, 0.8f, 1.3f);
            sp.displayClientMessage(Component.literal("Stored card in Vault (" + items.size() + "/8).").withStyle(ChatFormatting.GOLD), true);
            syncNow();
        } else if (!items.isEmpty()) {
            CompoundTag last = (CompoundTag) items.remove(items.size() - 1);
            stateTag.put("VaultItems", items);
            giveOrDrop(sp, ItemStack.of(last));
            sl.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8f, 1.2f);
            sp.displayClientMessage(Component.literal("Withdrew card from Vault (" + items.size() + "/8 left).").withStyle(ChatFormatting.AQUA), true);
            syncNow();
        } else {
            // Empty vault + empty hand closes the door
            stateTag.putBoolean("VaultOpen", false);
            sl.playSound(null, worldPosition, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.85f, 0.75f);
            triggerAnim(ANIM_VAULT_TOGGLE, 0xFFD966, "LOCKED", "", false, 0, false, sp.getUUID());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  5. FOIL INFUSION CHAMBER — Plasma Tube Foil Coating (120◆ or Foil Spray!)
    // ═══════════════════════════════════════════════════════════════════════════
    public void foilInfuse(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        if (!CardHelper.isCard(held) || CardHelper.isTrophyPhoto(held)) {
            deny(sp, sl, "Hold a non-Foil FatGoats card to infuse!");
            return;
        }
        if (CardHelper.isFoil(held)) {
            deny(sp, sl, "That card is already Holographic Foil!");
            return;
        }
        CardDefinition def = CardHelper.getDef(held);
        if (def == null) return;
        int cost = 120;
        if (!chargeShards(sp, cost)) {
            deny(sp, sl, "Need " + cost + "◆ to power the Foil Chamber!");
            return;
        }
        boolean success = RNG.nextDouble() < 0.80; // 80% success chance!
        ItemStack copy = held.split(1);
        if (success) {
            CardHelper.setFoil(copy, true);
            int grade = CardHelper.getGrade(copy);
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                d.unlock(def.id());
                d.setFoil(def.id());
            });
            CapabilityEvents.sync(sp);
            giveOrDrop(sp, copy);
            sl.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 36, 0.35, 0.55, 0.35, 0.14);
            sl.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.9f, 1.35f);
            sp.displayClientMessage(Component.literal("✦ FOIL INFUSION SUCCESS: " + def.name() + "!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
            triggerAnim(ANIM_FOIL_INFUSE, 0xF08CE8, "FOIL INFUSED!", def.id(), true, grade, true, sp.getUUID());
        } else {
            // Card is always preserved safely — chamber just fizzles!
            giveOrDrop(sp, copy);
            sl.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 22, 0.3, 0.4, 0.3, 0.04);
            sl.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 0.9f);
            sp.displayClientMessage(Component.literal("Infusion fizzled — your card was returned safely!").withStyle(ChatFormatting.YELLOW), true);
            triggerAnim(ANIM_FOIL_INFUSE, 0x62D6F5, "FIZZLED!", def.id(), false, CardHelper.getGrade(copy), false, sp.getUUID());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  6. LIVE AUCTION PODIUM — Multiplayer Live Bidding + Giant Gavel Slam!
    // ═══════════════════════════════════════════════════════════════════════════
    public void auctionInteract(ServerPlayer sp, ServerLevel sl, ItemStack held, int bidStep) {
        if (auctionEndTick == 0L || !stateTag.contains("AucCard")) {
            if (!CardHelper.isCard(held) || CardHelper.isTrophyPhoto(held)) {
                deny(sp, sl, "Hold a playable FatGoats card to start a 30s Live Auction!");
                return;
            }
            ItemStack listed = held.split(1);
            CardDefinition def = CardHelper.getDef(listed);
            int startBid = def != null ? Math.max(25, def.rarity().salvageShards) : 50;
            stateTag.put("AucCard", listed.serializeNBT());
            stateTag.putUUID("AucSeller", sp.getUUID());
            stateTag.putString("AucSellerName", sp.getName().getString());
            stateTag.putInt("AucBid", startBid);
            stateTag.remove("AucBidder");
            stateTag.putString("AucBidderName", "NO BIDS");
            auctionEndTick = sl.getGameTime() + 600L; // 30 seconds
            stateTag.putLong("AucEndTick", auctionEndTick);
            sl.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0f, 1.2f);
            sp.displayClientMessage(Component.literal("✦ AUCTION STARTED! Starting bid: " + startBid + "◆").withStyle(ChatFormatting.GOLD), true);
            triggerAnim(ANIM_AUCTION_BID, 0xFFD966, "LIVE · " + startBid + "◆", def != null ? def.id() : "",
                    CardHelper.isFoil(listed), CardHelper.getGrade(listed), true, sp.getUUID());
            return;
        }

        // Active auction — place +50 or +250 bid!
        if (stateTag.hasUUID("AucSeller") && stateTag.getUUID("AucSeller").equals(sp.getUUID())) {
            deny(sp, sl, "You can't bid on your own auction!");
            return;
        }
        int curBid = stateTag.getInt("AucBid");
        int nextBid = curBid + Math.max(50, bidStep);
        if (!chargeShards(sp, nextBid)) {
            deny(sp, sl, "Need " + nextBid + "◆ to outbid!");
            return;
        }
        // Refund previous highest bidder immediately!
        if (stateTag.hasUUID("AucBidder")) {
            UUID prevId = stateTag.getUUID("AucBidder");
            ServerPlayer prev = sl.getServer().getPlayerList().getPlayer(prevId);
            if (prev != null) {
                grantShards(prev, curBid);
                prev.displayClientMessage(Component.literal("Outbid! Refunded " + curBid + "◆.").withStyle(ChatFormatting.YELLOW), true);
            } else {
                com.fatgoats.tcg.quest.PendingDelivery.shards(sl.getServer(), prevId, curBid);
            }
        }
        stateTag.putInt("AucBid", nextBid);
        stateTag.putUUID("AucBidder", sp.getUUID());
        stateTag.putString("AucBidderName", sp.getName().getString());
        // Extend timer slightly if sniped under 5s!
        long now = sl.getGameTime();
        if (auctionEndTick - now < 100L) {
            auctionEndTick = now + 100L;
            stateTag.putLong("AucEndTick", auctionEndTick);
        }
        ItemStack listed = ItemStack.of(stateTag.getCompound("AucCard"));
        CardDefinition def = CardHelper.getDef(listed);
        sl.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.BLOCKS, 0.9f, 1.45f);
        sp.displayClientMessage(Component.literal("✦ HIGH BID: " + nextBid + "◆!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
        triggerAnim(ANIM_AUCTION_BID, 0x7CE08A, nextBid + "◆ · " + sp.getName().getString(), def != null ? def.id() : "",
                CardHelper.isFoil(listed), CardHelper.getGrade(listed), true, sp.getUUID());
    }

    private void settleAuction(ServerLevel sl) {
        auctionEndTick = 0L;
        ItemStack listed = stateTag.contains("AucCard") ? ItemStack.of(stateTag.getCompound("AucCard")) : ItemStack.EMPTY;
        UUID sellerId = stateTag.hasUUID("AucSeller") ? stateTag.getUUID("AucSeller") : null;
        UUID bidderId = stateTag.hasUUID("AucBidder") ? stateTag.getUUID("AucBidder") : null;
        int winBid = stateTag.getInt("AucBid");
        String winnerName = stateTag.getString("AucBidderName");
        CardDefinition def = CardHelper.getDef(listed);

        if (bidderId != null) {
            if (!listed.isEmpty()) {
                com.fatgoats.tcg.quest.PendingDelivery.give(sl.getServer(), bidderId, listed);
            }
            if (sellerId != null) {
                com.fatgoats.tcg.quest.PendingDelivery.shards(sl.getServer(), sellerId, winBid);
                ServerPlayer seller = sl.getServer().getPlayerList().getPlayer(sellerId);
                if (seller != null) {
                    seller.displayClientMessage(Component.literal("✦ SOLD for " + winBid + "◆ to " + winnerName + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                }
            }
            sl.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0f, 1.15f);
            sl.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.8, worldPosition.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.16);
            stateTag = new CompoundTag();
            triggerAnim(ANIM_AUCTION_SOLD, 0xFFD966, "SOLD! " + winBid + "◆", def != null ? def.id() : "",
                    CardHelper.isFoil(listed), CardHelper.getGrade(listed), true, bidderId);
        } else {
            if (sellerId != null && !listed.isEmpty()) {
                com.fatgoats.tcg.quest.PendingDelivery.give(sl.getServer(), sellerId, listed);
            } else if (!listed.isEmpty()) {
                Containers.dropItemStack(sl, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, listed);
            }
            sl.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7f, 0.85f);
            stateTag = new CompoundTag();
            triggerAnim(ANIM_AUCTION_SOLD, 0xFF6B6B, "NO BIDS", def != null ? def.id() : "", false, 0, false, sellerId);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  7. HOLOGRAPHIC TRAINING BOT — Load Defense Card + Live Combat DPS!
    // ═══════════════════════════════════════════════════════════════════════════
    public void dummyLoadCard(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        if (CardHelper.isCard(held)) {
            CardDefinition def = CardHelper.getDef(held);
            if (def == null) return;
            stateTag.putString("DummyCard", def.id());
            stateTag.putBoolean("DummyFoil", CardHelper.isFoil(held));
            sl.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.65f, 1.5f);
            sp.displayClientMessage(Component.literal("Loaded " + def.name() + " (" + def.element().label + ") into Holo Bot!").withStyle(ChatFormatting.AQUA), true);
            syncNow();
        } else {
            // Simulate a test strike on right-click too!
            dummyStrike(sp, sl, held);
        }
    }

    public void dummyStrike(ServerPlayer sp, ServerLevel sl, ItemStack weapon) {
        String targetId = stateTag.getString("DummyCard");
        CardDefinition target = !targetId.isEmpty() ? ModCards.get(targetId) : (ModCards.ALL.isEmpty() ? null : ModCards.ALL.get(0));
        int base = 240 + RNG.nextInt(140);
        if (weapon.is(ModItems.RELIC_STAFF.get())) base += 320;
        else if (!weapon.isEmpty()) base += 90;
        boolean crit = RNG.nextDouble() < 0.25;
        boolean elemAdv = false;
        String elemTag = "NORMAL";
        if (weapon.is(ModItems.RELIC_STAFF.get()) && weapon.hasTag() && target != null) {
            String eqId = weapon.getTag().getString(com.fatgoats.tcg.item.RelicStaffItem.TAG_CARD);
            CardDefinition atk = ModCards.get(eqId);
            if (atk != null) {
                base = Math.max(120, atk.atk() / 2);
                float mult = atk.element().matchupAgainst(target.element());
                elemAdv = mult > 1.05f;
                base = (int) (base * mult);
                elemTag = atk.element().label.toUpperCase();
            }
        }
        int dmg = crit ? (int) (base * 1.5f) : base;
        stateTag.putInt("LastDmg", dmg);
        stateTag.putBoolean("LastCrit", crit);
        stateTag.putBoolean("LastAdv", elemAdv);
        stateTag.putString("LastElem", elemTag);
        sl.sendParticles(crit ? ParticleTypes.CRIT : ParticleTypes.ELECTRIC_SPARK,
                worldPosition.getX() + 0.5, worldPosition.getY() + 1.25, worldPosition.getZ() + 0.5, crit ? 20 : 10, 0.3, 0.35, 0.3, 0.14);
        sl.playSound(null, worldPosition, crit ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.BLOCKS, 0.85f, crit ? 1.3f : 1.0f);
        String lbl = (crit ? "CRIT! " : "") + "-" + dmg + (elemAdv ? " (2x)" : "");
        triggerAnim(ANIM_DUMMY_HIT, crit ? 0xFFFF66 : (elemAdv ? 0x63F3E1 : 0xFF6B6B), lbl,
                target != null ? target.id() : "", false, 0, true, sp.getUUID());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  8. BOOSTER BOX DISPENSER — 12-Pack Retail Display Counter!
    // ═══════════════════════════════════════════════════════════════════════════
    public void rackInteract(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        int count = stateTag.getInt("PackCount");
        int earned = stateTag.getInt("Earned");
        UUID owner = stateTag.hasUUID("OwnerUuid") ? stateTag.getUUID("OwnerUuid") : null;

        // Owner claiming cash tray or restocking!
        if (owner != null && owner.equals(sp.getUUID()) && earned > 0 && !held.is(ModItems.BOOSTER_PACK.get())) {
            grantShards(sp, earned);
            stateTag.putInt("Earned", 0);
            sl.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9f, 1.4f);
            sp.displayClientMessage(Component.literal("✦ Collected " + earned + "◆ from Booster Rack cash tray!").withStyle(ChatFormatting.GOLD), true);
            syncNow();
            return;
        }
        if (held.is(ModItems.BOOSTER_PACK.get()) && count < RACK_MAX_PACKS) {
            if (owner == null) {
                stateTag.putUUID("OwnerUuid", sp.getUUID());
                stateTag.putString("OwnerName", sp.getName().getString());
            }
            held.shrink(1);
            stateTag.putInt("PackCount", count + 1);
            sl.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1.25f);
            sp.displayClientMessage(Component.literal("Stocked Booster Pack (" + (count + 1) + "/12)!").withStyle(ChatFormatting.AQUA), true);
            syncNow();
            return;
        }
        // Buy a pack right off the rack! (If unowned, defaults to auto-stocked shop with infinite 75◆ packs if empty!)
        if (count <= 0) {
            deny(sp, sl, "Rack is empty! Right-click holding Booster Packs to restock.");
            return;
        }
        int price = 75;
        if (!chargeShards(sp, price)) {
            deny(sp, sl, "Need " + price + "◆ to buy a pack!");
            return;
        }
        stateTag.putInt("PackCount", count - 1);
        stateTag.putInt("Earned", earned + price);
        giveOrDrop(sp, new ItemStack(ModItems.BOOSTER_PACK.get(), 1));
        sl.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85f, 1.45f);
        sp.displayClientMessage(Component.literal("✦ Bought Booster Pack! (" + (count - 1) + " left)").withStyle(ChatFormatting.GREEN), true);
        triggerAnim(ANIM_RACK_BUY, 0x62D6F5, "PACK! (" + (count - 1) + " LEFT)", "", false, 0, true, sp.getUUID());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  9. CARD APPRAISAL LAMP — Centering / Wear / Estimated PSA Hologram!
    // ═══════════════════════════════════════════════════════════════════════════
    public void appraiseInteract(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        if (stateTag.contains("AppCard")) {
            ItemStack old = ItemStack.of(stateTag.getCompound("AppCard"));
            giveOrDrop(sp, old);
            stateTag.remove("AppCard");
            sl.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7f, 1.1f);
            sp.displayClientMessage(Component.literal("Picked up card from Appraisal Desk.").withStyle(ChatFormatting.GRAY), true);
            syncNow();
            return;
        }
        if (!CardHelper.isCard(held)) {
            deny(sp, sl, "Hold a FatGoats card to appraise under the lamp!");
            return;
        }
        ItemStack one = held.split(1);
        CardDefinition def = CardHelper.getDef(one);
        int grade = CardHelper.getGrade(one);
        boolean foil = CardHelper.isFoil(one);
        int seed = Math.abs(one.serializeNBT().toString().hashCode());
        int centering = grade >= 9 ? 96 : (grade > 0 ? 60 + grade * 3 : (78 + seed % 21));
        int estMin = grade > 0 ? grade : Math.min(10, Math.max(4, (centering - 52) / 5));
        int estMax = grade > 0 ? grade : Math.min(10, estMin + 2);
        int salvage = def != null ? def.rarity().salvageShards * (foil ? 2 : 1) : 25;

        stateTag.put("AppCard", one.serializeNBT());
        stateTag.putInt("AppCenter", centering);
        stateTag.putString("AppEst", grade > 0 ? ("PSA " + grade) : ("EST " + estMin + "-" + estMax));
        stateTag.putInt("AppVal", salvage);
        sl.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.75f, 1.45f);
        sp.displayClientMessage(Component.literal("✦ Appraised! Centering " + centering + "% · Value " + salvage + "◆").withStyle(ChatFormatting.GOLD), true);
        triggerAnim(ANIM_APPRAISE, 0xFFE57F, stateTag.getString("AppEst"), def != null ? def.id() : "", foil, grade, true, sp.getUUID());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  10. PACK RIPPER GUILLOTINE — Public Laser Slice & 5-Card Midair Fan!
    // ═══════════════════════════════════════════════════════════════════════════
    public void ripPack(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        int packKind = held.is(ModItems.GOD_PACK.get()) ? 2
                : (held.is(ModItems.CHAOS_PACK.get()) ? 1
                : (held.is(ModItems.BOOSTER_PACK.get()) ? 0 : -1));
        if (packKind < 0) {
            deny(sp, sl, "Hold a Booster, Chaos, or God Pack to rip on the guillotine!");
            return;
        }
        held.shrink(1);
        int count = (packKind == 2) ? 5 : 4;
        ListTag pulled = new ListTag();
        String bestName = "";
        int bestCol = 0x62D6F5;
        int bestOrd = -1;
        for (int i = 0; i < count; i++) {
            CardDefinition def = rollCard(packKind, i == count - 1);
            boolean foil = (packKind == 2) || (packKind == 1 && RNG.nextDouble() < 0.45) || (RNG.nextDouble() < 0.22);
            ItemStack card = CardHelper.createStack(def, foil, 0);
            giveOrDrop(sp, card);
            final boolean isFoil = foil;
            sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
                d.unlock(def.id());
                if (isFoil) d.setFoil(def.id());
            });
            CompoundTag ct = new CompoundTag();
            ct.putString("Id", def.id());
            ct.putBoolean("Foil", foil);
            ct.putInt("Rgb", def.rarity().rgb);
            pulled.add(ct);
            if (def.rarity().ordinal() >= bestOrd) {
                bestOrd = def.rarity().ordinal();
                bestName = (foil ? "FOIL " : "") + def.name();
                bestCol = def.rarity().rgb;
            }
        }
        CapabilityEvents.sync(sp);
        stateTag.putInt("RipKind", packKind);
        stateTag.put("RipCards", pulled);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.25, worldPosition.getZ() + 0.5, 32, 0.45, 0.35, 0.45, 0.18);
        sl.playSound(null, worldPosition, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0f, 1.55f);
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.85f, 1.25f);
        sp.displayClientMessage(Component.literal("✦ RIPPED! Best Pull: " + bestName + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        triggerAnim(ANIM_RIP_PACK, bestCol, bestName, "", false, 0, true, sp.getUUID());
    }

    private CardDefinition rollCard(int packKind, boolean floorSlot) {
        CardRarity target;
        double r = RNG.nextDouble();
        if (packKind == 2) { // God Pack
            target = r < 0.25 ? CardRarity.SECRET_RARE : (r < 0.65 ? CardRarity.MYTHIC_RARE : CardRarity.LEGENDARY);
        } else if (packKind == 1) { // Chaos Pack
            CardRarity[] vals = CardRarity.values();
            target = vals[RNG.nextInt(vals.length)];
        } else { // Standard Booster (slot floor = ULTRA_RARE+)
            if (floorSlot) target = r < 0.10 ? CardRarity.SECRET_RARE : (r < 0.35 ? CardRarity.MYTHIC_RARE : (r < 0.65 ? CardRarity.LEGENDARY : CardRarity.ULTRA_RARE));
            else target = r < 0.12 ? CardRarity.LEGENDARY : (r < 0.42 ? CardRarity.ULTRA_RARE : CardRarity.RARE);
        }
        var pool = ModCards.ALL.stream().filter(c -> c.rarity() == target).toList();
        if (pool.isEmpty()) return ModCards.ALL.get(RNG.nextInt(ModCards.ALL.size()));
        return pool.get(RNG.nextInt(pool.size()));
    }

    /** Drops any stored cards or packs safely when the block is broken. */
    public void dropContents(Level level, BlockPos pos) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.8, z = pos.getZ() + 0.5;
        if (stateTag.contains("ACard")) Containers.dropItemStack(level, x, y, z, ItemStack.of(stateTag.getCompound("ACard")));
        if (stateTag.contains("BCard")) Containers.dropItemStack(level, x, y, z, ItemStack.of(stateTag.getCompound("BCard")));
        if (stateTag.contains("AucCard")) {
            ItemStack listed = ItemStack.of(stateTag.getCompound("AucCard"));
            UUID sellerId = stateTag.hasUUID("AucSeller") ? stateTag.getUUID("AucSeller") : null;
            UUID bidderId = stateTag.hasUUID("AucBidder") ? stateTag.getUUID("AucBidder") : null;
            int bid = stateTag.getInt("AucBid");
            if (level instanceof ServerLevel sl) {
                if (sellerId != null && !listed.isEmpty()) com.fatgoats.tcg.quest.PendingDelivery.give(sl.getServer(), sellerId, listed);
                else if (!listed.isEmpty()) Containers.dropItemStack(level, x, y, z, listed);
                if (bidderId != null && bid > 0) com.fatgoats.tcg.quest.PendingDelivery.shards(sl.getServer(), bidderId, bid);
            } else if (!listed.isEmpty()) {
                Containers.dropItemStack(level, x, y, z, listed);
            }
        }
        if (stateTag.hasUUID("OwnerUuid") && stateTag.getInt("Earned") > 0 && level instanceof ServerLevel sl) {
            com.fatgoats.tcg.quest.PendingDelivery.shards(sl.getServer(), stateTag.getUUID("OwnerUuid"), stateTag.getInt("Earned"));
            stateTag.putInt("Earned", 0);
        }
        if (stateTag.contains("AppCard")) Containers.dropItemStack(level, x, y, z, ItemStack.of(stateTag.getCompound("AppCard")));
        ListTag vault = stateTag.getList("VaultItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < vault.size(); i++) Containers.dropItemStack(level, x, y, z, ItemStack.of(vault.getCompound(i)));
        int packs = stateTag.getInt("PackCount");
        if (packs > 0) Containers.dropItemStack(level, x, y, z, new ItemStack(ModItems.BOOSTER_PACK.get(), packs));
    }

    // ── Economy & Utility Helpers ──
    private boolean chargeShards(ServerPlayer sp, int cost) {
        boolean[] paid = {false};
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
            if (d.getShards() >= cost) { d.addShards(-cost); paid[0] = true; }
        });
        if (paid[0]) CapabilityEvents.sync(sp);
        return paid[0];
    }

    private void grantShards(ServerPlayer sp, int amount) {
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> d.addShards(amount));
        CapabilityEvents.sync(sp);
    }

    private void giveOrDrop(ServerPlayer sp, ItemStack stack) {
        if (!sp.getInventory().add(stack)) sp.drop(stack, false);
    }

    private void deny(ServerPlayer sp, ServerLevel sl, String msg) {
        sl.playSound(null, worldPosition, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.55f, 1.05f);
        sp.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.RED), true);
    }

    // ── NBT & Sync ──
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("AnimKind", animKind);
        tag.putInt("AnimSeq", animSeq);
        tag.putInt("PrizeCol", prizeColor);
        tag.putString("PrizeLabel", prizeLabel);
        tag.putString("PrizeCard", prizeCardId);
        tag.putBoolean("PrizeFoil", prizeFoil);
        tag.putInt("PrizeGrade", prizeGrade);
        tag.putBoolean("OutcomeOk", outcomeSuccess);
        if (actorUuid != null) tag.putUUID("ActorUuid", actorUuid);
        tag.put("State", stateTag);
        tag.putLong("AucEnd", auctionEndTick);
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
        prizeGrade = tag.getInt("PrizeGrade");
        outcomeSuccess = !tag.contains("OutcomeOk") || tag.getBoolean("OutcomeOk");
        actorUuid = tag.hasUUID("ActorUuid") ? tag.getUUID("ActorUuid") : null;
        stateTag = tag.contains("State") ? tag.getCompound("State").copy() : new CompoundTag();
        auctionEndTick = tag.getLong("AucEnd");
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
        return new AABB(worldPosition).inflate(2.4, 2.8, 2.4);
    }
}
