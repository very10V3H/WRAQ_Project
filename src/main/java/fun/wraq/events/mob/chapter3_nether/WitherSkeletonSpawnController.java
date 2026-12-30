package fun.wraq.events.mob.chapter3_nether;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class WitherSkeletonSpawnController extends MobSpawnController {

    public static String mobName = "凋零骷髅";
    private static WitherSkeletonSpawnController instance;

    public static WitherSkeletonSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(347, 146, -468),
                    new Vec3(334, 148, -455),
                    new Vec3(341, 147, -441),
                    new Vec3(353, 146, -439),
                    new Vec3(343, 144, -427),
                    new Vec3(360, 143, -409),
                    new Vec3(363, 147, -422),
                    new Vec3(379, 146, -419),
                    new Vec3(382, 147, -406)
            );
            instance = new WitherSkeletonSpawnController(spawnPos, 398, -390, 318, -484, world, 40);
        }
        return instance;
    }

    public WitherSkeletonSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpZ,
                                         int boundaryDownX, int boundaryDownZ, Level level, int averageLevel) {
        super(Te.s("凋零骷髅", CustomStyle.styleOfWither), canSpawnPos, boundaryUpX, boundaryUpZ, boundaryDownX, boundaryDownZ, level, averageLevel);
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(350, 30, 90, 0.2, 1, 0, 18, 1, 1500, 0.35);
    }

    @Override
    public Mob setMobItem() {
        return setMobItem(level);
    }

    @Override
    protected Mob setMobItem(Level targetLevel) {
        WitherSkeleton witherSkeleton = new WitherSkeleton(EntityType.WITHER_SKELETON, targetLevel);
        Random random = new Random();
        int xpLevel = Math.max(1, averageLevel + 5 - random.nextInt(11));
        // 设置颜色与名称
        Style style = CustomStyle.styleOfWither;
        MobSpawn.setMobCustomName(witherSkeleton, Te.s(mobName, style), xpLevel);
        // 设置物品
        witherSkeleton.setItemInHand(InteractionHand.MAIN_HAND, Items.STONE_SWORD.getDefaultInstance());
        return witherSkeleton;
    }

    @Override
    public Element.Unit getElement() {
        return new Element.Unit(Element.fire, 4);
    }

    @Override
    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(ModItems.NETHER_QUARTZ.get(), 0.1));
            add(new ItemAndRate(ModItems.WITHER_SKELETON_SOUL.get(), 0.1));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 0.5));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.025));
            add(ItemAndRate.ofExp(5, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "WitherSkeleton";
    }
}
