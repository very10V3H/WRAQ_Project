package fun.wraq.series.nether.equip.attack.sword;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class QuartzSabre extends WraqSword implements OnHitEffectEquip {

    public QuartzSabre(Properties properties) {
        super(properties);
        Utils.manaPenetration.put(this, 0.08);
        Utils.movementSpeedCommon.put(this, 0.08);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPower;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("电涌", getMainStyle()));
        components.add(Component.literal("物理攻击附带等同于").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.manaDamage("50%")).
                append(Component.literal("的魔法伤害。").withStyle(ChatFormatting.WHITE)));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public void onHit(Player player, Mob mob) {
        Damage.causeManaDamageToMonster(player, mob, PlayerAttributes.manaDamage(player) * 0.5);
    }
}
