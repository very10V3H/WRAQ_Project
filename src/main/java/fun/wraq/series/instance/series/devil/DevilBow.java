package fun.wraq.series.instance.series.devil;

import fun.wraq.common.util.Utils;
import fun.wraq.series.instance.series.ice.weapon.IceBow;

public class DevilBow extends IceBow {

    public DevilBow(Properties properties) {
        super(properties, 1);
        Utils.attackSpeedEnhance.put(this, 0.2);
        Utils.critRate.put(this, 0.2);
        Utils.defencePenetration.put(this, 0.2);
        Utils.coolDownDecrease.put(this, 0.2);
        Utils.levelRequire.put(this, 150);
    }
}
