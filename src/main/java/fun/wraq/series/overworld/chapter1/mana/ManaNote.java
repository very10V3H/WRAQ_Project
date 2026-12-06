package fun.wraq.series.overworld.chapter1.mana;

import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.gui.illustrate.Display;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class ManaNote extends Item {

    public ManaNote(Properties p_41383_) {
        super(p_41383_);
        Utils.maxMana.put(this, 150d);
        Utils.manaRecover.put(this, 5d);
        Utils.coolDownDecrease.put(this, 0.10);
        Utils.expUp.put(this, 0.15);
        Utils.offHandTag.put(this, 1d);
        Utils.weaponList.add(this);
        Display.offHandList.add(this);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> components, TooltipFlag flag) {
        stack.setHoverName(Component.literal("唤魔典籍").withStyle(CustomStyle.styleOfMana).withStyle(ChatFormatting.BOLD));
        components.add(Component.literal("副手                   ").withStyle(ChatFormatting.GOLD).append(Component.literal("魔导书").withStyle(CustomStyle.styleOfMana)));
        ComponentUtils.descriptionDash(components, ChatFormatting.WHITE, CustomStyle.styleOfMana, ChatFormatting.WHITE);
        ComponentUtils.descriptionOfBasic(components);
        ComponentUtils.descriptionDash(components, ChatFormatting.WHITE, CustomStyle.styleOfMana, ChatFormatting.WHITE);
        ComponentUtils.suffixOfChapterII(components);
        super.appendHoverText(stack, level, components, flag);
    }
}
