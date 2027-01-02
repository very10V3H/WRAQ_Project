package fun.wraq.events.mob.moontain;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.moontain.MoontainItems;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class MoontainChickenSpawnController extends MobSpawnController {

    public static String mobName = "望山翎凤";
    private static MoontainChickenSpawnController instance;

    public static MoontainChickenSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(1958, 150, -804),
                    new Vec3(1973, 150, -797),
                    new Vec3(1990, 152, -801),
                    new Vec3(2004, 154, -792),
                    new Vec3(2020, 160, -795),
                    new Vec3(2028, 163, -799),
                    new Vec3(2022, 166, -812),
                    new Vec3(2032, 169, -817),
                    new Vec3(2043, 172, -817)
            );
            instance = new MoontainChickenSpawnController(spawnPos,
                    2066, 184, -773,
                    1933, 140, -834,
                    world, 90);
        }
        return instance;
    }

    public MoontainChickenSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpY, int boundaryUpZ,
                                          int boundaryDownX, int boundaryDownY, int boundaryDownZ,
                                          Level level, int averageLevel) {
        super(Te.s(mobName, CustomStyle.styleOfMoontain), canSpawnPos,
                boundaryUpX, boundaryUpY, boundaryUpZ,
                boundaryDownX, boundaryDownY, boundaryDownZ, level, averageLevel);
        fixedSpawnLevel = true;
        singleMobPerPoint = true;
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(0, 100, 100, 0.2, 1, 0.05, 25, 1, 8000, 0.1);
    }

    @Override
    public Mob setMobItem() {
        Chicken chicken = new Chicken(EntityType.CHICKEN, this.level);
        // 设置颜色与名称
        Style style = CustomStyle.styleOfMoontain;
        MobSpawn.setMobCustomName(chicken, Te.s(mobName, style), averageLevel);
        // 设置物品
        chicken.setItemSlot(EquipmentSlot.HEAD, Items.EMERALD_BLOCK.getDefaultInstance());
        return chicken;
    }

    @Override
    public void eachMobTick(Mob mob) {
        if (mob.tickCount % 100 == 0) {
            mob.addEffect(new MobEffectInstance(MobEffects.LUCK, 200));
        }
    }

    @Override
    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(MoontainItems.FEATHER.get(), 0.1));
            add(new ItemAndRate(MoontainItems.STONE_FRAGMENT.get(), 0.4));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 1));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.06));
            add(ItemAndRate.ofExp(10, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "MoontainChicken";
    }
}
