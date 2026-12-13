package fun.wraq.series.nether.equip.attack.bow;

import fun.wraq.common.equip.SwordAttribute;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.onshoot.OnShootArrowEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.process.func.particle.ParticleProvider;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.RandomUtils;

import java.util.ArrayList;
import java.util.List;

public class NetherKnife extends WraqOffHandItem implements OnShootArrowEquip, AttackEffectEquip, ForgeItem {

    private final int tier;
    public NetherKnife(Properties properties, Component type, int tier) {
        super(properties, type);
        Utils.attackDamage.put(this, 80d);
        Utils.critDamage.put(this, 0.05);
        Utils.expUp.put(this, 0.8);
        Utils.levelRequire.put(this, 40);
        this.tier = tier;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.m("朱雀吐息", getMainStyle()));
        components.add(Te.s(" 普通箭矢攻击", CustomStyle.styleOfFlexible,
                (tier == 0 ? "15%" : "30%") + "掉落", "朱雀翎", getMainStyle()));
        components.add(Te.s(" 该效果同样可被", "近战攻击", CustomStyle.styleOfFlexible, "触发", getMainStyle()));
        components.add(Te.s(" 拾取", "朱雀翎", getMainStyle(),
                "将使下次命中目标的箭矢提升", "100%基础伤害", CustomStyle.styleOfPower));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public void onShoot(Player player) {
        summonPhoenixLeather(player);
    }

    /**
     * 近战普攻命中时也能触发朱雀吐息（攻击特效框架遍历全部装备槽，副手匕首同样生效）。
     */
    @Override
    public void onAttackEffect(Player player, LivingEntity target, double rate) {
        if (target instanceof Mob && player.getMainHandItem().getItem() instanceof SwordAttribute) {
            summonPhoenixLeather(player);
        }
    }

    private void summonPhoenixLeather(Player player) {
        if (RandomUtils.nextDouble(0, 1) <= (tier == 0 ? 0.15 : 0.3)) {
            Vec3 summonPos = player.pick(1, 0, false).getLocation();
            ItemAndRate.summonItemEntity(ModItems.PHOENIX_LEATHER.get().getDefaultInstance(),
                    summonPos, player.level());
            MySound.soundToPlayer(player, SoundEvents.BLAZE_SHOOT);
            ParticleProvider.createBallDisperseParticle(ParticleTypes.FLAME,
                    (ServerLevel) player.level(), summonPos, 0.25, 8);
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
                new ItemStack(ModItems.NETHER_KNIFE.get(), 1),
                new ItemStack(ModItems.COMPLETE_GEM.get(), 8),
                new ItemStack(ModItems.REPUTATION_MEDAL.get(), 8)
        );
    }

}
