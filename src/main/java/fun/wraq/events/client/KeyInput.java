package fun.wraq.events.client;

import fun.wraq.common.Compute;
import fun.wraq.common.registry.KeyBoradInput;
import fun.wraq.common.util.ClientUtils;
import fun.wraq.common.util.Utils;
import fun.wraq.networking.ModNetworking;
import fun.wraq.networking.misc.AnimationPackets.RollingRequestC2SPacket;
import fun.wraq.process.func.RollDirection;
import fun.wraq.networking.misc.TeamPackets.TeamScreenOpenRequestC2SPacket;
import fun.wraq.networking.misc.USE.UseC2SPacket;
import fun.wraq.networking.unSorted.PlayerClickSpaceC2SPacket;
import fun.wraq.process.func.guide.Guide;
import fun.wraq.process.func.guide.networking.GuideFinishC2SPacket;
import fun.wraq.process.system.element.Element;
import fun.wraq.process.system.element.networking.CurrentSeasonC2SPacket;
import fun.wraq.process.system.achievement.AchievementScreen;
import fun.wraq.process.system.element.piece.ElementPieceGui;
import fun.wraq.process.system.element.render.ElementRoulette;
import fun.wraq.render.hud.main.EquipActiveWheel;
import fun.wraq.process.system.forge.ForgeScreen;
import fun.wraq.process.system.missions.MissionScreen;
import fun.wraq.process.system.missions.netWorking.MissionScreenOpenC2SPacket;
import fun.wraq.process.system.skill.skillv2.SkillV2;
import fun.wraq.process.system.skill.skillv2.SkillV2Screen;
import fun.wraq.process.system.skill.skillv2.network.SkillV2PlayerTryToReleaseSkillC2SPacket;
import fun.wraq.process.system.smelt.SmeltRecipeScreen;
import fun.wraq.process.system.tower.TowerScreen;
import fun.wraq.process.system.stock.StockScreen;
import fun.wraq.process.system.vp.VpStoreScreen;
import fun.wraq.render.gui.equipbag.OpenEquipBagC2SPacket;
import fun.wraq.render.gui.illustrate.Illustrate;
import fun.wraq.render.gui.html.HtmlPrototypeScreen;
import fun.wraq.render.gui.html.HtmlScreen;
import fun.wraq.render.gui.market.MarketScreen;
import fun.wraq.render.gui.market.SmartPhone;
import fun.wraq.render.gui.mission.OldMissionScreen;
import fun.wraq.render.gui.mission.ReputationStore;
import fun.wraq.render.gui.skills.IdCardActions;
import fun.wraq.render.gui.skills.IdCardGui;
import fun.wraq.render.gui.skills.MasteryScreen;
import fun.wraq.render.gui.team.*;
import fun.wraq.render.gui.trade.single.SingleItemChangeScreen;
import fun.wraq.render.gui.villagerTrade.TradeScreen;
import fun.wraq.series.overworld.cold.sc4.BlizzardBoots;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

