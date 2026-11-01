package fun.wraq.process.system.missions.side;

import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Dialogue;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Objective;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Reward;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Stage;
import fun.wraq.process.system.missions.mainline.MainQuestStage.Kind;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * AI-Generated, 2026-11-01
 * 支线任务数据层。
 * <p>
 * 与主线任务共用 {@link Stage} / {@link Objective} / {@link Kind} 结构；
 * 运行时状态与推进逻辑见 {@link SideQuestHelper}。
 */
public final class SideQuestData {

    private static final Dialogue NO_DIALOGUE = new Dialogue(
            List.of(), List.of(), "", "", "", "");

    public static final Stage FORGE_I = new Stage(
            "side_forge_i", "SIDE_FORGE_I", "", null, Kind.AUTO,
            Te.s("锻造师I", CustomStyle.styleOfPlain),
            Te.s("锻造任意平原武器"),
            Te.s("锻造师"),
            Te.s("需完成 平原清剿"),
            List.of(new Objective.ForgeWeapon("锻造任意平原武器")),
            List.of(
                    new Reward(() -> new ItemStack(ModItems.DIAMOND_HAMMER.get(), 5)),
                    new Reward(() -> new ItemStack(ModItems.FORGING_STONE_0.get(), 16))),
            null, null, NO_DIALOGUE);

    public static final Stage FORGE_II = new Stage(
            "side_forge_ii", "SIDE_FORGE_II", "", null, Kind.AUTO,
            Te.s("锻造师II", CustomStyle.styleOfPlain),
            Te.s("将任意装备强化至2级"),
            Te.s("锻造师"),
            Te.s("需完成 锻造师I"),
            List.of(new Objective.EnhanceLevel(2)),
            List.of(new Reward(() -> new ItemStack(ModItems.FOREST_RUNE.get(), 2))),
            null, null, NO_DIALOGUE);

    public static final Stage FORGE_III = new Stage(
            "side_forge_iii", "SIDE_FORGE_III", "", null, Kind.AUTO,
            Te.s("锻造师III", CustomStyle.styleOfPlain),
            Te.s("锻造森林粉碎者、森林长弓或生机权杖-X"),
            Te.s("锻造师"),
            Te.s("需完成 锻造师II"),
            List.of(new Objective.ForgeWeapon("锻造森林粉碎者、森林长弓或生机权杖-X")),
            List.of(),
            null, null, NO_DIALOGUE);

    public static final Stage ELEMENT_I = new Stage(
            "side_element_i", "SIDE_ELEMENT_I", "", null, Kind.AUTO,
            Te.s("元素学I", CustomStyle.styleOfWorld),
            Te.s("按左ALT打开元素轮盘"),
            Te.s("元素学"),
            Te.s("等级达到135级"),
            List.of(new Objective.ElementRoulette()),
            List.of(),
            null, null, NO_DIALOGUE);

    /** 所有支线阶段，按解锁链路排列。 */
    public static final List<Stage> STAGES = List.of(FORGE_I, FORGE_II, FORGE_III, ELEMENT_I);

    private SideQuestData() {
    }
}
