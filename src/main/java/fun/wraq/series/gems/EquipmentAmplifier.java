package fun.wraq.series.gems;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fun.wraq.common.util.Utils;
import fun.wraq.common.Compute;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public interface EquipmentAmplifier {
    enum Source { BASE, PASSIVE, PERCENT_PASSIVE, ATTACK_EFFECT }

    default boolean accepts(ItemStack stack) { return true; }

    double rate(Map<Item, Double> attribute, Source source);

    static double apply(ItemStack stack, Map<Item, Double> attribute, Source source, double value) {
        return value + bonus(stack, attribute, source, value, false, null);
    }

    static double passive(net.minecraft.world.entity.player.Player player, double value) {
        if (value <= 0) return value;
        return value * (1 + fun.wraq.process.system.mastery.MasteryBonusCache.stats(player)
                .value(fun.wraq.process.system.mastery.MasteryStat.EQUIP_PASSIVE));
    }

    static double passive(net.minecraft.world.entity.player.Player player, ItemStack stack,
                          Map<Item, Double> attribute, double value) {
        return passive(player, apply(stack, attribute, Source.PASSIVE, value));
    }

    static MutableComponent suffix(ItemStack stack, Map<Item, Double> attribute, Source source,
                                   double value, boolean percent) {
        MutableComponent result = Component.empty();
        bonus(stack, attribute, source, value, percent, result);
        return result;
    }

    // Gem sockets store serialized default stacks. Cache only immutable gem stats, never mutable stacks.
    final class SocketCache {
        record Socket(Item item, MoontainGem.Stats moontain) {}
        private static final Map<String, Socket> ITEMS = new ConcurrentHashMap<>();

        static Socket resolve(String encoded) {
            if (encoded.isEmpty()) return null;
            return ITEMS.computeIfAbsent(encoded, key -> {
                try {
                    ItemStack gem = Compute.getItemFromString(key);
                    return new Socket(gem.getItem(), MoontainGem.read(gem));
                } catch (CommandSyntaxException invalidGem) {
                    return null;
                }
            });
        }
    }

    private static double bonus(ItemStack stack, Map<Item, Double> attribute, Source source,
                                double value, boolean percent, MutableComponent output) {
        if (value <= 0) return 0;
        var data = stack.getTagElement(Utils.MOD_ID);
        if (data == null) return 0;
        double sum = 0;
        for (int i = 1; i <= WraqGem.MAX_SOCKETS; i++) {
            var socket = SocketCache.resolve(data.getString("newGems" + i));
            if (socket == null) continue;
            Item item = socket.item();
            if (!(item instanceof WraqGem gem && item instanceof EquipmentAmplifier amplifier)) continue;
            if (!amplifier.accepts(stack)) continue;
            double extra = value * amplifier.rate(attribute, source);
            if (extra <= 0) continue;
            sum += extra;
            if (output != null) {
                String amount = BigDecimal.valueOf(extra * (percent ? 100 : 1))
                        .setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                output.append(Component.literal(" + " + amount + (percent ? "%" : "")).withStyle(gem.getHoverStyle()));
            }
        }
        return sum;
    }
}
