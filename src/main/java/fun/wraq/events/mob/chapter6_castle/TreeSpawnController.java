package fun.wraq.events.mob.chapter6_castle;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.process.system.element.Element;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TreeSpawnController extends MobSpawnController {

    public static String mobName = "古树魔能研究者";
    private static TreeSpawnController instance;

    public static TreeSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(2385, 154, -1452),
                    new Vec3(2396, 154, -1446),
                    new Vec3(2397, 154, -1431),
                    new Vec3(2388, 155, -1420),
                    new Vec3(2378, 155, -1415),
                    new Vec3(2370, 155, -1423),
                    new Vec3(2360, 155, -1433),
                    new Vec3(2362, 154, -1446),
                    new Vec3(2373, 154, -1453)
            );
            instance = new TreeSpawnController(spawnPos, 2413, -1409, 2351, -1474, world, 80);
        }
        return instance;
    }

    public TreeSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpZ,
                               int boundaryDownX, int boundaryDownZ, Level level, int averageLevel) {
        super(Te.s("古树魔能研究者", CustomStyle.styleOfMana), canSpawnPos, boundaryUpX, boundaryUpZ,
                boundaryDownX, boundaryDownZ, level, averageLevel);
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(800, 60, 120, 0.2, 1, 0, 20, 1, 6000, 0.35);
    }

    @Override
    public Mob setMobItem() {
        Evoker evoker = new Evoker(EntityType.EVOKER, this.level);
        Random random = new Random();
        int xpLevel = Math.max(1, averageLevel + 5 - random.nextInt(11));
        // 设置颜色与名称
        Style style = CustomStyle.styleOfMana;
        MobSpawn.setMobCustomName(evoker, Te.s(mobName, style), xpLevel);
        return evoker;
    }

    @Override
    public Element.Unit getElement() {
        return new Element.Unit(Element.life, 4);
    }

    @Override
    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(ModItems.TREE_SOUL.get(), 0.1));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 0.7));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.03));
            add(ItemAndRate.ofExp(9, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "Tree";
    }
}
