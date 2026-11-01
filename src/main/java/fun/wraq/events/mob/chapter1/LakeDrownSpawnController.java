package fun.wraq.events.mob.chapter1;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.newrunes.NewRuneItems;
import net.minecraft.network.chat.Style;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LakeDrownSpawnController extends MobSpawnController {

    public static String mobName = "澈源溺尸";
    private static LakeDrownSpawnController instance;

    public static LakeDrownSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(850, 64, -548),
                    new Vec3(840, 64, -533),
                    new Vec3(828, 64, -526),
                    new Vec3(824, 64, -512),
                    new Vec3(823, 64, -498),
                    new Vec3(822, 64, -483),
                    new Vec3(823, 64, -467)
            );
            instance = new LakeDrownSpawnController(spawnPos, 880, -440, 800, -570, world, 35);
        }
        return instance;
    }

    public LakeDrownSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpZ,
                                    int boundaryDownX, int boundaryDownZ,
                                    Level level, int averageLevel) {
        super(Te.s(mobName, CustomStyle.styleOfWater), canSpawnPos, boundaryUpX, boundaryUpZ, boundaryDownX, boundaryDownZ, level, averageLevel);
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(400, 50, 50, 0.2, 1, 0, 0, 15, 4000, 0.3);
    }

    @Override
    public Mob setMobItem() {
        Drowned drowned = new Drowned(EntityType.DROWNED, this.level);
        Random random = new Random();
        int xpLevel = Math.max(1, averageLevel + 5 - random.nextInt(11));
        Style style = CustomStyle.styleOfWater;
        MobSpawn.setMobCustomName(drowned, Te.s(mobName, style), xpLevel);
        // 设置物品
        MobSpawn.setStainArmorOnMob(drowned, style);
        drowned.setItemInHand(InteractionHand.MAIN_HAND, Items.TRIDENT.getDefaultInstance());
        return drowned;
    }

    @Override
    public Element.Unit getElement() {
        return new Element.Unit(Element.water, 1);
    }

    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(ModItems.LAKE_SOUL.get(), 0.1));
            add(new ItemAndRate(ModItems.COPPER_COIN.get(), 3));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.01));
            add(new ItemAndRate(ModItems.WATER_ELEMENT_PIECE_0.get(), 0.1));
            add(new ItemAndRate(NewRuneItems.LAKE_NEW_RUNE.get(), 0.001));
            add(ItemAndRate.ofExp(4.5, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "LakeDrown";
    }
}
