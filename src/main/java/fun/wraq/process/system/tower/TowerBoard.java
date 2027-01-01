package fun.wraq.process.system.tower;

import fun.wraq.common.fast.Tick;
import fun.wraq.networking.ModNetworking;
import fun.wraq.process.system.tower.TowerRecords.Result;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public record TowerBoard(List<Floor> floors) {
    public record Floor(int stars, int best, int weekly, List<Result> top, List<Result> weekTop,
                        String challenger, int elapsed, boolean ownRun) {
        boolean busy() { return !challenger.isEmpty(); }
    }

    public static String time(int ticks) {
        if (ticks < 0) return "--:--.--";
        return String.format(Locale.ROOT, "%02d:%02d.%02d", ticks / 1200, ticks / 20 % 60, ticks % 20 * 5);
    }

    public record Request() {
        public Request(FriendlyByteBuf buf) { this(); }
        public void write(FriendlyByteBuf buf) {}

        public void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer viewer = context.get().getSender();
            if (viewer != null) send(viewer);
        }
    }

    static void send(ServerPlayer viewer) {
        TowerRecords records = TowerRecords.get(viewer);
        List<Floor> floors = new ArrayList<>();
        for (int i = 0; i < Tower.instanceList.size(); i++) {
            Tower tower = Tower.instanceList.get(i);
            var player = tower.getCurrentPlayer();
            floors.add(new Floor(Tower.getPlayerStatus(viewer, i),
                    records.personal(viewer.getUUID(), i, false), records.personal(viewer.getUUID(), i, true),
                    records.top(i, false), records.top(i, true),
                    player == null ? "" : player.getGameProfile().getName(),
                    player == null ? 0 : Tick.get() - tower.getStartTime(), player == viewer));
        }
        ModNetworking.sendToClient(new TowerBoard(floors), viewer);
    }

    public TowerBoard(FriendlyByteBuf buf) {
        this(buf.readList(b -> new Floor(b.readVarInt(), b.readVarInt(), b.readVarInt(),
                b.readList(TowerBoard::readResult), b.readList(TowerBoard::readResult),
                b.readUtf(64), b.readInt(), b.readBoolean())));
    }

    private static Result readResult(FriendlyByteBuf buf) {
        return new Result(buf.readUUID(), buf.readUtf(64), buf.readVarInt());
    }

    private static void writeResult(FriendlyByteBuf buf, Result result) {
        buf.writeUUID(result.id());
        buf.writeUtf(result.name(), 64);
        buf.writeVarInt(result.ticks());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeCollection(floors, (b, floor) -> {
            b.writeVarInt(floor.stars());
            b.writeVarInt(floor.best());
            b.writeVarInt(floor.weekly());
            b.writeCollection(floor.top(), TowerBoard::writeResult);
            b.writeCollection(floor.weekTop(), TowerBoard::writeResult);
            b.writeUtf(floor.challenger(), 64);
            b.writeInt(floor.elapsed());
            b.writeBoolean(floor.ownRun());
        });
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        if (Minecraft.getInstance().screen instanceof TowerScreen screen) screen.receive(this);
    }
}
