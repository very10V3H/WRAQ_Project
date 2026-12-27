package fun.wraq.events.mob.instance.item;

import fun.wraq.blocks.entity.Decomposable;
import fun.wraq.common.equip.WraqArmor;
import fun.wraq.common.fast.Te;
import fun.wraq.common.registry.ModItems;
import fun.wraq.common.util.ComponentUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.common.Compute;
import fun.wraq.common.attribute.PlayerAttributes;
import fun.wraq.process.func.damage.Damage;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Comparator;
import java.util.WeakHashMap;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber
public class RevenantGoldenHelmet extends WraqArmor implements Decomposable {
    public RevenantGoldenHelmet(ArmorMaterial armorMaterial, Type type, Properties properties) {
        super(armorMaterial, type, properties);
        Utils.manaDefence.put(this, 15d);
        Utils.levelRequire.put(this, 40);
    }

    @Override
    public Style getMainStyle() {
        return CustomStyle.styleOfPower;
    }

    @Override
    public List<Component> getAdditionalComponents(ItemStack stack) {
        List<Component> components = new ArrayList<>();
        ComponentUtils.descriptionPassive(components, Te.s("焰烬碎片", getMainStyle()));
        components.add(Te.s(" 受到伤害时，向12格内最近的敌人发射焰烬碎片，"));
        components.add(Te.s(" 造成", ComponentUtils.getAutoAdaptDamageDescription("90%").copy().withStyle(CustomStyle.styleOfSea), "。冷却时间：1s。"));
        return components;
    }

    @Override
    public Component getSuffix() {
        return ComponentUtils.getSuffixOfNether();
    }

    @Override
    public ItemStack getProduct() {
        return new ItemStack(ModItems.NETHER_IMPRINT.get(), 1);
    }

    private record Shard(Mob target, Vec3 position, int ticks) {}
    private static final WeakHashMap<ServerPlayer, Shard> shards = new WeakHashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0
                && event.getAmount() < player.getHealth()) onDamage(player);
    }

    public static void onDamage(Player entity) {
        if (!(entity instanceof ServerPlayer player) || !player.isAlive() || player.experienceLevel < 40) return;
        var helmet = ModItems.REVENANT_GOLDEN_HELMET.get();
        if (player.getCooldowns().isOnCooldown(helmet)
                || PlayerAttributes.getAllEquipSlotItems(player).stream().noneMatch(stack -> stack.is(helmet))) return;
        Compute.getNearMob(player, 12).stream().filter(Compute::isWraqMob)
                .filter(mob -> !player.isAlliedTo(mob) && player.distanceToSqr(mob) <= 144)
                .min(Comparator.comparingDouble(mob -> player.distanceToSqr(mob)))
                .ifPresent(target -> {
                    player.getCooldowns().addCooldown(helmet, 20);
                    shards.put(player, new Shard(target, player.getEyePosition(), 16));
                });
    }

    @SubscribeEvent
    public static void fly(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Shard shard = shards.remove(player);
        if (shard == null || !player.isAlive() || shard.ticks() <= 0) return;
        Mob target = shard.target();
        if (!target.isAlive() || target.level() != player.level()) return;
        Vec3 delta = target.getBoundingBox().getCenter().subtract(shard.position());
        boolean hit = delta.lengthSqr() <= 2.25;
        Vec3 pos = shard.position().add(hit ? delta : delta.normalize().scale(1.5));
        player.serverLevel().sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 5, 0.07, 0.07, 0.07, 0.01);
        if (hit) {
            player.serverLevel().sendParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 4, 0.1, 0.1, 0.1, 0);
            Damage.causeAutoAdaptionRateDamageToMob(player, target, 0.9, false);
        } else {
            shards.put(player, new Shard(target, pos, shard.ticks() - 1));
        }
    }
}
