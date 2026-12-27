package fun.wraq.series.overworld.sakura.Boss2;

import fun.wraq.series.gems.EquipmentAmplifier;
import fun.wraq.series.gems.EquipmentAmplifier.Source;
import fun.wraq.common.Compute;
import fun.wraq.common.equip.WraqOffHandItem;
import fun.wraq.common.fast.Tick;
import fun.wraq.common.impl.display.ForgeItem;
import fun.wraq.common.impl.onkill.OnKillEffectEquip;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.registry.MySound;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.chapter2.SlimeSpawnController;
import fun.wraq.events.mob.chapter3_nether.MagmaSpawnController;
import fun.wraq.process.func.StableAttributesModifier;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.buff.BuffSystem;
import fun.wraq.process.system.ore.PickaxeItems;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.*;

public class GoldenAttackOffhand extends WraqOffHandItem implements OnKillEffectEquip, ForgeItem {

    private final int type;
    public GoldenAttackOffhand(Properties properties, Component component, int type) {
        super(properties, component);
        this.type = type;
        if (type == 0) {
            Utils.defence.put(this, 40d);
            Utils.manaDefence.put(this, 40d);
        } else {
            Utils.critRate.put(this, 0.10);
            Utils.critDamage.put(this, 0.10);
        }

        Utils.expUp.put(this, 0.30);
        if (type == 0) Utils.shieldTag.put(this, 1d);
        Utils.levelRequire.put(this, 150);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfGold;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        Style style = getMainStyle();
        ComponentUtils.descriptionPassive(components, Component.literal("华贵金属").withStyle(style));
        components.add(Component.literal(" 副手").withStyle(ChatFormatting.GOLD).
                append(Component.literal("持有该物品时，").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("主手").withStyle(ChatFormatting.AQUA)).
                append(Component.literal("手持").withStyle(ChatFormatting.WHITE)).
                append(ModItems.GOLD_COIN.get().getDefaultInstance().getDisplayName()).
                append(Component.literal("右键消耗，获得:").withStyle(ChatFormatting.WHITE)));
        if (type == 0) {
            components.add(Component.literal(" 1.").withStyle(style).
                    append(ComponentUtils.AttributeDescription.defence("25%")).append(
                            EquipmentAmplifier.suffix(stack, Utils.percentDefenceEnhance, Source.PASSIVE, 0.25, true)));
            components.add(Component.literal(" 2.").withStyle(style).
                    append(ComponentUtils.AttributeDescription.manaDefence("25%")).append(
                            EquipmentAmplifier.suffix(stack, Utils.percentManaDefenceEnhance, Source.PASSIVE, 0.25, true)));
            components.add(Component.literal(" 3.").withStyle(style).
                    append(ComponentUtils.AttributeDescription.healthRecover("1%")));
        } else {
            components.add(Component.literal(" 1.").withStyle(style).
                    append(ComponentUtils.AttributeDescription.critRate("15%")));
            components.add(Component.literal(" 2.").withStyle(style).
                    append(ComponentUtils.AttributeDescription.critDamage("15%")));
            components.add(Component.literal(" 3.").withStyle(style).
                    append(ComponentUtils.AttributeDescription.defencePenetration("15")));
        }
        components.add(Component.literal(" 持续5min，在持续期间").withStyle(ChatFormatting.WHITE).
                append(Component.literal("击杀").withStyle(ChatFormatting.RED)).
                append(Component.literal("任意怪物，将有").withStyle(ChatFormatting.WHITE)).
                append(Component.literal("4.5%").withStyle(style)).
                append(Component.literal("的概率为你提供1枚").withStyle(ChatFormatting.WHITE)).
                append(ModItems.GOLD_COIN.get().getDefaultInstance().getDisplayName()));
        components.add(Component.literal(" 当副手不再是此物品时，华贵金属的全部效果会即刻失效").withStyle(ChatFormatting.ITALIC).withStyle(ChatFormatting.GRAY));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfSakura();
    }


    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }

    public static Map<String, Integer> passiveLastTimeMap = new HashMap<>();
    public static Map<String, Integer> passiveTypeMap = new HashMap<>();
    public static String percentDefenceTag = "GoldenShieldPassivePercentDefence";
    public static String percentManaDefenceTag = "GoldenShieldPassivePercentManaDefence";
    public static String percentHealthRecoverTag = "GoldenShieldPassivePercentHealthRecover";
    public static String critRateTag = "GoldenKnifePassiveCritRate";
    public static String critDamageTag = "GoldenKnifePassiveCritDamage";
    public static String defencePenetrationTag = "GoldenKnifePassiveDefencePenetration";

    private static void removePassive(Player player) {
        StableAttributesModifier.removeAttributeModifierByTag(player, StableAttributesModifier.playerPercentDefenceModifier, percentDefenceTag);
        StableAttributesModifier.removeAttributeModifierByTag(player, StableAttributesModifier.playerPercentManaDefenceModifier, percentManaDefenceTag);
        StableAttributesModifier.removeAttributeModifierByTag(player, StableAttributesModifier.playerPercentHealthRecoverModifier, percentHealthRecoverTag);
        StableAttributesModifier.removeAttributeModifierByTag(player, StableAttributesModifier.playerCritRateModifier, critRateTag);
        StableAttributesModifier.removeAttributeModifierByTag(player, StableAttributesModifier.playerCritDamageModifier, critDamageTag);
        StableAttributesModifier.removeAttributeModifierByTag(player, StableAttributesModifier.playerDefencePenetration0Modifier, defencePenetrationTag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
        if (!level.isClientSide && interactionHand.equals(InteractionHand.OFF_HAND)) {
            ItemStack targetGoldCoin = player.getMainHandItem();
            int tick = Tick.get();
            if (targetGoldCoin.is(ModItems.GOLD_COIN.get())) {
                targetGoldCoin.shrink(1);
                removePassive(player);
                passiveLastTimeMap.put(player.getName().getString(), tick + 6000);
                passiveTypeMap.put(player.getName().getString(), type);
                if (type == 0) {
                    StableAttributesModifier.addEquipmentModifier(player, player.getOffhandItem(),
                            StableAttributesModifier.playerPercentDefenceModifier, percentDefenceTag, 0.25, tick + 6000);
                    StableAttributesModifier.addEquipmentModifier(player, player.getOffhandItem(),
                            StableAttributesModifier.playerPercentManaDefenceModifier, percentManaDefenceTag, 0.25, tick + 6000);
                    StableAttributesModifier.addAttributeModifier(player, StableAttributesModifier.playerPercentHealthRecoverModifier,
                            new StableAttributesModifier(percentHealthRecoverTag, 0.01, tick + 6000));
                } else {
                    StableAttributesModifier.addAttributeModifier(player, StableAttributesModifier.playerCritRateModifier,
                            new StableAttributesModifier(critRateTag, 0.15, tick + 6000));
                    StableAttributesModifier.addAttributeModifier(player, StableAttributesModifier.playerCritDamageModifier,
                            new StableAttributesModifier(critDamageTag, 0.15, tick + 6000));
                    StableAttributesModifier.addAttributeModifier(player, StableAttributesModifier.playerDefencePenetration0Modifier,
                            new StableAttributesModifier(defencePenetrationTag, 15, tick + 6000));
                }
                BuffSystem.sendEffectLastTime(player, ModItems.GOLD_COIN.get(), 6000);
            }
        }
        return super.use(level, player, interactionHand);
    }


    @Override
    public void onKill(Player player, Mob mob) {
        int tick = Tick.get();
        String name = player.getName().getString();
        if (passiveLastTimeMap.getOrDefault(name, 0) > tick) {
            Random random = new Random();
            boolean isSlime = MobSpawn.getMobOriginName(mob).equals(SlimeSpawnController.mobName) || MobSpawn.getMobOriginName(mob).equals(MagmaSpawnController.mobName);
            if (random.nextDouble() < (isSlime ? 0.015 : 0.045)) {
                ItemStack goldCoin = ModItems.GOLD_COIN.get().getDefaultInstance();
                Compute.sendFormatMSG(player, Component.literal("华贵金属").withStyle(CustomStyle.styleOfGold),
                        Component.literal("额外获得了1枚").withStyle(ChatFormatting.AQUA).
                                append(goldCoin.getDisplayName()));
                InventoryOperation.giveItemStack(player, goldCoin);
                MySound.soundToPlayer(player, SoundEvents.ARMOR_EQUIP_GOLD);
            }
        }
    }

    @Override
    public List<ItemStack> forgeRecipe() {
        return new ArrayList<>() {{
            add(new ItemStack(ModItems.GOLDEN_SHEET.get(), 8));
            add(new ItemStack(ModItems.GOLD_COIN.get(), 128));
            add(new ItemStack(ModItems.COMPLETE_GEM.get(), 4));
            add(new ItemStack(ModItems.REPUTATION_MEDAL.get(), 16));
            add(new ItemStack(PickaxeItems.TINKER_GOLD.get(), 4));
            add(new ItemStack(ModItems.WORLD_SOUL_3.get(), 1));
        }};
    }

    public static void handleTick(Player player) {
        int tick = Tick.get();
        String name = player.getName().getString();
        if (passiveLastTimeMap.getOrDefault(name, 0) <= tick) return;
        ItemStack offhand = player.getOffhandItem();
        int holdingType = offhand.getItem() instanceof GoldenAttackOffhand
                ? ((GoldenAttackOffhand) offhand.getItem()).type : -1;
        if (holdingType != passiveTypeMap.getOrDefault(name, -1)) {
            passiveLastTimeMap.put(name, 0);
            passiveTypeMap.put(name, -1);
            removePassive(player);
            BuffSystem.removeEffectLastTime(player, ModItems.GOLD_COIN.get());
        }
    }
}
