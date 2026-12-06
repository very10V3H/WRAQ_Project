package fun.wraq.series.overworld.chapter1.mine;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.onhit.OnHitEffectEquip;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.damage.Dot;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * 精钢锻弓：护甲穿透+8（固定）、暴击几率+10%。
 * 被动「钢屑」：命中目标后，使周围单位在2秒内承受4次10%攻击力的物理伤害（可暴击）。
 */
public class MineBow extends WraqBow implements OnHitEffectEquip {

    private final int tier;

    public MineBow(Properties p_40524_, int tier) {
        super(p_40524_);
        this.tier = tier;
        Utils.defencePenetration0.put(this, 8d);
        Utils.critRate.put(this, 0.10);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfMine;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("钢屑").withStyle(ChatFormatting.GRAY));
        components.add(Component.literal(" -命中目标后，使周围单位").withStyle(ChatFormatting.WHITE));
        components.add(ComponentUtils.getAttackDamageDotDescription(2, 4, "10%"));
        components.add(ComponentUtils.getCritDamageInfluenceDescription());
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public void onHit(Player player, Mob mob) {
        Level level = player.level();
        List<Mob> mobList = level.getEntitiesOfClass(Mob.class, AABB.ofSize(mob.position(), 13, 13, 13));
        mobList.forEach(mob1 -> {
            if (mob1.distanceTo(mob) <= 4) {
                Dot.addDotOnMob(mob1, new Dot(1, PlayerAttributes.attackDamage(player) * 0.1,
                        2, Tick.get() + 40, player.getName().getString(), true, null));
            }
        });
    }
}
