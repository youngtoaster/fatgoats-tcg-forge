package com.fatgoats.tcg.item;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardElement;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.ModCards;
import com.fatgoats.tcg.network.C2SUseCardToolPacket;
import com.fatgoats.tcg.network.ModNetwork;
import com.fatgoats.tcg.network.S2COpenScreenPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Elemental Relic Staff — the ONLY way to channel a FatGoats card's passive & active powers!
 *  - Sneak + Right-click: open Card Socket picker to insert/swap any card from your inventory.
 *  - Holding the staff grants that card's passive relic buffs (via QuestEvents.onPlayerTick).
 *  - Right-click fires an elemental magic attack scaled by the socketed card's ATK & Element!
 */
public class RelicStaffItem extends Item {
    public static final String TAG_CARD = "SocketedCard";
    public static final String TAG_FOIL = "SocketedFoil";
    public static final String TAG_GRADE = "SocketedGrade";
    public static final String TAG_FINISH = "SocketedFinish";

    public RelicStaffItem(Properties props) {
        super(props);
    }

    public static CardDefinition getSocketedDef(ItemStack staff) {
        CompoundTag tag = staff.getTag();
        if (tag == null || !tag.contains(TAG_CARD)) return null;
        return ModCards.get(tag.getString(TAG_CARD));
    }

    public static boolean getSocketedFoil(ItemStack staff) {
        CompoundTag tag = staff.getTag();
        return tag != null && tag.getBoolean(TAG_FOIL);
    }

