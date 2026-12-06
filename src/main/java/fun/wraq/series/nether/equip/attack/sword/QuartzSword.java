package fun.wraq.series.nether.equip.attack.sword;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.WraqSword;
import fun.wraq.common.fast.Te;
import fun.wraq.common.impl.attackeffect.AttackEffectEquip;
import fun.wraq.common.registry.ModSounds;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class QuartzSword extends WraqSword implements AttackEffectEquip {

    private static final int MAX_CHARGE = 100;
    private static final Map<Player, Integer> CHARGE = new WeakHashMap<>();

    public QuartzSword(Properties properties) {
        super(properties);
        Utils.attackSpeedEnhance.put(this, 0.12);
        Utils.movementSpeedCommon.put(this, 0.04);
        Utils.levelRequire.put(this, 80);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPower;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("夸塔兹能量涌动", getMainStyle()));
        components.add(Component.literal("攻击、移动会为武器充能。").withStyle(ChatFormatting.WHITE));
        components.add(Component.literal("当充能满时，下次普攻命中时会对范围内的所有目标造成").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.attackDamage("100%")).
                append(Component.literal("的普攻伤害。").withStyle(ChatFormatting.WHITE)));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide) return;
        if (player.getDeltaMovement().horizontalDistanceSqr() > 0.0025) {
            addCharge(player, 1);
        }
    }

    @Override
    public void onAttackEffect(Player player, LivingEntity target, double rate) {
        if (CHARGE.getOrDefault(player, 0) < MAX_CHARGE) {
            addCharge(player, 5);
            return;
        }
        CHARGE.put(player, 0);
        Level level = player.level();
        List<Mob> mobList = new ArrayList<>(Compute.getNearMob(target, 4));
        if (target instanceof Mob mob && !mobList.contains(mob)) {
            mobList.add(mob);
        }
        for (Mob mob : mobList) {
            Damage.causeAttackDamageToMonster(player, mob, PlayerAttributes.attackDamage(player));
            LightningBolt lightningBolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
            lightningBolt.setCause(player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
            lightningBolt.setSilent(true);
            lightningBolt.setVisualOnly(true);
            lightningBolt.setDamage(0);
            lightningBolt.moveTo(mob.position());
            level.addFreshEntity(lightningBolt);
        }
        MySound.soundToNearPlayer(player, ModSounds.Nether_Power.get());
    }

    private static void addCharge(Player player, int value) {
        CHARGE.merge(player, value, (oldValue, newValue) -> Math.min(MAX_CHARGE, oldValue + newValue));
    }
}
