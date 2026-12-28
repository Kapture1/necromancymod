package com.necromancy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.necromancy.MobStats;
import com.necromancy.PartSlot;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Recorta pedacos dos modelos vanilla e anima cada um com a classe de modelo do proprio mob,
 * para que fiquem na mesma posicao e com o mesmo movimento do original.
 */
public final class PartLibrary {
    private static final Map<PartSlot, Map<String, Piece>> PIECES = new EnumMap<>(PartSlot.class);
    private static final Map<String, Rig> RIGS = new HashMap<>();
    private static final String[] CONTAINERS = {"root", "bone", "body", "upper_body", "neck"};
    private static final String[] LEG_NAMES = {
            "right_leg", "left_leg", "right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg",
            "right_middle_hind_leg", "left_middle_hind_leg", "right_middle_front_leg", "left_middle_front_leg",
            "right_haunch", "left_haunch", "right_hind_foot", "left_hind_foot",
            "tentacle0", "tentacle1", "tentacle2", "tentacle3", "tentacle4", "tentacle5", "tentacle6", "tentacle7"};
    /** Nestes, o parametro "idade" do modelo e usado para asas ou tentaculos. */
    private static final Set<String> NO_AGE = Set.of("minecraft:chicken", "minecraft:parrot",
            "minecraft:squid", "minecraft:glow_squid");

    /** Uma parte e os pais dela, do mais alto ate ela mesma. */
    private record Chain(List<String> path, List<ModelPart> parts) {
        ModelPart last() {
            return parts.get(parts.size() - 1);
        }

        void apply(PoseStack pose) {
            for (int i = 0; i < parts.size() - 1; i++) parts.get(i).translateAndRotate(pose);
        }

        /** Ponto de articulacao em pixels, no espaco do modelo. */
        Vector3f pivot() {
            PoseStack pose = new PoseStack();
            for (ModelPart part : parts) part.translateAndRotate(pose);
            return pose.last().pose().transformPosition(new Vector3f()).mul(16F);
        }
    }

    /** Onde as outras partes se encaixam neste mob. */
    public record Rig(Vector3f hip, Vector3f neck, Vector3f rightShoulder, Vector3f leftShoulder, boolean upright) {}

    /** Camada extra: la da ovelha, roupa do stray, olhos da aranha. */
    private record Extra(List<Chain> chains, ResourceLocation texture, boolean glowing, int[] sources) {}

    /** Como enquadrar a parte num slot de inventario; calculado uma vez. */
    record IconView(Quaternionf rotation, float scale, Vector3f center) {}

    public static final class Piece {
        private final String mobId;
        private final ModelPart root;
        private final ModelPart[] allParts;
        IconView icon;
        @Nullable private final EntityModel<?> model;
        private final LivingEntity dummy;
        private final ResourceLocation texture;
        private final List<Chain> chains;
        private final List<ModelPart> hidden = new ArrayList<>();
        private final List<Extra> extras = new ArrayList<>();
        private Vector3f min;
        private Vector3f max;

        private Piece(String mobId, ModelPart root, @Nullable EntityModel<?> model, LivingEntity dummy,
                      ResourceLocation texture, List<Chain> chains) {
            this.mobId = mobId;
            this.root = root;
            this.allParts = root.getAllParts().toArray(ModelPart[]::new);
            this.model = model;
            this.dummy = dummy;
            this.texture = texture;
            this.chains = chains;
        }

        public Vector3f min() {
            return min;
        }

        public Vector3f max() {
            return max;
        }

        /** Volta para a pose de fabrica do modelo. */
        public void rest() {
            resetPose();
            show();
        }

