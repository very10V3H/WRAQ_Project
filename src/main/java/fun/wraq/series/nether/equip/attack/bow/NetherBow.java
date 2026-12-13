package fun.wraq.series.nether.equip.attack.bow;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqBow;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.struct.Shield;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class NetherBow extends WraqBow {

    /**
     * AI-Generated, 2026-12-06
     */
    private static final Map<Player, Double> LAST_HEALTH = new WeakHashMap<>();
    private static final Map<Player, Integer> LAST_HEALTH_TICK = new WeakHashMap<>();

    public NetherBow(Properties p_40524_) {
        super(p_40524_);
        Utils.attackDamage.put(this, 20d);
        Utils.critRate.put(this, 0.10);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("夸塔兹之护", CustomStyle.styleOfQuartz));
        components.add(Te.s(" 受到伤害时，若当前", ComponentUtils.AttributeDescription.health(""),
                "低于", "30%", ChatFormatting.AQUA, "，获得:"));
        components.add(Te.s(" 1.", CustomStyle.styleOfQuartz,
                ComponentUtils.AttributeDescription.maxHealth("40%"), "护盾"));
        components.add(Te.s(" 2.", CustomStyle.styleOfQuartz,
                ComponentUtils.AttributeDescription.exAttackDamage("30")));
        components.add(Te.s(" 持续", "10s", ChatFormatting.AQUA, "，冷却", "30s", ChatFormatting.AQUA));
        return components;
    }

    @Override
    public void tick(Player player) {
        int tick = Tick.get();
        double currentHealth = player.getHealth();
        Double lastHealth = LAST_HEALTH.put(player, currentHealth);
        Integer lastHealthTick = LAST_HEALTH_TICK.put(player, tick);
        if (lastHealth == null || lastHealthTick == null || tick - lastHealthTick > 1) return;
        if (currentHealth >= lastHealth) return;
        if (player.getCooldowns().isOnCooldown(this)) return;
        if (currentHealth / player.getMaxHealth() >= 0.3) return;
        player.getCooldowns().addCooldown(this, Tick.s(30));
        Shield.providePlayerShield(player, Tick.s(10), PlayerAttributes.maxHealth(player) * 0.4);
        StableAttributesModifier.addM(player, StableAttributesModifier.playerAttackDamageModifier,
                "NetherBowPassiveAttackDamage", 30, tick + Tick.s(10), "item/netherbow");
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }
}
