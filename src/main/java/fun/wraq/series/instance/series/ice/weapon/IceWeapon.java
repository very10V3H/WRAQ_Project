package fun.wraq.series.instance.series.ice.weapon;

import fun.wraq.common.equip.ExclusiveEquipment;

public interface IceWeapon extends ExclusiveEquipment {
    @Override
    default String exclusiveTag() {
        return "冰霜武器";
    }
}
