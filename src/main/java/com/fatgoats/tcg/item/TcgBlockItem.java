package com.fatgoats.tcg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import com.fatgoats.tcg.block.PlaceableSupport;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Shared block item with a short station hint so every placeable feels documented. */
public class TcgBlockItem extends BlockItem {
    private static final Map<String, String> HINTS = Map.ofEntries(
            Map.entry("card_display_stand", "Right-click to place a card on display."),
            Map.entry("card_wall_display", "Hang a single card on a wall."),
            Map.entry("card_glass_case", "Protect a featured card behind glass."),
            Map.entry("card_hologram_projector", "Project a floating holographic card."),
            Map.entry("card_slab_display", "Show off a graded slab."),
            Map.entry("card_multi_case", "Display up to four cards."),
            Map.entry("display_binder", "Open a binder page of favorite cards."),
            Map.entry("hall_of_fame", "A trophy case for your rarest pull."),
            Map.entry("vending_stand", "Buy packs or sell raw cards. Shift-right-click for the menu."),
            Map.entry("fusion_anvil", "Fuse two raw cards of the same rarity."),
            Map.entry("gacha_machine", "Spend shards for a prize. Shift-right-click for the reel."),
            Map.entry("duel_arena", "Challenge a rival or a solo NPC."),
            Map.entry("eclipse_arena", "Core of the Eclipse Coliseum."),
            Map.entry("claw_machine", "Aim the claw and spend shards for a prize."),
            Map.entry("prize_wheel", "Spin the Wheel of Goats."),
            Map.entry("trade_table", "Place cards on both sides and lock to swap."),
            Map.entry("card_vault", "Owner-locked safe for eight cards."),
            Map.entry("foil_chamber", "Infuse a held card with holographic foil."),
            Map.entry("auction_podium", "Host a 30-second live auction."),
            Map.entry("holo_dummy", "Load a card and test relic damage."),
            Map.entry("booster_rack", "Stock packs and collect the cash tray."),
            Map.entry("appraisal_desk", "Inspect centering, wear and estimated grade."),
            Map.entry("pack_ripper", "Rip a booster with a public reveal."),
            Map.entry("summon_altar", "Sacrifice three raw cards for a Mythic or Secret."),
            Map.entry("tournament_board", "Host a daily bracket. Two players minimum."),
            Map.entry("deck_portal", "Scan a player's collection as they walk through."),
            Map.entry("bounty_board", "Claim one bounty per player per day."),
            Map.entry("prestige_shrine", "Combine three matching copies into a Prismatic card."),
            Map.entry("pack_cannon", "Load packs, then fire a party volley."),
            Map.entry("showcase_ring", "Orbit up to six cards in a museum ring."),
            Map.entry("walkout_gate", "Trigger a duelists' walkout as you pass."),
            Map.entry("streak_kiosk", "Claim a daily check-in streak reward."),
            Map.entry("photo_booth", "Print a Trophy Photo of a held card."),
            Map.entry("arena_floor_tile", "Eclipse Coliseum floor tile."),
            Map.entry("arena_carpet", "Eclipse Coliseum walkway carpet."),
            Map.entry("arena_wall_panel", "Eclipse Coliseum wall panel."),
            Map.entry("arena_pillar", "Gilded coliseum pillar."),
            Map.entry("arena_light_strip", "Floodlight strip for the arena."),
            Map.entry("arena_bleacher", "Spectator seating block."),
            Map.entry("arena_rail_glass", "Balcony glass for the stands."),
            Map.entry("arena_trim_gold", "Championship gold trim."),
            Map.entry("arena_jumbotron_frame", "Jumbotron truss block."),
            Map.entry("arena_jumbotron_core", "Live camera core for the jumbotron.")
    );

    public TcgBlockItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        boolean placed = super.placeBlock(context, state);
        if (placed) PlaceableSupport.playPlaceFx(context.getLevel(), context.getClickedPos());
        return placed;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(getBlock());
        String hint = key == null ? null : HINTS.get(key.getPath());
        if (hint != null) {
            tooltip.add(Component.literal(hint).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("FatGoats TCG station").withStyle(ChatFormatting.DARK_AQUA));
    }
}