        private void resetPose() {
            for (ModelPart part : allParts) part.resetPose();
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        public void animate(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
                            float attack, boolean riding) {
            resetPose();
            if (model != null) {
                EntityModel raw = model;
                raw.young = false;
                raw.riding = riding;
                raw.attackTime = attack;
                try {
                    raw.prepareMobModel(dummy, limbSwing, limbSwingAmount, 0);
                    raw.setupAnim(dummy, limbSwing, limbSwingAmount, NO_AGE.contains(mobId) ? 0 : age,
                            headYaw, headPitch);
                } catch (RuntimeException e) {
                    // modelo que exige algo que o boneco nao tem: fica parado
                    resetPose();
                }
            }
            show();
        }

        /** Leva o PoseStack ate o braco e devolve onde fica a mao: {centro x, comprimento} em pixels. */
        public float[] toHand(PoseStack pose) {
            Chain chain = chains.get(0);
            chain.apply(pose);
            ModelPart arm = chain.last();
            arm.translateAndRotate(pose);

            float x = arm.x, y = arm.y, z = arm.z, xRot = arm.xRot, yRot = arm.yRot, zRot = arm.zRot;
            arm.setPos(0, 0, 0);
            arm.xRot = arm.yRot = arm.zRot = 0;
            float[] box = {Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
            arm.visit(new PoseStack(), (matrix, path, index, cube) -> {
                box[0] = Math.min(box[0], cube.minX);
                box[1] = Math.max(box[1], cube.maxX);
                box[2] = Math.max(box[2], cube.maxY);
            });
            arm.setPos(x, y, z);
            arm.xRot = xRot;
            arm.yRot = yRot;
            arm.zRot = zRot;
            return new float[]{(box[0] + box[1]) / 2, box[2]};
        }

        /** Alguns modelos escondem partes conforme o estado; aqui decidimos nos. */
        private void show() {
            for (Chain chain : chains) chain.parts().forEach(part -> part.visible = true);
            hidden.forEach(part -> part.visible = false);
        }

        public void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            draw(chains, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
            for (Extra extra : extras) {
                // a camada extra copia a pose da peca principal
                for (int i = 0; i < extra.sources().length; i++) {
                    if (extra.sources()[i] < 0) continue;
                    List<ModelPart> from = chains.get(extra.sources()[i]).parts();
                    List<ModelPart> to = extra.chains().get(i).parts();
                    for (int j = 0; j < to.size(); j++) to.get(j).copyFrom(from.get(j));
                }
                RenderType type = extra.glowing() ? RenderType.eyes(extra.texture())
                        : RenderType.entityCutoutNoCull(extra.texture());
                draw(extra.chains(), pose, buffers.getBuffer(type), extra.glowing() ? 0xF000F0 : light, overlay);
            }
        }

        private static void draw(List<Chain> drawn, PoseStack pose, VertexConsumer buffer, int light, int overlay) {
            for (Chain chain : drawn) {
                pose.pushPose();
                chain.apply(pose);
                chain.last().render(pose, buffer, light, overlay);
                pose.popPose();
            }
        }
    }

    /** Devolve null quando o mob nao tem essa parte. */
    @Nullable
    public static Piece get(String mobId, PartSlot slot) {
        if (mobId.isEmpty()) return null;
        Map<String, Piece> cache = PIECES.computeIfAbsent(slot, key -> new HashMap<>());
        Piece piece = cache.get(mobId);
        if (piece != null && piece.dummy.level() != Minecraft.getInstance().level) {
            clear();
            return get(mobId, slot);
        }
        if (piece == null && !cache.containsKey(mobId)) {
            piece = build(mobId, slot);
            if (Minecraft.getInstance().level != null) cache.put(mobId, piece);
        }
        return piece;
    }

    public static Rig rig(String mobId) {
        Rig rig = RIGS.get(mobId);
        if (rig == null) {
            rig = buildRig(mobId);
            RIGS.put(mobId, rig);
        }
        return rig;
    }

    private static Rig buildRig(String mobId) {
        Piece torso = get(mobId, PartSlot.TORSO);
        Piece head = get(mobId, PartSlot.HEAD);
        Piece legs = get(mobId, PartSlot.LEGS);
        Piece right = get(mobId, PartSlot.RIGHT_ARM);
        Piece left = get(mobId, PartSlot.LEFT_ARM);
        for (Piece piece : new Piece[]{torso, head, legs, right, left}) {
            if (piece != null) piece.animate(0, 0, 0, 0, 0, 0, false);
        }

        Vector3f min = torso != null ? torso.min : new Vector3f(-4, 0, -2);
        Vector3f max = torso != null ? torso.max : new Vector3f(4, 12, 2);
        float cx = (min.x + max.x) / 2;
        float cz = (min.z + max.z) / 2;
        boolean upright = max.y - min.y >= max.z - min.z;

        Vector3f hip = new Vector3f(cx, max.y, cz);
        if (legs != null) {
            hip = new Vector3f();
            for (Chain chain : legs.chains) hip.add(chain.pivot());
            hip.div(legs.chains.size());
        }
        Vector3f neck = head != null ? head.chains.get(0).pivot()
                : new Vector3f(cx, min.y, upright ? cz : min.z);
        Vector3f rightShoulder = right != null ? right.chains.get(0).pivot() : new Vector3f(min.x - 1, min.y + 2, cz);
        Vector3f leftShoulder = left != null ? left.chains.get(0).pivot() : new Vector3f(max.x + 1, min.y + 2, cz);
        return new Rig(hip, neck, rightShoulder, leftShoulder, upright);
    }

    @Nullable
    private static List<ModelPart> find(ModelPart root, String name, int depth, List<String> path) {
        try {
            ModelPart child = root.getChild(name);
            path.add(name);
            return new ArrayList<>(List.of(child));
        } catch (NoSuchElementException ignored) {
            // procurar dentro dos agrupadores
        }
        if (depth <= 0) return null;
        for (String container : CONTAINERS) {
            try {
                ModelPart group = root.getChild(container);
                path.add(container);
                List<ModelPart> found = find(group, name, depth - 1, path);
                if (found != null) {
                    found.add(0, group);
                    return found;
                }
                path.remove(path.size() - 1);
            } catch (NoSuchElementException ignored) {
                // este modelo nao tem esse agrupador
            }
        }
        return null;
    }

    private static boolean addChain(List<Chain> chains, ModelPart root, String name) {
        List<String> path = new ArrayList<>();
        List<ModelPart> parts = find(root, name, 2, path);
        if (parts == null) return false;
        if (chains.stream().noneMatch(chain -> chain.path().equals(path))) chains.add(new Chain(path, parts));
        return true;
    }

    private static void addFirst(List<Chain> chains, ModelPart root, String... names) {
        for (String name : names) {
            if (addChain(chains, root, name)) return;
        }
    }

    private static List<Chain> select(ModelPart root, String mobId, PartSlot slot) {
        List<Chain> chains = new ArrayList<>();
        switch (slot) {
            case HEAD -> {
                if (mobId.equals("minecraft:ghast")) addFirst(chains, root, "body");
                else addFirst(chains, root, "head", "head_parts");
                if (chains.isEmpty()) return chains;
                boolean illager = mobId.endsWith("pillager") || mobId.endsWith("vindicator")
                        || mobId.endsWith("evoker") || mobId.endsWith("illusioner");
                if (!illager) addChain(chains, root, "hat");
                for (String extra : new String[]{"beak", "red_thing", "right_ear", "left_ear", "nose"}) {
                    // no aldeao o nariz ja vem dentro da cabeca
                    if (chains.get(0).path().size() == 1) {
                        List<String> path = new ArrayList<>();
                        List<ModelPart> parts = find(root, extra, 0, path);
                        if (parts != null) chains.add(new Chain(path, parts));
                    }
                }
            }
            case TORSO -> {
                addFirst(chains, root, "body", "body0", "upper_body", "cube", "cube0");
                if (chains.isEmpty()) return chains;
                for (String extra : new String[]{"body1", "lower_body", "upper_body", "tail", "tail1", "tail2", "arms"}) {
                    addChain(chains, root, extra);
                }
            }
            case RIGHT_ARM -> addFirst(chains, root, "right_arm", "right_wing");
            case LEFT_ARM -> addFirst(chains, root, "left_arm", "left_wing");
            case LEGS -> {
                for (String name : LEG_NAMES) addChain(chains, root, name);
            }
        }
        return chains;
    }

    @Nullable
    private static ModelPart bake(String mobId, String layer) {
        ResourceLocation id = ResourceLocation.tryParse(mobId);
        if (id == null) return null;
        try {
            return Minecraft.getInstance().getEntityModels().bakeLayer(new ModelLayerLocation(id, layer));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Nullable
    private static Piece build(String mobId, PartSlot slot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return null;
        ModelPart root = bake(mobId, "main");
        if (root == null) return null;
        List<Chain> chains = select(root, mobId, slot);
        if (chains.isEmpty()) return null;

        Entity entity = MobStats.type(mobId).create(minecraft.level);
        if (!(entity instanceof LivingEntity dummy)) return null;
        EntityRenderer renderer = minecraft.getEntityRenderDispatcher().getRenderer(dummy);
        ResourceLocation texture = renderer.getTextureLocation(dummy);

        EntityModel<?> model = null;
        if (renderer instanceof LivingEntityRenderer living) {
            try {
                model = (EntityModel<?>) living.getModel().getClass().getConstructor(ModelPart.class).newInstance(root);
            } catch (ReflectiveOperationException | RuntimeException e) {
                model = null;
            }
        }
        Piece piece = new Piece(mobId, root, model, dummy, texture, chains);

        if (slot == PartSlot.TORSO) {
            for (String child : new String[]{"head", "head_parts", "right_arm", "left_arm"}) {
                List<ModelPart> found = find(chains.get(0).last(), child, 0, new ArrayList<>());
                if (found != null) piece.hidden.add(found.get(0));
            }
        }
        addExtras(piece, mobId, slot);

        piece.animate(0, 0, 0, 0, 0, 0, false);
        if (!measure(piece, slot == PartSlot.TORSO)) return null;
        return piece;
    }

    private static void addExtras(Piece piece, String mobId, PartSlot slot) {
        switch (mobId) {
            case "minecraft:sheep" -> addExtra(piece, mobId, slot, "fur", "textures/entity/sheep/sheep_fur.png");
            case "minecraft:stray" -> addExtra(piece, mobId, slot, "outer", "textures/entity/skeleton/stray_overlay.png");
            case "minecraft:drowned" ->
                    addExtra(piece, mobId, slot, "outer", "textures/entity/zombie/drowned_outer_layer.png");
            default -> {}
        }
        if (slot != PartSlot.HEAD) return;
        String eyes = switch (mobId) {
            case "minecraft:spider", "minecraft:cave_spider" -> "textures/entity/spider_eyes.png";
            case "minecraft:enderman" -> "textures/entity/enderman/enderman_eyes.png";
            default -> null;
        };
        if (eyes != null) piece.extras.add(new Extra(piece.chains, new ResourceLocation(eyes), true, new int[0]));
    }

    private static void addExtra(Piece piece, String mobId, PartSlot slot, String layer, String texture) {
        ModelPart root = bake(mobId, layer);
        if (root == null) return;
        List<Chain> chains = select(root, mobId, slot);
        if (chains.isEmpty()) return;
        int[] sources = new int[chains.size()];
        for (int i = 0; i < sources.length; i++) {
            sources[i] = -1;
            for (int j = 0; j < piece.chains.size(); j++) {
                if (piece.chains.get(j).path().equals(chains.get(i).path())) sources[i] = j;
            }
        }
        piece.extras.add(new Extra(chains, new ResourceLocation(texture), false, sources));
    }

    /** Caixa em pixels que envolve a parte. No torso, ignora membros pendurados nele. */
    private static boolean measure(Piece piece, boolean torso) {
        Vector3f min = new Vector3f(Float.MAX_VALUE);
        Vector3f max = new Vector3f(-Float.MAX_VALUE);
        for (Chain chain : piece.chains) {
            PoseStack stack = new PoseStack();
            chain.apply(stack);
            chain.last().visit(stack, (pose, path, index, cube) -> {
                if (torso && (path.contains("head") || path.contains("right_arm") || path.contains("left_arm"))) return;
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
        }
        piece.min = min;
        piece.max = max;
        return min.x <= max.x;
    }

    /** Chamado quando os recursos sao recarregados ou o mundo muda. */
    public static void clear() {
        PIECES.clear();
        RIGS.clear();
    }

    private PartLibrary() {}
}
