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

public class ExpItem extends Item {

    private final int experience;
    private final boolean allowBulkUse;

    public ExpItem(Properties properties, int experience, boolean allowBulkUse) {
        super(properties);
        this.experience = experience;
        this.allowBulkUse = allowBulkUse;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, @Nullable Level p_41422_, List<Component> components, TooltipFlag flag) {
        components.add(Te.s(" 使用获得 ", experience + "点经验值", CustomStyle.styleOfFantasy,
                "，不受经验加成影响"));
        if (allowBulkUse) {
            components.add(Te.s(" 潜行 + 右键：一次使用背包内全部启示之书", ChatFormatting.AQUA));
        }
        super.appendHoverText(itemStack, p_41422_, components, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
        if (!level.isClientSide && interactionHand.equals(InteractionHand.MAIN_HAND)) {
            if (allowBulkUse && player.isShiftKeyDown()) {
                int count = InventoryOperation.itemStackCount(player, this);
                if (count > 0 && InventoryOperation.removeItem(player, this, count)) {
                    MyExpSystem.giveFixedExpToPlayer(player, experience * count);
                }
            } else {
                Compute.playerItemUseWithRecord(player);
                MyExpSystem.giveFixedExpToPlayer(player, experience);
            }
        }
        return super.use(level, player, interactionHand);
    }

    @Override
    public boolean isFoil(ItemStack p_41453_) {
        return true;
    }
}
