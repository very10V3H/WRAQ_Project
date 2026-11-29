package fun.wraq.process.system.equipbag;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * AI-Generated, 2026-11-29
 * 八槽装备中新增的 3 个独立装备槽的持久化存储。
 * 服务端：读写玩家 persistentData，并按 UUID 缓存容器实例（服务端缓存与客户端缓存按侧分离）；
 * 客户端：仅返回安全缓存/空容器，不读写 NBT（客户端数据由 UI 同步负责）。
 * 原版四甲与副手仍直接使用玩家库存，不在此处持久化。
 */
public final class EquipBagStorage {

    /** 新增装备槽数量 */
    public static final int SLOT_COUNT = 3;

    /** 玩家持久化数据中的列表键 */
    public static final String DATA_KEY = "EquipBagSlots";

    /** 列表元素中记录槽位下标的键 */
    public static final String SLOT_TAG = "Slot";

    /** 服务端容器缓存（专用服务端 Player 实体，与客户端缓存按侧分离，避免集成服务器同 UUID 串数据） */
    private static final Map<UUID, EquipBagContainer> SERVER_CONTAINERS = new HashMap<>();

    /** 客户端容器缓存（客户端只做展示，不读写持久化数据） */
    private static final Map<UUID, EquipBagContainer> CLIENT_CONTAINERS = new HashMap<>();

    /**
     * 客户端缓存：由界面同步包写入，供客户端读取 3 个新增槽位的展示内容。
     * 客户端不直接读写持久化数据。
     */
    private static final Map<UUID, List<ItemStack>> CLIENT_STACKS = new HashMap<>();

    private EquipBagStorage() {
    }

    public static SimpleContainer createContainer(Player player) {
        return getContainer(player);
    }

    public static EquipBagContainer getContainer(Player player) {
        UUID uuid = player.getUUID();
        boolean clientSide = player.level().isClientSide;
        Map<UUID, EquipBagContainer> containers = clientSide ? CLIENT_CONTAINERS : SERVER_CONTAINERS;
        EquipBagContainer cached = containers.get(uuid);
        if (cached != null && cached.getPlayer() == player) {
            return cached;
        }
        // AI-Generated, 2026-11-29: 玩家实体被重建（重生、跨维度、重新登录）时直接重建容器，
        // 不复用绑定在旧实体上的容器，避免其 setChanged 把数据写回旧玩家实体。
        EquipBagContainer container = new EquipBagContainer(player);
        if (!clientSide) {
            container.loadFromTag(getTag(player));
        } else {
            refreshClientContainer(container, uuid);
        }
        containers.put(uuid, container);
        return container;
    }

    /**
     * 客户端更新 3 个新增槽位的缓存内容（由界面同步包调用，服务端调用无效果）。
     */
    public static void updateClientStacks(Player player, List<ItemStack> stacks) {
        if (!player.level().isClientSide) {
            return;
        }
        List<ItemStack> copy = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            copy.add(i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY);
        }
        CLIENT_STACKS.put(player.getUUID(), copy);
        EquipBagContainer container = CLIENT_CONTAINERS.get(player.getUUID());
        if (container != null && container.getPlayer() == player) {
            refreshClientContainer(container, player.getUUID());
        }
    }

    private static void refreshClientContainer(EquipBagContainer container, UUID uuid) {
        List<ItemStack> cached = CLIENT_STACKS.getOrDefault(uuid, List.of());
        for (int i = 0; i < SLOT_COUNT; i++) {
            container.setItem(i, i < cached.size() ? cached.get(i) : ItemStack.EMPTY);
        }
    }

    /**
     * 获取 3 个新增槽位的物品列表（包含空槽，长度固定为 SLOT_COUNT）。
     */
    public static List<ItemStack> getStacks(Player player) {
        SimpleContainer container = getContainer(player);
        List<ItemStack> stacks = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            stacks.add(container.getItem(i));
        }
        return stacks;
    }

    /**
     * 将容器内容写入玩家持久化数据（客户端调用无效果）。
     */
    public static void save(Player player, Container container) {
        if (player.level().isClientSide) {
            return;
        }
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(SLOT_COUNT, container.getContainerSize()); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag slotTag = new CompoundTag();
            slotTag.putInt(SLOT_TAG, i);
            stack.save(slotTag);
            list.add(slotTag);
        }
        player.getPersistentData().put(DATA_KEY, list);
    }

    /**
     * 清空 3 个新增槽位并同步到玩家持久化数据（客户端调用无效果）。
     */
    public static void clear(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        EquipBagContainer container = getContainer(player);
        for (int i = 0; i < SLOT_COUNT; i++) {
            container.setItem(i, ItemStack.EMPTY);
        }
        save(player, container);
    }

    /**
     * 移除缓存，使下一次访问时重新从持久化数据读取（用于玩家实体重建）。
     */
    public static void invalidate(UUID uuid) {
        SERVER_CONTAINERS.remove(uuid);
        CLIENT_CONTAINERS.remove(uuid);
        CLIENT_STACKS.remove(uuid);
    }

    public static void invalidate(Player player) {
        invalidate(player.getUUID());
    }

    private static ListTag getTag(Player player) {
        return player.getPersistentData().getList(DATA_KEY, Tag.TAG_COMPOUND);
    }
}
