package fun.wraq.process.system.missions.side;

import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.events.core.InventoryCheck;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.achievement.AchievementManager;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.equipbag.EquipBagStorage;
import fun.wraq.process.system.forge.ForgeEquipUtils;
import fun.wraq.process.system.missions.mainline.MainQuestData;
import fun.wraq.process.system.missions.mainline.MainQuestHelper;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Objective;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Reward;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Stage;
import fun.wraq.process.system.missions.mission2.MissionV2;
import fun.wraq.series.overworld.chapter1.forest.ForestBow;
import fun.wraq.series.overworld.chapter1.plain.LifeSceptre;
import fun.wraq.series.overworld.chapter1.plain.PlainBow;
import fun.wraq.series.overworld.chapter1.plain.PlainSword;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * AI-Generated, 2026-11-01
 * 支线任务运行时状态机。
 * <p>
 * 复用主线任务的 {@link Stage} / {@link Objective} / {@link Kind} 结构，
 * 但使用独立的支线解锁链与进度标记，不参与主线阶段推进。
 */
public final class SideQuestHelper {

    private static final String FORGED_PLAIN_WEAPON_KEY = "SideForgeI_ForgedPlainWeapon";
    private static final String ENHANCED_TO_LEVEL_2_KEY = "SideForgeII_EnhancedToLevel2";
    private static final String FORGED_FORGE_III_KEY = "SideForgeIII_ForgedWeaponType";
    private static final String OPENED_ROULETTE_KEY = "SideElementI_OpenedRoulette";

    private SideQuestHelper() {
    }

    public static String status(Player player, Stage stage) {
        return MissionV2.valueOf(stage.mission()).getPlayerStatus(player);
    }

    public static boolean canAccept(Player player, Stage stage) {
        return switch (stage.id()) {
            case "side_forge_i" ->
                    MainQuestHelper.status(player, MainQuestData.MAIN_05).equals(MissionV2.Status.FINISHED);
            case "side_forge_ii" -> status(player, SideQuestData.FORGE_I).equals(MissionV2.Status.FINISHED);
            case "side_forge_iii" -> status(player, SideQuestData.FORGE_II).equals(MissionV2.Status.FINISHED);
            case "side_element_i" -> player.experienceLevel >= Element.ROULETTE_REQUIRED_LEVEL;
            default -> false;
        };
    }

    /** 解锁所有满足条件、但尚未初始化的支线。 */
    public static void refreshUnlock(Player player) {
        for (Stage stage : SideQuestData.STAGES) {
            if (status(player, stage).isEmpty() && canAccept(player, stage)) {
                MissionV2 mission = MissionV2.valueOf(stage.mission());
                mission.setPlayerStatus(player, MissionV2.Status.NOT_ACCEPTED);
                MissionV2.sendDataToClient(player);
                MissionV2.sendMsgForUnlock(player, mission);
            }
        }
    }

    public static boolean isComplete(Player player, Stage stage) {
        for (Objective objective : stage.objectives()) {
            if (!objectiveDone(player, stage, objective)) {
                return false;
            }
        }
        return true;
    }

    private static boolean objectiveDone(Player player, Stage stage, Objective objective) {
        if (objective instanceof Objective.ForgeWeapon) {
            return switch (stage.id()) {
                case "side_forge_i" -> hasForgedPlainWeapon(player);
                case "side_forge_iii" -> hasForgedIII(player);
                default -> false;
            };
        }
        if (objective instanceof Objective.EnhanceLevel) {
            return hasEnhancedToLevel2(player);
        }
        if (objective instanceof Objective.ElementRoulette) {
            return hasOpenedRoulette(player);
        }
        return true;
    }

    /** 锻造成功时同时检查锻造师 I 与锻造师 III。 */
    public static void recordForge(Player player, Item forgedItem) {
        boolean submit = false;
        if (isPlainWeapon(forgedItem)
                && !MissionV2.Status.FINISHED.equals(status(player, SideQuestData.FORGE_I))) {
            player.getPersistentData().putBoolean(FORGED_PLAIN_WEAPON_KEY, true);
            submit = MissionV2.Status.IN_PROGRESS.equals(status(player, SideQuestData.FORGE_I));
        }
        String type = forgeIIIType(forgedItem);
        if (!type.isEmpty() && !MissionV2.Status.FINISHED.equals(status(player, SideQuestData.FORGE_III))) {
            player.getPersistentData().putString(FORGED_FORGE_III_KEY, type);
            submit |= MissionV2.Status.IN_PROGRESS.equals(status(player, SideQuestData.FORGE_III));
        }
        if (submit) {
            MissionV2.autoSubmit(player);
            refreshUnlock(player);
        }
    }

    private static String forgeIIIType(Item item) {
        if (item == ModItems.FOREST_SWORD_0.get()) return "sword";
        if (item instanceof ForestBow) return "bow";
        if (item == ModItems.LIFE_SCEPTRE_X.get()) return "sceptre";
        return "";
    }

    public static void recordInjected(Player player, Item product) {
        recordForge(player, product);
    }

