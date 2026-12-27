package com.necromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.necromancy.entity.MinionEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** O modelo base e vazio; quem desenha o corpo e a MinionPartsLayer. */
public class MinionRenderer extends MobRenderer<MinionEntity, MinionRenderer.EmptyModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/zombie/zombie.png");

    public MinionRenderer(EntityRendererProvider.Context context) {
        super(context, new EmptyModel(), 0.5F);
        addLayer(new MinionPartsLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(MinionEntity entity) {
        return TEXTURE;
    }

    public static class EmptyModel extends EntityModel<MinionEntity> {
        @Override
        public void setupAnim(MinionEntity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {}

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                                   float red, float green, float blue, float alpha) {}
    }
}
