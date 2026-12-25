package com.fatgoats.tcg.client.screen;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.registry.ModItems;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.network.C2SUseCardToolPacket;
import com.fatgoats.tcg.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared interactive card picker screen for all 6 card tools:
 *   0=Cream (+1 grade), 1=Foil Spray, 2=Card Cracker (de-slab),
 *   3=Card Sleeve (min PSA 5), 4=Binder Bomb (duplicate), 5=Relic Staff (socket card!).
 */
public class CardToolPickerScreen extends VaultScreen {
    private final int toolKind;
    private final List<Integer> eligibleSlots = new ArrayList<>();
    private int scrollPage = 0;
    private int px, py, pw, ph, cols, thumbW, thumbH, gapX, gapY, gridX, gridY;

    public CardToolPickerScreen(int toolKind) {
        super(Component.literal("Select Card"));
        this.toolKind = toolKind;
    }

    @Override
    protected void layout() {
        pw = Math.min(430, width - 16);
        ph = Math.min(242, height - 14);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        gridY = py + 44;
        int availH = (py + ph - 30) - gridY;
        thumbH = Mth.clamp((availH - 22) / 2, 42, 66);
        thumbW = Math.round(thumbH * 0.75f);
        gapX = 10;
        gapY = 18;
        cols = Math.max(4, (pw - 32 + gapX) / (thumbW + gapX));
        gridX = px + (pw - (cols * thumbW + (cols - 1) * gapX)) / 2;
        rebuildEligible();
    }