    public static void recordEnhance(Player player) {
        if (status(player, SideQuestData.FORGE_II).equals(MissionV2.Status.IN_PROGRESS)) {
            player.getPersistentData().putBoolean(ENHANCED_TO_LEVEL_2_KEY, true);
            MissionV2.autoSubmit(player);
            refreshUnlock(player);
        }
    }

    public static void recordRoulette(Player player) {
        String status = status(player, SideQuestData.ELEMENT_I);
        if (status.isEmpty() && canAccept(player, SideQuestData.ELEMENT_I)) {
            MissionV2.SIDE_ELEMENT_I.setPlayerStatus(player, MissionV2.Status.NOT_ACCEPTED);
            MissionV2.sendDataToClient(player);
            status = MissionV2.Status.NOT_ACCEPTED;
        }
        if (status.equals(MissionV2.Status.NOT_ACCEPTED)) {
            MissionV2.SIDE_ELEMENT_I.setPlayerStatus(player, MissionV2.Status.IN_PROGRESS);
            MissionV2.sendDataToClient(player);
            status = MissionV2.Status.IN_PROGRESS;
        }
        if (!status.equals(MissionV2.Status.IN_PROGRESS)) {
            return;
        }
        player.getPersistentData().putBoolean(OPENED_ROULETTE_KEY, true);
        MissionV2.autoSubmit(player);
        AchievementManager.onElementOpened(player);
    }

    public static boolean hasForgedPlainWeapon(Player player) {
        if (player.getPersistentData().getBoolean(FORGED_PLAIN_WEAPON_KEY)) return true;
        // 旧存档在接任务前未记录锻造事件，只认可带实际锻造标记的武器。
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (isPlainWeapon(stack.getItem()) && ForgeEquipUtils.itemContainForgeQuality(stack)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasEnhancedToLevel2(Player player) {
        if (player.getPersistentData().getBoolean(ENHANCED_TO_LEVEL_2_KEY)) return true;
        // 兼容旧存档中漏记的强化。原版背包包含四甲和副手，另检查三个自定义装备槽。
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (isEnhancedEquipment(player, inventory.getItem(i))) return true;
        }
        return EquipBagStorage.getStacks(player).stream().anyMatch(stack -> isEnhancedEquipment(player, stack));
    }

    private static boolean isEnhancedEquipment(Player player, ItemStack stack) {
        return !stack.isEmpty() && (Utils.armorTag.containsKey(stack.getItem())
                || Utils.mainHandTag.containsKey(stack.getItem()))
                && ForgeEquipUtils.getForgeLevel(stack) >= 2 && InventoryCheck.itemOwnerCorrect(player, stack);
    }

    public static boolean hasForgedIII(Player player) {
        return !resolveForgeIIIType(player).isEmpty();
    }

    private static String resolveForgeIIIType(Player player) {
        String recorded = player.getPersistentData().getString(FORGED_FORGE_III_KEY);
        if (!recorded.isEmpty()) return recorded;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!ForgeEquipUtils.itemContainForgeQuality(stack)) continue;
            String type = forgeIIIType(stack.getItem());
            if (!type.isEmpty()) return type;
        }
        return "";
    }

    public static boolean hasOpenedRoulette(Player player) {
        return player.getPersistentData().getBoolean(OPENED_ROULETTE_KEY);
    }

    /** 任务提交时发放奖励并清理该任务的进度标记。 */
    public static void claim(Player player, Stage stage) {
        switch (stage.id()) {
            case "side_forge_i" -> {
                giveRewards(player, stage);
                player.getPersistentData().remove(FORGED_PLAIN_WEAPON_KEY);
            }
            case "side_forge_ii" -> {
                giveRewards(player, stage);
                player.getPersistentData().remove(ENHANCED_TO_LEVEL_2_KEY);
            }
            case "side_forge_iii" -> {
                String type = resolveForgeIIIType(player);
                Item reward = switch (type) {
                    case "sword" -> ModItems.PLAIN_SWORD_0.get();
                    default -> null;
                };
                if (reward != null) {
                    InventoryOperation.giveItemStackWithMSG(player, reward, 1);
                }
                player.getPersistentData().remove(FORGED_FORGE_III_KEY);
            }
            case "side_element_i" -> player.getPersistentData().remove(OPENED_ROULETTE_KEY);
            default -> {
            }
        }
    }

    public static List<Component> rewardDescription(Stage stage) {
        if (stage == SideQuestData.FORGE_III) {
            return List.of(
                    Te.s("森林粉碎者 → ", new ItemStack(ModItems.PLAIN_SWORD_0.get())));
        }
        return ComponentUtils.getItemStackDescriptionList(stage.rewards().stream()
                .map(reward -> reward.stack().get())
                .toList());
    }

    private static void giveRewards(Player player, Stage stage) {
        for (Reward reward : stage.rewards()) {
            InventoryOperation.giveItemStackWithMSG(player, reward.stack().get());
        }
    }

    private static boolean isPlainWeapon(Item item) {
        return item instanceof PlainSword
                || item instanceof PlainBow
                || item.getClass() == LifeSceptre.class;
    }
}