    public static int getSocketedGrade(ItemStack staff) {
        CompoundTag tag = staff.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(10, tag.getInt(TAG_GRADE)));
    }

    public static CardHelper.CardFinish getSocketedFinish(ItemStack staff) {
        CompoundTag tag = staff.getTag();
        return tag == null ? CardHelper.CardFinish.NONE : CardHelper.CardFinish.fromId(tag.getInt(TAG_FINISH));
    }

    public static void socketCard(ItemStack staff, CardDefinition def, boolean foil, int grade) {
        socketCard(staff, def, foil, grade, CardHelper.CardFinish.NONE);
    }

    public static void socketCard(ItemStack staff, CardDefinition def, boolean foil, int grade, CardHelper.CardFinish finish) {
        CompoundTag tag = staff.getOrCreateTag();
        tag.putString(TAG_CARD, def.id());
        tag.putBoolean(TAG_FOIL, foil);
        tag.putInt(TAG_GRADE, grade);
        tag.putInt(TAG_FINISH, finish == null ? 0 : finish.id());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getSocketedDef(stack) != null;
    }

    @Override
    public Component getName(ItemStack stack) {
        CardDefinition def = getSocketedDef(stack);
        if (def == null) return Component.literal("Elemental Relic Staff (Empty)").withStyle(ChatFormatting.GOLD);
        return Component.literal("Relic Staff [" + def.name() + "]")
                .withStyle(s -> s.withColor(def.element().rgb));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack staff = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            if (sp.isCrouching() || getSocketedDef(staff) == null) {
                ModNetwork.sendToPlayer(sp, S2COpenScreenPacket.cardToolPicker(C2SUseCardToolPacket.STAFF_SOCKET));
                return InteractionResultHolder.sidedSuccess(staff, false);
            }

            CardDefinition def = getSocketedDef(staff);
            float dmg = 4.0f + (def.atk() / 420.0f);
            if (staff.getOrCreateTag().getBoolean(TAG_FOIL)) dmg *= 1.25f;
            int prestige = CardHelper.getPrestige(staff);
            if (prestige > 0) dmg *= (1.0f + prestige * 0.20f);
            CardElement el = def.element();
            Vec3 eye = sp.getEyePosition();
            Vec3 look = sp.getLookAngle();
            ParticleOptions pType = switch (el) {
                case FIRE -> ParticleTypes.FLAME;
                case WATER -> ParticleTypes.SPLASH;
                case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
                case NATURE, EARTH -> ParticleTypes.HAPPY_VILLAGER;
                case DARK, SHADOW -> ParticleTypes.SMOKE;
                case DIVINE, CELESTIAL -> ParticleTypes.END_ROD;
                case CHAOS -> ParticleTypes.DRAGON_BREATH;
                case STEEL -> ParticleTypes.CRIT;
                default -> ParticleTypes.ENCHANT;
            };

            // Fire dazzling elemental beam ray forward up to 10 blocks!
            for (int step = 1; step <= 18; step++) {
                Vec3 pt = eye.add(look.scale(step * 0.55));
                sl.sendParticles(pType, pt.x, pt.y, pt.z, 3, 0.14, 0.14, 0.14, 0.04);
            }
            // #15 Signature Ultimate Finisher Cutscene for Mythic & Secret Rare cards!
            if (def.rarity().ordinal() >= com.fatgoats.tcg.data.CardRarity.MYTHIC_RARE.ordinal()) {
                int fin = switch (el) {
                    case FIRE, DIVINE, CELESTIAL -> com.fatgoats.tcg.network.S2CSpectacleShowPacket.FIN_CROWN;
                    case LIGHTNING -> com.fatgoats.tcg.network.S2CSpectacleShowPacket.FIN_LIGHTNING;
                    case DARK, SHADOW -> com.fatgoats.tcg.network.S2CSpectacleShowPacket.FIN_ECLIPSE;
                    case WIND, ARCANE, NATURE -> com.fatgoats.tcg.network.S2CSpectacleShowPacket.FIN_PRISM;
                    default -> com.fatgoats.tcg.network.S2CSpectacleShowPacket.FIN_METEOR;
                };
                Vec3 fx = eye.add(look.scale(4.0));
                ModNetwork.sendToTrackingAndSelf(sp, new com.fatgoats.tcg.network.S2CSpectacleShowPacket(
                        com.fatgoats.tcg.network.S2CSpectacleShowPacket.KIND_FINISHER,
                        fx.x, fx.y - 0.6, fx.z, el.rgb, fin, sp.getId(),
                        def.name().toUpperCase(), def.id()));
            }

            // Affect enemies along ray / target zone
            AABB hitBox = sp.getBoundingBox().expandTowards(look.scale(10.0)).inflate(1.8);
            int hit = 0;
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hitBox, en -> en != sp)) {
                Vec3 toE = e.getEyePosition().subtract(eye);
                if (toE.length() > 11.0) continue;
                if (toE.normalize().dot(look) < 0.72) continue;

                e.hurt(sl.damageSources().playerAttack(sp), dmg);
                e.push(look.x * 0.7, 0.25, look.z * 0.7);
                if (el == CardElement.FIRE) e.setSecondsOnFire(5);
                else if (el == CardElement.DARK || el == CardElement.SHADOW) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                else if (el == CardElement.EARTH || el == CardElement.NATURE) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                else if (el == CardElement.LIGHTNING) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                    if (bolt != null) {
                        bolt.moveTo(e.getX(), e.getY(), e.getZ());
                        bolt.setVisualOnly(true);
                        sl.addFreshEntity(bolt);
                    }
                }
                hit++;
            }

            // Self-synergy effects for support elements!
            if (el == CardElement.WIND) {
                sp.setDeltaMovement(look.x * 1.15, Math.max(0.32, look.y * 0.8 + 0.25), look.z * 1.15);
                sp.hurtMarked = true;
            } else if (el == CardElement.DIVINE || el == CardElement.CELESTIAL) {
                sp.heal(4.0f);
            } else if (el == CardElement.STEEL) {
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
            } else if (el == CardElement.WATER) {
                sp.heal(2.0f);
            }

            sl.playSound(null, sp.blockPosition(), el == CardElement.LIGHTNING ? SoundEvents.TRIDENT_THUNDER :
                    el == CardElement.FIRE ? SoundEvents.BLAZE_SHOOT : SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.9f, 1.15f);
            sp.getCooldowns().addCooldown(this, 45);
            sp.displayClientMessage(Component.literal("✦ " + el.label + " Blast! (" + String.format("%.1f", dmg) + " DMG, " + hit + " hit)")
                    .withStyle(s -> s.withColor(el.rgb)), true);
        }
        return InteractionResultHolder.sidedSuccess(staff, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        CardDefinition def = getSocketedDef(stack);
        if (def == null) {
            tip.add(Component.literal("Empty — Right-click to socket a Card!").withStyle(ChatFormatting.YELLOW));
            tip.add(Component.literal("The ONLY way to wield a card's passive & active powers!").withStyle(ChatFormatting.GRAY));
        } else {
            tip.add(Component.literal("Socketed: " + def.name() + " (" + def.element().label + ")")
                    .withStyle(s -> s.withColor(def.element().rgb)));
            tip.add(Component.literal("Hold: Passive Relic Buffs  •  Click: Elemental Blast!").withStyle(ChatFormatting.AQUA));
            tip.add(Component.literal("Sneak + Right-click: Swap Card").withStyle(ChatFormatting.GOLD));
        }
    }
}