    private void rebuildEligible() {
        eligibleSlots.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Inventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!CardHelper.isCard(s)) continue;
            boolean ok = switch (toolKind) {
                case C2SUseCardToolPacket.RESTORER -> CardHelper.getGrade(s) >= 1 && CardHelper.getGrade(s) < 10;
                case C2SUseCardToolPacket.FOIL_SPRAY -> !CardHelper.isFoil(s);
                case C2SUseCardToolPacket.CRACKER -> CardHelper.getGrade(s) > 0;
                case C2SUseCardToolPacket.SLEEVE -> CardHelper.getGrade(s) == 0 && CardHelper.getSleeve(s) == 0;
                default -> true; // DUPLICATOR & STAFF_SOCKET accept any card!
            };
            if (ok) eligibleSlots.add(i);
        }
    }

    private int totalPages() {
        return Math.max(1, (int) Math.ceil(eligibleSlots.size() / (double) (cols * 2)));
    }

    @Override
    protected void paint(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        VaultTheme.drawBackdrop(g, width, height);
        int accent = switch (toolKind) {
            case C2SUseCardToolPacket.FOIL_SPRAY -> 0xF08CE8;
            case C2SUseCardToolPacket.CRACKER -> 0xFFE066;
            case C2SUseCardToolPacket.SLEEVE -> 0x62D6F5;
            case C2SUseCardToolPacket.DUPLICATOR -> 0xFF9654;
            case C2SUseCardToolPacket.STAFF_SOCKET -> 0xB378F0;
            default -> 0x7CE08A;
        };
        String title = switch (toolKind) {
            case C2SUseCardToolPacket.FOIL_SPRAY -> "HOLOGRAPHIC FOIL SPRAY";
            case C2SUseCardToolPacket.CRACKER -> "CARD CRACKER (DE-SLABER)";
            case C2SUseCardToolPacket.SLEEVE -> "CARD PROTECTOR SLEEVE";
            case C2SUseCardToolPacket.DUPLICATOR -> "BINDER BOMB (DUPLICATOR)";
            case C2SUseCardToolPacket.STAFF_SOCKET -> "ELEMENTAL RELIC STAFF";
            default -> "CARD MINTING CREAM";
        };
        String subtitle = switch (toolKind) {
            case C2SUseCardToolPacket.FOIL_SPRAY -> "Click any un-foiled card to foil-coat it!";
            case C2SUseCardToolPacket.CRACKER -> "Click any graded slab to crack it back to raw!";
            case C2SUseCardToolPacket.SLEEVE -> "Protect one raw card per sleeve (minimum PSA 5).";
            case C2SUseCardToolPacket.DUPLICATOR -> "Click any card to clone an exact copy!";
            case C2SUseCardToolPacket.STAFF_SOCKET -> "Click a card to socket & wield its powers!";
            default -> "Click any damaged PSA 1-9 card to restore +1!";
        };

        VaultTheme.drawPanel(g, px, py, pw, ph, accent);
        g.fill(px + 1, py + 1, px + pw - 1, py + 36, VaultTheme.PANEL_HEADER);
        g.fill(px + 1, py + 36, px + pw - 1, py + 37, 0xAA000000 | accent);
        var icon = switch (toolKind) {
            case C2SUseCardToolPacket.FOIL_SPRAY -> ModItems.FOIL_SPRAY;
            case C2SUseCardToolPacket.CRACKER -> ModItems.CARD_CRACKER;
            case C2SUseCardToolPacket.SLEEVE -> ModItems.CARD_SLEEVE;
            case C2SUseCardToolPacket.DUPLICATOR -> ModItems.CARD_DUPLICATOR;
            case C2SUseCardToolPacket.STAFF_SOCKET -> ModItems.RELIC_STAFF;
            default -> ModItems.CARD_RESTORER;
        };
        g.renderItem(new ItemStack(icon.get()),px+12,py+10);
        g.drawCenteredString(font, title, px + pw / 2, py + 8, 0xFF000000 | accent);
        g.drawCenteredString(font, subtitle, px + pw / 2, py + 22, VaultTheme.TEXT_WHITE);

        Inventory inv = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getInventory() : null;
        if (inv == null || eligibleSlots.isEmpty()) {
            g.drawCenteredString(font, "No eligible cards found in your inventory.", px + pw / 2, py + ph / 2 - 4, VaultTheme.TEXT_RED);
        } else {
            int perPage = cols * 2;
            scrollPage = Mth.clamp(scrollPage, 0, totalPages() - 1);
            int start = scrollPage * perPage;
            int end = Math.min(eligibleSlots.size(), start + perPage);
            ItemStack hovStack = ItemStack.EMPTY;

            for (int i = start; i < end; i++) {
                int local = i - start;
                int x = gridX + (local % cols) * (thumbW + gapX);
                int y = gridY + (local / cols) * (thumbH + gapY);
                ItemStack s = inv.getItem(eligibleSlots.get(i));
                CardDefinition def = CardHelper.getDef(s);
                if (def == null) continue;
                boolean hov = inRect(mouseX, mouseY, x, y, thumbW, thumbH);
                if (hov) hovStack = s;

                VaultTheme.drawCardThumb(g, font, def, x, y, thumbW, thumbH, true, CardHelper.isFoil(s), 0, CardHelper.getGrade(s), hov,
                        false, false, CardHelper.getFinish(s));
                String label = switch (toolKind) {
                    case C2SUseCardToolPacket.RESTORER -> "PSA " + CardHelper.getGrade(s) + "→" + (CardHelper.getGrade(s) + 1);
                    case C2SUseCardToolPacket.CRACKER -> "Crack PSA " + CardHelper.getGrade(s);
                    case C2SUseCardToolPacket.STAFF_SOCKET -> def.element().code + " • " + def.atk();
                    default -> VaultTheme.truncate(font, def.name(), thumbW + 6);
                };
                g.drawCenteredString(font, label, x + thumbW / 2, y + thumbH + 3, hov ? (0xFF000000 | accent) : VaultTheme.TEXT_WHITE);
            }
            if (!hovStack.isEmpty()) {
                g.renderTooltip(font, Component.literal(CardHelper.getDef(hovStack).name()), mouseX, mouseY);
            }
        }

        int by = py + ph - 24;
        if (totalPages() > 1) {
            VaultTheme.drawStyledButton(g, font, px + 14, by, 22, 16, "<", false, scrollPage > 0 && inRect(mouseX, mouseY, px + 14, by, 22, 16));
            g.drawCenteredString(font, (scrollPage + 1) + "/" + totalPages(), px + 56, by + 4, VaultTheme.TEXT_MUTED);
            VaultTheme.drawStyledButton(g, font, px + 76, by, 22, 16, ">", false, scrollPage < totalPages() - 1 && inRect(mouseX, mouseY, px + 76, by, 22, 16));
        }
        VaultTheme.drawStyledButton(g, font, px + pw - 66, by, 52, 16, "Cancel", false, inRect(mouseX, mouseY, px + pw - 66, by, 52, 16));
    }

    @Override
    protected boolean vaultClicked(double mx, double my, int button) {
        int by = py + ph - 24;
        if (inRect(mx, my, px + pw - 66, by, 52, 16)) { onClose(); return true; }
        if (totalPages() > 1) {
            if (inRect(mx, my, px + 14, by, 22, 16)) { scrollPage = Math.max(0, scrollPage - 1); return true; }
            if (inRect(mx, my, px + 76, by, 22, 16)) { scrollPage = Math.min(totalPages() - 1, scrollPage + 1); return true; }
        }
        int perPage = cols * 2;
        int start = scrollPage * perPage;
        int end = Math.min(eligibleSlots.size(), start + perPage);
        for (int i = start; i < end; i++) {
            int local = i - start;
            int x = gridX + (local % cols) * (thumbW + gapX);
            int y = gridY + (local / cols) * (thumbH + gapY);
            if (inRect(mx, my, x, y, thumbW, thumbH)) {
                ModNetwork.sendToServer(new C2SUseCardToolPacket(toolKind, eligibleSlots.get(i)));
                if (toolKind != C2SUseCardToolPacket.SLEEVE) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3f, 0.7f));
                onClose();
                return true;
            }
        }
        return super.vaultClicked(mx, my, button);
    }

    @Override
    protected boolean vaultScrolled(double mx, double my, double delta) {
        scrollPage = Mth.clamp(scrollPage - (int) Math.signum(delta), 0, totalPages() - 1);
        return true;
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
