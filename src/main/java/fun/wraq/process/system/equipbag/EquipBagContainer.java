package fun.wraq.process.system.equipbag;

import fun.wraq.process.func.damage.Damage;
import fun.wraq.process.system.forge.networking.ForgeBagS2CPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * AI-Generated, 2026-11-29
 * 八槽装备中新增的 3 个独立装备槽的容器实现。
 * 服务端：容器绑定玩家，物品发生变化时立即写入玩家的持久化数据；
 * 客户端：仅作为安全的空容器缓存回退，不参与持久化。
 * 说明：SimpleContainer#setItem 内部会调用 setChanged()，因此只需覆写 setChanged 即可完成保存。
 */
public class EquipBagContainer extends SimpleContainer {

    private Player player;
    /** 读取持久化数据期间为 true，避免读取过程反向触发保存 */
    private boolean loading;
    /** 保存期间为 true，避免重入 */
    private boolean saving;

    public EquipBagContainer(Player player) {
        super(EquipBagStorage.SLOT_COUNT);
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!loading && player != null && !player.level().isClientSide) {
            saveToPlayer();
        }
    }

    private void saveToPlayer() {
        if (saving) {
            return;
        }
        saving = true;
        try {
            EquipBagStorage.save(player, this);
            if (player instanceof ServerPlayer server && Damage.playerIsInBattle(server)) {
                ForgeBagS2CPacket.send(server, false);
            }
        } finally {
            saving = false;
        }
    }

    /**
     * 从玩家持久化数据读取 3 个槽位，读取期间不会触发保存。
     */
    public void loadFromTag(ListTag tag) {
        loading = true;
        try {
            for (int i = 0; i < getContainerSize(); i++) {
                super.setItem(i, ItemStack.EMPTY);
            }
            for (int i = 0; i < tag.size(); i++) {
                CompoundTag slotTag = tag.getCompound(i);
                int slot = slotTag.getInt(EquipBagStorage.SLOT_TAG);
                if (slot >= 0 && slot < getContainerSize()) {
                    super.setItem(slot, ItemStack.of(slotTag));
                }
            }
        } finally {
            loading = false;
        }
    }
}
