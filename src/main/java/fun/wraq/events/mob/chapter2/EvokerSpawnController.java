package fun.wraq.events.mob.chapter2;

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

public class EvokerSpawnController extends MobSpawnController {

    public static String mobName = "唤魔者";
    private static EvokerSpawnController instance;

    public static EvokerSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(1414, 70, -218),
                    new Vec3(1443, 67, -188),
                    new Vec3(1496, 68, -163),
                    new Vec3(1529, 69, -177),
                    new Vec3(1560, 67, -195),
                    new Vec3(1584, 66, -218),
                    new Vec3(1597, 70, -248),
                    new Vec3(1587, 69, -285),
                    new Vec3(1552, 69, -306),
                    new Vec3(1514, 72, -313),
                    new Vec3(1473, 69, -318),
                    new Vec3(1433, 69, -309),
                    new Vec3(1580, 66, -269),
                    new Vec3(1579, 65, -242),
                    new Vec3(1580, 66, -209),
                    new Vec3(1567, 65, -221),
                    new Vec3(1546, 63, -211),
                    new Vec3(1542, 68, -186),
                    new Vec3(1523, 67, -190),
                    new Vec3(1507, 69, -180),
                    new Vec3(1489, 67, -178),
                    new Vec3(1489, 69, -157),
                    new Vec3(1484, 72, -143),
                    new Vec3(1493, 74, -125)
            );
            // 边界上界Z由-137扩大至-120：新增生成点z最大为-125，原上界-137会使z=-125处的怪物
            // 被judgeOverBoundary判定越界并拉回随机生成点；留5格余量，其余三个边界不变。
            instance = new EvokerSpawnController(spawnPos, 1649, -120, 1374, -381, world, 1, 25);
        }
        return instance;
    }

    public EvokerSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpZ,
                                 int boundaryDownX, int boundaryDownZ, Level level, int mobPlayerRate, int averageLevel) {
        super(Te.s("唤魔者", CustomStyle.styleOfMana), canSpawnPos, boundaryUpX, boundaryUpZ, boundaryDownX, boundaryDownZ,
                16, level, mobPlayerRate, averageLevel);
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(200, 40, 40, 0, 0, 0.1, 3, 10, 700, 0.3);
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
        return new Element.Unit(Element.lightning, 2);
    }

    @Override
    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(ModItems.EVOKER_SOUL.get(), 0.15));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 0.375));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.02));
            add(new ItemAndRate(ModItems.LIFE_ELEMENT_PIECE_0.get(), 0.2));
            add(ItemAndRate.ofExp(3.5, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "Evoker";
    }
}
