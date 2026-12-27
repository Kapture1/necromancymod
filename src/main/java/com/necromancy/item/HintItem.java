package com.necromancy.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Item simples com uma linha explicando para que serve. */
public class HintItem extends Item {
    private final String key;

    public HintItem(String key, Properties properties) {
        super(properties);
        this.key = key;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
