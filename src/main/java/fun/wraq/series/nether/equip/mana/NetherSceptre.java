package fun.wraq.series.nether.equip.mana;

import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.common.equip.BowAttribute;
import fun.wraq.common.equip.SwordAttribute;
import fun.wraq.common.equip.WraqSceptre;
import fun.wraq.common.equip.impl.Laser;
import fun.wraq.common.fast.Name;
import fun.wraq.common.fast.Te;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.registry.ModEntityType;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.core.ManaAttackModule;
import fun.wraq.networking.ModNetworking;
import fun.wraq.projectiles.mana.ManaArrow;
import fun.wraq.render.hud.Mana;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class NetherSceptre extends WraqSceptre implements Laser, ForgeItem,
        SwordAttribute, BowAttribute {

    private final int tier;
    public NetherSceptre(Properties properties, int tier) {
        super(properties.rarity(CustomStyle.NetherItalic));
        Utils.manaPenetration.put(this, 0.1);
        Utils.levelRequire.put(this, tier >= 2 ? 225 : 40);
        this.tier = tier;
    }

    public static int range(int tier) {
        return tier >= 2 ? 40 : 24;
    }

    private void fireRay(Player player, Vec3 location, double rate, int tickCoolDown) {
        Level level = player.level();
        int tick = Tick.get();
        Vec3 startPos = Compute.getPlayerHandItemPos(player, true);
        double distance = location.distanceTo(startPos);
        List<Vec3> impacts = new ArrayList<>();
        if (!Utils.playerLaserCoolDown.containsKey(Name.get(player))) {
            Utils.playerLaserCoolDown.put(Name.get(player), new HashMap<>());
        }
        Map<Mob, Integer> laserCoolDownMap = Utils.playerLaserCoolDown.get(Name.get(player));

        Compute.getPlayerRayMobList(player, 0.5, 0.5, distance).forEach(mob -> {
            if (!laserCoolDownMap.containsKey(mob) || laserCoolDownMap.get(mob) <= tick) {
                laserCoolDownMap.put(mob, tick + tickCoolDown);
                impacts.add(mob.getBoundingBox().getCenter());
                ManaArrow newArrow = new ManaArrow(ModEntityType.NEW_ARROW_MAGMA.get(), player, level,
                        rate, PlayerAttributes.manaPenetration(player),
                        PlayerAttributes.manaPenetration0(player), 0xFFFF6600);
                ManaAttackModule.causeBaseAttack(player, mob, PlayerAttributes.manaPenetration(player),
                        PlayerAttributes.manaPenetration0(player), level, newArrow, true);
            }
        });
        var packet = new DeconstructionRayS2CPacket(player.getId(), tier, impacts);
        ModNetworking.sendToClient(packet, player);
        ModNetworking.sendToClientsTrackingEntity(packet, player);
    }

    @Override
    protected ManaArrow summonManaArrow(Player player, double rate) {
        return null;
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfNether;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        if (tier < 2) {
            ComponentUtils.descriptionPassive(components, Te.m("解构射线", CustomStyle.styleOfNether));
            components.add(Te.s("你的", "普通法球攻击", CustomStyle.styleOfMana,
                    "被替换为", "解构射线", ChatFormatting.RED));
            components.add(Te.s("解构射线", ChatFormatting.RED, "具有以下特征:"));
            components.add(Te.s(" 1.", ChatFormatting.RED, "最远可达24格"));
            components.add(Te.s(" 2.", ChatFormatting.RED, "对沿途的所有敌人每0.5s造成一次伤害"));
            components.add(Te.s(" 3.", ChatFormatting.RED, "伤害被视为",
                    "普通法球攻击", CustomStyle.styleOfMana));
            components.add(Te.s(" 解构射线", ChatFormatting.RED, "每秒消耗",
                    ComponentUtils.AttributeDescription.manaValue("90")));
        } else {
            ComponentUtils.descriptionPassive(components, Te.m("解构射线-EX", CustomStyle.styleOfNether));
            components.add(Te.s("你的", "普通法球攻击", CustomStyle.styleOfMana,
                    "被替换为", "解构射线", ChatFormatting.RED));
            components.add(Te.s("解构射线", ChatFormatting.RED, "具有以下特征:"));
            components.add(Te.s(" 1.", ChatFormatting.RED, "最远可达40格"));
            components.add(Te.s(" 2.", ChatFormatting.RED, "对沿途的所有敌人每0.5s造成一次伤害"));
            components.add(Te.s(" 3.", ChatFormatting.RED, "伤害被视为",
                    "普通法球攻击", CustomStyle.styleOfMana));
        }
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    public static Map<Player, Integer> passiveLastTickMap = new WeakHashMap<>();

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
        if (!level.isClientSide && (tier >= 2 || Mana.getPlayerCurrentManaNum(player) > 45)) {
            passiveLastTickMap.put(player, Tick.get() + 8);
        }
        return super.use(level, player, interactionHand);
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide) return;
        if (passiveLastTickMap.getOrDefault(player, 0) > Tick.get()
                && (tier >= 2 || Mana.getPlayerCurrentManaNum(player) > 45)) {
            if (tier < 2 && Tick.get() % 10 == 0) {
                Mana.addOrCostPlayerMana(player, -45);
            }
            fireRay(player, Compute.getPickLocationIgnoreBlock(player, range(tier)), 1, 10);
        }
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        if (tier == 0) {
            return List.of(
                    new ItemStack(ModItems.NETHER_SKELETON_SOUL.get(), 120),
                    new ItemStack(ModItems.MAGMA_SOUL.get(), 120),
                    new ItemStack(ModItems.FADING_EMBER.get(), 20),
                    new ItemStack(ModItems.GOLD_COIN.get(), 60));
        } else if (tier == 1) {
            return List.of(
                    new ItemStack(ModItems.NETHER_SCEPTRE.get()),
                    new ItemStack(ModItems.COMPLETE_GEM.get(), 8),
                    new ItemStack(ModItems.REPUTATION_MEDAL.get(), 8)
            );
        }
        return List.of(
                new ItemStack(ModItems.COLLEGE_SENIOR_EQUIP_TICKET.get())
        );
    }

}
