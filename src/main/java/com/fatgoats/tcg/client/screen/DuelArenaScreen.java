package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SDuelFinishPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class DuelArenaScreen extends Screen {
    private static final Random RNG = new Random();
    private static final String[] DIFFS = {"Rookie", "Champion", "Mythic Boss"};
    private static final float[] DIFF_MULT = {0.82f, 1.05f, 1.30f};

    private int difficulty = 0;
    private int scrollRow = 0;
    private final List<CardDefinition> roster = new ArrayList<>();

    private final List<CardDefinition> playerSquad = new ArrayList<>();
    private final List<CardDefinition> rivalSquad = new ArrayList<>();
    private int pIdx = 0, rIdx = 0;
    private int playerHP, playerMaxHP, rivalHP, rivalMaxHP;
    private int momentum = 0;
    private boolean guarding = false;
    private boolean playerFoil = false;
    private int playerGrade = 0;
    private String synergyLabel = "";
    private int turn = 1;
    private String lastLog = "Select difficulty & champion (or use your 3-card Vault Squad)!";
    private boolean finished = false, playerWon = false;

    private long shakeStartMs = 0L;
    private String dmgFloat = "";
    private long dmgFloatMs = 0L;
    private boolean dmgOnRival = true;

    private int px, py, pw, ph;

    public DuelArenaScreen(BlockPos arenaPos) {
        super(Component.literal("TCG Duel Arena"));
    }

    @Override
    protected void init() {
        pw = Math.min(468, width - 18);
        ph = Math.min(258, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        roster.clear();
        for (CardDefinition def : ModCards.ALL) {
            if (ClientCache.DATA.isUnlocked(def.id())) roster.add(def);
        }
        if (roster.isEmpty()) {
            Inventory inv = Minecraft.getInstance().player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (CardHelper.isCard(s)) {
                    CardDefinition d = CardHelper.getDef(s);
                    if (d != null && !roster.contains(d)) roster.add(d);
                }
            }
        }
    }

    private void startSquadDuel(CardDefinition lead) {
        playerSquad.clear();
        rivalSquad.clear();
        if (lead != null) playerSquad.add(lead);
        for (String sid : ClientCache.DATA.getSquad()) {
            CardDefinition d = ModCards.get(sid);
            if (d != null && !playerSquad.contains(d) && playerSquad.size() < 3) playerSquad.add(d);
        }
        // Build rival squad of same size!
        for (int i = 0; i < playerSquad.size(); i++) {
            rivalSquad.add(difficulty == 2 ? ModCards.randomWeighted(RNG) : ModCards.random(RNG));
        }

        // Character synergy check!
        Map<String, Integer> counts = new HashMap<>();
        for (CardDefinition d : playerSquad) counts.merge(d.character(), 1, Integer::sum);
        synergyLabel = "";
        for (var e : counts.entrySet()) {
            if (e.getValue() >= 2) {
                synergyLabel = "SYNERGY: " + e.getKey() + " x" + e.getValue() + " (+15% ATK)";
                break;
            }
        }

        pIdx = 0; rIdx = 0; turn = 1; momentum = 0; finished = false;
        loadActivePair();
        lastLog = playerSquad.get(0).name() + " vs " + rivalSquad.get(0).name() + "! (" + DIFFS[difficulty] + ")";
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.RAID_HORN.get(), 1.2f));
    }

    private void loadActivePair() {
        CardDefinition p = playerSquad.get(pIdx);
        CardDefinition r = rivalSquad.get(rIdx);
        playerFoil = ClientCache.DATA.isFoil(p.id());
        playerGrade = 0;
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (CardHelper.isCard(s) && p.id().equals(CardHelper.getDef(s).id())) {
                playerGrade = Math.max(playerGrade, CardHelper.getGrade(s));
                if (CardHelper.isFoil(s)) playerFoil = true;
            }
        }
        double bonus = 1.0 + (playerFoil ? 0.12 : 0.0) + (playerGrade >= 9 ? 0.10 : (playerGrade >= 7 ? 0.05 : 0.0));
        playerMaxHP = (int) (p.hp() * bonus);
        playerHP = playerMaxHP;
        rivalMaxHP = (int) (r.hp() * DIFF_MULT[difficulty]);
        rivalHP = rivalMaxHP;
    }

    private void takeMove(int move) {
        if (finished || playerSquad.isEmpty()) return;
        if (move == 3 && momentum < 100) return;
        CardDefinition p = playerSquad.get(pIdx);
        CardDefinition r = rivalSquad.get(rIdx);

        guarding = (move == 2);
        double bonus = 1.0 + (playerFoil ? 0.15 : 0.0) + (playerGrade >= 9 ? 0.10 : 0.0) + (synergyLabel.isEmpty() ? 0.0 : 0.15);
        float eff = p.element().matchupAgainst(r.element());
        float defFactor = 1.0f - Math.min(0.32f, r.def() / 16000f);

        int base = switch (move) {
            case 0 -> (int) (p.atk() * (0.28 + RNG.nextDouble() * 0.12));
            case 1 -> (int) (p.atk() * (0.37 + RNG.nextDouble() * 0.17));
            case 3 -> (int) (p.atk() * 0.85);
            default -> (int) (p.atk() * 0.10);
        };
        int pDmg = Math.max(40, (int) (base * bonus * eff * defFactor));
        if (move == 3) momentum = 0;
        else momentum = Math.min(100, momentum + (move == 2 ? 35 : 25));

        rivalHP = Math.max(0, rivalHP - pDmg);
        shakeStartMs = System.currentTimeMillis();
        dmgFloat = "-" + pDmg + (eff > 1.1f ? " SUPER!" : (eff < 0.9f ? " weak" : ""));
        dmgFloatMs = shakeStartMs;
        dmgOnRival = true;

        if (rivalHP <= 0) {
            if (rIdx + 1 < rivalSquad.size()) {
                rIdx++;
                loadActivePair();
                lastLog = "KO! Rival sends out " + rivalSquad.get(rIdx).name() + "!";
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.25f));
                return;
            }
            finished = true;
            playerWon = true;
            int em = switch (difficulty) { case 1 -> 6; case 2 -> 12; default -> 3; };
            int sh = switch (difficulty) { case 1 -> 60; case 2 -> 120; default -> 25; };
            lastLog = "VICTORY! +" + em + " Emeralds & +" + sh + " Goat Shards!";
            ModNetwork.sendToServer(new C2SDuelFinishPacket(true, difficulty));
            return;
        }

        float rEff = r.element().matchupAgainst(p.element());
        int rDmg = Math.max(25, (int) (r.atk() * (0.21 + RNG.nextDouble() * 0.14) * DIFF_MULT[difficulty] * rEff));
        if (guarding) rDmg = (int) (rDmg * 0.38);
        playerHP = Math.max(0, playerHP - rDmg);

        if (playerHP <= 0) {
            if (pIdx + 1 < playerSquad.size()) {
                pIdx++;
                loadActivePair();
                lastLog = "Down! Next squad member: " + playerSquad.get(pIdx).name() + "!";
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SHIELD_BREAK, 0.9f));
                return;
            }
            finished = true;
            playerWon = false;
            lastLog = "Defeated! (+10 consolation Goat Shards)";
            ModNetwork.sendToServer(new C2SDuelFinishPacket(false, difficulty));
            return;
        }

        String mv = switch (move) { case 0 -> "Strike"; case 1 -> "Ability"; case 3 -> "ULTIMATE!"; default -> "Guard"; };
        lastLog = "T" + turn + ": " + mv + " dealt " + pDmg + "  •  Rival hit " + rDmg;
        turn++;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                move == 3 ? SoundEvents.GENERIC_EXPLODE : (move == 1 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG), 1.0f));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        int shake = (System.currentTimeMillis() - shakeStartMs < 180) ? (int) (Math.sin(System.currentTimeMillis() * 0.12) * 3) : 0;
        VaultTheme.drawPanel(g, px + shake, py, pw, ph, 0xD9A441);

        if (playerSquad.isEmpty()) {
            g.drawCenteredString(font, "⚔ FATGOATS TCG DUEL ARENA ⚔", px + pw / 2, py + 10, VaultTheme.GOLD_BRIGHT);
            // Difficulty pills
            int dx = px + (pw - 268) / 2;
            for (int i = 0; i < 3; i++) {
                VaultTheme.drawStyledButton(g, font, dx + i * 92, py + 26, 84, 15, DIFFS[i], i == difficulty, inRect(mouseX, mouseY, dx + i * 92, py + 26, 84, 15));
            }
            if (roster.isEmpty()) {
                g.drawCenteredString(font, "Unlock at least 1 card first to duel!", px + pw / 2, py + ph / 2 - 4, VaultTheme.TEXT_RED);
            } else {
                int cols = 6, tw = 56, th = 75, gap = 8;
                int sx = px + (pw - (cols * tw + (cols - 1) * gap)) / 2;
                int sy = py + 48;
                int startIdx = scrollRow * cols;
                for (int i = 0; i < 12 && startIdx + i < roster.size(); i++) {
                    CardDefinition d = roster.get(startIdx + i);
                    int x = sx + (i % cols) * (tw + gap);
                    int y = sy + (i / cols) * (th + gap + 4);
                    boolean hov = inRect(mouseX, mouseY, x, y, tw, th);
                    VaultTheme.drawCardThumb(g, font, d, x, y, tw, th, true, ClientCache.DATA.isFoil(d.id()), 0, 0, hov, ClientCache.DATA.isInSquad(d.id()));
                    if (hov) g.renderTooltip(font, Component.literal(d.name() + " • " + d.element().label + " • ATK " + d.atk()), mouseX, mouseY);
                }
            }
            String sqInfo = "Squad: " + ClientCache.DATA.getSquad().size() + "/3  •  Streak: " + ClientCache.DATA.getWinStreak() + " (Best " + ClientCache.DATA.getBestStreak() + ")";
            g.drawString(font, sqInfo, px + 14, py + ph - 19, VaultTheme.TEXT_AQUA, false);
            VaultTheme.drawStyledButton(g, font, px + pw - 66, py + ph - 24, 52, 16, "Close", false, inRect(mouseX, mouseY, px + pw - 66, py + ph - 24, 52, 16));
            return;
        }

        CardDefinition pCard = playerSquad.get(pIdx);
        CardDefinition rCard = rivalSquad.get(rIdx);
        float eff = pCard.element().matchupAgainst(rCard.element());

        g.drawCenteredString(font, "⚔ " + DIFFS[difficulty].toUpperCase() + " DUEL • TURN " + turn + " • " + (pIdx + 1) + "/" + playerSquad.size() + " vs " + (rIdx + 1) + "/" + rivalSquad.size() + " ⚔", px + pw / 2, py + 8, VaultTheme.GOLD_BRIGHT);
        if (!synergyLabel.isEmpty()) g.drawCenteredString(font, synergyLabel, px + pw / 2, py + 20, VaultTheme.TEXT_AQUA);

        int cw = 92, ch = 122;
        int lx = px + 34, rx = px + pw - 34 - cw, cy = py + 34;
        VaultTheme.drawCardThumb(g, font, pCard, lx, cy, cw, ch, true, playerFoil, 0, playerGrade, false);
        VaultTheme.drawCardThumb(g, font, rCard, rx, cy, cw, ch, true, false, 0, 0, false);

        g.drawCenteredString(font, VaultTheme.truncate(font, pCard.name(), cw + 20), lx + cw / 2, cy + ch + 4, VaultTheme.TEXT_GREEN);
        VaultTheme.drawProgressBar(g, lx, cy + ch + 15, cw, 8, playerHP / (float) playerMaxHP, 0x7CE08A);
        g.drawCenteredString(font, playerHP + " / " + playerMaxHP, lx + cw / 2, cy + ch + 26, VaultTheme.TEXT_WHITE);

        g.drawCenteredString(font, VaultTheme.truncate(font, rCard.name(), cw + 20), rx + cw / 2, cy + ch + 4, VaultTheme.TEXT_RED);
        VaultTheme.drawProgressBar(g, rx, cy + ch + 15, cw, 8, rivalHP / (float) rivalMaxHP, 0xF06A6A);
        g.drawCenteredString(font, rivalHP + " / " + rivalMaxHP, rx + cw / 2, cy + ch + 26, VaultTheme.TEXT_WHITE);

        // Center VS + Affinity + Momentum Meter
        g.drawCenteredString(font, "VS", px + pw / 2, cy + 36, VaultTheme.GOLD_BRIGHT);
        if (eff != 1.0f) {
            VaultTheme.drawPill(g, font, px + pw / 2 - font.width(eff > 1f ? "1.35x!" : "0.78x") / 2 - 4, cy + 52, eff > 1f ? "1.35x!" : "0.78x", eff > 1f ? 0x7CE08A : 0xF06A6A);
        }
        g.drawCenteredString(font, "ULT " + momentum + "%", px + pw / 2, cy + 78, momentum >= 100 ? VaultTheme.FOIL_PINK : VaultTheme.TEXT_AQUA);
        VaultTheme.drawProgressBar(g, px + pw / 2 - 38, cy + 90, 76, 7, momentum / 100f, momentum >= 100 ? 0xF08CE8 : 0x62D6F5);

        // Floating damage number
        long dAge = System.currentTimeMillis() - dmgFloatMs;
        if (!dmgFloat.isEmpty() && dAge < 900) {
            int fx = dmgOnRival ? rx + cw / 2 : lx + cw / 2;
            int fy = cy + 20 - (int) (dAge * 0.03f);
            g.drawCenteredString(font, dmgFloat, fx, fy, 0xFFFFD966);
        }

        g.drawCenteredString(font, VaultTheme.truncate(font, lastLog, pw - 28), px + pw / 2, py + ph - 50, finished ? (playerWon ? VaultTheme.TEXT_GREEN : VaultTheme.TEXT_RED) : VaultTheme.GOLD_BRIGHT);

        int by = py + ph - 27;
        if (finished) {
            VaultTheme.drawStyledButton(g, font, px + pw / 2 - 90, by, 84, 18, "Play Again", true, inRect(mouseX, mouseY, px + pw / 2 - 90, by, 84, 18));
            VaultTheme.drawStyledButton(g, font, px + pw / 2 + 6, by, 84, 18, "Close", false, inRect(mouseX, mouseY, px + pw / 2 + 6, by, 84, 18));
        } else {
            int bw = 88;
            int sx = px + (pw - (bw * 4 + 18)) / 2;
            VaultTheme.drawStyledButton(g, font, sx, by, bw, 18, "Strike", false, inRect(mouseX, mouseY, sx, by, bw, 18));
            VaultTheme.drawStyledButton(g, font, sx + bw + 6, by, bw, 18, "Ability", false, inRect(mouseX, mouseY, sx + bw + 6, by, bw, 18));
            VaultTheme.drawStyledButton(g, font, sx + (bw + 6) * 2, by, bw, 18, "Guard", false, inRect(mouseX, mouseY, sx + (bw + 6) * 2, by, bw, 18));
            VaultTheme.drawStyledButton(g, font, sx + (bw + 6) * 3, by, bw, 18, momentum >= 100 ? "★ ULTIMATE!" : "ULT (" + momentum + "%)", momentum >= 100, momentum >= 100 && inRect(mouseX, mouseY, sx + (bw + 6) * 3, by, bw, 18));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (playerSquad.isEmpty()) {
            int dx = px + (pw - 268) / 2;
            for (int i = 0; i < 3; i++) {
                if (inRect(mx, my, dx + i * 92, py + 26, 84, 15)) { difficulty = i; return true; }
            }
            if (inRect(mx, my, px + pw - 66, py + ph - 24, 52, 16)) { onClose(); return true; }
            int cols = 6, tw = 56, th = 75, gap = 8;
            int sx = px + (pw - (cols * tw + (cols - 1) * gap)) / 2;
            int sy = py + 48;
            int startIdx = scrollRow * cols;
            for (int i = 0; i < 12 && startIdx + i < roster.size(); i++) {
                int x = sx + (i % cols) * (tw + gap);
                int y = sy + (i / cols) * (th + gap + 4);
                if (inRect(mx, my, x, y, tw, th)) {
                    startSquadDuel(roster.get(startIdx + i));
                    return true;
                }
            }
            return false;
        }
        int by = py + ph - 27;
        if (finished) {
            if (inRect(mx, my, px + pw / 2 - 90, by, 84, 18)) { playerSquad.clear(); rivalSquad.clear(); return true; }
            if (inRect(mx, my, px + pw / 2 + 6, by, 84, 18)) { onClose(); return true; }
            return false;
        }
        int bw = 88;
        int sx = px + (pw - (bw * 4 + 18)) / 2;
        if (inRect(mx, my, sx, by, bw, 18)) { takeMove(0); return true; }
        if (inRect(mx, my, sx + bw + 6, by, bw, 18)) { takeMove(1); return true; }
        if (inRect(mx, my, sx + (bw + 6) * 2, by, bw, 18)) { takeMove(2); return true; }
        if (inRect(mx, my, sx + (bw + 6) * 3, by, bw, 18)) { takeMove(3); return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (playerSquad.isEmpty()) {
            int maxRow = Math.max(0, (int) Math.ceil(roster.size() / 6.0) - 2);
            scrollRow = Math.max(0, Math.min(scrollRow - (int) Math.signum(delta), maxRow));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
