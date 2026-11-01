package fun.wraq.items.lotteries;

import fun.wraq.common.Compute;
import fun.wraq.common.fast.Te;
import fun.wraq.process.func.item.InventoryOperation;
import fun.wraq.process.system.xp.MyExpSystem;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Random;

public class ExpItem extends Item {

    private static final double REVELATION_BOOK_EXP = 10;

    private final double rateOrigin;
    private final double rateBound;
    private final boolean fixedExperience;

    public ExpItem(Properties properties, double rateOrigin, double rateBound) {
        this(properties, rateOrigin, rateBound, false);
    }

    public ExpItem(Properties properties, double rateOrigin, double rateBound, boolean fixedExperience) {
        super(properties);
        this.rateOrigin = rateOrigin;
        this.rateBound = rateBound;
        this.fixedExperience = fixedExperience;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level p_41422_, List<Component> components, TooltipFlag flag) {
        if (fixedExperience) {
            components.add(Te.s(" 使用获得 ", "10点经验值", CustomStyle.styleOfFantasy,
                    "，不受经验加成影响"));
            components.add(Te.s(" 潜行 + 右键：一次使用背包内全部启示之书", ChatFormatting.AQUA));
        } else {
            components.add(Te.s(" 使用以获得当前等级下的", String.format("%.0f%%", rateOrigin * 100),
                    " ~ ", String.format("%.0f%%", rateBound * 100), "经验值", CustomStyle.styleOfFantasy,
                    "(达125级后可能与实际值有差异)"));
        }
        super.appendHoverText(itemStack, p_41422_, components, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
        if (!level.isClientSide && interactionHand.equals(InteractionHand.MAIN_HAND)) {
            if (fixedExperience) {
                if (player.isShiftKeyDown()) {
                    int count = InventoryOperation.itemStackCount(player, this);
                    if (count > 0 && InventoryOperation.removeItem(player, this, count)) {
                        MyExpSystem.giveFixedExpToPlayer(player, REVELATION_BOOK_EXP * count);
                    }
                } else {
                    Compute.playerItemUseWithRecord(player);
                    MyExpSystem.giveFixedExpToPlayer(player, REVELATION_BOOK_EXP);
                }
            } else {
                Compute.playerItemUseWithRecord(player);
                Random random = new Random();
                MyExpSystem.givePercentExpToPlayer(player, random.nextDouble(rateOrigin, rateBound),
                        0, player.experienceLevel);
            }
        }
        return super.use(level, player, interactionHand);
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }
}
