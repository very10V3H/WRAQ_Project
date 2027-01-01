package fun.wraq.events.mob.chapter1;

import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.common.entities.ally.undead.zombie.JungleZombieServant;
import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant;
import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieVillagerServant;
import fun.wraq.events.fight.MonsterAttackEvent;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

final class ChapterOneZombies {
    private ChapterOneZombies() {}

    static ZombieServant plain(Level level) {
        return equip(new ZombieVillagerServant(ModEntityType.ZOMBIE_VILLAGER_SERVANT.get(), level),
                CustomStyle.styleOfPlain, Items.WOODEN_HOE);
    }

    static ZombieServant forest(Level level) {
        return equip(new JungleZombieServant(ModEntityType.JUNGLE_ZOMBIE_SERVANT.get(), level),
                CustomStyle.styleOfForest, Items.WOODEN_AXE);
    }

    private static ZombieServant equip(ZombieServant zombie, Style style, Item weapon) {
        zombie.setHostile(true);
        MobSpawn.setStainArmorOnMob(zombie, style);
        zombie.setItemInHand(InteractionHand.MAIN_HAND, weapon.getDefaultInstance());
        zombie.goalSelector.removeAllGoals(goal -> true);
        zombie.targetSelector.removeAllGoals(goal -> true);
        zombie.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(zombie, Player.class, true));
        zombie.goalSelector.addGoal(0, new FloatGoal(zombie));
        zombie.goalSelector.addGoal(1, new MeleeAttackGoal(zombie, 1, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distanceSquared) {
                if (!(target instanceof Player player) || player.isCreative() || player.isSpectator()
                        || distanceSquared > getAttackReachSqr(target) || !isTimeToAttack()) return;
                resetAttackCooldown();
                zombie.swing(InteractionHand.MAIN_HAND);
                // 直接使用 VMD 普攻结算，跳过丛林僵尸原生的命中附毒。
                if (player.invulnerableTime == 0) MonsterAttackEvent.causeCommonAttackToPlayer(zombie, player);
            }
        });
        zombie.goalSelector.addGoal(2, new RandomStrollGoal(zombie, 1));
        return zombie;
    }
}
