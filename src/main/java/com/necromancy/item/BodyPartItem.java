package com.necromancy.item;

import com.necromancy.MobStats;
import com.necromancy.PartKind;
import com.necromancy.client.PartItemRenderer;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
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
        switch (kind) {
            case HEAD -> stat(lines, "follow_range", number(MobStats.followRange(mob)));
            case TORSO -> {
                stat(lines, "health", number(MobStats.health(mob)), number(MobStats.health(mob) / 2));
                stat(lines, "armor", number(MobStats.armor(mob)));
                if (MobStats.toughness(mob) > 0) stat(lines, "toughness", number(MobStats.toughness(mob)));
                stat(lines, "knockback_resistance", number(MobStats.knockbackResistance(mob) * 100));
            }
            case ARM -> {
                stat(lines, "damage", number(MobStats.damage(mob)));
                if (MobStats.attackKnockback(mob) > 0) stat(lines, "knockback", number(MobStats.attackKnockback(mob)));
            }
            case LEG -> stat(lines, "speed", number(MobStats.speed(mob)));
        }
        String ability = ability(mob);
        if (ability != null) {
            lines.add(Component.translatable("ability.necromancy." + ability).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static void stat(List<Component> lines, String key, Object... values) {
        lines.add(Component.translatable("tooltip.necromancy." + key, values).withStyle(ChatFormatting.GRAY));
    }

    /** Habilidade que esta parte deste mob da ao lacaio, ou null. */
    @Nullable
    private String ability(String mob) {
        String name = mob.replace("minecraft:", "");
        return switch (kind) {
            case HEAD -> switch (name) {
                case "skeleton", "pillager", "illusioner" -> "arrows";
                case "stray" -> "slow_arrows";
                case "blaze", "ghast" -> "fireball";
                case "snow_golem" -> "snowball";
                case "enderman" -> "teleport";
                case "cave_spider", "bee" -> "poison";
                case "wither_skeleton" -> "wither";
                case "husk" -> "hunger";
                default -> null;
            };
            case TORSO -> {
                if (MobStats.type(mob).fireImmune()) yield "fireproof";
                yield switch (name) {
                    case "drowned", "turtle", "squid", "glow_squid", "axolotl", "frog", "dolphin",
                            "guardian", "elder_guardian" -> "water";
                    default -> null;
                };
            }
            case LEG -> switch (name) {
                case "spider", "cave_spider" -> "climb";
                case "chicken", "parrot" -> "glide";
                default -> null;
            };
            case ARM -> null;
        };
    }

    private static String number(double value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value);
    }
}
