package fun.wraq.events.mob.chapter2;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HuskSpawnController extends MobSpawnController {

    public static String mobName = "脆弱的岩灵";
    private static HuskSpawnController instance;

    public static HuskSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(885, 65, -504),
                    new Vec3(862, 65, -531),
                    new Vec3(862, 65, -502),
                    new Vec3(835, 64, -500),
                    new Vec3(844, 63, -519),
                    new Vec3(874, 67, -524),
                    new Vec3(865, 66, -545)
            );
            instance = new HuskSpawnController(spawnPos, world, 1, 35);
        }
        return instance;
    }

    public HuskSpawnController(List<Vec3> canSpawnPos, Level level, int mobPlayerRate, int averageLevel) {
        super(Te.s("脆弱的岩灵", CustomStyle.styleOfHusk), canSpawnPos,16, level, mobPlayerRate, averageLevel,
                List.of(new Boundary(new Vec3(910, 1000, -475), new Vec3(810, -100, -575))));
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(400, 50, 50, 0.2, 1, 0, 0, 15, 4000, 0.3);
    }

    @Override
    public Mob setMobItem() {
        Husk husk = new Husk(EntityType.HUSK, this.level);
        Random random = new Random();
        int xpLevel = Math.max(1, averageLevel + 5 - random.nextInt(11));
        // 设置颜色与名称
        Style style = CustomStyle.styleOfHusk;
        MobSpawn.setMobCustomName(husk, Te.s(mobName, style), xpLevel);
        // 设置物品
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        return husk;
    }

    @Override
    public Element.Unit getElement() {
        return new Element.Unit(Element.stone, 1);
    }

    @Override
    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(ModItems.HUSK_SOUL.get(), 0.1));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 3));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.02));
            add(new ItemAndRate(ModItems.STONE_ELEMENT_PIECE_0.get(), 0.1));
            add(new ItemAndRate(NewRuneItems.HUSK_NEW_RUNE.get(), 0.001));
            add(ItemAndRate.ofExp(4.5, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "Husk";
    }
}
