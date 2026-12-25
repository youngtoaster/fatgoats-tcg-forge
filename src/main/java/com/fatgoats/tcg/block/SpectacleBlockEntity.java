package com.fatgoats.tcg.block;

import com.fatgoats.tcg.capability.CapabilityEvents;
import com.fatgoats.tcg.capability.PlayerCardDataProvider;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.item.RelicStaffItem;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2CSpectacleShowPacket;
import com.fatgoats.tcg.registry.ModBlockEntities;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.*;

/**
 * Unified persistent & synced BlockEntity powering all 10 v12.0.0 Grand Spectacle stations:
 *  Summon Altar, Tournament Bracket, Deck Portal, Bounty Board, Prestige Shrine,
 *  Party Pack Cannon, 360° Holo Carousel, Walkout Gate, Daily Streak Kiosk & Photo Booth!
 */
public class SpectacleBlockEntity extends BlockEntity {
    public static final int ANIM_IDLE = 0;
    public static final int ANIM_SUMMON = 1;
    public static final int ANIM_TOURNAMENT = 2;
    public static final int ANIM_SCAN = 3;
    public static final int ANIM_BOUNTY_CLAIM = 4;
    public static final int ANIM_PRESTIGE = 5;
    public static final int ANIM_CANNON_FIRE = 6;
    public static final int ANIM_CAROUSEL_FOCUS = 7;
    public static final int ANIM_WALKOUT = 8;
    public static final int ANIM_STREAK_STAMP = 9;
    public static final int ANIM_PHOTO_FLASH = 10;

    private static final Random RNG = new Random();
    private static final String[] NPC_NAMES = {"Rookie Goat", "Shadow Mikey", "Solar Toaster", "Vault Keeper"};

    private int animKind = ANIM_IDLE;
    private int animSeq = 0;
    private int accentRgb = 0xFFD966;
    private String label = "";
    private String subLabel = "";
    private String cardId = "";
    private boolean foil = false;
    private int grade = 0;
    @Nullable private UUID actorUuid = null;
    private long clientAnimStartMs = 0L;
    private int seenSeq = 0;
    private CompoundTag stateTag = new CompoundTag();

    // Ephemeral gate cooldown per player so walk-through gates trigger crisply once per pass
    private final Map<UUID, Long> gateCooldown = new HashMap<>();