public class KeyInput {
    @Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT)
    public static class ClientForgeEvents {

        /**
         * AI-Generated, 2026-10-25
         * 登录完成时清掉进入世界前遗留的按键点击队列。
         * 否则玩家在加载界面/上一次会话中按过 N，进入世界后的第一次按键事件
         * 会通过 consumeClick 打开 SkillV2Screen（表现为刚进游戏时闪出技能界面）。
         */
        @SubscribeEvent
        public static void onClientLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
            while (KeyBoradInput.SKILL_SCREEN.consumeClick()) {
                // discard stale queued click
            }
            while (KeyBoradInput.MASTERY_SCREEN.consumeClick()) {
                // discard stale queued click
            }
            SkillV2.screenRefreshFlag = false;
        }

        @SubscribeEvent
        public static void onRollingInput(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !KeyBoradInput.Rolling.consumeClick()) {
                return;
            }
            while (KeyBoradInput.Rolling.consumeClick()) {
                // 同一 tick 只发送一次，兼容键盘和鼠标绑定。
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.isAlive() && mc.screen == null && !mc.isPaused()) {
                ModNetworking.sendToServer(new RollingRequestC2SPacket(movementDirection(mc), mc.player.getYRot()));
            }
        }

        private static RollDirection movementDirection(Minecraft mc) {
            return RollDirection.fromKeys(mc.options.keyUp.isDown(), mc.options.keyDown.isDown(),
                    mc.options.keyLeft.isDown(), mc.options.keyRight.isDown());
        }

        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null) return;
            boolean openElements = EquipActiveWheel.handleKey(event);
            if (isModScreen(mc) && event.getKey() == 69 && event.getAction() == 1) {
                int inventoryOrigin = IdCardActions.consumeInventoryOrigin();
                if (inventoryOrigin == 1) {
                    mc.setScreen(null);
                    ModNetworking.sendToServer(new OpenEquipBagC2SPacket());
                } else if (inventoryOrigin == 2) {
                    mc.setScreen(new CreativeModeInventoryScreen(player, player.level().enabledFeatures(), false));
                } else {
                    mc.popGuiLayer();
                }
            }
            if (KeyBoradInput.SKILL_SCREEN.consumeClick()) {
                // 刚进世界的前 1s 内忽略遗留点击/误触，避免技能界面自动弹出。
                if (player.tickCount > 20 && mc.screen == null) {
                    Minecraft.getInstance().setScreen(new SkillV2Screen(SkillV2.clientProfessionType));
                }
            }
            if (KeyBoradInput.MASTERY_SCREEN.consumeClick()) {
                if (player.tickCount > 20 && mc.screen == null) {
                    MasteryScreen.tryOpen(null);
                }
            }
            if (KeyBoradInput.NEW_SKILL_1.consumeClick()) {
                if (ClientUtils.IsAdjustingPower) {
                    if (ClientUtils.PowerQueue.size() >= 4) {
                        ClientUtils.PowerQueue.poll();
                        ClientUtils.PowerQueue.add(1);
                    } else ClientUtils.PowerQueue.add(1);
                } else {
                    fun.wraq.render.entity.IaijutsuClient.press();
                    SkillV2.clientLastReleaseTick = ClientUtils.serverTick;
                }
            }
            if (KeyBoradInput.NEW_SKILL_2.consumeClick()) {
                if (ClientUtils.IsAdjustingPower) {
                    if (ClientUtils.PowerQueue.size() >= 4) {
                        ClientUtils.PowerQueue.poll();
                        ClientUtils.PowerQueue.add(2);
                    } else ClientUtils.PowerQueue.add(2);
                } else {
                    ModNetworking.sendToServer(new SkillV2PlayerTryToReleaseSkillC2SPacket(2));
                    SkillV2.clientLastReleaseTick = ClientUtils.serverTick;
                }
            }
            if (KeyBoradInput.NEW_SKILL_3.consumeClick()) {
                if (ClientUtils.IsAdjustingPower) {
                    if (ClientUtils.PowerQueue.size() >= 4) {
                        ClientUtils.PowerQueue.poll();
                        ClientUtils.PowerQueue.add(3);
                    } else ClientUtils.PowerQueue.add(3);
                } else {
                    float movementYaw = player.getYRot() + movementDirection(mc).yawOffset;
                    ModNetworking.sendToServer(new SkillV2PlayerTryToReleaseSkillC2SPacket(3, movementYaw));
                    SkillV2.clientLastReleaseTick = ClientUtils.serverTick;
                }
            }
            if (KeyBoradInput.NEW_SKILL_4.consumeClick()) {
                if (ClientUtils.IsAdjustingPower) {
                    if (ClientUtils.PowerQueue.size() >= 4) {
                        ClientUtils.PowerQueue.poll();
                        ClientUtils.PowerQueue.add(4);
                    } else ClientUtils.PowerQueue.add(4);
                } else {
                    ModNetworking.sendToServer(new SkillV2PlayerTryToReleaseSkillC2SPacket(4));
                    SkillV2.clientLastReleaseTick = ClientUtils.serverTick;
                }
            }
            if (KeyBoradInput.USE5.consumeClick()) {
                ModNetworking.sendToServer(new UseC2SPacket(7));
            }
            if (KeyBoradInput.USE6.consumeClick()) {
                ModNetworking.sendToServer(new UseC2SPacket(8));
            }
            if (KeyBoradInput.Mission.consumeClick()) {
                ModNetworking.sendToServer(new MissionScreenOpenC2SPacket(2));
            }

            if (KeyBoradInput.NavigateSet.consumeClick()) {
                if (ClientUtils.Mission) {
                    if (ClientUtils.NavigateIndex == -1) {
                        ClientUtils.NavigateIndex = ClientUtils.ListIndex;
                        player.sendSystemMessage(Component.literal("[系统]").withStyle(ChatFormatting.GRAY).
                                append(Component.literal("已启用目的地准星定点，请尝试移动准星直到无法看见红色粒子，位置即为目的地方向。[默认左Alt开启或关闭]").withStyle(ChatFormatting.WHITE)));
                    } else {
                        ClientUtils.NavigateIndex = -1;
                        player.sendSystemMessage(Component.literal("[系统]").withStyle(ChatFormatting.GRAY).
                                append(Component.literal("已关闭目的地准星定点。[默认左Alt开启或关闭]").withStyle(ChatFormatting.WHITE)));

                    }
                } else {
                    player.sendSystemMessage(Component.literal("[系统]").withStyle(ChatFormatting.GRAY).
                            append(Component.literal("似乎没有任务坐标用于准星定点。").withStyle(ChatFormatting.WHITE)));

                }
            }

            if (openElements) {
                if (player.experienceLevel < Element.ROULETTE_REQUIRED_LEVEL) {
                    player.sendSystemMessage(Component.literal("[元素]").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal("需要达到 135 级才能打开元素轮盘。")
                                    .withStyle(ChatFormatting.RED)));
                } else {
                    ModNetworking.sendToServer(new CurrentSeasonC2SPacket());
                    Minecraft.getInstance().setScreen(new ElementRoulette());
                    ModNetworking.sendToServer(new GuideFinishC2SPacket(Guide.StageV2.ELEMENT_ROULETTE));
                }
            }

            if (KeyBoradInput.SPACE.consumeClick()) {
                // 适用于低重力环境跳跃
                if (Compute.inLowGravityEnvironment(player)) {
                    ModNetworking.sendToServer(new PlayerClickSpaceC2SPacket());
                }
                BlizzardBoots.onPressJump(player);
            }

            if (KeyBoradInput.TEAM.consumeClick()) {
                ModNetworking.sendToServer(new TeamScreenOpenRequestC2SPacket());
            }

            if (KeyBoradInput.HTML_PROTOTYPE.consumeClick()) {
                if (mc.screen == null) {
                    if (ModList.get().isLoaded("mcef")) {
                        HtmlPrototypeScreen.open(mc);
                    } else {
                        player.sendSystemMessage(Component.literal("[系统]").withStyle(ChatFormatting.GRAY)
                                .append(Component.literal("需要安装 MCEF 2.1.6-1.20.1 才能打开 HTML 界面")
                                        .withStyle(ChatFormatting.WHITE)));
                    }
                }
            }
        }
    }

    private static boolean isModScreen(Minecraft mc) {
        Screen screen = mc.screen;
        return screen instanceof Illustrate
                || screen instanceof AchievementScreen || screen instanceof MasteryScreen
                || screen instanceof HtmlScreen
                || screen instanceof MarketScreen || screen instanceof StockScreen
                || screen instanceof SmartPhone || screen instanceof OldMissionScreen
                || screen instanceof ReputationStore || screen instanceof IdCardGui
                || screen instanceof InstanceScreen
                || screen instanceof PlayerRequestScreen || screen instanceof PlayerSearchScreen
                || screen instanceof TeamInfoScreen || screen instanceof TeamInviteScreen
                || screen instanceof TeamManageScreen || screen instanceof TeamSearchScreen
                || screen instanceof TradeScreen || screen instanceof MissionScreen
                || screen instanceof ForgeScreen || screen instanceof TowerScreen
                || screen instanceof ElementRoulette || screen instanceof VpStoreScreen
                || screen instanceof SmeltRecipeScreen
                || screen instanceof SingleItemChangeScreen || screen instanceof SkillV2Screen
                || screen instanceof ElementPieceGui;
    }

    @Mod.EventBusSubscriber(modid = Utils.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void KeyBinding(RegisterKeyMappingsEvent event) {
            event.register(KeyBoradInput.SKILL_SCREEN);
            event.register(KeyBoradInput.MASTERY_SCREEN);
            event.register(KeyBoradInput.NEW_SKILL_1);
            event.register(KeyBoradInput.NEW_SKILL_2);
            event.register(KeyBoradInput.NEW_SKILL_3);
            event.register(KeyBoradInput.NEW_SKILL_4);
            event.register(KeyBoradInput.USE5);
            event.register(KeyBoradInput.USE6);
            event.register(KeyBoradInput.Rolling);
            event.register(KeyBoradInput.Mission);
            event.register(KeyBoradInput.NavigateSet);
            event.register(KeyBoradInput.ElementRoulette);
            event.register(KeyBoradInput.EquipActive);
            event.register(KeyBoradInput.TEAM);
            event.register(KeyBoradInput.HTML_PROTOTYPE);
        }
    }
}
