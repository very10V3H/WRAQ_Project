package fun.wraq.process.system.skill.skillv2.bow;

import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.process.system.skill.skillv2.SkillCharge;
import net.minecraft.world.item.ItemStack;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.system.skill.skillv2.SkillV2BaseSkill;
import fun.wraq.process.system.skill.skillv2.SkillV2AllowInterruptNormalAttack;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import java.util.ArrayList;
import java.util.List;

public class BowNewSkillBase1_0 extends SkillV2BaseSkill implements SkillV2AllowInterruptNormalAttack, SkillCharge.Chargeable {

    @Override public boolean accepts(ItemStack stack) { return stack.getItem() instanceof WraqBow; }

    public BowNewSkillBase1_0(Component name, int cooldownTick, int manaCost, int professionType, int skillType, int serial) {
        super(name, cooldownTick, manaCost, professionType, skillType, serial);
    }

    @Override
    protected int getBaseCooldownTicks(int heldTicks) {
        return heldTicks >= SkillCharge.HOLD_TICKS ? Tick.s(6) : super.getBaseCooldownTicks(heldTicks);
    }

    @Override
    protected void releaseOperation(Player player) {
        releaseCharged(player, 0);
    }

    @Override public double manaScale(int ticks) { return SkillCharge.scale(ticks); }

    @Override
    public void releaseCharged(Player player, int ticks) {
        double scale = SkillCharge.scale(ticks);
        int skillLevel = getPlayerSkillLevelBySkillV2(player, this);
        DelayOperationWithAnimation.addToQueue(new DelayOperationWithAnimation(
                ticks >= 5 ? "heavy_arrow_release" : DelayOperationWithAnimation.Animation.bowNewSkillBase1_0,
                ticks >= 5 ? 2 : 8, 8, player, 1, 0
        ) {
            @Override
            public void trig() {
                Item item = player.getMainHandItem().getItem();
                if (item instanceof WraqBow wraqBow) {
                    double rate = (1.5 + skillLevel * .10) * (1 + getEnhanceRate(player));
                    if (ticks < 5) wraqBow.shoot(player, rate, true, true, true);
                    else wraqBow.shootCrystal(player, rate * scale, scale);
                }
            }
        });
    }

    @Override
    protected List<Component> getSkillDescription(int level) {
        List<Component> components = new ArrayList<>();
        components.add(Te.s("点按", CustomStyle.styleOfPower));
        components.add(Te.s("向前方射出一支",
                getRateDescription(1.5, 0.10, level, CustomStyle.styleOfFlexible), "伤害的箭矢"));
        components.add(Te.s("这支箭矢", "不会下坠", CustomStyle.styleOfMoon,
                "且", "必定暴击", CustomStyle.styleOfPower));
        components.add(SkillCharge.baseCooldownLine(getBaseCooldownTicks(0)));
        components.add(Te.s("蓄力", CustomStyle.styleOfPower));
        components.add(Te.s("0.25 - 1.5s", CustomStyle.styleOfMoon, "：松开时射出无下坠的穿透水晶箭。"));
        components.add(Te.s("箭矢伤害、射程和判定范围", "至多提升100%", CustomStyle.styleOfPower));
        components.add(SkillCharge.baseCooldownLine(getBaseCooldownTicks(SkillCharge.HOLD_TICKS)));
        components.add(Te.s("施法前摇与后摇收益于",
                ComponentUtils.AttributeDescription.getAttackSpeed("")));
        return components;
    }

    @Override
    protected int getEachLevelExManaCost() {
        return 5;
    }
}
