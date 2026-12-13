package fun.wraq.events.server;

import fun.wraq.common.fast.Tick;
import fun.wraq.events.core.BowEvent;
import fun.wraq.items.m.Main0;
import fun.wraq.process.func.DelayOperationWithAnimation;
import fun.wraq.process.func.damage.Dot;
import fun.wraq.process.func.damage.SputteringDamage;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.lottery.NewLotteries;
import fun.wraq.process.system.market.MarketInfo;
import fun.wraq.process.system.profession.pet.allay.AllayPet;
import fun.wraq.process.system.skill.skillv2.fist.FistCombat;
import fun.wraq.process.system.stock.StockPriceFetcher;
import fun.wraq.process.system.stock.StockTradingSystem;
import fun.wraq.process.system.worldtext.WorldTextDataManager;
import fun.wraq.render.gui.trade.weekly.WeeklyStore;
import fun.wraq.render.gui.villagerTrade.TradeList;
import fun.wraq.series.instance.series.purple.PurpleIronCommon;
import fun.wraq.series.secret.SecretChest;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber
public class ServerTick {
    @SubscribeEvent
    public static void ServerTickEvent(TickEvent.ServerTickEvent event) throws ParseException {
        LoginInEvent.newMSGSend(event);
        Dot.tick(event);
        if (event.side.isServer() && event.phase == TickEvent.Phase.START) {
            DelayOperationWithAnimation.serverTick(event);
            // AI-Generated, 2026-12-12：拳术状态（灵弹标记/腾空窗口/灵环/缠斗层数）过期清理
            FistCombat.handleServerTick(event.getServer());
            int tickCount = Tick.get();
            if (tickCount % 80 == 0) {
                PurpleIronCommon.handleServerTick();
            }
            if (tickCount % 20 == 1) {
                BowEvent.handleServerTick();
            }
            AllayPet.handleServerTick();
            SputteringDamage.handleServerTick();
            if (tickCount % 100 == 97) {
                Element.handleServerTick();
            }

            if (tickCount % 6000 == 3288) {
                MarketInfo.marketItemInfoWrite(event.getServer().overworld());
                MarketInfo.marketProfitInfoWrite(event.getServer().overworld());
            }

            NewLotteries.setCurrentLotteryLoots(Calendar.getInstance().get(Calendar.DAY_OF_YEAR));
            if (tickCount == 8) {
                TradeList.setTradeContent();
            }

            if (tickCount == 98) {
                WeeklyStore.init();
            }
            if (tickCount % 200 == 98) {
                WeeklyStore.handleServerTick();
                SecretChest.handleServerTick();
            }
            if (tickCount % 20 == 11) StockPriceFetcher.handleServerTick();
            if (tickCount % 100 == 51) {
                for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                    StockTradingSystem.checkAutoLiquidation(player);
                }
            }
            if (tickCount % 20 == 3) {
                WorldTextDataManager.tick(event.getServer());
            }
            Main0.handleServerTick();
        }
    }

    public static <T> void clearMap(Map<Integer, T> map, Level overworld, Level nether, Level end) {
        List<Integer> removeList = new ArrayList<>();
        map.keySet().forEach(id -> {
            boolean flag = true;
            if (overworld.getEntity(id) != null && overworld.getEntity(id).isAlive()) flag = false;
            if (nether.getEntity(id) != null && nether.getEntity(id).isAlive()) flag = false;
            if (end.getEntity(id) != null && end.getEntity(id).isAlive()) flag = false;
            if (flag) removeList.add(id);
        });
        removeList.forEach(map::remove);
    }
}
