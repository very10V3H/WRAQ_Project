package fun.wraq.render.hud.main;

import fun.wraq.process.system.teamInstance.instances.blackCastle.CastleLordStatus;
import fun.wraq.render.toolTip.CustomStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public final class CastleLordHud {
    @SubscribeEvent
    public static void render(CustomizeGuiOverlayEvent.BossEventProgress event) {
        CastleLordStatus status = CastleLordStatus.forBar(event.getBossEvent().getId());
        Minecraft mc = Minecraft.getInstance();
        if (status == null || mc.level == null) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = event.getX(), y = event.getY() + 8;
        float remaining = status.castEnd() - mc.level.getGameTime() - event.getPartialTick();
        if (remaining > 0) {
            float progress = Mth.clamp(1 - remaining / CastleLordStatus.channelTicks(status.phase()), 0, 1);
            String name = switch (status.phase()) {
                case 1 -> "崩碎";
                case 2 -> "蓄力箭";
                default -> "踏前斩";
            };
            g.fill(x, y, x + 182, y + 12, 0xdd151428);
            g.fill(x + 1, y + 1, x + 1 + Math.round(180 * progress), y + 11,
                    0xff000000 | CustomStyle.styleOfCastle.getColor().getValue());
            g.drawCenteredString(mc.font, String.format(Locale.ROOT, "%s  %.1fs", name,
                    Math.ceil(remaining / 2) / 10), x + 91, y + 2, 0xffffff);
            y += 13;
        }
        row(g, mc.font, x, y, "术士 × " + status.mages(),
                "生命回复 +" + status.mages() * CastleLordStatus.HEAL_PER_MAGE + "/秒", 0x83f5b4);
        row(g, mc.font, x, y + 11, "近卫 × " + status.guards(),
                "护甲、魔抗 +" + status.guards() * CastleLordStatus.RESIST_PER_GUARD, 0x99dcff);
        event.setIncrement(event.getIncrement() + y - event.getY() - 8 + 22);
    }

    private static void row(GuiGraphics g, Font font, int x, int y, String count, String bonus, int color) {
        g.fill(x, y, x + 182, y + 11, 0xa0131222);
        g.drawString(font, count, x + 4, y + 1, 0xffffff);
        g.drawString(font, bonus, x + 178 - font.width(bonus), y + 1, color);
    }
}
