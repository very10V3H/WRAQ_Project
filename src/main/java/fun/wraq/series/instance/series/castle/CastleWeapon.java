package fun.wraq.series.instance.series.castle;

import fun.wraq.common.equip.ExclusiveEquipment;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** 普通版与魂系列共用互斥组。基础伤害与全装备的普攻效能加成分别提供。 */
public interface CastleWeapon extends ExclusiveEquipment, AttackEffectEquip {
    @Override
    default String exclusiveTag() {
        return "城堡武器";
    }

    @Override
    default double attackEffectDamage(Player player, LivingEntity target) {
        return 100;
    }

    @Override
    default double normalAttackEffectBonus() {
        return 0.25;
    }
}
