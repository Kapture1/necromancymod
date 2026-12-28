package com.necromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.necromancy.PartKind;
import com.necromancy.PartSlot;
import com.necromancy.item.BodyPartItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Desenha o item usando a propria parte do mob, em 3D, centralizada no slot. */
public class PartItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final PartItemRenderer INSTANCE = new PartItemRenderer();

    private PartItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        if (!(stack.getItem() instanceof BodyPartItem item)) return;
        PartSlot slot = switch (item.kind()) {
            case HEAD -> PartSlot.HEAD;
            case TORSO -> PartSlot.TORSO;
            case ARM -> PartSlot.RIGHT_ARM;
            case LEG -> PartSlot.LEGS;
        };
        PartLibrary.Piece piece = PartLibrary.get(BodyPartItem.mobOf(stack), slot);
        if (piece == null) return;
        // patas na pose do mob (a aranha precisa); o resto em repouso
        if (slot == PartSlot.LEGS) piece.animate(0, 0, 0, 0, 0, 0, false);
        else piece.rest();

        if (piece.icon == null) piece.icon = frame(piece, item.kind());
        PartLibrary.IconView icon = piece.icon;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(icon.rotation());
        // modelos de mob tem Y para baixo e a frente em -Z
        pose.scale(icon.scale(), -icon.scale(), -icon.scale());
        pose.translate(-icon.center().x, -icon.center().y, -icon.center().z);
        piece.render(pose, buffers, light, overlay);
        pose.popPose();
    }

    private static PartLibrary.IconView frame(PartLibrary.Piece piece, PartKind kind) {
        // visao de 3/4; bracos na diagonal para aproveitar o slot
        Quaternionf view = Axis.XP.rotationDegrees(20).mul(Axis.YP.rotationDegrees(30));
        if (kind == PartKind.ARM) {
            view = Axis.ZP.rotationDegrees(-40).mul(view);
        }

        // escala pelo tamanho que a peca ocupa na tela depois de girada
        Vector3f half = new Vector3f(piece.max()).sub(piece.min()).mul(0.5F / 16F);
        float width = 0;
        float height = 0;
        for (int corner = 0; corner < 8; corner++) {
            Vector3f point = new Vector3f(
                    (corner & 1) == 0 ? -half.x : half.x,
                    (corner & 2) == 0 ? -half.y : half.y,
                    (corner & 4) == 0 ? -half.z : half.z);
            view.transform(point);
            width = Math.max(width, Math.abs(point.x) * 2);
            height = Math.max(height, Math.abs(point.y) * 2);
        }
        float scale = 0.9F / Math.max(0.01F, Math.max(width, height));
        Vector3f center = new Vector3f(piece.max()).add(piece.min()).mul(0.5F / 16F);

        return new PartLibrary.IconView(view, scale, center);
    }
}
