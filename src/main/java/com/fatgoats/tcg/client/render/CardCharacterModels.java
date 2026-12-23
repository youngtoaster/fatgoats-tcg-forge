package com.fatgoats.tcg.client.render;

import com.fatgoats.tcg.client.render.summon.Summons;
import com.fatgoats.tcg.data.CardDefinition;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Send the same articulated sculpture to the tabletop and both live video walls. */
public final class CardCharacterModels {
    private CardCharacterModels() {}

    public static void renderCharacter(MultiBufferSource buffers,PoseStack pose,CardDefinition def,
                                       float time,float spawn,float attack,float recoil,boolean defending) {
        render(buffers,pose,def,time,spawn,attack,recoil,defending,false);
    }

    static void render(MultiBufferSource buffers,PoseStack pose,CardDefinition def,
                       float time,float spawn,float attack,float recoil,boolean defending,boolean screen) {
        if(def==null) return;
        if(ExternalSummonModels.render(def.id(), pose, time, spawn, attack, recoil, defending)) {
            return;
        }
        var out=buffers.getBuffer(RenderType.entitySolid(CardRenderUtil.WHITE));
        var m=pose.last().pose();
        var n=pose.last().normal();
        Summons.draw(def.id(),(x,y,z,nx,ny,nz,color)->out.vertex(m,x,y,z)
                .color(color>>16&255,color>>8&255,color&255,255).uv(.5f,.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(CardRenderUtil.FULL_BRIGHT)
                .normal(n,nx,ny,nz).endVertex(),screen,time,spawn,attack,recoil,defending);
    }
}
