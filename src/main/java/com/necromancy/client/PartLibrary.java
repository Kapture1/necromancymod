package com.necromancy.client;

import com.necromancy.MobStats;
import com.necromancy.PartSlot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.PoseStack;

/**
 * Recorta pedacos dos modelos vanilla. Funciona com qualquer mob cujo modelo use
 * os nomes padrao ("head", "body", "right_arm", "right_hind_leg"...).
 */
public final class PartLibrary {
    /** Pedaco pronto: modelos, textura e caixa em pixels. */
    public record Piece(List<ModelPart> parts, ResourceLocation texture, Vector3f min, Vector3f max) {
        float sizeY() {
            return max.y - min.y;
        }

        float centerX() {
            return (min.x + max.x) / 2;
        }

        float centerZ() {
            return (min.z + max.z) / 2;
        }
    }

    private static final Map<String, Piece> CACHE = new HashMap<>();
    private static final String[] CONTAINERS = {"root", "bone", "body", "upper_body", "neck"};

    public static Piece get(String mobId, PartSlot slot) {
        return CACHE.computeIfAbsent(mobId + "#" + slot, key -> {
            Piece piece = build(mobId, slot);
            // nunca deixar um buraco no corpo
            return piece != null ? piece : build("minecraft:zombie", slot);
        });
    }

    private static String[] names(String mobId, PartSlot slot) {
        boolean right = slot == PartSlot.RIGHT_ARM || slot == PartSlot.RIGHT_LEG;
        String side = right ? "right" : "left";
        String tentacle = right ? "tentacle0" : "tentacle4";
        return switch (slot.kind) {
            case HEAD -> mobId.endsWith("squid") || mobId.equals("minecraft:ghast")
                    ? new String[]{"body"}
                    : new String[]{"head", "head_parts"};
            case TORSO -> new String[]{"body", "body0", "upper_body", "cube", "cube0"};
            case ARM -> new String[]{side + "_arm", side + "_front_leg", side + "_wing", tentacle, side + "_leg"};
            case LEG -> new String[]{side + "_leg", side + "_hind_leg", side + "_haunch", tentacle};
        };
    }

    @Nullable
    private static ModelPart find(ModelPart root, String name, int depth) {
        try {
            return root.getChild(name);
        } catch (NoSuchElementException ignored) {
            // procurar dentro dos agrupadores
        }
        if (depth <= 0) return null;
        for (String container : CONTAINERS) {
            try {
                ModelPart found = find(root.getChild(container), name, depth - 1);
                if (found != null) return found;
            } catch (NoSuchElementException ignored) {
                // este modelo nao tem esse agrupador
            }
        }
        return null;
    }

    @Nullable
    private static ModelPart bake(ResourceLocation mob) {
        try {
            return Minecraft.getInstance().getEntityModels().bakeLayer(new ModelLayerLocation(mob, "main"));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    private static Piece build(String mobId, PartSlot slot) {
        EntityType<?> type = MobStats.type(mobId);
        ResourceLocation id = ResourceLocation.tryParse(mobId);
        if (id == null) return null;
        ModelPart root = bake(id);
        if (root == null) return null;

        ModelPart main = null;
        for (String name : names(mobId, slot)) {
            main = find(root, name, 2);
            if (main != null) break;
        }
        if (main == null) return null;

        ResourceLocation texture = textureOf(type);
        if (texture == null) return null;

        List<ModelPart> parts = new ArrayList<>();
        // pecas soltas que acompanham a cabeca, na mesma posicao relativa
        if (slot == PartSlot.HEAD) {
            for (String extra : new String[]{"hat", "beak", "red_thing"}) {
                boolean illager = mobId.endsWith("pillager") || mobId.endsWith("vindicator")
                        || mobId.endsWith("evoker") || mobId.endsWith("illusioner");
                if (illager && extra.equals("hat")) continue;
                ModelPart part = find(root, extra, 0);
                if (part != null) {
                    part.setPos(part.x - main.x, part.y - main.y, part.z - main.z);
                    rotate(part, 0, 0);
                    parts.add(part);
                }
            }
        }
        main.setPos(0, 0, 0);
        rotate(main, 0, 0);
        parts.add(0, main);

        boolean torso = slot == PartSlot.TORSO;
        Vector3f[] box = measure(main, torso);
        if (box == null) return null;
        float x = box[1].x - box[0].x;
        float y = box[1].y - box[0].y;
        float z = box[1].z - box[0].z;

        // membros deitados (aranha) e torsos deitados (cavalo) sao colocados em pe
        if (torso && z > y * 1.3F) {
            rotate(main, (float) Math.PI / 2, 0);
            box = measure(main, true);
        } else if ((slot.kind == com.necromancy.PartKind.ARM || slot.kind == com.necromancy.PartKind.LEG)
                && x > y * 1.5F && x > z) {
            rotate(main, 0, (float) Math.PI / 2);
            box = measure(main, false);
        }
        if (box == null) return null;
        return new Piece(parts, texture, box[0], box[1]);
    }

    private static void rotate(ModelPart part, float xRot, float zRot) {
        part.xRot = xRot;
        part.yRot = 0;
        part.zRot = zRot;
    }

    /** Caixa em pixels que envolve os cubos da parte. No torso, ignora membros pendurados nele. */
    @Nullable
    private static Vector3f[] measure(ModelPart part, boolean torso) {
        Vector3f min = new Vector3f(Float.MAX_VALUE);
        Vector3f max = new Vector3f(-Float.MAX_VALUE);
        part.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (torso && (path.contains("head") || path.contains("arm") || path.contains("leg") || path.contains("wing"))) {
                return;
            }
            for (int corner = 0; corner < 8; corner++) {
                Vector3f v = new Vector3f(
                        ((corner & 1) == 0 ? cube.minX : cube.maxX) / 16F,
                        ((corner & 2) == 0 ? cube.minY : cube.maxY) / 16F,
                        ((corner & 4) == 0 ? cube.minZ : cube.maxZ) / 16F);
                pose.pose().transformPosition(v).mul(16F);
                min.min(v);
                max.max(v);
            }
        });
        if (min.x > max.x) return null;
        if (torso) {
            for (String child : new String[]{"head", "right_arm", "left_arm", "arms", "right_wing", "left_wing"}) {
                ModelPart found = find(part, child, 0);
                if (found != null) found.visible = false;
            }
        }
        return new Vector3f[]{min, max};
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Nullable
    private static ResourceLocation textureOf(EntityType<?> type) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return null;
        Entity dummy = type.create(minecraft.level);
        if (dummy == null) return null;
        EntityRenderer renderer = minecraft.getEntityRenderDispatcher().getRenderer(dummy);
        return renderer.getTextureLocation(dummy);
    }

    /** Chamado quando os recursos sao recarregados (F3+T). */
    public static void clear() {
        CACHE.clear();
    }

    private PartLibrary() {}
}
