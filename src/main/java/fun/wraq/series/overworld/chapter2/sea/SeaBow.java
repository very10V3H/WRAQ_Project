package fun.wraq.series.overworld.chapter2.sea;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.impl.onshoot.OnReleaseSkillEquip;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SeaBow extends WraqBow implements OnHitEffectEquip, OnReleaseSkillEquip {

    private static final Map<UUID, Boolean> NEXT_ATTACK_TRUE_DAMAGE = new HashMap<>();

    public SeaBow(Properties properties) {
        super(properties);
        Utils.attackSpeedEnhance.put(this, 0.12);
        Utils.critRate.put(this, 0.05);
        Utils.levelRequire.put(this, 30);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfSea;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Compute.DescriptionPassive(components, Component.literal("灵晶爆裂").withStyle(CustomStyle.styleOfSea));
        components.add(Component.literal(" 释放技能后，下一次普通攻击会对目标及其6格范围内的敌人造成")
                .withStyle(ChatFormatting.WHITE)
                .append(ComponentUtils.AttributeDescription.attackDamage("30%"))
                .append(Component.literal("真实伤害").withStyle(CustomStyle.styleOfSea)));
        components.add(ComponentUtils.getCritDamageInfluenceDescription());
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

    @Override
    public void onHit(Player player, Mob mob) {
        if (!Boolean.TRUE.equals(NEXT_ATTACK_TRUE_DAMAGE.remove(player.getUUID()))) {
            return;
        }
        double baseDamage = PlayerAttributes.attackDamage(player) * 0.30;
        double critRate = PlayerAttributes.critRate(player);
        double critMultiplier = 1 + PlayerAttributes.critDamage(player);
        // getNearMob 包含中心目标。每个目标独立判定暴击，结算仍走真实伤害。
        for (Mob target : Compute.getNearMob(mob, 6)) {
            double damage = player.getRandom().nextDouble() < critRate ? baseDamage * critMultiplier : baseDamage;
            Damage.causeTrueDamageToMonster(player, target, damage);
        }
    }
}