    public SpectacleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPECTACLE.get(), pos, state);
    }

    public SpectacleBlockType getObjectType() {
        if (getBlockState().getBlock() instanceof SpectacleBlock b) return b.getType();
        return SpectacleBlockType.SUMMON_ALTAR;
    }

    public void syncNow() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void trigger(int kind, int rgb, String lbl, String sub, String cId, boolean isFoil, int g, @Nullable UUID actor) {
        this.animKind = kind;
        this.accentRgb = rgb;
        this.label = lbl == null ? "" : lbl;
        this.subLabel = sub == null ? "" : sub;
        this.cardId = cId == null ? "" : cId;
        this.foil = isFoil;
        this.grade = g;
        this.actorUuid = actor;
        this.animSeq++;
        syncNow();
    }

    public int getAnimKind() { return animKind; }
    public int getAnimSeq() { return animSeq; }
    public int getAccentRgb() { return accentRgb; }
    public String getLabel() { return label; }
    public String getSubLabel() { return subLabel; }
    public String getCardId() { return cardId; }
    public boolean isFoil() { return foil; }
    public int getGrade() { return grade; }
    @Nullable public UUID getActorUuid() { return actorUuid; }
    public CompoundTag getStateTag() { return stateTag; }

    public long getClientAnimElapsedMs() {
        if (animKind == ANIM_IDLE || clientAnimStartMs == 0L) return Long.MAX_VALUE;
        return System.currentTimeMillis() - clientAnimStartMs;
    }

    // ── Walk-Through Gate Tick (Deck Portal & Walkout Gate) ──
    public static void serverTick(Level level, BlockPos pos, BlockState state, SpectacleBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || sl.getGameTime() % 6 != 0) return;
        AABB zone = new AABB(pos).inflate(0.25, 0.5, 0.25);
        long now = sl.getGameTime();
        for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, zone)) {
            long last = be.gateCooldown.getOrDefault(sp.getUUID(), 0L);
            if (now - last < 120L) continue; // 6s cooldown
            be.gateCooldown.put(sp.getUUID(), now);
            if (be.getObjectType() == SpectacleBlockType.DECK_PORTAL) be.scanPlayer(sp, sl);
            else if (be.getObjectType() == SpectacleBlockType.WALKOUT_GATE) be.triggerWalkout(sp, sl);
        }
    }

    // ── #1 DRAGON SUMMON ALTAR (3 sacrifices -> guaranteed Mythic/Secret Rare!) ──
    public void summonInteract(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        ListTag sacs = stateTag.getList("Sacs", Tag.TAG_COMPOUND);
        if (!CardHelper.isCard(held) || CardHelper.isTrophyPhoto(held) || !CardHelper.canConsumeAsMaterial(held)) {
            if (!sacs.isEmpty() && !CardHelper.isCard(held)) {
                ItemStack back = ItemStack.of((CompoundTag) sacs.remove(sacs.size() - 1));
                stateTag.put("Sacs", sacs);
                giveOrDrop(sp, back);
                sp.displayClientMessage(Component.literal("Retrieved sacrifice (" + sacs.size() + "/3).").withStyle(ChatFormatting.GRAY), true);
                syncNow();
            } else {
                deny(sp, sl, "Hold 3 raw FatGoats cards (one at a time) to summon a Mythic or Secret Rare!");
            }
            return;
        }
        sacs.add(held.split(1).serializeNBT());
        stateTag.put("Sacs", sacs);
        sl.playSound(null, worldPosition, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 0.9f, 0.9f + sacs.size() * 0.2f);
        if (sacs.size() < 3) {
            sp.displayClientMessage(Component.literal("✦ Sacrifice placed (" + sacs.size() + "/3)!").withStyle(ChatFormatting.GOLD), true);
            syncNow();
            return;
        }
        // 3/3 — Summon guaranteed Mythic or Secret Rare!
        stateTag.remove("Sacs");
        boolean secret = RNG.nextDouble() < 0.35;
        CardRarity target = secret ? CardRarity.SECRET_RARE : CardRarity.MYTHIC_RARE;
        var pool = ModCards.ALL.stream().filter(c -> c.rarity() == target).toList();
        CardDefinition out = pool.isEmpty() ? ModCards.ALL.get(0) : pool.get(RNG.nextInt(pool.size()));
        boolean isFoil = secret || RNG.nextDouble() < 0.55;
        ItemStack reward = CardHelper.createStack(out, isFoil, 0);
        giveOrDrop(sp, reward);
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> {
            d.unlock(out.id());
            if (isFoil) d.setFoil(out.id());
        });
        CapabilityEvents.sync(sp);

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
        if (bolt != null) { bolt.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5); bolt.setVisualOnly(true); sl.addFreshEntity(bolt); }
        sl.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.6, worldPosition.getZ() + 0.5, 48, 0.5, 1.2, 0.5, 0.16);
        sl.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.15f);
        sp.displayClientMessage(Component.literal("✦ SUMMONED " + (isFoil ? "FOIL " : "") + out.name() + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        trigger(ANIM_SUMMON, out.rarity().rgb, out.name(), target.label.toUpperCase(), out.id(), isFoil, 0, sp.getUUID());
    }

    // ── #2 TOURNAMENT BRACKET BOARD (4-Player Knockout!) ──
    public void tournamentInteract(ServerPlayer sp, ServerLevel sl, boolean startNow) {
        ListTag players = stateTag.getList("TournPlayers", Tag.TAG_STRING);
        String name = sp.getName().getString();
        boolean already = false;
        for (int i = 0; i < players.size(); i++) if (players.getString(i).equals(name)) already = true;

        if (!startNow && !already && players.size() < 4) {
            players.add(StringTag.valueOf(name));
            stateTag.put("TournPlayers", players);
            sl.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_PLING.get(), SoundSource.BLOCKS, 0.8f, 1.4f);
            sp.displayClientMessage(Component.literal("Joined Tournament (" + players.size() + "/4)! Shift-click to START!").withStyle(ChatFormatting.AQUA), true);
            syncNow();
            return;
        }
        if (players.size() < 2) {
            deny(sp, sl, "Need at least 2 duelists to start a tournament!");
            return;
        }
        if (!already && startNow) {
            deny(sp, sl, "Join the bracket before starting the tournament!");
            return;
        }
        long today = LocalDate.now().toEpochDay();
        if (stateTag.getLong("TournDay") == today) {
            deny(sp, sl, "This board already ran a tournament today!");
            return;
        }
        // Fill remaining seats with NPC rivals & run dramatic bracket!
        List<String> roster = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) roster.add(players.getString(i));
        int ni = 0;
        while (roster.size() < 4) roster.add(NPC_NAMES[ni++ % NPC_NAMES.length]);

        String w1 = roster.get(RNG.nextInt(2));
        String w2 = roster.get(2 + RNG.nextInt(2));
        String champ = RNG.nextBoolean() ? w1 : w2;
        stateTag.putString("TournSemi1", w1);
        stateTag.putString("TournSemi2", w2);
        stateTag.putString("TournChamp", champ);
        stateTag.put("TournR1", toStringList(roster));
        stateTag.remove("TournPlayers");
        stateTag.putLong("TournDay", today);

        ServerPlayer winner = sl.getServer().getPlayerList().getPlayerByName(champ);
        if (winner != null) {
            grantShards(winner, 300);
            giveOrDrop(winner, new ItemStack(ModItems.GOD_PACK.get(), 1));
            winner.displayClientMessage(Component.literal("✦ TOURNAMENT CHAMPION! +300◆ & GOD PACK!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        } else {
            ServerPlayer named = sl.getServer().getPlayerList().getPlayerByName(champ);
            if (named == null) {
                for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
                    if (p.getScoreboardName().equals(champ) || p.getName().getString().equals(champ)) {
                        named = p;
                        break;
                    }
                }
            }
            if (named != null) {
                com.fatgoats.tcg.quest.PendingDelivery.shards(sl.getServer(), named.getUUID(), 300);
                com.fatgoats.tcg.quest.PendingDelivery.give(sl.getServer(), named.getUUID(), new ItemStack(ModItems.GOD_PACK.get(), 1));
            }
        }
        sl.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + 2.2, worldPosition.getZ() + 0.5, 42, 0.6, 0.6, 0.6, 0.22);
        sl.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.25f);
        trigger(ANIM_TOURNAMENT, 0xFFD966, "CHAMP: " + champ, w1 + " vs " + w2, "", false, 0, sp.getUUID());
    }

    // ── #4 DECK PORTAL (Card-Scanner Archway) ──
    public void scanPlayer(ServerPlayer sp, ServerLevel sl) {
        String topCardId = "";
        int elRgb = 0x63F3E1;
        String summary = sp.getName().getString();
        ItemStack main = sp.getMainHandItem();
        if (main.is(ModItems.RELIC_STAFF.get())) {
            CardDefinition d = RelicStaffItem.getSocketedDef(main);
            if (d != null) { topCardId = d.id(); elRgb = d.element().rgb; summary = d.name(); }
        } else if (CardHelper.isCard(main)) {
            CardDefinition d = CardHelper.getDef(main);
            if (d != null) { topCardId = d.id(); elRgb = d.element().rgb; summary = d.name(); }
        }
        final int[] count = {0};
        sp.getCapability(PlayerCardDataProvider.PLAYER_CARD_DATA).ifPresent(d -> count[0] = d.getUnlocked().size());
        sl.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.65f, 1.65f);
        trigger(ANIM_SCAN, elRgb, sp.getName().getString(), count[0] + "/" + ModCards.ALL.size() + " · " + summary, topCardId, false, 0, sp.getUUID());
    }

    // ── #6 BOUNTY WANTED BOARD ──
    private static final String[] BOUNTY_DESCS = {"DELIVER 1 DIAMOND", "DELIVER 3 EMERALDS", "HOLD ANY FOIL CARD"};
    private static final int[] BOUNTY_REWARDS = {140, 180, 220};

    public void bountyInteract(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        CompoundTag claims = stateTag.getCompound("BountyClaims");
        String claimKey = sp.getUUID().toString();
        long today = LocalDate.now().toEpochDay();
        if (claims.getLong(claimKey) == today) {
            deny(sp, sl, "You already claimed today's bounty. Come back tomorrow!");
            return;
        }
        int bIdx = stateTag.getInt("BountyIdx") % BOUNTY_DESCS.length;
        boolean ok = false;
        if (bIdx == 0 && held.is(Items.DIAMOND)) { held.shrink(1); ok = true; }
        else if (bIdx == 1 && held.is(Items.EMERALD) && held.getCount() >= 3) { held.shrink(3); ok = true; }
        else if (bIdx == 2 && CardHelper.isCard(held) && CardHelper.isFoil(held) && !CardHelper.isTrophyPhoto(held)) { ok = true; }

        if (!ok) {
            deny(sp, sl, "Bounty: " + BOUNTY_DESCS[bIdx] + " (Reward: " + BOUNTY_REWARDS[bIdx] + "◆ + Pack!)");
            return;
        }
        claims.putLong(claimKey, today);
        stateTag.put("BountyClaims", claims);
        int reward = BOUNTY_REWARDS[bIdx];
        grantShards(sp, reward);
        giveOrDrop(sp, new ItemStack(ModItems.BOOSTER_PACK.get(), 1));
        stateTag.putInt("BountyIdx", (bIdx + 1) % BOUNTY_DESCS.length);
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.35f);
        sp.displayClientMessage(Component.literal("✦ BOUNTY CLAIMED! +" + reward + "◆ & BOOSTER PACK!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        trigger(ANIM_BOUNTY_CLAIM, 0xFF6B6B, "CLAIMED! +" + reward + "◆", BOUNTY_DESCS[stateTag.getInt("BountyIdx")], "", false, 0, sp.getUUID());
    }

    // ── #7 PRISMATIC PRESTIGE SHRINE (3 identical cards -> PRISMATIC ★1..★3!) ──
    public void prestigeInteract(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        if (!CardHelper.isCard(held) || CardHelper.isTrophyPhoto(held)
                || CardHelper.getGrade(held) > 0 || CardHelper.getSleeve(held) > 0) {
            deny(sp, sl, "Hold an ungraded, unsleeved card (need 3 matching copies) to ascend!");
            return;
        }
        CardDefinition def = CardHelper.getDef(held);
        int curP = CardHelper.getPrestige(held);
        if (def == null || curP >= 3) {
            deny(sp, sl, "That card is already MAX Prismatic ★3!");
            return;
        }
        int total = 0;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (CardHelper.isCard(s) && !CardHelper.isTrophyPhoto(s)
                    && CardHelper.getGrade(s) == 0 && CardHelper.getSleeve(s) == 0
                    && def.id().equals(CardHelper.getDef(s).id())) total += s.getCount();
        }
        if (total < 3) {
            deny(sp, sl, "Need 3 copies of " + def.name() + " (have " + total + "/3)!");
            return;
        }
        int need = 3;
        for (int i = 0; i < sp.getInventory().getContainerSize() && need > 0; i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (CardHelper.isCard(s) && !CardHelper.isTrophyPhoto(s)
                    && CardHelper.getGrade(s) == 0 && CardHelper.getSleeve(s) == 0
                    && def.id().equals(CardHelper.getDef(s).id())) {
                int take = Math.min(need, s.getCount());
                s.shrink(take);
                need -= take;
            }
        }
        ItemStack ascended = CardHelper.createStack(def, true, 0);
        CardHelper.setPrestige(ascended, curP + 1);
        giveOrDrop(sp, ascended);
        sl.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, 50, 0.5, 0.8, 0.5, 0.2);
        sl.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.45f);
        sp.displayClientMessage(Component.literal("✦ PRISMATIC ★" + (curP + 1) + " " + def.name() + "!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
        trigger(ANIM_PRESTIGE, 0xF08CE8, "PRISMATIC ★" + (curP + 1), def.name(), def.id(), true, 0, sp.getUUID());
    }

    // ── #8 PARTY PACK MORTAR CANNON ──
    public void cannonInteract(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        int loaded = stateTag.getInt("CannonPacks");
        if (held.is(ModItems.BOOSTER_PACK.get()) && loaded < 8) {
            held.shrink(1);
            stateTag.putInt("CannonPacks", loaded + 1);
            sl.playSound(null, worldPosition, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 0.8f, 1.3f);
            sp.displayClientMessage(Component.literal("Loaded Booster Pack (" + (loaded + 1) + "/8)! Right-click empty to FIRE!").withStyle(ChatFormatting.GOLD), true);
            syncNow();
            return;
        }
        if (loaded <= 0) {
            deny(sp, sl, "Hold Booster Packs to load the Party Cannon!");
            return;
        }
        stateTag.putInt("CannonPacks", 0);
        // Launch real collectible pack items upward in a celebratory arc!
        Vec3 c = Vec3.atCenterOf(worldPosition).add(0, 1.2, 0);
        for (int i = 0; i < loaded; i++) {
            double ang = (i * Math.PI * 2.0 / loaded) + RNG.nextDouble() * 0.4;
            double spd = 0.22 + RNG.nextDouble() * 0.14;
            ItemEntity ie = new ItemEntity(sl, c.x, c.y, c.z, new ItemStack(ModItems.BOOSTER_PACK.get(), 1));
            ie.setDeltaMovement(Math.cos(ang) * spd, 0.55 + RNG.nextDouble() * 0.25, Math.sin(ang) * spd);
            ie.setPickUpDelay(25);
            sl.addFreshEntity(ie);
        }
        sl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 2, 0.2, 0.2, 0.2, 0.0);
        sl.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + 0.5, c.z, 42, 0.8, 0.8, 0.8, 0.24);
        sl.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 0.9f, 1.2f);
        trigger(ANIM_CANNON_FIRE, 0xFFD966, "FIRE!! x" + loaded, "PARTY RAIN", "", false, 0, sp.getUUID());
    }

    // ── #9 360° MUSEUM HOLO CAROUSEL (6 cards orbiting!) ──
    public void carouselInteract(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        ListTag items = stateTag.getList("RingItems", Tag.TAG_COMPOUND);
        if (CardHelper.isCard(held) && items.size() < 6) {
            items.add(held.split(1).serializeNBT());
            stateTag.put("RingItems", items);
            sl.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1.3f);
            sp.displayClientMessage(Component.literal("Added card to Carousel (" + items.size() + "/6)!").withStyle(ChatFormatting.AQUA), true);
            syncNow();
            return;
        }
        if (sp.isShiftKeyDown() && !items.isEmpty()) {
            giveOrDrop(sp, ItemStack.of((CompoundTag) items.remove(items.size() - 1)));
            stateTag.put("RingItems", items);
            sp.displayClientMessage(Component.literal("Removed card (" + items.size() + "/6 left).").withStyle(ChatFormatting.GRAY), true);
            syncNow();
            return;
        }
        if (!items.isEmpty()) {
            int focus = (stateTag.getInt("FocusIdx") + 1) % items.size();
            stateTag.putInt("FocusIdx", focus);
            ItemStack fs = ItemStack.of(items.getCompound(focus));
            CardDefinition def = CardHelper.getDef(fs);
            sl.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.BLOCKS, 0.65f, 1.4f);
            trigger(ANIM_CAROUSEL_FOCUS, def != null ? def.rarity().rgb : 0x62D6F5,
                    def != null ? def.name() : "CARD", (focus + 1) + "/" + items.size(),
                    def != null ? def.id() : "", CardHelper.isFoil(fs), CardHelper.getGrade(fs), sp.getUUID());
        } else {
            deny(sp, sl, "Hold cards to display on the 360° Carousel (up to 6)!");
        }
    }

    // ── #10 DUELIST WALKOUT PYRO TUNNEL ──
    public void triggerWalkout(ServerPlayer sp, ServerLevel sl) {
        String name = sp.getName().getString().toUpperCase();
        sl.sendParticles(ParticleTypes.FLAME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.4, worldPosition.getZ() + 0.5, 24, 0.6, 0.3, 0.2, 0.08);
        sl.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.8, worldPosition.getZ() + 0.5, 28, 0.5, 0.5, 0.5, 0.16);
        sl.playSound(null, worldPosition, SoundEvents.RAID_HORN.get(), SoundSource.BLOCKS, 0.9f, 1.25f);
        trigger(ANIM_WALKOUT, 0xFFD966, "NOW ENTERING", name, "", false, 0, sp.getUUID());
    }

    // ── #11 DAILY CHECK-IN STREAK KIOSK ──
    public void claimDailyStreak(ServerPlayer sp, ServerLevel sl) {
        CompoundTag streaks = stateTag.getCompound("Streaks");
        String key = sp.getUUID().toString();
        CompoundTag me = streaks.getCompound(key);
        long today = LocalDate.now().toEpochDay();
        long lastDay = me.getLong("LastDay");
        int streak = me.getInt("Streak");

        if (lastDay == today) {
            deny(sp, sl, "Already claimed Day " + streak + "! Come back tomorrow!");
            return;
        }
        streak = (lastDay == today - 1) ? ((streak % 7) + 1) : 1;
        me.putLong("LastDay", today);
        me.putInt("Streak", streak);
        streaks.put(key, me);
        stateTag.put("Streaks", streaks);

        int shards = 30 + streak * 25;
        grantShards(sp, shards);
        if (streak == 7) {
            giveOrDrop(sp, new ItemStack(ModItems.GOD_PACK.get(), 1));
            sl.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.8, worldPosition.getZ() + 0.5, 48, 0.6, 0.8, 0.6, 0.24);
            sp.displayClientMessage(Component.literal("✦ DAY 7 JACKPOT! +" + shards + "◆ & GOD PACK!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        } else {
            sp.displayClientMessage(Component.literal("✦ DAY " + streak + "/7 STREAK! +" + shards + "◆!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
        }
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.85f, 1.3f);
        trigger(ANIM_STREAK_STAMP, streak == 7 ? 0xFFD966 : 0x63F3E1, "DAY " + streak + "/7 · +" + shards + "◆",
                streak == 7 ? "JACKPOT GOD PACK!" : "STREAK STAMPED!", "", false, 0, sp.getUUID());
    }

    // ── #12 HOLO PHOTO BOOTH ──
    public void takePhoto(ServerPlayer sp, ServerLevel sl, ItemStack held) {
        if (!CardHelper.isCard(held) || CardHelper.isTrophyPhoto(held)) {
            deny(sp, sl, "Hold a playable FatGoats card to snap a framed Trophy Photo!");
            return;
        }
        CardDefinition def = CardHelper.getDef(held);
        if (def == null) return;
        boolean isFoil = CardHelper.isFoil(held);
        int g = CardHelper.getGrade(held);
        // Stamp Photo metadata onto a commemorative copy (no card lost!) — costs 25◆
        if (!chargeShards(sp, 25)) {
            deny(sp, sl, "Need 25◆ to print a Holo Trophy Photo!");
            return;
        }
        ItemStack frame = CardHelper.createStack(def, isFoil, g);
        frame.getOrCreateTag().putString("PhotoOwner", sp.getName().getString());
        frame.getOrCreateTag().putString("PhotoDate", LocalDate.now().toString());
        frame.setHoverName(Component.literal("✦ Photo: " + def.name() + " (" + sp.getName().getString() + ")").withStyle(ChatFormatting.GOLD));
        giveOrDrop(sp, frame);
        sl.sendParticles(ParticleTypes.FLASH, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0.0);
        sl.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.BLOCKS, 1.0f, 1.9f);
        sp.displayClientMessage(Component.literal("✦ SNAP! Framed Trophy Photo printed!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
        trigger(ANIM_PHOTO_FLASH, 0xFFFFFF, "SNAP! PRINTED!", sp.getName().getString(), def.id(), isFoil, g, sp.getUUID());
    }

    public void dropContents(Level level, BlockPos pos) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.8, z = pos.getZ() + 0.5;
        for (String key : new String[]{"Sacs", "RingItems"}) {
            ListTag list = stateTag.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) Containers.dropItemStack(level, x, y, z, ItemStack.of(list.getCompound(i)));
        }
        int cp = stateTag.getInt("CannonPacks");
        if (cp > 0) Containers.dropItemStack(level, x, y, z, new ItemStack(ModItems.BOOSTER_PACK.get(), cp));
    }

    private ListTag toStringList(List<String> list) {
        ListTag lt = new ListTag();
        for (String s : list) lt.add(StringTag.valueOf(s));
        return lt;
    }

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

    private void giveOrDrop(ServerPlayer sp, ItemStack s) {
        if (!sp.getInventory().add(s)) sp.drop(s, false);
    }

    private void deny(ServerPlayer sp, ServerLevel sl, String msg) {
        sl.playSound(null, worldPosition, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.55f, 1.05f);
        sp.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.RED), true);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("AnimKind", animKind);
        tag.putInt("AnimSeq", animSeq);
        tag.putInt("Accent", accentRgb);
        tag.putString("Lbl", label);
        tag.putString("Sub", subLabel);
        tag.putString("CardId", cardId);
        tag.putBoolean("Foil", foil);
        tag.putInt("Grade", grade);
        if (actorUuid != null) tag.putUUID("Actor", actorUuid);
        tag.put("State", stateTag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        animKind = tag.getInt("AnimKind");
        int nextSeq = tag.getInt("AnimSeq");
        accentRgb = tag.getInt("Accent");
        label = tag.getString("Lbl");
        subLabel = tag.getString("Sub");
        cardId = tag.getString("CardId");
        foil = tag.getBoolean("Foil");
        grade = tag.getInt("Grade");
        actorUuid = tag.hasUUID("Actor") ? tag.getUUID("Actor") : null;
        stateTag = tag.contains("State") ? tag.getCompound("State").copy() : new CompoundTag();
        if (nextSeq != seenSeq) {
            seenSeq = nextSeq;
            animSeq = nextSeq;
            if (animKind != ANIM_IDLE) clientAnimStartMs = System.currentTimeMillis();
        }
    }

    @Override public CompoundTag getUpdateTag() { CompoundTag t = super.getUpdateTag(); saveAdditional(t); return t; }
    @Nullable @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(3.0, 3.6, 3.0); }
}
