package com.fatgoats.tcg.item;

import com.fatgoats.tcg.block.ArenaJumbotronBlockEntity;
import com.fatgoats.tcg.block.StadiumBlocks;
import com.fatgoats.tcg.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Placeable Grand Duel Arena Stadium Kit!
 * Builds a complete 25 x 14 x 21 stadium ENTIRELY from custom FatGoats stadium blocks:
 *   - ONE grand centerpiece Duel Arena Table (expands to a massive 5.2 x 6.0 stadium field!)
 *   - Tiered spectator bleachers & panoramic glass balconies overlooking all 4 sides
 *   - Grand entrance archway, gilded pillars & overhead floodlight roof truss
 *   - Suspended 3-screen live overhead Jumbotron camera array STRICTLY linked to the center table!
 */
public class DuelStadiumKitItem extends Item {
    private static final int HALF_W = 12; // 25 blocks wide (-12..+12)
    private static final int HALF_D = 10; // 21 blocks deep (-10..+10)
    private static final int HEIGHT = 13; // 14 blocks tall (0..13)

    public DuelStadiumKitItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (player.isCrouching()) {
            if (level.isClientSide) {
                player.displayClientMessage(Component.literal("Stadium Size: 25W × 14H × 21D • 1 Grand Center Table • 3 Linked Camera Screens").withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide && level instanceof ServerLevel sl) {
            Direction look = player.getDirection();
            Direction jumbotronFacing = look.getOpposite();
            BlockPos anchor = ctx.getClickedPos().above();
            BlockPos center = anchor.relative(look, HALF_D + 1);

            // Check the entire rotated footprint before touching terrain or consuming a kit.
            for (int x=-HALF_W; x<=HALF_W; x++) for (int z=-HALF_D; z<=HALF_D; z++) {
                for (int y=0; y<=HEIGHT; y++) {
                    BlockPos at = toWorld(center,look,x,y,z);
                    if (sl.isOutsideBuildHeight(at) || !sl.getWorldBorder().isWithinBounds(at)
                            || !sl.hasChunkAt(at) || !sl.mayInteract(player,at)
                            || sl.getBlockEntity(at)!=null || !sl.getBlockState(at).canBeReplaced()) {
                        player.displayClientMessage(Component.literal("Stadium needs clear space at " + at.toShortString())
                                .withStyle(ChatFormatting.RED),true);
                        return InteractionResult.FAIL;
                    }
                }
            }
            buildStadium(sl, center, look, jumbotronFacing);

            if (!player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
            player.getCooldowns().addCooldown(this, 60);
            sl.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4f, 1.15f);
            sl.playSound(null, center, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0f, 0.85f);
            sl.playSound(null, center, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.2f);
            sl.sendParticles(ParticleTypes.FIREWORK, center.getX() + 0.5, center.getY() + 6.0, center.getZ() + 0.5, 65, 6.0, 3.0, 6.0, 0.25);
            player.sendSystemMessage(Component.literal("✦ GRAND DUEL STADIUM BUILT! Center Duel Table is linked exclusively to all 3 overhead camera screens!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static BlockPos toWorld(BlockPos center, Direction forward, int lx, int ly, int lz) {
        Direction back = forward.getOpposite();
        Direction right = forward.getClockWise();
        return center.above(ly).relative(right, lx).relative(back, lz);
    }

    private static void set(ServerLevel sl, BlockPos center, Direction forward, int lx, int ly, int lz, BlockState state) {
        sl.setBlock(toWorld(center, forward, lx, ly, lz), state, 3);
    }

    private static void buildStadium(ServerLevel sl, BlockPos center, Direction forward, Direction screenFacing) {
        BlockState AIR = Blocks.AIR.defaultBlockState();
        BlockState FLOOR = ModBlocks.ARENA_FLOOR_TILE.get().defaultBlockState();
        BlockState CARPET = ModBlocks.ARENA_CARPET.get().defaultBlockState();
        BlockState WALL = ModBlocks.ARENA_WALL_PANEL.get().defaultBlockState();
        BlockState PILLAR = ModBlocks.ARENA_PILLAR.get().defaultBlockState();
        BlockState LIGHT = ModBlocks.ARENA_LIGHT_STRIP.get().defaultBlockState();
        BlockState BLEACHER = ModBlocks.ARENA_BLEACHER.get().defaultBlockState();
        BlockState GLASS = ModBlocks.ARENA_RAIL_GLASS.get().defaultBlockState();
        BlockState TRIM = ModBlocks.ARENA_TRIM_GOLD.get().defaultBlockState();
        BlockState FRAME = ModBlocks.ARENA_JUMBOTRON_FRAME.get().defaultBlockState();
        BlockState CORE = ModBlocks.ARENA_JUMBOTRON_CORE.get().defaultBlockState().setValue(StadiumBlocks.ArenaJumbotronCoreBlock.FACING, screenFacing);
        BlockState TABLE = ModBlocks.DUEL_ARENA.get().defaultBlockState();

        // 1. Clear spacious interior volume
        for (int lx = -HALF_W; lx <= HALF_W; lx++) {
            for (int lz = -HALF_D; lz <= HALF_D; lz++) {
                for (int ly = 1; ly <= HEIGHT; ly++) {
                    set(sl, center, forward, lx, ly, lz, AIR);
                }
            }
        }

        // 2. Floor deck (ly = 0) with royal grand carpet ring framing the single center Duel Table!
        for (int lx = -HALF_W; lx <= HALF_W; lx++) {
            for (int lz = -HALF_D; lz <= HALF_D; lz++) {
                BlockState b = FLOOR;
                // Grand entrance carpet runner
                if (Math.abs(lx) <= 1 && lz >= 4 && lz <= HALF_D) b = CARPET;
                // Center stage glowing outline surrounding the grand 5.2 x 6.0 duel field!
                else if ((Math.abs(lx) == 4 && Math.abs(lz - 1) <= 4) || (Math.abs(lz - 1) == 4 && Math.abs(lx) <= 4)) b = LIGHT;
                else if (Math.abs(lx) <= 3 && Math.abs(lz - 1) <= 3) b = TRIM;
                else if ((Math.abs(lx) == 6 && Math.abs(lz - 1) <= 5) || (Math.abs(lz - 1) == 5 && Math.abs(lx) <= 6)) b = CARPET;
                set(sl, center, forward, lx, 0, lz, b);
            }
        }

        // 3. Perimeter walls, gilded pillars, panoramic glass windows & cornice trim
        for (int lx = -HALF_W; lx <= HALF_W; lx++) {
            for (int lz = -HALF_D; lz <= HALF_D; lz++) {
                boolean onXEdge = (Math.abs(lx) == HALF_W);
                boolean onZEdge = (Math.abs(lz) == HALF_D);
                if (!onXEdge && !onZEdge) continue;

                boolean corner = onXEdge && onZEdge;
                boolean pillarCol = corner
                        || (onZEdge && (Math.abs(lx) == 6 || Math.abs(lx) == 3))
                        || (onXEdge && (Math.abs(lz) == 5 || lz == 0));

                for (int ly = 1; ly <= HEIGHT; ly++) {
                    if (lz == HALF_D && Math.abs(lx) <= 2 && ly <= 4) continue;
                    if (lz == HALF_D && Math.abs(lx) == 3 && ly <= 5) {
                        set(sl, center, forward, lx, ly, lz, PILLAR);
                        continue;
                    }
                    if (lz == HALF_D && Math.abs(lx) <= 3 && ly == 5) {
                        set(sl, center, forward, lx, ly, lz, Math.abs(lx) == 1 ? LIGHT : TRIM);
                        continue;
                    }
                    BlockState b;
                    if (ly == HEIGHT) b = TRIM;
                    else if (ly == HEIGHT - 1 && !pillarCol) b = LIGHT;
                    else if (pillarCol) b = PILLAR;
                    else if (ly == 1 || ly == 2 || ly >= 11) b = WALL;
                    else if (lz == -HALF_D) b = WALL;
                    else b = GLASS;
                    set(sl, center, forward, lx, ly, lz, b);
                }
            }
        }

        // 4. Tiered Side Spectator Bleachers + Safety Glass Railings
        for (int lz = -6; lz <= 7; lz++) {
            set(sl, center, forward, -11, 1, lz, BLEACHER);
            set(sl, center, forward, -11, 2, lz, BLEACHER);
            set(sl, center, forward, -10, 1, lz, BLEACHER);
            set(sl, center, forward, -9, 1, lz, GLASS);

            set(sl, center, forward, 11, 1, lz, BLEACHER);
            set(sl, center, forward, 11, 2, lz, BLEACHER);
            set(sl, center, forward, 10, 1, lz, BLEACHER);
            set(sl, center, forward, 9, 1, lz, GLASS);
        }
        // Rear elevated viewing balconies flanking the entrance
        for (int lx = -9; lx <= 9; lx++) {
            if (Math.abs(lx) <= 2) continue;
            set(sl, center, forward, lx, 1, 9, BLEACHER);
            set(sl, center, forward, lx, 2, 9, BLEACHER);
            set(sl, center, forward, lx, 1, 8, BLEACHER);
            set(sl, center, forward, lx, 1, 7, GLASS);
        }

        // 5. Overhead floodlight skylight truss beams
        for (int lx = -HALF_W + 1; lx <= HALF_W - 1; lx++) {
            for (int lz = -HALF_D + 1; lz <= HALF_D - 1; lz++) {
                if (lx == 0 || lz == 0 || Math.abs(lx) == 6 || Math.abs(lz) == 5) {
                    set(sl, center, forward, lx, HEIGHT, lz, (Math.abs(lx + lz) % 3 == 0) ? LIGHT : FRAME);
                }
            }
        }

        // 6. Monumental Suspended Jumbotron Gantry Housing the 3 Live Camera Screens!
        for (int lx = -9; lx <= 9; lx++) {
            for (int ly = 6; ly <= 12; ly++) {
                boolean border = (ly == 6 || ly == 12 || Math.abs(lx) == 9 || Math.abs(lx) == 3);
                set(sl, center, forward, lx, ly, -9, border ? TRIM : FRAME);
            }
        }
        for (int lx : new int[]{-8, -3, 3, 8}) {
            set(sl, center, forward, lx, 12, -8, FRAME);
            set(sl, center, forward, lx, 13, -9, FRAME);
        }
        for (int lx = -8; lx <= 8; lx++) {
            set(sl, center, forward, lx, 6, -9, (lx % 2 == 0) ? LIGHT : TRIM);
        }

        // 7. Place the ONE Grand Centerpiece Duel Arena Table + link the Jumbotron STRICTLY to it!
        BlockPos tablePos = toWorld(center, forward, 0, 1, 1);
        BlockPos corePos = toWorld(center, forward, 0, 9, -9);
        sl.setBlock(tablePos, TABLE, 3);
        sl.setBlock(corePos, CORE, 3);
        if (sl.getBlockEntity(corePos) instanceof ArenaJumbotronBlockEntity be) {
            be.setLinkedTablePos(tablePos);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click ground to build the Grand Duel Stadium!").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("25×14×21 • 1 Grand Center Table • 3 Linked Camera Screens").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("Screens lock exclusively to the stadium's center table!").withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.literal("Sneak + Right-click for dimensions").withStyle(ChatFormatting.GRAY));
    }
}
