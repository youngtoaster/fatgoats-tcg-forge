package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.ModCards;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

public class BoosterPackScreen extends VaultScreen {
    private static final ResourceLocation PACK_TEX = new ResourceLocation("fatgoats", "textures/item/booster_pack.png");

    private final String[] ids = new String[3];
    private final boolean[] foils = new boolean[3];
    private final boolean[] isNew = new boolean[3];
    private final boolean[] revealed = new boolean[3];
    private final long[] revealMs = new long[3];
    private final int shards;
    private boolean packTorn = false;
    private long tearMs = 0L;

    private int px, py, pw, ph;

    public BoosterPackScreen(CompoundTag payload) {
        super(Component.literal("Booster Pack Reveal"));
        shards=payload.getInt("Shards");
        ListTag list = payload.getList("Pulls", Tag.TAG_COMPOUND);
        for (int i = 0; i < 3 && i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            ids[i] = t.getString("Id");
            foils[i] = t.getBoolean("Foil");
            isNew[i] = t.getBoolean("IsNew");
        }
    }

    @Override
    protected void layout() {
        pw = Math.min(440, width - 20);
        ph = Math.min(248, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        VaultTheme.drawPanel(g, px, py, pw, ph, 0xD9A441);

        if (!packTorn) {
            g.drawCenteredString(font, "✦ FATGOATS BOOSTER PACK ✦", px + pw / 2, py + 16, VaultTheme.GOLD_BRIGHT);
            g.drawCenteredString(font, "Tear the foil seal to launch your three cards", px + pw / 2, py + 30, VaultTheme.TEXT_MUTED);

            long ms = System.currentTimeMillis();
            int bob = (int) (Math.sin(ms * 0.0055) * 7);
            int sway = (int) (Math.sin(ms * 0.0032) * 4);
            int size = 118;
            int bx = px + (pw - size) / 2 + sway;
            int by = py + 54 + bob;
            boolean hov = inRect(mouseX, mouseY, bx - 10, by - 10, size + 20, size + 20);

            g.fill(bx - 10, by - 10, bx + size + 10, by + size + 10, hov ? 0x664EE6DC : 0x3328A8B0);
            g.fill(bx - 4, by - 4, bx + size + 4, by + size + 4, 0xAA10141F);
            g.blit(PACK_TEX, bx, by, 0, 0, size, size, size, size);
            int sealY = by + 10 + (int) (Math.sin(ms * 0.012) * 2);
            g.fill(bx + 8, sealY, bx + size - 8, sealY + 3, 0xEEF5D07A);

            VaultTheme.drawStyledButton(g, font, px + pw / 2 - 64, py + ph - 32, 128, 20, "TEAR THE SEAL", true,
                    inRect(mouseX, mouseY, px + pw / 2 - 64, py + ph - 32, 128, 20));
            return;
        }

        long sinceTear = System.currentTimeMillis() - tearMs;
        float tear = Math.min(1f, sinceTear / 520f);
        g.drawCenteredString(font, "✦ PACK TORN! REVEAL YOUR PULLS ✦", px + pw / 2, py + 12, VaultTheme.GOLD_BRIGHT);
        g.drawCenteredString(font, "Guaranteed Ultra Rare+ in Slot 3  •  +" + shards + " Goat Shards awarded", px + pw / 2, py + 24, VaultTheme.TEXT_AQUA);

        if (tear < 1f) {
            int size = 118;
            int split = (int) (tear * 46);
            int bx = px + (pw - size) / 2;
            int by = py + 70 - (int) (tear * 18);
            g.blit(PACK_TEX, bx - split, by, 0, 0, size / 2, size, size / 2, size);
            g.blit(PACK_TEX, bx + size / 2 + split, by, size / 2, 0, size / 2, size, size / 2, size);
            int alpha = (int) ((1f - tear) * 180);
            g.fill(0, 0, width, height, (alpha << 24) | 0x4EE6DC);
        }

        int cw = 96, ch = 128, gap = 24;
        int startX = px + (pw - (cw * 3 + gap * 2)) / 2;
        int cy = py + 42;

        for (int i = 0; i < 3; i++) {
            if (ids[i] == null) continue;
            CardDefinition def = ModCards.get(ids[i]);
            if (def == null) continue;
            float fly = Math.min(1f, Math.max(0f, (sinceTear - 180L - i * 90L) / 340f));
            int x = startX + i * (cw + gap);
            int cardY = cy + (int) ((1f - fly) * 36);
            boolean hov = inRect(mouseX, mouseY, x, cardY, cw, ch);
            if (fly <= 0f) continue;

            if (revealed[i]) {
                float age = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - revealMs[i]) / 520f));
                float sx = Math.abs((float)Math.cos(Math.PI * age));
                int drawW = Math.max(4, (int) (cw * sx));
                int drawX = x + (cw - drawW) / 2;

                int border = foils[i] ? VaultTheme.FOIL_PINK : (0xFF000000 | def.rarity().rgb);
                g.fill(drawX - 3, cardY - 3, drawX + drawW + 3, cardY + ch + 3, (0x55000000 | (border & 0xFFFFFF)));
                g.fill(drawX - 1, cardY - 1, drawX + drawW + 1, cardY + ch + 1, border);
                if (age < .5f) {
                    g.blit(CardDefinition.BACK_TEXTURE,drawX,cardY,0,0,drawW,ch,drawW,ch);
                    continue;
                }
                g.blit(def.frontTexture(), drawX, cardY, 0, 0, drawW, ch, drawW, ch);
                if (foils[i]) {
                    RenderSystem.enableBlend();
                    float u = (System.currentTimeMillis() % 2200L) / 2200f;
                    g.setColor(1f, 1f, 1f, 0.34f);
                    g.blit(CardDefinition.FOIL_TEXTURE, drawX, cardY, (int) (u * 64), 0, drawW, ch, 64, 64);
                    g.setColor(1f, 1f, 1f, 1f);
                    RenderSystem.disableBlend();
                }
                if (isNew[i] && age > 0.7f) {
                    VaultTheme.drawPill(g, font, x + 2, cardY - 12, "NEW!", 0x7CE08A);
                }
                g.drawCenteredString(font, VaultTheme.truncate(font, def.name(), cw + 16), x + cw / 2, cardY + ch + 5, 0xFF000000 | def.rarity().rgb);
                String tag = (foils[i] ? "✦ FOIL • " : "") + def.rarity().shortLabel;
                g.drawCenteredString(font, tag, x + cw / 2, cardY + ch + 16, foils[i] ? VaultTheme.FOIL_PINK : VaultTheme.TEXT_MUTED);
            } else {
                g.fill(x - 2, cardY - 2, x + cw + 2, cardY + ch + 2, hov ? VaultTheme.GOLD_BRIGHT : (i == 2 ? 0xFFB378F0 : VaultTheme.GOLD_DIM));
                g.blit(CardDefinition.BACK_TEXTURE, x, cardY, 0, 0, cw, ch, cw, ch);
                g.drawCenteredString(font, i == 2 ? "★ ULTRA+" : (hov ? "Click!" : "???"), x + cw / 2, cardY + ch + 6, i == 2 ? 0xFFD9A6FF : VaultTheme.GOLD_BRIGHT);
            }
        }

        int by = py + ph - 26;
        boolean allRev = revealed[0] && revealed[1] && revealed[2];
        VaultTheme.drawStyledButton(g, font, px + pw / 2 - 110, by, 100, 18, "Reveal All", false, inRect(mouseX, mouseY, px + pw / 2 - 110, by, 100, 18));
        VaultTheme.drawStyledButton(g, font, px + pw / 2 + 10, by, 100, 18, allRev ? "Done" : "Close", allRev, inRect(mouseX, mouseY, px + pw / 2 + 10, by, 100, 18));
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        if (!packTorn) {
            if (!inRect(mx,my,px+pw/2-64,py+43,128,144)
                    && !inRect(mx,my,px+pw/2-64,py+ph-32,128,20)) return false;
            packTorn = true;
            tearMs = System.currentTimeMillis();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.55f));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.FIREWORK_ROCKET_BLAST, 0.55f));
            return true;
        }
        int cw = 96, ch = 128, gap = 24;
        int startX = px + (pw - (cw * 3 + gap * 2)) / 2;
        int cy = py + 42;
        for (int i = 0; i < 3; i++) {
            int x = startX + i * (cw + gap);
            if (!revealed[i] && inRect(mx, my, x, cy, cw, ch)) {
                revealed[i] = true;
                revealMs[i] = System.currentTimeMillis();
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                        foils[i] ? SoundEvents.PLAYER_LEVELUP : SoundEvents.BOOK_PAGE_TURN, foils[i] ? 1.4f : 1.15f));
                return true;
            }
        }
        int by = py + ph - 26;
        if (inRect(mx, my, px + pw / 2 - 110, by, 100, 18)) {
            long now = System.currentTimeMillis();
            for (int i = 0; i < 3; i++) if (!revealed[i]) { revealed[i] = true; revealMs[i] = now + 170L*i; }
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.3f));
            return true;
        }
        if (inRect(mx, my, px + pw / 2 + 10, by, 100, 18)) {
            boolean allRev = revealed[0] && revealed[1] && revealed[2];
            if (!allRev) {
                long now = System.currentTimeMillis();
                for (int i = 0; i < 3; i++) if (!revealed[i]) { revealed[i] = true; revealMs[i] = now + 170L * i; }
                return true;
            }
            onClose();
            return true;
        }
        return super.vaultClicked(mx, my, button);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
