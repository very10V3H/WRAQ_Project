package fun.wraq.series.instance.series.plain;

import fun.wraq.blocks.entity.Decomposable;
import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqSceptre;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.process.func.damage.Damage;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-Generated, 2026-12-13
 *
 * <p>普莱尼生机权杖：不再提供任何基础面板属性。原构造器里的
 * {@code Utils.healthRecover}/{@code Utils.percentHealthRecover} 已全部移除，
 * 因此“β-基础属性”区域只剩“θ-锻造品质”一行（副本掉落会随机 2~6 品质）。
 * 这里保留基础属性区域而不覆写 {@code showBasicAttributeSection()}：
 * 客户端 {@code BasicAttributeDescription} 按固定下标（主手为 4）插入
 * 强化等级/属性行，隐藏该区域会让插入点错位。</p>
 *
 * <p>被动「生机」：脱离战斗 30 秒后，每秒（20 tick）回复
 * 50 点固定生命值 + 2.5% 最大生命值，统一通过
 * {@link Compute#playerHeal(Player, double)} 结算（不直接 setHealth）。</p>
 *
 * <p>战斗计时复用工程既有实现 {@link Damage#playerIsInBattle(Player, int)}，
 * 其底层存储为 {@code StarBottle.playerLastBattleTick}：
 * 玩家对怪物造成伤害（{@code Damage}）、被怪物攻击（{@code MonsterAttackEvent}）时刷新；
 * 玩家死亡（{@code VariousEvents.onPlayerDeath}）与死亡重生
 * （{@code VariousEvents.Clone}）时移除该条目，故复活后立即视为脱战。
 * 本类不额外写玩家 NBT。</p>
 */
public class PlainBossSceptre extends WraqSceptre implements Decomposable {

    /** 脱战窗口：连续 600 tick（30 秒）未进入战斗，即视为脱离战斗。 */
    private static final int OUT_OF_COMBAT_TICK = Tick.s(30);
    /** 被动回复间隔：20 tick（1 秒），与面板“生命回复”按每秒结算的口径一致。 */
    private static final int HEAL_INTERVAL_TICK = 20;
    /** 固定生命回复量。 */
    private static final double HEAL_FLAT = 50;
    /** 最大生命值百分比生命回复量（2.5%）。 */
    private static final double HEAL_MAX_HEALTH_RATE = 0.025;

    public PlainBossSceptre(Properties properties) {
        super(properties);
        // 不向 Utils.attackDamage / Utils.manaDamage / Utils.critRate /
        // Utils.healthRecover / Utils.percentHealthRecover 等属性表写值：
        // 基础属性全部移除，生命回复改由 tick(Player) 的脱战被动提供。
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPlain;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("生机", getMainStyle()));
        components.add(Te.s(" 脱离战斗 ", "30 秒", ChatFormatting.AQUA, "后，每秒获得", ChatFormatting.WHITE));
        components.add(Te.s(" ", ComponentUtils.AttributeDescription.healthRecover("50 + 2.5%最大生命值")));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfPlainBoss();
    }

    @Override
    public ItemStack getProduct() {
        return new ItemStack(ModItems.PLAIN_BOSS_SOUL.get(), 5);
    }

    /**
     * 脱战被动：主手每 tick 调用一次（{@code ServerPlayerTickEvent} →
     * {@code WraqMainHandEquip.serverTick} → {@code tick(Player)}）。
     */
    @Override
    public void tick(Player player) {
        if (player.level().isClientSide || player.isDeadOrDying()) {
            return;
        }
        // 30 秒内造成或受到过伤害 -> 仍在战斗，回复不生效。
        if (Damage.playerIsInBattle(player, OUT_OF_COMBAT_TICK)) {
            return;
        }
        if (player.tickCount % HEAL_INTERVAL_TICK != 0) {
            return;
        }
        if (player.getHealth() >= player.getMaxHealth()) {
            return;
        }
        Compute.playerHeal(player, HEAL_FLAT + player.getMaxHealth() * HEAL_MAX_HEALTH_RATE);
    }

    @Override
    protected ManaArrow summonManaArrow(Player player, double rate) {
        return null;
    }
}
