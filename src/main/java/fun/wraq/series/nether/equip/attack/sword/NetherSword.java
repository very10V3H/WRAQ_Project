package fun.wraq.series.nether.equip.attack.sword;

import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.process.func.particle.ParticleProvider;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class NetherSword extends WraqSword implements AttackEffectEquip, ForgeItem {

    private static final Map<Player, Integer> BASALT_DROP_TICK = new WeakHashMap<>();
    private static final int BASALT_DROP_INTERVAL = 100;

    private final int tier;
    public NetherSword(Properties properties, int tier) {
        super(properties);
        Utils.attackDamage.put(this, 20d);
        Utils.defencePenetration.put(this, 0.12);
        Utils.levelRequire.put(this, 80);
        this.tier = tier;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.m("玄幔基岩", getMainStyle()));
        components.add(Te.s(" 普通攻击（近战/箭矢）命中时，附带",
                ComponentUtils.AttributeDescription.attackDamage(tier == 0 ? "75%" : "150%"),
                "的额外伤害", getMainStyle()));
        components.add(Te.s(" 命中后掉落一枚", "玄武岩", getMainStyle()));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public double attackEffectDamage(Player player, LivingEntity target) {
        return PlayerAttributes.attackDamage(player) * (tier == 0 ? 0.75 : 1.5);
    }

    @Override
    public void onAttackEffect(Player player, LivingEntity target, double rate) {
        int tick = Tick.get();
        if (tick - BASALT_DROP_TICK.getOrDefault(player, -BASALT_DROP_INTERVAL) < BASALT_DROP_INTERVAL) {
            return;
        }
        BASALT_DROP_TICK.put(player, tick);
        ItemAndRate.summonItemEntity(ModItems.BASALT_ROCK.get().getDefaultInstance(),
                target.getEyePosition(), target.level(), 20);
        if (target instanceof Mob mob) {
            ParticleProvider.createBreakBlockParticle(mob, Blocks.BASALT);
        }
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.NETHER_RUNE.get(), 2),
                    new ItemStack(ModItems.QUARTZ_RUNE.get(), 1),
                    new ItemStack(ModItems.GOLD_COIN.get(), 192),
                    new ItemStack(PickaxeItems.TINKER_GOLD.get(), 4)
            );
        }
        return List.of(
                new ItemStack(ModItems.NETHER_SWORD.get()),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 8),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 8)
        );
    }

}
