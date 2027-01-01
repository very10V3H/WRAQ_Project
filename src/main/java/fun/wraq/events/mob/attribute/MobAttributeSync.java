package fun.wraq.events.mob.attribute;

import fun.wraq.commands.stable.ops.BossAttributeCommand;
import fun.wraq.commands.stable.ops.MobAttributeCommand;
import fun.wraq.networking.ModNetworking;
import fun.wraq.render.gui.illustrate.mobinfo.MobAttributeEditor;
import fun.wraq.render.gui.illustrate.mobinfo.MobInfoGui;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public final class MobAttributeSync {
    public static String key(boolean boss, String id) {
        return (boss ? "boss:" : "mob:") + id;
    }

    private static MobAttributeOverride readValues(FriendlyByteBuf buf) {
        MobAttributeOverride values = MobAttributeOverride.EMPTY;
        for (String field : MobAttributeOverride.FIELDS) {
            if (buf.readBoolean()) values = values.with(field, buf.readDouble());
        }
        return values;
    }

    private static void writeValues(FriendlyByteBuf buf, MobAttributeOverride values) {
        for (String field : MobAttributeOverride.FIELDS) {
            Double value = values.get(field);
            buf.writeBoolean(value != null);
            if (value != null) buf.writeDouble(value);
        }
    }

    public record Request(boolean boss, String id, MobAttributeOverride expected, MobAttributeOverride updated) {
        public static Request query() {
            return new Request(false, "", MobAttributeOverride.EMPTY, MobAttributeOverride.EMPTY);
        }

        public Request(FriendlyByteBuf buf) {
            this(buf.readBoolean(), buf.readUtf(256), readValues(buf), readValues(buf));
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeBoolean(boss);
            buf.writeUtf(id, 256);
            writeValues(buf, expected);
            writeValues(buf, updated);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            boolean admin = player.createCommandSourceStack().hasPermission(2);
            String result = id.isEmpty() ? "" : admin ? apply(player) : "没有修改权限";
            Map<String, MobAttributeOverride> values = new HashMap<>();
            MobSpawnControllerAttributeOverrides.getOverrides().forEach((id, v) -> values.put(key(false, id), v));
            BossAttributeOverrides.getOverrides().forEach((id, v) -> values.put(key(true, id), v));
            ModNetworking.sendToClient(new Snapshot(admin, result, values), player);
        }

        private String apply(ServerPlayer player) {
            if (!(boss ? BossAttributeCommand.isEditable(id) : MobAttributeCommand.isEditable(id))) {
                return "未找到可编辑的属性档案";
            }
            MobAttributeOverride current = boss ? BossAttributeOverrides.get(id)
                    : MobSpawnControllerAttributeOverrides.get(id);
            if (!expected.equals(current == null ? MobAttributeOverride.EMPTY : current)) {
                return "属性已被修改，已重新加载，请核对";
            }
            // Validate the entire edit before changing any field.
            for (String field : MobAttributeOverride.FIELDS) {
                Double value = updated.get(field);
                if (value != null && (!Double.isFinite(value)
                        || MobAttributeOverride.validateValue(field, value) != value)) return "属性数值无效";
            }
            for (String field : MobAttributeOverride.FIELDS) {
                Double value = updated.get(field);
                if (Objects.equals(expected.get(field), value)) continue;
                if (boss) {
                    if (value == null) BossAttributeOverrides.reset(id, field);
                    else BossAttributeOverrides.set(id, field, value);
                } else {
                    if (value == null) MobSpawnControllerAttributeOverrides.reset(id, field);
                    else MobSpawnControllerAttributeOverrides.set(id, field, value);
                }
            }
            player.createCommandSourceStack().sendSuccess(() -> Component.literal("已调整 " + id + "，下次生成生效。"), true);
            return "已保存，下次生成生效";
        }
    }

    public record Snapshot(boolean admin, String message, Map<String, MobAttributeOverride> values) {
        public Snapshot(FriendlyByteBuf buf) {
            this(buf.readBoolean(), buf.readUtf(128), buf.readMap(b -> b.readUtf(270), MobAttributeSync::readValues));
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeBoolean(admin);
            buf.writeUtf(message, 128);
            buf.writeMap(values, (b, id) -> b.writeUtf(id, 270), MobAttributeSync::writeValues);
        }

        public MobAttributeOverride get(boolean boss, String id) {
            return values.getOrDefault(key(boss, id), MobAttributeOverride.EMPTY);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            var screen = Minecraft.getInstance().screen;
            if (screen instanceof MobInfoGui gui) gui.updateAttributes(this);
            if (screen instanceof MobAttributeEditor editor) editor.updateAttributes(this);
        }
    }
}
