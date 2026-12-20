package fun.wraq.series.overworld.chapter2.sea.Sword;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.impl.onshoot.OnReleaseSkillEquip;
import fun.wraq.common.util.AttributeIcons;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * AI-Generated, 2026-12-06
 * 灵魂救赎者（seasword4）最终形态。
 * 被动「海葬」：释放技能后的下一次普通攻击，附带 50% 攻击力的真实伤害。
 */
public class SeaSword extends WraqSword implements OnReleaseSkillEquip {

    /**
     * 已释放技能、等待下一次普通攻击的玩家。
     */
    private static final Map<UUID, Boolean> NEXT_ATTACK_TRUE_DAMAGE = new HashMap<>();

    public SeaSword(Properties properties) {
        super(properties);
        Utils.attackDamage.put(this, 10d);
        Utils.coolDownDecrease.put(this, 0.05);
        Utils.levelRequire.put(this, 30);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfSea;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        components.add(Component.literal(" - 被动 海葬").withStyle(ChatFormatting.WHITE));
        components.add(Component.literal(" 释放技能后的下一次普通攻击附带").withStyle(ChatFormatting.WHITE));
        components.add(AttributeIcons.line(AttributeIcons.ATTACK,
                Component.literal(" 50%物理攻击").withStyle(ChatFormatting.AQUA),
                "的", Component.literal("真实伤害").withStyle(CustomStyle.styleOfSea))
                .withStyle(ChatFormatting.WHITE));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterII();
    }

    @Override
    public void onReleaseSkill(Player player) {
        NEXT_ATTACK_TRUE_DAMAGE.put(player.getUUID(), true);
    }

    /**
     * 消费「海葬」标记，返回下一次普通攻击应附加的真实伤害。
     * 仅当玩家主手仍是本武器时消费；否则清除标记并返回 0。
     *
     * @param player 造成伤害的玩家
     * @return 需要额外累加的真实伤害
     */
    public static double consumeNextAttackTrueDamage(Player player) {
        if (NEXT_ATTACK_TRUE_DAMAGE.remove(player.getUUID()) == null) {
            return 0;
        }
        if (!(player.getMainHandItem().getItem() instanceof SeaSword)) {
            return 0;
        }
        return PlayerAttributes.attackDamage(player) * 0.5;
    }
}
