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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class NetherSkeletonSpawnController extends MobSpawnController {

    public static String mobName = "下界遗骸";
    private static NetherSkeletonSpawnController instance;

    public static NetherSkeletonSpawnController getInstance(Level world) {
        if (instance == null) {
            List<Vec3> spawnPos = List.of(
                    new Vec3(300, 147, -394),
                    new Vec3(310, 146, -377),
                    new Vec3(324, 144, -386),
                    new Vec3(343, 144, -377),
                    new Vec3(335, 143, -363),
                    new Vec3(358, 143, -354),
                    new Vec3(365, 146, -368),
                    new Vec3(374, 146, -355),
                    new Vec3(386, 147, -358)
            );
            instance = new NetherSkeletonSpawnController(spawnPos, 402, -338, 284, -410, world, 40);
        }
        return instance;
    }

    public NetherSkeletonSpawnController(List<Vec3> canSpawnPos, int boundaryUpX, int boundaryUpZ,
                                         int boundaryDownX, int boundaryDownZ, Level level, int averageLevel) {
        super(Te.s("下界遗骸", CustomStyle.styleOfNether), canSpawnPos, boundaryUpX, boundaryUpZ, boundaryDownX, boundaryDownZ, level, averageLevel);
    }

    @Override
    public MobAttributes getMobAttributes() {
        return new MobAttributes(350, 90, 30, 0.2, 1, 0, 18, 1, 1500, 0.3);
    }

    @Override
    public Mob setMobItem() {
        return setMobItem(level);
    }

    @Override
    protected Mob setMobItem(Level targetLevel) {
        Skeleton skeleton = new Skeleton(EntityType.SKELETON, targetLevel);
        Random random = new Random();
        int xpLevel = Math.max(1, averageLevel + 5 - random.nextInt(11));
        // 设置颜色与名称
        Style style = CustomStyle.styleOfNether;
        MobSpawn.setMobCustomName(skeleton, Te.s(mobName, style), xpLevel);
        // 设置物品
        ItemStack[] itemStacks = {new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE),
                new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS)};
        EquipmentSlot[] equipmentSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < itemStacks.length; i++) {
            skeleton.setItemSlot(equipmentSlots[i], itemStacks[i]);
        }
        skeleton.setItemInHand(InteractionHand.MAIN_HAND, Items.BOW.getDefaultInstance());
        return skeleton;
    }

    @Override
    public Element.Unit getElement() {
        return new Element.Unit(Element.fire, 4);
    }

    @Override
    public List<ItemAndRate> getDropList() {
        return new ArrayList<>() {{
            add(new ItemAndRate(ModItems.NETHER_QUARTZ.get(), 0.1));
            add(new ItemAndRate(ModItems.NETHER_SKELETON_SOUL.get(), 0.1));
            add(new ItemAndRate(ModItems.SILVER_COIN.get(), 0.5));
            add(new ItemAndRate(ModItems.GEM_PIECE.get(), 0.025));
            add(ItemAndRate.ofExp(5, averageLevel));
        }};
    }

    @Override
    public String getKillCountDataKey() {
        return "NetherSkeleton";
    }
}
