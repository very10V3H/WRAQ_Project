package fun.wraq.series.overworld.chapter1.plain;

import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqSceptre;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.oncostmana.OnCostManaEquip;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.StringUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 生机权杖-X：固定法术穿透+8、技能急速+10。
 * 被动「植物魔法」：消耗法力时回复等额生命值；受到伤害时回复等额法力值。
 */
public class LifeSceptre extends WraqSceptre implements OnCostManaEquip {

    private final int tier;
    private static final Map<Player, Double> LAST_HEALTH = new WeakHashMap<>();

    public LifeSceptre(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
        Utils.manaPenetration0.put(this, 8d);
        Utils.coolDownDecrease.put(this, 0.10);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPlain;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Component.literal("植物魔法").withStyle(ChatFormatting.GREEN));
        components.add(Te.s(" 消耗法力时，回复等额生命值", ChatFormatting.WHITE));
        components.add(Te.s(" 受到伤害时，回复等额法力值", ChatFormatting.WHITE));
        return components;
    }

    @Override
    protected EntityType<ManaArrow> getArrowType() {
        return ModEntityType.NEW_ARROW_PLAIN.get();
    }

    @Override
    protected String getParticleType() {
        return StringUtils.ParticleTypes.Plain;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfChapterI();
    }

    @Override
    public void onCostMana(Player player, double costManaValue) {
        Compute.playerHeal(player, Math.abs(costManaValue));
    }

    @Override
    public void tick(Player player) {
        if (!player.isAlive()) {
            return;
        }
        double currentHealth = player.getHealth();
        Double lastHealth = LAST_HEALTH.put(player, currentHealth);
        if (lastHealth != null && lastHealth > currentHealth) {
            Mana.addOrCostPlayerMana(player, lastHealth - currentHealth);
        }
    }
}
