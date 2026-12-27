package com.necromancy.item;

import com.necromancy.MobStats;
import com.necromancy.PartKind;
import com.necromancy.client.PartItemRenderer;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;

/** Um item por tipo de parte; o mob de origem fica no NBT "Mob". */
public class BodyPartItem extends Item {
    private final PartKind kind;

    public BodyPartItem(PartKind kind) {
        super(new Item.Properties().stacksTo(16));
        this.kind = kind;
    }

    public PartKind kind() {
        return kind;
    }

    public ItemStack of(EntityType<?> type) {
        ItemStack stack = new ItemStack(this);
        stack.getOrCreateTag().putString("Mob", String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(type)));
        return stack;
    }

    public static String mobOf(ItemStack stack) {
        if (stack.getTag() != null && stack.getTag().contains("Mob")) return stack.getTag().getString("Mob");
        return "minecraft:zombie";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return PartItemRenderer.INSTANCE;
            }
        });
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(), MobStats.type(mobOf(stack)).getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        String mob = mobOf(stack);
        Component line = switch (kind) {
            case HEAD -> Component.translatable("tooltip.necromancy.head");
            case TORSO -> Component.translatable("tooltip.necromancy.torso", number(MobStats.health(mob)));
            case ARM -> Component.translatable("tooltip.necromancy.arm", number(MobStats.armDamage(mob)));
            case LEG -> Component.translatable("tooltip.necromancy.leg", number(MobStats.legSpeed(mob) * 100));
        };
        lines.add(line.copy().withStyle(ChatFormatting.GRAY));
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
