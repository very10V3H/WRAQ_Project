package fun.wraq.events.mob.moontain;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.moontain.MoontainItems;
import net.mcreator.borninchaosv.entity.FelsteedEntity;
import net.mcreator.borninchaosv.init.BornInChaosV1ModEntities;
import net.minecraft.network.chat.Style;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class MoontainCommon2ExSpawnController extends MobSpawnController {

    public static String mobName = "望山魂驹E";
    private static MoontainCommon2ExSpawnController instance;

    public static MoontainCommon2ExSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(1985, 223, -872),
                    new Vec3(1995, 223, -893),
                    new Vec3(1996, 223, -883),
                    new Vec3(1997, 223, -872)
            );
            instance = new MoontainCommon2ExSpawnController(spawnPos,
                    (int) MoontainEntities.commonUpPos.x, (int) MoontainEntities.commonUpPos.y, (int) MoontainEntities.commonUpPos.z,
                    (int) MoontainEntities.commonDownPos.x, (int) MoontainEntities.commonDownPos.y, (int) MoontainEntities.commonDownPos.z,
                    world, 90);
        }
        return instance;
    }

    public MoontainCommon2ExSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpY, int boundaryUpZ,
                                            int boundaryDownX, int boundaryDownY, int boundaryDownZ, Level level, int averageLevel) {
        super(Te.s(mobName, CustomStyle.styleOfMoontain), canSpawnPos, boundaryUpX, boundaryUpY, boundaryUpZ,
                boundaryDownX, boundaryDownY, boundaryDownZ, 8, level, averageLevel);
        fixedSpawnLevel = true;
        singleMobPerPoint = true;
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(990, 130, 110, 0.2, 1, 0.05, 25, 1, 9900, 0.4);
    }

    @Override
    public Mob setMobItem() {
        FelsteedEntity felsteedEntity = new FelsteedEntity(BornInChaosV1ModEntities.FELSTEED.get(), this.level);
        // 设置颜色与名称
        Style style = CustomStyle.styleOfMoontain;
        MobSpawn.setMobCustomName(felsteedEntity, Te.s(mobName, style), averageLevel);
        return felsteedEntity;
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
            add(new ItemAndRate(MoontainItems.LEATHER.get(), 0.12));
            add(new ItemAndRate(MoontainItems.STONE_FRAGMENT.get(), 0.36));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 0.8));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.033));
            add(ItemAndRate.ofExp(12, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "MoontainCommon2";
    }
}
