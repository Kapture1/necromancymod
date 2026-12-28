package com.necromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import com.necromancy.PartSlot;
import com.necromancy.entity.MinionEntity;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.joml.Vector3f;

/**
 * Monta o corpo. Coordenadas em pixels do modelo: Y cresce para baixo e o chao fica em 24.
 * As pernas ficam onde estao no mob original; o torso vai no quadril delas; cabeca e bracos
 * vao nas articulacoes do torso. Com tudo do mesmo mob, o resultado e o proprio mob.
 */
public class MinionPartsLayer extends RenderLayer<MinionEntity, MinionRenderer.EmptyModel> {
    /** Modelos que sabem dobrar as pernas para sentar. */
    private static final Set<String> HUMAN_LEGS = Set.of("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:zombie_villager",
            "minecraft:giant", "minecraft:skeleton", "minecraft:stray", "minecraft:wither_skeleton",
            "minecraft:enderman", "minecraft:piglin", "minecraft:piglin_brute", "minecraft:zombified_piglin",
            "minecraft:pillager", "minecraft:vindicator", "minecraft:evoker", "minecraft:illusioner");

    private static final PartSlot[] ARMS = {PartSlot.RIGHT_ARM, PartSlot.LEFT_ARM};

    public MinionPartsLayer(RenderLayerParent<MinionEntity, MinionRenderer.EmptyModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, MinionEntity entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (entity.isInvisible()) return;

        String torsoMob = entity.getPart(PartSlot.TORSO);
        String headMob = entity.getPart(PartSlot.HEAD);
        String legsMob = entity.getPart(PartSlot.LEGS);
        PartLibrary.Rig torsoRig = PartLibrary.rig(torsoMob);
        PartLibrary.Rig legsRig = PartLibrary.rig(legsMob);

        PartLibrary.Piece torso = PartLibrary.get(torsoMob, PartSlot.TORSO);
        PartLibrary.Piece head = PartLibrary.get(headMob, PartSlot.HEAD);
        PartLibrary.Piece legs = PartLibrary.get(legsMob, PartSlot.LEGS);

        boolean sitting = entity.isInSittingPose();
        float attack = entity.getAttackAnim(partialTick);
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        boolean humanLegs = HUMAN_LEGS.contains(legsMob);
        float legHeight = Math.max(0, 24 - legsRig.hip().y);
        float drop = sitting ? legHeight * (humanLegs ? 0.85F : 0.5F) : 0;

        pose.pushPose();
        pose.translate(0, drop / 16F, 0);

        if (legs != null) {
            legs.animate(limbSwing, limbSwingAmount, age, 0, 0, 0, sitting);
            legs.render(pose, buffers, light, overlay);
        }

        // o que leva o quadril do torso ate o quadril das pernas
        Vector3f shift = new Vector3f(legsRig.hip()).sub(torsoRig.hip());
        if (torso != null) {
            torso.animate(limbSwing, limbSwingAmount, age, 0, 0, attack, false);
            draw(torso, shift, pose, buffers, light, overlay);
        }

        if (head != null) {
            head.animate(limbSwing, limbSwingAmount, age, headYaw, headPitch, 0, false);
            PartLibrary.Rig headRig = PartLibrary.rig(headMob);
            Vector3f move = new Vector3f(torsoRig.neck()).add(shift).sub(headRig.neck());
            // cabeca de outro mob em torso em pe: apoiar a base no pescoco
            if (!headMob.equals(torsoMob) && torsoRig.upright()) {
                move.y = torsoRig.neck().y + shift.y - head.max().y;
            }
            draw(head, move, pose, buffers, light, overlay);
        }

        for (PartSlot slot : ARMS) {
            String mob = entity.getPart(slot);
            PartLibrary.Piece arm = PartLibrary.get(mob, slot);
            if (arm == null) continue;
            arm.animate(limbSwing, limbSwingAmount, age, 0, 0, attack, false);
            PartLibrary.Rig armRig = PartLibrary.rig(mob);
            boolean right = slot == PartSlot.RIGHT_ARM;
            Vector3f socket = new Vector3f(right ? torsoRig.rightShoulder() : torsoRig.leftShoulder());
            Vector3f own = right ? armRig.rightShoulder() : armRig.leftShoulder();
            Vector3f move = socket.add(shift).sub(own);
            draw(arm, move, pose, buffers, light, overlay);
            if (right && !entity.getMainHandItem().isEmpty()) {
                drawHeld(entity, arm, move, pose, buffers, light);
            }
        }
        pose.popPose();
    }

    private static void drawHeld(MinionEntity entity, PartLibrary.Piece arm, Vector3f move, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(move.x / 16F, move.y / 16F, move.z / 16F);
        float[] hand = arm.toHand(pose);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(-hand[0] / 16F, 0.125F, -hand[1] / 16F);
        Minecraft.getInstance().getItemRenderer().renderStatic(entity, entity.getMainHandItem(),
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffers, entity.level(), light,
                OverlayTexture.NO_OVERLAY, entity.getId());
        pose.popPose();
    }

    private static void draw(PartLibrary.Piece piece, Vector3f move, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        pose.pushPose();
        pose.translate(move.x / 16F, move.y / 16F, move.z / 16F);
        piece.render(pose, buffers, light, overlay);
        pose.popPose();
    }
}
