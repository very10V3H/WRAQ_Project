package fun.wraq.series.nether.equip.attack.sword;

import fun.wraq.series.gems.CastleGem;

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
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import fun.wraq.process.system.skill.skillv2.network.SkillVisualS2CPacket;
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
    private static final double MOVE_CHARGE_PER_TICK = 15.0 / 20;
    private static final Map<Player, Double> CHARGE = new WeakHashMap<>();
    private static final Map<Player, MovementSample> LAST_MOVEMENT = new WeakHashMap<>();

    private record MovementSample(long tick, double x, double z) {}

    public QuartzSword(Properties properties) {
        super(properties);
        Utils.attackSpeedEnhance.put(this, 0.12);
        Utils.movementSpeedCommon.put(this, 0.04);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPower;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("夸塔兹能量涌动", getMainStyle()));
        components.add(Te.s(" 攻击可为电刃充能，移动时每秒充能15%。"));
        components.add(Te.s(" 状态栏显示当前充能百分比。"));
        components.add(Component.literal("当充能满时，下次普攻命中时会对范围内的所有目标造成").withStyle(ChatFormatting.WHITE).
                append(ComponentUtils.AttributeDescription.attackDamage(CastleGem.effectText(stack, 100) + "%")).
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
        // 服务端玩家的水平速度不一定反映客户端移动，按相邻游戏刻的实际位置判断。
        long tick = player.level().getGameTime();
        MovementSample last = LAST_MOVEMENT.get(player);
        if (last != null && last.tick() == tick) return;
        LAST_MOVEMENT.put(player, new MovementSample(tick, player.getX(), player.getZ()));
        boolean moving = false;
        if (last != null && last.tick() + 1 == tick) {
            double dx = player.getX() - last.x();
            double dz = player.getZ() - last.z();
            moving = dx * dx + dz * dz > 0.0025;
        }
        double before = CHARGE.getOrDefault(player, 0d);
        if (moving && before < MAX_CHARGE) {
            addCharge(player, MOVE_CHARGE_PER_TICK);
        }
        double charge = CHARGE.getOrDefault(player, 0d);
        // 装备期间刷新短时图标；卸下后自动消失，满充时立即更新。
        if (player.tickCount % 10 == 0 || (before < MAX_CHARGE && charge == MAX_CHARGE)
                || (moving && charge < MAX_CHARGE && player.tickCount % 3 == 0)) {
            showCharge(player);
        }
    }

    @Override
    public void onAttackEffect(Player player, LivingEntity target, double rate) {
        if (CHARGE.getOrDefault(player, 0d) < MAX_CHARGE) {
            addCharge(player, 5 * rate);
            showCharge(player);
            return;
        }
        CHARGE.put(player, 0d);
        showCharge(player);
        Level level = player.level();
        List<Mob> mobList = new ArrayList<>(Compute.getNearMob(target, 4));
        if (target instanceof Mob mob && !mobList.contains(mob)) {
            mobList.add(mob);
        }
        for (Mob mob : mobList) {
            Damage.causeAttackDamageToMonster(player, mob, PlayerAttributes.attackDamage(player) * rate);
            SkillVisualS2CPacket.lightning(level, mob.position(), false);
        }
        MySound.soundToNearPlayer(player, ModSounds.Nether_Power.get());
    }

    private void showCharge(Player player) {
        if (player instanceof ServerPlayer) {
            int percent = (int) (100 * CHARGE.getOrDefault(player, 0d) / MAX_CHARGE);
            BuffSystem.sendEffectLastTime(player, this, 20, percent, false);
        }
    }

    private static void addCharge(Player player, double value) {
        CHARGE.merge(player, value, (oldValue, newValue) -> Math.min(MAX_CHARGE, oldValue + newValue));
    }
}
