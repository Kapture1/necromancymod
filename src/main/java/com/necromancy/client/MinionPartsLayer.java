package com.necromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.necromancy.PartSlot;
import com.necromancy.entity.MinionEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

/**
 * Monta o corpo. Coordenadas em pixels do modelo: Y cresce para baixo e o chao fica em 24.
 */
public class MinionPartsLayer extends RenderLayer<MinionEntity, MinionRenderer.EmptyModel> {
    public MinionPartsLayer(RenderLayerParent<MinionEntity, MinionRenderer.EmptyModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, MinionEntity entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (entity.isInvisible()) return;

        PartLibrary.Piece head = piece(entity, PartSlot.HEAD);
        PartLibrary.Piece torso = piece(entity, PartSlot.TORSO);
        PartLibrary.Piece rightArm = piece(entity, PartSlot.RIGHT_ARM);
        PartLibrary.Piece leftArm = piece(entity, PartSlot.LEFT_ARM);
        PartLibrary.Piece rightLeg = piece(entity, PartSlot.RIGHT_LEG);
        PartLibrary.Piece leftLeg = piece(entity, PartSlot.LEFT_LEG);

        boolean sitting = entity.isInSittingPose();
        float legLength = Math.max(rightLeg.sizeY(), leftLeg.sizeY());
        float drop = sitting ? Math.max(0, legLength - 3) : 0;
        float hipY = 24 - legLength + drop;
        float shoulderY = hipY - torso.sizeY();
        float halfWidth = (torso.max().x - torso.min().x) / 2;

        float walk = Mth.cos(limbSwing * 0.6662F) * limbSwingAmount;
        float attack = Mth.sin(entity.getAttackAnim(partialTick) * (float) Math.PI);
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);

        // torso: base apoiada no quadril
        draw(pose, buffers, light, overlay, torso, 0, hipY, 0, 0, 0,
                torso.centerX(), torso.max().y, torso.centerZ());
        // cabeca: base apoiada nos ombros
        draw(pose, buffers, light, overlay, head, 0, shoulderY, 0,
                headPitch * Mth.DEG_TO_RAD, headYaw * Mth.DEG_TO_RAD,
                head.centerX(), head.max().y, head.centerZ());
        // bracos: face interna encostada no torso
        draw(pose, buffers, light, overlay, rightArm, -halfWidth, shoulderY + 2, 0, walk - attack * 1.8F, 0,
                rightArm.max().x, rightArm.min().y + 2, rightArm.centerZ());
        draw(pose, buffers, light, overlay, leftArm, halfWidth, shoulderY + 2, 0, -walk - attack * 1.8F, 0,
                leftArm.min().x, leftArm.min().y + 2, leftArm.centerZ());
        // pernas: topo no quadril
        float spread = Math.max(2, halfWidth / 2);
        float rightSwing = sitting ? -1.45F : -walk * 1.4F;
        float leftSwing = sitting ? -1.45F : walk * 1.4F;
        draw(pose, buffers, light, overlay, rightLeg, -spread, hipY, 0, rightSwing, 0,
                rightLeg.centerX(), rightLeg.min().y, rightLeg.centerZ());
        draw(pose, buffers, light, overlay, leftLeg, spread, hipY, 0, leftSwing, 0,
                leftLeg.centerX(), leftLeg.min().y, leftLeg.centerZ());
    }

    private static PartLibrary.Piece piece(MinionEntity entity, PartSlot slot) {
        return PartLibrary.get(entity.getPart(slot), slot);
    }

    /** Coloca o ponto de ancora da peca na junta (jx, jy, jz) e gira em torno dela. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay, PartLibrary.Piece piece,
                             float jx, float jy, float jz, float xRot, float yRot,
                             float anchorX, float anchorY, float anchorZ) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(piece.texture()));
        pose.pushPose();
        pose.translate(jx / 16F, jy / 16F, jz / 16F);
        pose.mulPose(Axis.YP.rotation(yRot));
        pose.mulPose(Axis.XP.rotation(xRot));
        pose.translate(-anchorX / 16F, -anchorY / 16F, -anchorZ / 16F);
        for (ModelPart part : piece.parts()) part.render(pose, buffer, light, overlay);
        pose.popPose();
    }
}
