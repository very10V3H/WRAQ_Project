package fun.wraq.series.overworld.chapter2.blackForest;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.impl.onshoot.OnReleaseSkillEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.render.toolTip.CustomStyle;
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
 * 灵魂收割者（blackforestsword4）最终形态。
 * 被动「土葬」：释放技能后的下一次普通攻击，附带 50% 法术攻击的真实伤害。
 */
public class HuskSword extends WraqSword implements OnReleaseSkillEquip {

    /**
     * 已释放技能、等待下一次普通攻击的玩家。
     */
    private static final Map<UUID, Boolean> NEXT_ATTACK_TRUE_DAMAGE = new HashMap<>();

    public HuskSword(Properties properties) {
        super(properties);
        Utils.manaDamage.put(this, 10d);
        Utils.coolDownDecrease.put(this, 0.05);
        Utils.levelRequire.put(this, 30);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfHusk;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("土葬").withStyle(CustomStyle.styleOfHusk));
        components.add(Component.literal(" 释放技能后的下一次普通攻击附带").withStyle(CustomStyle.styleOfHusk).
                append(ComponentUtils.AttributeDescription.manaDamage("50%")).
                append(Component.literal("的真实伤害").withStyle(CustomStyle.styleOfHusk)));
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
     * 消费「土葬」标记，返回下一次普通攻击应附加的真实伤害。
     * 仅当玩家主手仍是本武器时消费；否则清除标记并返回 0。
     *
     * @param player 造成伤害的玩家
     * @return 需要额外累加的真实伤害
     */
    public static double consumeNextAttackTrueDamage(Player player) {
        if (NEXT_ATTACK_TRUE_DAMAGE.remove(player.getUUID()) == null) {
            return 0;
        }
        if (!(player.getMainHandItem().getItem() instanceof HuskSword)) {
            return 0;
        }
        return PlayerAttributes.manaDamage(player) * 0.5;
    }
}
