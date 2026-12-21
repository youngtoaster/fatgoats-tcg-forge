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
 * Placeable Yu-Gi-Oh!-inspired MILLENNIUM COLOSSEUM Stadium Kit!
 * One click constructs the entire 27W × 17H × 23D Colosseum:
 *   - Golden Millennium Pyramid entrance with twin glowing obelisk braziers
 *   - 3-tier stepped Colosseum spectator bowl packed with a live animated cheering crowd
 *   - 4 corner obelisk floodlight spires + sweeping volumetric spotlights
 *   - Overhead open-sky star truss ring & floating golden Millennium Sun Crown
 *   - ONE grand centerpiece Holographic Duel Field strictly linked to 3 enhanced live camera screens!
 */
public class DuelStadiumKitItem extends Item {
    private static final int HALF_W = 13; // 27 blocks wide (-13..+13)
    private static final int HALF_D = 11; // 23 blocks deep (-11..+11)
    private static final int HEIGHT = 16; // 17 blocks tall (0..16)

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
                player.displayClientMessage(Component.literal("Millennium Colosseum: 27W × 17H × 23D • Animated Crowd • Music • 3 Live Cams").withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide && level instanceof ServerLevel sl) {
            Direction look = player.getDirection();
            Direction jumbotronFacing = look.getOpposite();
            BlockPos anchor = ctx.getClickedPos().above();
            BlockPos center = anchor.relative(look, HALF_D + 1);

            // Preserve clear-space check across the entire rotated footprint before touching terrain
            for (int x = -HALF_W; x <= HALF_W; x++) {
                for (int z = -HALF_D; z <= HALF_D; z++) {
                    for (int y = 0; y <= HEIGHT; y++) {
                        BlockPos at = toWorld(center, look, x, y, z);
                        if (sl.isOutsideBuildHeight(at) || !sl.getWorldBorder().isWithinBounds(at)
                                || !sl.hasChunkAt(at) || !sl.mayInteract(player, at)
                                || sl.getBlockEntity(at) != null || !sl.getBlockState(at).canBeReplaced()) {
                            player.displayClientMessage(Component.literal("Colosseum needs clear space at " + at.toShortString())
                                    .withStyle(ChatFormatting.RED), true);
                            return InteractionResult.FAIL;
                        }
                    }
                }
            }

            buildColosseum(sl, center, look, jumbotronFacing);

            if (!player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
            player.getCooldowns().addCooldown(this, 60);
            sl.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5f, 1.2f);
            sl.playSound(null, center, SoundEvents.RAID_HORN.get(), SoundSource.BLOCKS, 1.2f, 1.0f);
            sl.playSound(null, center, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.25f);
            sl.sendParticles(ParticleTypes.FIREWORK, center.getX() + 0.5, center.getY() + 8.0, center.getZ() + 0.5, 90, 7.0, 4.0, 7.0, 0.28);
            player.sendSystemMessage(Component.literal("✦ MILLENNIUM COLOSSEUM CONSTRUCTED! Step inside to hear the duel soundtrack, animated crowd & 3 live broadcast screens!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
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

    private static void buildColosseum(ServerLevel sl, BlockPos center, Direction forward, Direction screenFacing) {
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
        BlockState CORE = ModBlocks.ARENA_JUMBOTRON_CORE.get().defaultBlockState()
                .setValue(StadiumBlocks.ArenaJumbotronCoreBlock.FACING, screenFacing);
        BlockState TABLE = ModBlocks.DUEL_ARENA.get().defaultBlockState();

        // 1. Clear interior sky volume
        for (int lx = -HALF_W; lx <= HALF_W; lx++) {
            for (int lz = -HALF_D; lz <= HALF_D; lz++) {
                for (int ly = 1; ly <= HEIGHT; ly++) {
                    set(sl, center, forward, lx, ly, lz, AIR);
                }
            }
        }

        // 2. Millennium Star-Circuit Floor Deck (ly = 0)
        for (int lx = -HALF_W; lx <= HALF_W; lx++) {
            for (int lz = -HALF_D; lz <= HALF_D; lz++) {
                int dx = Math.abs(lx);
                int dz = Math.abs(lz - 1);
                BlockState b = FLOOR;
                // Dramatic diamond Duelist Kingdom circuit ring around the centerpiece field!
                if (Math.abs(dx + dz - 6) == 0) b = LIGHT;
                else if (dx <= 3 && dz <= 3) b = (dx == 3 || dz == 3) ? TRIM : FRAME;
                else if (dx == 5 && dz <= 5 || dz == 5 && dx <= 5) b = TRIM;
                else if (dx <= 1 && lz >= 5 && lz <= HALF_D) b = CARPET; // Grand Pharaoh Carpet aisle
                else if ((dx == 2 && lz >= 5 && lz <= HALF_D) && lz % 2 == 0) b = LIGHT;
                else if ((dx + dz) % 6 == 0 && Math.max(dx, dz) <= 8) b = LIGHT;
                set(sl, center, forward, lx, 0, lz, b);
            }
        }

        // 3. Stepped Colosseum Perimeter Walls, Gilded Obelisk Columns & Panoramic Glass
        for (int lx = -HALF_W; lx <= HALF_W; lx++) {
            for (int lz = -HALF_D; lz <= HALF_D; lz++) {
                boolean onX = Math.abs(lx) == HALF_W;
                boolean onZ = Math.abs(lz) == HALF_D;
                if (!onX && !onZ) continue;
                boolean corner = onX && onZ;
                boolean obelisk = corner || (onZ && (Math.abs(lx) == 8 || Math.abs(lx) == 4))
                        || (onX && (Math.abs(lz) == 6 || lz == 0));

                for (int ly = 1; ly <= HEIGHT; ly++) {
                    // Grand Pyramid Entrance Archway on front (+Z)
                    if (lz == HALF_D && Math.abs(lx) <= 3 && ly <= 5) continue;
                    if (lz == HALF_D && Math.abs(lx) == 4 && ly <= 7) {
                        set(sl, center, forward, lx, ly, lz, PILLAR);
                        continue;
                    }
                    // Stepped Golden Millennium Pyramid Pediment crowning the entrance!
                    if (lz == HALF_D && ly == 6 && Math.abs(lx) <= 4) {
                        set(sl, center, forward, lx, ly, lz, Math.abs(lx) <= 1 ? LIGHT : TRIM);
                        continue;
                    }
                    if (lz == HALF_D && ly == 7 && Math.abs(lx) <= 3) {
                        set(sl, center, forward, lx, ly, lz, Math.abs(lx) == 0 ? LIGHT : TRIM);
                        continue;
                    }
                    if (lz == HALF_D && ly == 8 && Math.abs(lx) <= 2) {
                        set(sl, center, forward, lx, ly, lz, TRIM);
                        continue;
                    }
                    if (lz == HALF_D && ly == 9 && Math.abs(lx) <= 1) {
                        set(sl, center, forward, lx, ly, lz, ly == 9 && lx == 0 ? LIGHT : TRIM);
                        continue;
                    }

                    // Towering Corner Obelisk Floodlight Spires!
                    if (corner) {
                        set(sl, center, forward, lx, ly, lz, ly >= HEIGHT - 1 ? LIGHT : (ly % 4 == 0 ? TRIM : PILLAR));
                        continue;
                    }

                    // Upper golden cornice + cyan rim lights
                    if (ly == HEIGHT) {
                        if ((Math.abs(lx) + Math.abs(lz)) % 2 == 0) set(sl, center, forward, lx, ly, lz, TRIM);
                        continue;
                    }
                    if (ly == HEIGHT - 1) {
                        set(sl, center, forward, lx, ly, lz, obelisk ? TRIM : LIGHT);
                        continue;
                    }
                    if (obelisk && ly <= HEIGHT - 2) {
                        set(sl, center, forward, lx, ly, lz, PILLAR);
                        continue;
                    }
                    if (ly <= 3 || ly >= 13) set(sl, center, forward, lx, ly, lz, WALL);
                    else if (lz == -HALF_D) set(sl, center, forward, lx, ly, lz, FRAME);
                    else set(sl, center, forward, lx, ly, lz, GLASS);
                }
            }
        }

        // Twin glowing Entrance Obelisk Braziers flanking the doorway outside
        for (int sx : new int[]{-5, 5}) {
            set(sl, center, forward, sx, 1, HALF_D - 1, PILLAR);
            set(sl, center, forward, sx, 2, HALF_D - 1, PILLAR);
            set(sl, center, forward, sx, 3, HALF_D - 1, TRIM);
            set(sl, center, forward, sx, 4, HALF_D - 1, LIGHT);
        }

        // 4. 3-Tier Stepped Amphitheater Spectator Bleachers wrapping Left, Right & Rear!
        for (int lz = -7; lz <= 8; lz++) {
            // Left bowl (3 tiers!)
            set(sl, center, forward, -12, 1, lz, WALL);
            set(sl, center, forward, -12, 2, lz, WALL);
            set(sl, center, forward, -12, 3, lz, BLEACHER);
            set(sl, center, forward, -11, 1, lz, WALL);
            set(sl, center, forward, -11, 2, lz, BLEACHER);
            set(sl, center, forward, -10, 1, lz, BLEACHER);
            set(sl, center, forward, -9, 1, lz, GLASS);
            // Right bowl (3 tiers!)
            set(sl, center, forward, 12, 1, lz, WALL);
            set(sl, center, forward, 12, 2, lz, WALL);
            set(sl, center, forward, 12, 3, lz, BLEACHER);
            set(sl, center, forward, 11, 1, lz, WALL);
            set(sl, center, forward, 11, 2, lz, BLEACHER);
            set(sl, center, forward, 10, 1, lz, BLEACHER);
            set(sl, center, forward, 9, 1, lz, GLASS);
        }
        // Rear curved balconies flanking entrance
        for (int lx = -10; lx <= 10; lx++) {
            if (Math.abs(lx) <= 3) continue;
            set(sl, center, forward, lx, 1, 10, WALL);
            set(sl, center, forward, lx, 2, 10, WALL);
            set(sl, center, forward, lx, 3, 10, BLEACHER);
            set(sl, center, forward, lx, 1, 9, WALL);
            set(sl, center, forward, lx, 2, 9, BLEACHER);
            set(sl, center, forward, lx, 1, 8, BLEACHER);
            set(sl, center, forward, lx, 1, 7, GLASS);
        }

        // 5. Open-Sky Millennium Truss Ring + Diagonal Energy Beams (ly = 15)
        for (int lx = -HALF_W + 1; lx <= HALF_W - 1; lx++) {
            for (int lz = -HALF_D + 1; lz <= HALF_D - 1; lz++) {
                int ax = Math.abs(lx), az = Math.abs(lz);
                boolean ring = (ax == 8 && az <= 8) || (az == 8 && ax <= 8);
                boolean cross = (lx == 0 || lz == 0) && (ax <= 12 && az <= 10);
                if (ring) set(sl, center, forward, lx, HEIGHT - 1, lz, (ax + az) % 2 == 0 ? TRIM : LIGHT);
                else if (cross && (ax >= 4 || az >= 4)) set(sl, center, forward, lx, HEIGHT - 1, lz, (ax + az) % 3 == 0 ? LIGHT : FRAME);
            }
        }

        // 6. Monumental Curved KaibaCorp Broadcast Monolith Housing 3 Live Camera Screens!
        for (int lx = -10; lx <= 10; lx++) {
            for (int ly = 6; ly <= 13; ly++) {
                boolean border = (ly == 6 || ly == 13 || Math.abs(lx) == 10 || Math.abs(lx) == 3);
                set(sl, center, forward, lx, ly, -10, border ? TRIM : FRAME);
            }
        }
        // Millennium Pyramid Crown glowing atop the Jumbotron!
        for (int k = 0; k < 3; k++) {
            for (int lx = -2 + k; lx <= 2 - k; lx++) {
                set(sl, center, forward, lx, 14 + k, -10, (k == 1 && lx == 0) ? LIGHT : TRIM);
            }
        }
        for (int lx = -9; lx <= 9; lx++) {
            set(sl, center, forward, lx, 6, -10, (lx % 2 == 0) ? LIGHT : TRIM);
        }

        // 7. Place ONE Grand Centerpiece Duel Arena Table + link the Jumbotron strictly to it!
        BlockPos tablePos = toWorld(center, forward, 0, 1, 1);
        BlockPos corePos = toWorld(center, forward, 0, 9, -10);
        sl.setBlock(tablePos, TABLE, 3);
        sl.setBlock(corePos, CORE, 3);
        if (sl.getBlockEntity(corePos) instanceof ArenaJumbotronBlockEntity be) {
            be.setLinkedTablePos(tablePos);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click ground to summon the Millennium Colosseum!").withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("27×17×23 • Animated Crowd • Duel Music • Sweeping Spotlights").withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("1 Grand Center Field • 3 Enhanced Linked Camera Screens").withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.literal("Sneak + Right-click for dimensions").withStyle(ChatFormatting.GRAY));
    }
}
