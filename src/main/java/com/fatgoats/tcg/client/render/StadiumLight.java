package com.fatgoats.tcg.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/** Blended beams respect solid depth, but never write to it or cut holes in a later pass. */
final class StadiumLight extends RenderType {
    static final RenderType BEAM=create("fatgoats_stadium_light",DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,4096,false,true,CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(CardRenderUtil.WHITE,false,false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false));
    private StadiumLight(String name,VertexFormat format,VertexFormat.Mode mode,int size,
                         boolean crumbling,boolean sort,Runnable setup,Runnable clear){
        super(name,format,mode,size,crumbling,sort,setup,clear);
    }
}
