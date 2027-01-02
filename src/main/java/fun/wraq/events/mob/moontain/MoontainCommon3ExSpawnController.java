package fun.wraq.events.mob.moontain;

import fun.wraq.common.attribute.MobAttributes;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.items.ItemAndRate;
import fun.wraq.events.mob.MobSpawn;
import fun.wraq.events.mob.MobSpawnController;
import fun.wraq.render.toolTip.CustomStyle;
import fun.wraq.series.moontain.MoontainItems;
import net.mcreator.borninchaosv.entity.SenorPumpkinEntity;
import net.mcreator.borninchaosv.init.BornInChaosV1ModEntities;
import net.minecraft.network.chat.Style;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class MoontainCommon3ExSpawnController extends MobSpawnController {

    public static String mobName = "望山阁灵E";
    private static MoontainCommon3ExSpawnController instance;

    public static MoontainCommon3ExSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(1973, 232, -891),
                    new Vec3(1971, 231, -882),
                    new Vec3(1983, 231, -890),
                    new Vec3(1986, 231, -881),
                    new Vec3(1979, 231, -869),
                    new Vec3(1994, 231, -881),
                    new Vec3(1994, 231, -870)
            );
            instance = new MoontainCommon3ExSpawnController(spawnPos,
                    (int) MoontainEntities.commonUpPos.x, (int) MoontainEntities.commonUpPos.y, (int) MoontainEntities.commonUpPos.z,
                    (int) MoontainEntities.commonDownPos.x, (int) MoontainEntities.commonDownPos.y, (int) MoontainEntities.commonDownPos.z,
                    world, 90);
        }
        return instance;
    }

    public MoontainCommon3ExSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpY, int boundaryUpZ,
                                            int boundaryDownX, int boundaryDownY, int boundaryDownZ, Level level, int averageLevel) {
        super(Te.s(mobName, CustomStyle.styleOfMoontain), canSpawnPos, boundaryUpX, boundaryUpY, boundaryUpZ,
                boundaryDownX, boundaryDownY, boundaryDownZ, level, averageLevel);
        fixedSpawnLevel = true;
        singleMobPerPoint = true;
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(1155, 105, 145, 0.2, 1, 0.05, 25, 1, 8800, 0.45);
    }

    @Override
    public Mob setMobItem() {
        SenorPumpkinEntity senorPumpkinEntity = new SenorPumpkinEntity(BornInChaosV1ModEntities.SENOR_PUMPKIN.get(), this.level);
        // 设置颜色与名称
        Style style = CustomStyle.styleOfMoontain;
        MobSpawn.setMobCustomName(senorPumpkinEntity, Te.s(mobName, style), averageLevel);
        return senorPumpkinEntity;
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
            add(new ItemAndRate(MoontainItems.FALLING_SOUL.get(), 0.12));
            add(new ItemAndRate(MoontainItems.STONE_FRAGMENT.get(), 0.42));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 0.8));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.033));
            add(ItemAndRate.ofExp(12, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "MoontainCommon3";
    }
}
