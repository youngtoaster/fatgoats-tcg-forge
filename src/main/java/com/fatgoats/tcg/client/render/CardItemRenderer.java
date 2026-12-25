package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.data.CardDefinition;
import com.fatgoats.tcg.data.CardHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class CardItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final CardItemRenderer INSTANCE = new CardItemRenderer();

    public CardItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        CardDefinition def = CardHelper.getDef(stack);
        if (def == null) return;

        if ((ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                && CompanionRenderer.hidingHand(stack)) return;

        boolean flipped = CardHelper.isFlipped(stack);
        boolean foil = CardHelper.isFoil(stack);
        int grade = CardHelper.getGrade(stack);
        int sleeve = CardHelper.getSleeve(stack);
        float timeSec = com.fatgoats.tcg.client.screen.VaultTheme.seconds();

        pose.pushPose();
        // builtin/entity starts centered at (0,0,0) in Minecraft item coords; shift to center (0.5, 0.5, 0.5)
        pose.translate(0.5f, 0.5f, 0.5f);

        boolean held = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || ctx == ItemDisplayContext.GROUND;
        if (held) {
            pose.translate(0f, Mth.sin(timeSec * 2.6f) * 0.035f, 0f);
            pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(timeSec * 1.7f) * 7f));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(timeSec * 2.1f) * 3.5f));
        } else if (ctx == ItemDisplayContext.GUI) {
            pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(timeSec * 1.15f) * 8f));
        }

        int light = (ctx == ItemDisplayContext.GUI) ? CardRenderUtil.FULL_BRIGHT : packedLight;
        float scale = (ctx == ItemDisplayContext.GUI) ? (grade > 0 ? 0.82f : 0.98f) : 0.94f;
        pose.scale(scale, scale, scale);

        CardRenderUtil.renderFace(pose,buffers,def,flipped,foil,grade,grade>0?0:-1,
                light,packedOverlay,timeSec,CompanionRenderer.vacant(stack), CardHelper.getFinish(stack));
        if (sleeve > 0 && grade == 0) CardRenderUtil.renderSleeveOverlay(pose, buffers, sleeve, light);
        pose.popPose();
    }
}
