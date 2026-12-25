package com.fatgoats.tcg.network;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.fatgoats.tcg.data.FatGoatsConfig;
import com.fatgoats.tcg.quest.GradingShowManager;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.Random;
import java.util.function.Supplier;

public record C2SGradeCardPacket(int invSlot, boolean golden) {
    private static final Random RNG = new Random();

    public static void encode(C2SGradeCardPacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.invSlot);
        buf.writeBoolean(pkt.golden);
    }

    public static C2SGradeCardPacket decode(FriendlyByteBuf buf) {
        return new C2SGradeCardPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(C2SGradeCardPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !(sp.level() instanceof ServerLevel sl)) return;
            if (pkt.invSlot < 0 || pkt.invSlot >= sp.getInventory().getContainerSize()) return;
            ItemStack target = sp.getInventory().getItem(pkt.invSlot);
            if (!CardHelper.isCard(target) || CardHelper.isTrophyPhoto(target) || CardHelper.getGrade(target) > 0) return;

            if (!sp.isCreative() && !C2SBinderActionPacket.consumeItem(sp, pkt.golden ? ModItems.GOLDEN_SLAB.get() : ModItems.CARD_SLAB.get(), 1)) {
                sp.displayClientMessage(Component.literal(pkt.golden ? "You need a Golden Slab!" : "You need an Acrylic Grading Slab!").withStyle(ChatFormatting.RED), true);
                return;
            }

            CardDefinition def = CardHelper.getDef(target);
            boolean foil = CardHelper.isFoil(target);

            // Roll full realistic PSA 1-10 grade (foil grants +1 condition bonus!)
            double roll = RNG.nextDouble();
            int grade;
            if (roll < 0.05) grade = 1;
            else if (roll < 0.11) grade = 2;
            else if (roll < 0.18) grade = 3;
            else if (roll < 0.27) grade = 4;
            else if (roll < 0.38) grade = 5;
            else if (roll < 0.50) grade = 6;
            else if (roll < 0.64) grade = 7;
            else if (roll < 0.78) grade = 8;
            else if (roll < 0.91) grade = 9;
            else grade = 10;
            FatGoatsConfig cfg = FatGoatsConfig.get(sp.server);
            int sleeve = CardHelper.getSleeve(target);
            if (pkt.golden) grade = 8 + RNG.nextInt(3);
            if (foil) grade = Math.min(10, grade + 1);
            if (sleeve > 0) grade = Math.max(5, grade); // Card Sleeve protects from rolling below PSA 5!
            grade = Math.max(cfg.minGradeFloor, grade);

            ItemStack graded = CardHelper.takeOne(target);
            CardHelper.setGrade(graded, grade);

            if (cfg.gradingSkyShow) {
                // Launch sky grading show right in front of & above the player (visible to everyone!)
                float yaw = sp.getYRot();
                double rad = Math.toRadians(yaw);
                double ax = sp.getX() - Math.sin(rad) * 4.4;
                double ay = sp.getY() + 2.35;
                double az = sp.getZ() + Math.cos(rad) * 4.4;

                GradingShowManager.start(sl, sp, ax, ay, az, def.id(), foil, grade, graded);
                ModNetwork.sendToTrackingAndSelf(sp, new S2CGradingShowPacket(
                        sp.getId(), sp.getScoreboardName(),
                        ax, ay, az, yaw,
                        def.id(), foil, grade
                ));
            } else {
                final int finalGrade = grade;
                net.minecraft.nbt.CompoundTag result = new net.minecraft.nbt.CompoundTag();
                result.putString("Id",def.id());
                result.putInt("Grade",grade);
                result.putBoolean("Foil",foil);
                result.putBoolean("Golden",pkt.golden);
                result.putInt("Finish", CardHelper.getFinish(graded).id());
                ModNetwork.sendToPlayer(sp,new S2COpenScreenPacket(S2COpenScreenPacket.GRADE_RESULT,result));
                if (!sp.getInventory().add(graded)) sp.drop(graded, false);
                sp.displayClientMessage(Component.literal("✦ Graded PSA " + finalGrade + " — " + CardHelper.gradeLabel(finalGrade))
                        .withStyle(s -> s.withColor(CardHelper.gradeColor(finalGrade))), true);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
