package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.client.ClientCache;
import com.fatgoats.tcg.client.render.CardRenderUtil;
import com.fatgoats.tcg.client.render.QuestUnlockAnimator;
import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardElement;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.CardRarity;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.item.AstralCrownItem;
import com.fatgoats.tcg.network.C2SBinderActionPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class BinderScreen extends VaultScreen {
    private static final String[] TABS = {"VAULT", "MILESTONES", "FORGE", "QUESTS"};
    private static final String[] FILTERS = {"All", "Owned", "Locked", "Foil", "Squad"};
    private static final String[] SORTS = {"#", "Name", "Rarity", "HP", "ATK", "Power"};
    private static final int[] MILESTONE_TIERS = {5, 12, 24, 36, 48};
    private static final String[] MILESTONE_REWARDS = {
            "2x Booster Packs  •  +100 Shards",
            "2x Grading Slabs  •  Display Stand  •  +200 Shards",
            "3x Booster Packs  •  Hologram Projector  •  +350 Shards",
            "4-Slot Showcase  •  Duel Arena  •  +500 Shards",
            "Astral Crown  •  +1000 Shards  •  Astral Legend!"
    };
    private static final ResourceLocation PACK_TEX = new ResourceLocation("fatgoats", "textures/item/booster_pack.png");
    private static final ResourceLocation SLAB_TEX = new ResourceLocation("fatgoats", "textures/item/card_slab.png");

    private int activeTab = 0;
    private int filterIdx = 0;
    private int rarityIdx = 0;
    private int elemIdx = 0;
    private int sortIdx = 0;
    private EditBox searchBox;
    private int scrollPage = 0;
    private int scrollRow = 0;

    private String selectedCardId = null;
    private boolean showResetModal = false;
    private long resetModalOpenMs = 0L;
    private static final long RESET_ARM_MS = 2000L;

    private int px, py, pw, ph;
    private boolean showSideRail;
    private int gridX, gridY, gridAreaW, cols, thumbW, thumbH, gapX, gapY, visibleRows;
    private int railX, railY, railW, railH;

    private final List<CardDefinition> filtered = new ArrayList<>();

    public BinderScreen() {
        super(Component.literal("Collector's Vault Binder"));
    }

    @Override
    protected void layout() {
        pw = Math.min(504, width - 16);
        ph = Math.min(282, height - 12);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        showSideRail = pw >= 400;
        railW = showSideRail ? Math.min(126, Math.max(112, pw / 4)) : 0;
        railX = px + pw - 12 - railW;
        railY = py + 56;
        railH = ph - 85;

        gridAreaW = showSideRail ? (railX - (px + 12) - 8) : (pw - 24);

        String query = searchBox==null ? "" : searchBox.getValue();
        searchBox = new EditBox(font, px + 14, py + 56, 86, 13, Component.literal("Search"));
        searchBox.setMaxLength(32);
        searchBox.setBordered(true);
        searchBox.setHint(Component.literal("Find  Ctrl+F"));
        searchBox.setValue(query);
        searchBox.setResponder(s -> {
            scrollPage = 0;
            scrollRow = 0;
            rebuildList();
        });
        addRenderableWidget(searchBox);

        // Responsive 3:4 card grid — always fits 2 clean crisp rows even at smaller window heights!
        gridY = py + 90;
        int gridAvailH = Math.max(60, (py + ph - 28) - gridY);
        visibleRows = 2;
        gapY = gridAvailH >= 136 ? 15 : 13;
        thumbH = Mth.clamp((gridAvailH - gapY - 12) / 2, 36, 61);
        thumbW = Math.round(thumbH * 0.75f);
        gapX = thumbW >= 42 ? 8 : 6;

        cols = Math.max(4, (gridAreaW + gapX) / (thumbW + gapX));
        int totalGridW = cols * thumbW + (cols - 1) * gapX;
        gridX = px + 12 + Math.max(0, (gridAreaW - totalGridW) / 2);

        updateSearchVisibility();
        rebuildList();
    }

    private void updateSearchVisibility() {
        if (searchBox != null) {
            boolean show = !showResetModal && (activeTab == 0 || activeTab == 2);
            searchBox.visible = show;
            searchBox.active = show;
            if (activeTab == 2) {
                searchBox.setX(px + 14);
                searchBox.setY(py + 92);
                searchBox.setWidth(116);
            } else {
                searchBox.setX(px + 14);
                searchBox.setY(py + 56);
                searchBox.setWidth(86);
            }
        }
    }

    public void rebuildList() {
        filtered.clear();
        String q = (activeTab != 0 && activeTab != 2) || searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        CardRarity[] rarities = CardRarity.values();
        CardElement[] elems = CardElement.values();

        for (CardDefinition def : ModCards.ALL) {
            boolean unlocked = ClientCache.DATA.isUnlocked(def.id());
            boolean foil = ClientCache.DATA.isFoil(def.id());
            boolean inSquad = ClientCache.DATA.isInSquad(def.id());

            if (activeTab == 0) {
                boolean matchFilter = switch (filterIdx) {
                    case 1 -> unlocked;
                    case 2 -> !unlocked;
                    case 3 -> foil;
                    case 4 -> inSquad;
                    default -> true;
                };
                if (!matchFilter) continue;
                if (rarityIdx > 0 && def.rarity() != rarities[rarityIdx - 1]) continue;
                if (elemIdx > 0 && def.element() != elems[elemIdx - 1]) continue;
            }
            if (activeTab == 3 && unlocked) continue;
            if (!q.isEmpty() && !def.name().toLowerCase(Locale.ROOT).contains(q)
                    && !def.element().label.toLowerCase(Locale.ROOT).contains(q)
                    && !def.ability().toLowerCase(Locale.ROOT).contains(q)
                    && !def.questDesc().toLowerCase(Locale.ROOT).contains(q)
                    && !def.character().toLowerCase(Locale.ROOT).contains(q)
                    && !def.rarity().label.toLowerCase(Locale.ROOT).contains(q)) continue;
            filtered.add(def);
        }

        if (activeTab == 0 || activeTab == 2) {
            Comparator<CardDefinition> cmp = switch (sortIdx) {
                case 1 -> Comparator.comparing(CardDefinition::name);
                case 2 -> Comparator.comparingInt((CardDefinition c) -> -c.rarity().ordinal()).thenComparingInt(CardDefinition::index);
                case 3 -> Comparator.comparingInt((CardDefinition c) -> -c.hp());
                case 4 -> Comparator.comparingInt((CardDefinition c) -> -c.atk());
                case 5 -> Comparator.comparingInt((CardDefinition c) -> -c.powerScore());
                default -> Comparator.comparingInt(CardDefinition::index);
            };
            filtered.sort(cmp);
            if (selectedCardId != null && !filtered.contains(ModCards.get(selectedCardId))) selectedCardId=null;
        }
    }

    private int getTotalPages() {
        int perPage = Math.max(1, cols * visibleRows);
        return Math.max(1, (int) Math.ceil(filtered.size() / (double) perPage));
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateSearchVisibility();
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xD9A441);

        int effMX = showResetModal ? -9999 : mouseX;
        int effMY = showResetModal ? -9999 : mouseY;

        renderHeader(g, effMX, effMY);
        super.paint(g, effMX, effMY, partialTick);

        if (activeTab == 0) renderVaultTab(g, effMX, effMY);
        else if (activeTab == 1) renderMilestonesTab(g, effMX, effMY);
        else if (activeTab == 2) renderForgeTab(g, effMX, effMY);
        else renderQuestsTab(g, effMX, effMY);

        renderBottomBar(g, effMX, effMY);

        if (showResetModal) {
            // CRITICAL: Flush all buffered GUI text BEFORE drawing the warning modal backdrop
            // so zero underlying labels/buttons ever bleed in front of the modal!
            g.flush();
            renderResetWarningModal(g, mouseX, mouseY);
        }
    }

    private void renderHeader(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(px + 1, py + 1, px + pw - 1, py + 50, VaultTheme.PANEL_HEADER);
        g.fill(px + 1, py + 50, px + pw - 1, py + 51, VaultTheme.GOLD_DIM);

        int unlockedCount = ClientCache.DATA.getUnlocked().size();
        int total = Math.max(1, ModCards.ALL.size());
        int pct = Math.round((unlockedCount * 100f) / total);
        String rank = VaultTheme.collectorRank(unlockedCount, total);
        int rankCol = VaultTheme.collectorRankColor(unlockedCount, total);

        g.drawString(font, "FATGOATS COLLECTION", px + 14, py + 7, VaultTheme.GOLD_BRIGHT, false);
        int titleEnd = px + 14 + font.width("FATGOATS COLLECTION") + 8;

        // Right-side stats strip — measured accurately so pills NEVER collide!
        String shardsStr = ClientCache.DATA.getShards() + " Shards";
        String countStr = unlockedCount + "/" + total + " (" + pct + "%) • " + ClientCache.DATA.getFoil().size() + " Foil";
        if (pw >= 470) countStr += " • " + ClientCache.DATA.getTotalStored() + " Vaulted";
        int sx = px + pw - 14 - font.width(countStr);
        g.drawString(font, countStr, sx, py + 7, VaultTheme.TEXT_WHITE, false);

        int spx = sx - VaultTheme.pillWidth(font, shardsStr) - 6;
        if (spx > titleEnd + 4) {
            VaultTheme.drawPill(g, font, spx, py + 5, shardsStr, 0x62D6F5);
        }
        int rankW = VaultTheme.pillWidth(font, rank);
        if (titleEnd + rankW + 8 <= spx) {
            VaultTheme.drawPill(g, font, titleEnd, py + 5, rank, rankCol);
        }

        // Segmented Rarity Progress Bar
        VaultTheme.drawRarityProgressBar(g, px + 14, py + 20, pw - 28, 6, ClientCache.DATA.getUnlocked());

        // Navigation Tabs with crisp geometric icons
        int tx = px + 14;
        int tabW = pw < 440 ? 68 : 78;
        for (int i = 0; i < TABS.length; i++) {
            boolean act = (i == activeTab);
            boolean hov = inRect(mouseX, mouseY, tx, py + 31, tabW, 16);
            int bg = act ? 0xFF282012 : (hov ? 0xFF1F2438 : 0xFF121522);
            int border = act ? VaultTheme.GOLD_BRIGHT : (hov ? VaultTheme.GOLD : 0xFF2A2F44);
            g.fill(tx, py + 31, tx + tabW, py + 47, border);
            g.fill(tx + 1, py + 32, tx + tabW - 1, py + 46, bg);
            if (act) g.fill(tx + 1, py + 45, tx + tabW - 1, py + 47, VaultTheme.GOLD_BRIGHT);

            int iconCol = act ? VaultTheme.GOLD_BRIGHT : (hov ? VaultTheme.TEXT_WHITE : VaultTheme.TEXT_MUTED);
            if (i == 0) VaultTheme.drawIconVault(g, tx + 5, py + 35, iconCol);
            else if (i == 1) VaultTheme.drawIconTrophy(g, tx + 5, py + 35, iconCol);
            else if (i == 2) VaultTheme.drawIconForge(g, tx + 5, py + 35, iconCol);
            else VaultTheme.drawIconQuest(g, tx + 5, py + 35, iconCol);

            if (i == 1 && hasClaimableMilestone()) {
                g.fill(tx + tabW - 6, py + 33, tx + tabW - 2, py + 37, 0xFF7CE08A);
            }
            g.drawString(font, VaultTheme.truncate(font, TABS[i], tabW - 20), tx + 16, py + 35, iconCol, false);
            tx += tabW + 4;
        }

        // Compact Squad Dock on right side of tab bar (only when clear of tabs!)
        List<String> squad = ClientCache.DATA.getSquad();
        int squadPwr = 0;
        int dockRight = px + pw - 14;
        int slotStart = dockRight - 3 * 15 - 2;
        if (slotStart > tx + 6) {
            for (int s = 0; s < 3; s++) {
                int sxPos = slotStart + s * 15;
                int syPos = py + 32;
                if (s < squad.size()) {
                    CardDefinition sd = ModCards.get(squad.get(s));
                    if (sd != null) {
                        squadPwr += sd.powerScore();
                        g.fill(sxPos - 1, syPos - 1, sxPos + 12, syPos + 14, 0xFF000000 | sd.rarity().rgb);
                        g.blit(sd.frontTexture(), sxPos, syPos, 0, 0, 11, 13, 11, 13);
                        continue;
                    }
                }
                g.fill(sxPos - 1, syPos - 1, sxPos + 12, syPos + 14, 0xFF2B3046);
                g.fill(sxPos, syPos, sxPos + 11, syPos + 13, 0xFF10131F);
            }
            String sqLabel = squad.size() + "/3" + (squadPwr > 0 ? " • " + squadPwr : "");
            if (slotStart - 6 - font.width(sqLabel) > tx + 6) {
                g.drawString(font, sqLabel, slotStart - 6 - font.width(sqLabel), py + 35, VaultTheme.TEXT_AQUA, false);
            }
        }
    }

    private boolean hasClaimableMilestone() {
        int u = ClientCache.DATA.getUnlocked().size();
        for (int tier : MILESTONE_TIERS) {
            if (u >= tier && !ClientCache.DATA.isMilestoneClaimed(tier)) return true;
        }
        return false;
    }

    private void renderVaultTab(GuiGraphics g, int mouseX, int mouseY) {
        // Row 1 filters (next to search box)
        int fx = px + 106;
        int maxFilterRight = px + 12 + gridAreaW;
        for (int i = 0; i < FILTERS.length; i++) {
            int fw = font.width(FILTERS[i]) + 8;
            if (fx + fw > maxFilterRight) break;
            VaultTheme.drawStyledButton(g, font, fx, py + 56, fw, 13, FILTERS[i], i == filterIdx, inRect(mouseX, mouseY, fx, py + 56, fw, 13));
            fx += fw + 3;
        }

        // Row 2: Rarity + Element + Sort cyclers + Page controls
        int r2y = py + 72;
        int rx = px + 14;
        String rLabel = rarityIdx == 0 ? "Rar: All" : CardRarity.values()[rarityIdx - 1].shortLabel;
        int rw = font.width(rLabel) + 9;
        VaultTheme.drawStyledButton(g, font, rx, r2y, rw, 13, rLabel, rarityIdx > 0, inRect(mouseX, mouseY, rx, r2y, rw, 13));
        rx += rw + 3;

        String eLabel = elemIdx == 0 ? "El: All" : CardElement.values()[elemIdx - 1].code;
        int ew = font.width(eLabel) + 9;
        VaultTheme.drawStyledButton(g, font, rx, r2y, ew, 13, eLabel, elemIdx > 0, inRect(mouseX, mouseY, rx, r2y, ew, 13));
        rx += ew + 3;

        String sLabel = "Sort: " + SORTS[sortIdx];
        int sw = font.width(sLabel) + 9;
        VaultTheme.drawStyledButton(g, font, rx, r2y, sw, 13, sLabel, sortIdx > 0, inRect(mouseX, mouseY, rx, r2y, sw, 13));

        // Page switcher right-aligned in grid area
        int totalPages = getTotalPages();
        scrollPage = Mth.clamp(scrollPage, 0, totalPages - 1);
        int pagerRight = px + 12 + gridAreaW;
        VaultTheme.drawStyledButton(g, font, pagerRight - 15, r2y, 15, 13, ">", false, scrollPage < totalPages - 1 && inRect(mouseX, mouseY, pagerRight - 15, r2y, 15, 13));
        String pTxt = (scrollPage + 1) + "/" + totalPages;
        g.drawCenteredString(font, pTxt, pagerRight - 31, r2y + 3, VaultTheme.TEXT_MUTED);
        VaultTheme.drawStyledButton(g, font, pagerRight - 61, r2y, 15, 13, "<", false, scrollPage > 0 && inRect(mouseX, mouseY, pagerRight - 61, r2y, 15, 13));

        // Card Grid
        int perPage = Math.max(1, cols * visibleRows);
        int startIdx = scrollPage * perPage;
        int endIdx = Math.min(filtered.size(), startIdx + perPage);
        CardDefinition hoveredDef = null;

        if (filtered.isEmpty()) {
            g.drawCenteredString(font, "No cards match your filters.", px + 12 + gridAreaW / 2, gridY + 38, VaultTheme.TEXT_MUTED);
        } else {
            for (int i = startIdx; i < endIdx; i++) {
                int local = i - startIdx;
                int r = local / cols;
                int c = local % cols;
                CardDefinition def = filtered.get(i);
                int cx = gridX + c * (thumbW + gapX);
                int cy = gridY + r * (thumbH + gapY);
                boolean hov = inRect(mouseX, mouseY, cx, cy, thumbW, thumbH);
                boolean sel = def.id().equals(selectedCardId);
                if (hov) {
                    hoveredDef = def;
                    selectedCardId = def.id();
                }

                boolean unlocked = ClientCache.DATA.isUnlocked(def.id());
                VaultTheme.drawCardThumb(g, font, def, cx, cy, thumbW, thumbH,
                        unlocked, ClientCache.DATA.isFoil(def.id()),
                        ClientCache.DATA.getStoredCount(def.id()), 0, hov,
                        ClientCache.DATA.isInSquad(def.id()), sel, ClientCache.DATA.getFinish(def.id()));

                g.drawCenteredString(font, unlocked ? VaultTheme.truncate(font, def.name(), thumbW + 4) : "Locked",
                        cx + thumbW / 2, cy + thumbH + 2, unlocked ? (hov ? VaultTheme.GOLD_BRIGHT : VaultTheme.TEXT_WHITE) : VaultTheme.TEXT_DIM);
            }
        }

        // Right-side Live Bright 3D Card Preview Rail (skip 3D render while Reset Modal is open!)
        if (showSideRail) {
            CardDefinition preview = hoveredDef;
            if (preview == null && selectedCardId != null) preview = ModCards.get(selectedCardId);
            if (preview == null && !filtered.isEmpty()) preview = filtered.get(startIdx);
            if (preview == null && !ModCards.ALL.isEmpty()) preview = ModCards.ALL.get(0);
            renderSideRail(g, preview, mouseX, mouseY);
        } else if (hoveredDef != null) {
            final int accent = hoveredDef.rarity().rgb;
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(hoveredDef.name()).withStyle(s -> s.withColor(accent)));
            tip.add(Component.literal(hoveredDef.rarity().label + " • " + hoveredDef.element().label).withStyle(s -> s.withColor(0xFFA2A8B8)));
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    /**
     * Strict bottom-anchored side rail layout:
     * ZERO overlap between 3D card, name, stars, stats, and buttons at ANY window height!
     */
    private void renderSideRail(GuiGraphics g, CardDefinition def, int mouseX, int mouseY) {
        if (def == null) return;
        boolean unlocked = ClientCache.DATA.isUnlocked(def.id());
        boolean foil = ClientCache.DATA.isFoil(def.id());
        boolean inSquad = ClientCache.DATA.isInSquad(def.id());
        int stored = ClientCache.DATA.getStoredCount(def.id());
        int storedFoil = ClientCache.DATA.getStoredFoilCount(def.id());
        int accent = unlocked ? def.rarity().rgb : 0x454B63;

        VaultTheme.drawSubPanel(g, railX, railY, railW, railH, accent);

        // 1. Anchor bottom buttons first
        int btnH = 14;
        int by2 = railY + railH - btnH - 4;
        int by1 = by2 - btnH - 3;

        // 2. Anchor stats / quest block right above buttons (compact 2x2 grid when railH < 176!)
        boolean compactStats = railH < 176;
        int statAreaH = unlocked ? (compactStats ? 20 : 42) : 26;
        int statTop = by1 - statAreaH - 4;

        // 3. Anchor card name + element/stars right above stats
        int starsY = statTop - 9;
        int nameY = starsY - 10;

        // 4. All remaining space above name is dedicated cleanly to the 3D bright card!
        int cardZoneTop = railY + 4;
        int cardZoneH = Math.max(28, nameY - cardZoneTop - 2);
        int cx = railX + railW / 2;
        int cy = cardZoneTop + cardZoneH / 2;

        float maxCardH = Math.max(28f, cardZoneH - 6f);
        float maxCardW = (railW - 18f) / 0.75f;
        float cardScale = Math.min(72f, Math.min(maxCardH, maxCardW));

        if (!showResetModal) {
            // Soft luminous glow pad directly behind the card
            int gh = Math.round(cardScale * 0.52f);
            int gw = Math.round(cardScale * 0.40f);
            g.fill(cx - gw, cy - gh, cx + gw, cy + gh, (0x24000000 | (accent & 0xFFFFFF)));
            g.flush();

            CardRenderUtil.beginBrightGuiCard();
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(cx, cy, 140f);
            pose.scale(cardScale, -cardScale, cardScale);
            float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();
            pose.mulPose(Axis.XP.rotationDegrees((float) Math.cos(timeSec * 1.4f) * 5f));
            pose.mulPose(Axis.YP.rotationDegrees((float) Math.sin(timeSec * 1.7f) * 16f));
            MultiBufferSource.BufferSource buf = g.bufferSource();
            CardRenderUtil.renderCard3D(pose, buf, def, !unlocked, foil && unlocked, 0,
                    CardRenderUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, timeSec,
                    unlocked ? ClientCache.DATA.getFinish(def.id()) : CardHelper.CardFinish.NONE);
            buf.endBatch();
            pose.popPose();
            CardRenderUtil.endBrightGuiCard();
        } else {
            // Flat thumbnail placeholder behind the reset modal so nothing pokes in Z!
            int th = Math.max(24, Math.round(cardScale));
            int tw = Math.round(th * 0.75f);
            g.blit(unlocked ? def.frontTexture() : CardDefinition.BACK_TEXTURE, cx - tw / 2, cy - th / 2, 0, 0, tw, th, tw, th);
        }

        // Card Name + Rarity Stars
        g.drawCenteredString(font, VaultTheme.truncate(font, def.name(), railW - 8), cx, nameY, 0xFF000000 | def.rarity().rgb);
        int starCount = Math.min(5, def.rarity().stars);
        int starW = starCount * 7 - 2;
        VaultTheme.drawRarityStars(g, cx - starW / 2, starsY, starCount, def.rarity().rgb);

        // Stats (or Quest hint)
        if (unlocked) {
            if (compactStats) {
                int halfW = (railW - 14) / 2;
                g.drawString(font, "HP " + def.hp(), railX + 6, statTop, 0xFF7CE08A, false);
                g.drawString(font, "ATK " + def.atk(), railX + 8 + halfW, statTop, 0xFFFF6B6B, false);
                g.drawString(font, "DF " + def.def(), railX + 6, statTop + 10, 0xFF62D6F5, false);
                g.drawString(font, "SPD " + def.spd(), railX + 8 + halfW, statTop + 10, 0xFFF7D782, false);
            } else {
                int barW = railW - 14;
                int sy = statTop;
                drawMiniStat(g, railX + 7, sy, barW, "HP", def.hp(), 3500f, 0x7CE08A); sy += 10;
                drawMiniStat(g, railX + 7, sy, barW, "ATK", def.atk(), 3500f, 0xFF6B6B); sy += 10;
                drawMiniStat(g, railX + 7, sy, barW, "DEF", def.def(), 3500f, 0x62D6F5); sy += 10;
                drawMiniStat(g, railX + 7, sy, barW, "SPD", def.spd(), 3500f, 0xF7D782);
            }
        } else {
            List<FormattedCharSequence> lines = font.split(Component.literal(def.questDesc()), railW - 12);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                g.drawString(font, lines.get(i), railX + 6, statTop + 2 + i * 9, VaultTheme.GOLD_BRIGHT, false);
            }
            if (stored > 0) {
                String storedLabel = storedFoil > 0 ? ("x" + stored + " stored · " + storedFoil + " foil") : ("x" + stored + " stored");
                g.drawString(font, VaultTheme.truncate(font, storedLabel, railW - 12), railX + 6, statTop + 20, VaultTheme.TEXT_AQUA, false);
            }
        }

        // Bottom Quick Action Buttons
        VaultTheme.drawStyledButton(g, font, railX + 6, by1, railW - 12, btnH, "Inspect 3D", false, inRect(mouseX, mouseY, railX + 6, by1, railW - 12, btnH));
        if (unlocked) {
            VaultTheme.drawStyledButton(g, font, railX + 6, by2, railW - 12, btnH, inSquad ? "In Squad" : "+ Squad", inSquad, inRect(mouseX, mouseY, railX + 6, by2, railW - 12, btnH));
        } else {
            boolean pinned = def.id().equals(ClientCache.DATA.getPinnedQuestId());
            VaultTheme.drawStyledButton(g, font, railX + 6, by2, railW - 12, btnH, pinned ? "Unpin Quest" : "Pin Quest", pinned, inRect(mouseX, mouseY, railX + 6, by2, railW - 12, btnH));
        }
    }

    private void drawMiniStat(GuiGraphics g, int x, int y, int w, String label, int val, float max, int color) {
        g.drawString(font, label, x, y, 0xFF000000 | color, false);
        VaultTheme.drawProgressBar(g, x + 23, y + 2, w - 50, 4, val / max, color);
        String vStr = String.valueOf(val);
        g.drawString(font, vStr, x + w - font.width(vStr), y, VaultTheme.TEXT_WHITE, false);
    }

    private void renderMilestonesTab(GuiGraphics g, int mouseX, int mouseY) {
        int count = ClientCache.DATA.getUnlocked().size();
        int availH = ph - 88;
        int step = Math.min(37, Math.max(28, availH / MILESTONE_TIERS.length));
        int cardH = step - 5;
        int ry = py + 58;
        int spineX = px + 24;

        g.fill(spineX - 1, ry + 8, spineX + 2, ry + (MILESTONE_TIERS.length - 1) * step + cardH / 2, 0xFF282E44);

        for (int i = 0; i < MILESTONE_TIERS.length; i++) {
            int tier = MILESTONE_TIERS[i];
            boolean reached = count >= tier;
            boolean claimed = ClientCache.DATA.isMilestoneClaimed(tier);

            if (i < MILESTONE_TIERS.length - 1 && reached) {
                g.fill(spineX - 1, ry + cardH / 2, spineX + 2, ry + step + cardH / 2, claimed ? 0xFF7CE08A : VaultTheme.GOLD_BRIGHT);
            }

            int nodeCol = claimed ? 0xFF7CE08A : (reached ? VaultTheme.GOLD_BRIGHT : 0xFF454C66);
            int ny = ry + cardH / 2 - 5;
            g.fill(spineX - 5, ny, spineX + 6, ny + 11, nodeCol);
            g.fill(spineX - 3, ny + 2, spineX + 4, ny + 9, VaultTheme.PANEL_BG);
            if (reached) g.fill(spineX - 2, ny + 3, spineX + 3, ny + 8, nodeCol);

            int cardX = px + 38;
            int cardW = pw - 52;
            VaultTheme.drawSubPanel(g, cardX, ry, cardW, cardH, claimed ? 0x4E8E5A : (reached ? 0xD9A441 : 0x30364D));
            g.drawString(font, tier + " Cards Collected", cardX + 8, ry + 3, reached ? VaultTheme.GOLD_BRIGHT : VaultTheme.TEXT_MUTED, false);
            g.drawString(font, VaultTheme.truncate(font, MILESTONE_REWARDS[i], cardW - 180), cardX + 8, ry + cardH - 11, VaultTheme.TEXT_WHITE, false);
            VaultTheme.drawProgressBar(g, cardX + cardW - 168, ry + cardH / 2 - 3, 86, 6, count / (float) tier, reached ? 0x7CE08A : 0xD9A441);

            int bx = cardX + cardW - 72;
            String btn = claimed ? "CLAIMED" : (reached ? "CLAIM!" : count + "/" + tier);
            VaultTheme.drawStyledButton(g, font, bx, ry + (cardH - 15) / 2, 64, 15, btn, reached && !claimed, reached && !claimed && inRect(mouseX, mouseY, bx, ry + (cardH - 15) / 2, 64, 15));
            ry += step;
        }
    }

    private void renderForgeTab(GuiGraphics g, int mouseX, int mouseY) {
        int shards = ClientCache.DATA.getShards();
        int cardW = (pw - 36) / 2;

        drawHeroForgeCard(g, px + 14, py + 56, cardW, 30, PACK_TEX, "Booster Pack", "3 random cards • Ultra+", 80, shards >= 80, mouseX, mouseY);
        drawHeroForgeCard(g, px + 22 + cardW, py + 56, cardW, 30, SLAB_TEX, "Grading Slab", "PSA-grade a card (1-10)", 60, shards >= 60, mouseX, mouseY);

        String sLabel = "Sort: " + SORTS[sortIdx];
        int sw = font.width(sLabel) + 12;
        VaultTheme.drawStyledButton(g, font, px + 136, py + 92, sw, 13, sLabel, sortIdx > 0, inRect(mouseX, mouseY, px + 136, py + 92, sw, 13));
        String shTxt = shards + " Shards available";
        g.drawString(font, shTxt, px + pw - 14 - font.width(shTxt), py + 95, VaultTheme.TEXT_AQUA, false);

        int listTop = py + 110;
        int availH = (py + ph - 28) - listTop;
        int rowH = 36;
        int rowGap = 4;
        int visPairs = Math.max(1, (availH + rowGap) / (rowH + rowGap));
        int totalRows = (int) Math.ceil(filtered.size() / 2.0);
        int maxRow = Math.max(0, totalRows - visPairs);
        scrollRow = Mth.clamp(scrollRow, 0, maxRow);

        for (int r = 0; r < visPairs; r++) {
            for (int c = 0; c < 2; c++) {
                int idx = (scrollRow + r) * 2 + c;
                if (idx >= filtered.size()) break;
                CardDefinition def = filtered.get(idx);
                int cx = px + 14 + c * (cardW + 8);
                int cy = listTop + r * (rowH + rowGap);
                int cost = def.rarity().craftShards;
                boolean canBuy = shards >= cost;
                boolean unlocked = ClientCache.DATA.isUnlocked(def.id());

                VaultTheme.drawSubPanel(g, cx, cy, cardW, rowH, canBuy ? def.rarity().rgb : 0x2F354B);
                g.blit(def.frontTexture(), cx + 4, cy + 4, 0, 0, 21, 28, 21, 28);
                g.drawString(font, VaultTheme.truncate(font, def.name(), cardW - 96), cx + 30, cy + 5, 0xFF000000 | def.rarity().rgb, false);
                VaultTheme.drawPill(g, font, cx + 30, cy + 17, def.rarity().shortLabel, def.rarity().rgb);
                g.drawString(font, unlocked ? "Owned" : "New!", cx + 30 + VaultTheme.pillWidth(font, def.rarity().shortLabel) + 4, cy + 19, unlocked ? VaultTheme.TEXT_MUTED : VaultTheme.TEXT_GREEN, false);

                int bx = cx + cardW - 60;
                VaultTheme.drawStyledButton(g, font, bx, cy + 10, 54, 16, cost + " Sh.", canBuy, canBuy && inRect(mouseX, mouseY, bx, cy + 10, 54, 16));
            }
        }
        drawScrollbar(g, listTop, visPairs * (rowH + rowGap) - rowGap, maxRow, scrollRow);
    }

    private void drawHeroForgeCard(GuiGraphics g, int x, int y, int w, int h, ResourceLocation icon, String title, String desc, int cost, boolean canBuy, int mx, int my) {
        boolean hov = inRect(mx, my, x, y, w, h);
        VaultTheme.drawSubPanel(g, x, y, w, h, canBuy ? (hov ? 0xFFF7D782 : 0xD9A441) : 0x353B52);
        int tex = icon.getPath().contains("pack") ? 64 : 32;
        g.blit(icon, x + 5, y + 4, 22, 22, 0, 0, tex, tex, tex, tex);
        g.drawString(font, title, x + 31, y + 5, canBuy ? VaultTheme.GOLD_BRIGHT : VaultTheme.TEXT_MUTED, false);
        g.drawString(font, VaultTheme.truncate(font, desc, w - 92), x + 31, y + 17, VaultTheme.TEXT_MUTED, false);
        VaultTheme.drawStyledButton(g, font, x + w - 56, y + 7, 50, 16, cost + " Sh.", canBuy, canBuy && hov);
    }

    private void renderQuestsTab(GuiGraphics g, int mouseX, int mouseY) {
        int remaining = filtered.size();
        int done = ModCards.ALL.size() - remaining;
        String pinnedId = ClientCache.DATA.getPinnedQuestId();
        CardDefinition pinDef = pinnedId.isEmpty() ? null : ModCards.get(pinnedId);

        String sum = done + " Completed  •  " + remaining + " Remaining" + (pinDef != null ? "  •  Pinned: " + pinDef.name() : "");
        g.drawString(font, VaultTheme.truncate(font, sum, pw - 28), px + 14, py + 56, VaultTheme.TEXT_AQUA, false);

        if (filtered.isEmpty()) {
            g.drawCenteredString(font, "ALL " + ModCards.ALL.size() + " CARD QUESTS COMPLETED!", px + pw / 2, py + ph / 2 - 4, VaultTheme.GOLD_BRIGHT);
            return;
        }
        int listTop = py + 69;
        int availH = (py + ph - 28) - listTop;
        int rowH = 37;
        int rowGap = 4;
        int rowsVis = Math.max(1, (availH + rowGap) / (rowH + rowGap));
        int maxRow = Math.max(0, filtered.size() - rowsVis);
        scrollRow = Mth.clamp(scrollRow, 0, maxRow);

        for (int i = scrollRow; i < Math.min(filtered.size(), scrollRow + rowsVis); i++) {
            int ry = listTop + (i - scrollRow) * (rowH + rowGap);
            CardDefinition def = filtered.get(i);
            boolean pinned = def.id().equals(pinnedId);
            VaultTheme.drawSubPanel(g, px + 14, ry, pw - 28, rowH, pinned ? 0x62D6F5 : 0x353B52);
            VaultTheme.drawCardThumb(g, font, def, px + 19, ry + 3, 23, 30, false, false, 0, 0, false);
            g.drawString(font, VaultTheme.truncate(font, def.name(), pw - 160), px + 49, ry + 4, 0xFF000000 | def.rarity().rgb, false);
            g.drawString(font, VaultTheme.truncate(font, def.questDesc(), pw - 160), px + 49, ry + 15, VaultTheme.GOLD_BRIGHT, false);
            g.drawString(font, VaultTheme.truncate(font, def.questHint(), pw - 160), px + 49, ry + 26, VaultTheme.TEXT_MUTED, false);

            int bx = px + pw - 86;
            VaultTheme.drawStyledButton(g, font, bx, ry + 11, 64, 15, pinned ? "UNPIN" : "PIN HUD", pinned, inRect(mouseX, mouseY, bx, ry + 11, 64, 15));
        }
        drawScrollbar(g, listTop, rowsVis * (rowH + rowGap) - rowGap, maxRow, scrollRow);
    }

    private void renderBottomBar(GuiGraphics g, int mouseX, int mouseY) {
        int by = py + ph - 22;
        g.fill(px + 1, by - 4, px + pw - 1, py + ph - 1, VaultTheme.PANEL_HEADER);
        g.fill(px + 1, by - 4, px + pw - 1, by - 3, VaultTheme.GOLD_DIM);

        VaultTheme.drawStyledButton(g, font, px + 14, by, 72, 16, "Deposit All", false, inRect(mouseX, mouseY, px + 14, by, 72, 16));
        VaultTheme.drawStyledButton(g, font, px + 91, by, 88, 16, "Remake (5 Dirt)", false, inRect(mouseX, mouseY, px + 91, by, 88, 16));

        int resetX = px + 184;
        int resetW = 86;
        boolean rHov = inRect(mouseX, mouseY, resetX, by, resetW, 16);
        VaultTheme.drawDangerButton(g, font, resetX, by, resetW, 16, "  Reset All", true, rHov);
        VaultTheme.drawIconTrash(g, resetX + 8, by + 4, rHov ? 0xFFFFFFFF : VaultTheme.TEXT_RED);

        String rec = ClientCache.DATA.getDuelsWon() + "W/" + ClientCache.DATA.getDuelsLost() + "L • " + ClientCache.DATA.getPacksOpened() + " Packs";
        int recX = resetX + resetW + 8;
        if (recX + font.width(rec) < px + pw - 62) {
            g.drawString(font, rec, recX, by + 4, VaultTheme.TEXT_MUTED, false);
        }

        VaultTheme.drawStyledButton(g, font, px + pw - 62, by, 48, 16, "Close", false, inRect(mouseX, mouseY, px + pw - 62, by, 48, 16));
    }

    private void renderResetWarningModal(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(0, 0, width, height, 0xD2040207);

        int mw = Math.min(340, width - 28);
        int mh = 158;
        int mx = (width - mw) / 2;
        int my = (height - mh) / 2;

        VaultTheme.drawPanel(g, mx, my, mw, mh, 0xE05252);
        g.fill(mx + 1, my + 1, mx + mw - 1, my + 26, 0xFF281016);
        g.fill(mx + 1, my + 26, mx + mw - 1, my + 27, VaultTheme.RED_BORDER);

        VaultTheme.drawIconWarning(g, mx + 12, my + 8, VaultTheme.TEXT_RED);
        g.drawString(font, "DELETE ENTIRE COLLECTION?", mx + 29, my + 9, 0xFFFFFFFF, false);

        int[] invCounts = countInventoryTcgItems();
        int unlocked = ClientCache.DATA.getUnlocked().size();
        int foils = ClientCache.DATA.getFoil().size();
        int stored = ClientCache.DATA.getTotalStored();
        int shards = ClientCache.DATA.getShards();

        int ry = my + 35;
        g.drawString(font, "This action is permanent and cannot be undone:", mx + 14, ry, VaultTheme.TEXT_RED, false);
        ry += 13;
        g.drawString(font, VaultTheme.truncate(font, "• Resets " + unlocked + " unlocked card(s) & " + foils + " foil(s) to Locked", mw - 28), mx + 16, ry, VaultTheme.TEXT_WHITE, false);
        ry += 11;
        g.drawString(font, VaultTheme.truncate(font, "• Deletes " + stored + " vaulted card(s) stored in this Binder", mw - 28), mx + 16, ry, VaultTheme.TEXT_WHITE, false);
        ry += 11;
        String invLine = "• Removes " + invCounts[0] + " card(s)" + (invCounts[1] > 0 ? " & " + invCounts[1] + " Astral Crown" : "") + " from your inventory";
        g.drawString(font, VaultTheme.truncate(font, invLine, mw - 28), mx + 16, ry, 0xFFFFB5B5, false);
        ry += 11;
        g.drawString(font, VaultTheme.truncate(font, "• Wipes " + shards + " Shards, Squad, Milestones & Duel stats", mw - 28), mx + 16, ry, VaultTheme.TEXT_WHITE, false);
        ry += 15;
        g.drawString(font, "Your Binder book & regular Minecraft items stay safe.", mx + 14, ry, VaultTheme.TEXT_MUTED, false);

        long elapsed = System.currentTimeMillis() - resetModalOpenMs;
        boolean armed = elapsed >= RESET_ARM_MS;
        int secsLeft = (int) Math.ceil((RESET_ARM_MS - elapsed) / 1000.0);
        String confirmTxt = armed ? "DELETE EVERYTHING" : "Wait " + Math.max(1, secsLeft) + "s to Confirm";

        int by = my + mh - 27;
        int bw = (mw - 38) / 2;
        VaultTheme.drawStyledButton(g, font, mx + 14, by, bw, 18, "Cancel", false, inRect(mouseX, mouseY, mx + 14, by, bw, 18));
        VaultTheme.drawDangerButton(g, font, mx + 24 + bw, by, bw, 18, confirmTxt, armed, armed && inRect(mouseX, mouseY, mx + 24 + bw, by, bw, 18));
    }

    private int[] countInventoryTcgItems() {
        int cards = 0;
        int crowns = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            Inventory inv = mc.player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.isEmpty()) continue;
                if (CardHelper.isCard(s)) cards += s.getCount();
                else if (s.getItem() instanceof AstralCrownItem) crowns += s.getCount();
            }
        }
        return new int[]{cards, crowns};
    }

    private void drawScrollbar(GuiGraphics g, int topY, int trackH, int maxRow, int curRow) {
        if (maxRow <= 0 || trackH < 10) return;
        int sbX = px + pw - 8;
        g.fill(sbX, topY, sbX + 3, topY + trackH, 0xFF23283D);
        int knobH = Math.max(18, trackH / (maxRow + 1));
        int knobY = topY + (int) ((trackH - knobH) * (curRow / (float) maxRow));
        g.fill(sbX, knobY, sbX + 3, knobY + knobH, VaultTheme.GOLD);
    }

    @Override
    protected boolean vaultScrolled(double mouseX, double mouseY, double delta) {
        if (showResetModal) return true;
        int dir = -(int) Math.signum(delta);
        if (activeTab == 0) {
            scrollPage = Mth.clamp(scrollPage + dir, 0, getTotalPages() - 1);
        } else if (activeTab == 2) {
            int listTop = py + 110;
            int visPairs = Math.max(1, ((py + ph - 28) - listTop + 4) / 40);
            int maxRow = Math.max(0, (int) Math.ceil(filtered.size() / 2.0) - visPairs);
            scrollRow = Mth.clamp(scrollRow + dir, 0, maxRow);
        } else if (activeTab == 3) {
            int listTop = py + 69;
            int rowsVis = Math.max(1, ((py + ph - 28) - listTop + 4) / 41);
            int maxRow = Math.max(0, filtered.size() - rowsVis);
            scrollRow = Mth.clamp(scrollRow + dir, 0, maxRow);
        }
        return true;
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (showResetModal) {
            int mw = Math.min(340, width - 28);
            int mh = 158;
            int modX = (width - mw) / 2;
            int modY = (height - mh) / 2;
            int by = modY + mh - 27;
            int bw = (mw - 38) / 2;

            if (inRect(mx, my, modX + 14, by, bw, 18)) {
                showResetModal = false;
                return true;
            }
            boolean armed = (System.currentTimeMillis() - resetModalOpenMs) >= RESET_ARM_MS;
            if (armed && inRect(mx, my, modX + 24 + bw, by, bw, 18)) {
                showResetModal = false;
                selectedCardId = null;
                scrollPage = 0;
                scrollRow = 0;
                QuestUnlockAnimator.clearLocal();
                ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.RESET_COLLECTION, "", 0));
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GLASS_BREAK, 0.9f, 0.7f));
                return true;
            }
            return true;
        }

        if (super.vaultClicked(mx, my, button)) return true;

        int tx = px + 14;
        int tabW = pw < 440 ? 68 : 78;
        for (int i = 0; i < TABS.length; i++) {
            if (inRect(mx, my, tx, py + 31, tabW, 16)) {
                activeTab = i;
                scrollPage = 0;
                scrollRow = 0;
                updateSearchVisibility();
                rebuildList();
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.15f, 0.5f));
                return true;
            }
            tx += tabW + 4;
        }

        int by = py + ph - 22;
        if (inRect(mx, my, px + 14, by, 72, 16)) {
            ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.DEPOSIT_ALL, "", 0));
            return true;
        }
        if (inRect(mx, my, px + 91, by, 88, 16)) {
            ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.REMAKE_BOOK, "", 0));
            return true;
        }
        if (inRect(mx, my, px + 184, by, 86, 16)) {
            showResetModal = true;
            resetModalOpenMs = System.currentTimeMillis();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.get(), 0.65f, 0.6f));
            return true;
        }
        if (inRect(mx, my, px + pw - 62, by, 48, 16)) {
            onClose();
            return true;
        }

        if (activeTab == 0) {
            return handleVaultClick(mx, my, button);
        } else if (activeTab == 1) {
            int count = ClientCache.DATA.getUnlocked().size();
            int availH = ph - 88;
            int step = Math.min(37, Math.max(28, availH / MILESTONE_TIERS.length));
            int cardH = step - 5;
            int ry = py + 58;
            int cardX = px + 38;
            int cardW = pw - 52;
            for (int tier : MILESTONE_TIERS) {
                int bx = cardX + cardW - 72;
                int btnY = ry + (cardH - 15) / 2;
                if (inRect(mx, my, bx, btnY, 64, 15) && count >= tier && !ClientCache.DATA.isMilestoneClaimed(tier)) {
                    ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.CLAIM_MILESTONE, "", tier));
                    return true;
                }
                ry += step;
            }
        } else if (activeTab == 2) {
            int cardW = (pw - 36) / 2;
            if (inRect(mx, my, px + 14, py + 56, cardW, 30)) {
                ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.CRAFT_PACK, "", 0));
                return true;
            }
            if (inRect(mx, my, px + 22 + cardW, py + 56, cardW, 30)) {
                ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.CRAFT_SLAB, "", 0));
                return true;
            }
            String sLabel = "Sort: " + SORTS[sortIdx];
            int sw = font.width(sLabel) + 12;
            if (inRect(mx, my, px + 136, py + 92, sw, 13)) {
                sortIdx = Math.floorMod(sortIdx + (button==1?-1:1), SORTS.length);
                rebuildList();
                return true;
            }
            int listTop = py + 110;
            int rowH = 36;
            int rowGap = 4;
            int visPairs = Math.max(1, ((py + ph - 28) - listTop + rowGap) / (rowH + rowGap));
            for (int r = 0; r < visPairs; r++) {
                for (int c = 0; c < 2; c++) {
                    int idx = (scrollRow + r) * 2 + c;
                    if (idx >= filtered.size()) break;
                    CardDefinition def = filtered.get(idx);
                    int cx = px + 14 + c * (cardW + 8);
                    int cy = listTop + r * (rowH + rowGap);
                    int bx = cx + cardW - 60;
                    if (inRect(mx, my, bx, cy + 10, 54, 16)) {
                        ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.CRAFT_CARD, def.id(), 1));
                        return true;
                    }
                }
            }
        } else if (activeTab == 3) {
            int listTop = py + 69;
            int rowH = 37;
            int rowGap = 4;
            int rowsVis = Math.max(1, ((py + ph - 28) - listTop + rowGap) / (rowH + rowGap));
            for (int i = scrollRow; i < Math.min(filtered.size(), scrollRow + rowsVis); i++) {
                int ry = listTop + (i - scrollRow) * (rowH + rowGap);
                CardDefinition def = filtered.get(i);
                int bx = px + pw - 86;
                if (inRect(mx, my, bx, ry + 11, 64, 15)) {
                    ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.PIN_QUEST, def.id(), 0));
                    return true;
                }
            }
        }
        return false;
    }

    private boolean handleVaultClick(double mx, double my, int button) {
        int fx = px + 106;
        int maxFilterRight = px + 12 + gridAreaW;
        for (int i = 0; i < FILTERS.length; i++) {
            int fw = font.width(FILTERS[i]) + 8;
            if (fx + fw > maxFilterRight) break;
            if (inRect(mx, my, fx, py + 56, fw, 13)) {
                filterIdx = i;
                scrollPage = 0;
                rebuildList();
                return true;
            }
            fx += fw + 3;
        }
        int r2y = py + 72;
        int rx = px + 14;
        String rLabel = rarityIdx == 0 ? "Rar: All" : CardRarity.values()[rarityIdx - 1].shortLabel;
        int rw = font.width(rLabel) + 9;
        if (inRect(mx, my, rx, r2y, rw, 13)) {
            rarityIdx = Math.floorMod(rarityIdx + (button==1?-1:1), CardRarity.values().length + 1);
            scrollPage = 0;
            rebuildList();
            return true;
        }
        rx += rw + 3;
        String eLabel = elemIdx == 0 ? "El: All" : CardElement.values()[elemIdx - 1].code;
        int ew = font.width(eLabel) + 9;
        if (inRect(mx, my, rx, r2y, ew, 13)) {
            elemIdx = Math.floorMod(elemIdx + (button==1?-1:1), CardElement.values().length + 1);
            scrollPage = 0;
            rebuildList();
            return true;
        }
        rx += ew + 3;
        String sLabel = "Sort: " + SORTS[sortIdx];
        int sw = font.width(sLabel) + 9;
        if (inRect(mx, my, rx, r2y, sw, 13)) {
            sortIdx = Math.floorMod(sortIdx + (button==1?-1:1), SORTS.length);
            rebuildList();
            return true;
        }

        int totalPages = getTotalPages();
        int pagerRight = px + 12 + gridAreaW;
        if (inRect(mx, my, pagerRight - 61, r2y, 15, 13)) {
            scrollPage = Math.max(0, scrollPage - 1);
            return true;
        }
        if (inRect(mx, my, pagerRight - 15, r2y, 15, 13)) {
            scrollPage = Math.min(totalPages - 1, scrollPage + 1);
            return true;
        }

        if (showSideRail) {
            CardDefinition sel = selectedCardId != null ? ModCards.get(selectedCardId) : null;
            int perPage = Math.max(1, cols * visibleRows);
            int startIdx = scrollPage * perPage;
            if (sel == null && startIdx < filtered.size()) sel = filtered.get(startIdx);
            if (sel != null) {
                int btnH = 14;
                int by2 = railY + railH - btnH - 4;
                int by1 = by2 - btnH - 3;
                if (inRect(mx, my, railX + 6, by1, railW - 12, btnH)) {
                    Minecraft.getInstance().setScreen(new CardInspectorScreen(sel.id(), ClientCache.DATA.isFoil(sel.id()), 0, true));
                    return true;
                }
                if (inRect(mx, my, railX + 6, by2, railW - 12, btnH)) {
                    if (ClientCache.DATA.isUnlocked(sel.id())) {
                        ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.TOGGLE_SQUAD, sel.id(), 0));
                    } else {
                        ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.PIN_QUEST, sel.id(), 0));
                    }
                    return true;
                }
            }
        }

        int perPage = Math.max(1, cols * visibleRows);
        int startIdx = scrollPage * perPage;
        int endIdx = Math.min(filtered.size(), startIdx + perPage);
        for (int i = startIdx; i < endIdx; i++) {
            int local = i - startIdx;
            int r = local / cols;
            int c = local % cols;
            int cx = gridX + c * (thumbW + gapX);
            int cy = gridY + r * (thumbH + gapY);
            if (inRect(mx, my, cx, cy, thumbW, thumbH)) {
                CardDefinition def = filtered.get(i);
                selectedCardId = def.id();
                if (button == 1 && ClientCache.DATA.isUnlocked(def.id())) {
                    ModNetwork.sendToServer(new C2SBinderActionPacket(C2SBinderActionPacket.TOGGLE_SQUAD, def.id(), 0));
                } else {
                    Minecraft.getInstance().setScreen(new CardInspectorScreen(def.id(), ClientCache.DATA.isFoil(def.id()), 0, true));
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (showResetModal && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            showResetModal = false;
            return true;
        }
        if (!showResetModal && searchBox.visible && hasControlDown() && keyCode==GLFW.GLFW_KEY_F) {
            setFocused(searchBox);
            searchBox.setFocused(true);
            searchBox.moveCursorToEnd();
            searchBox.setHighlightPos(0);
            return true;
        }
        if (!showResetModal && !searchBox.isFocused()) {
            if (keyCode==GLFW.GLFW_KEY_PAGE_DOWN) return vaultScrolled(0,0,-1);
            if (keyCode==GLFW.GLFW_KEY_PAGE_UP) return vaultScrolled(0,0,1);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
