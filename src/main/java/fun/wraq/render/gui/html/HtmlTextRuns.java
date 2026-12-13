/** AI-Generated, 2026-12-13 */
package fun.wraq.render.gui.html;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.List;
import java.util.Optional;

/**
 * AI-Generated, 2026-12-13
 *
 * <p>把 {@link Component} 转成精通 HTML 界面契约里的富文本结构：</p>
 *
 * <pre>
 * desc = [ [ {"t":"文本","c":"#55FF55","b":true}, ... ], ... ]   // 行数组，行内是 run 数组
 * </pre>
 *
 * <p>run 的可选字段：{@code c}（#RRGGBB）、{@code b}（粗体）、{@code i}（斜体）、
 * {@code u}（下划线）、{@code s}（删除线）；缺省表示继承页面默认样式。</p>
 */
public final class HtmlTextRuns {

    private HtmlTextRuns() {
    }

    /**
     * 多行文本 → 行数组。{@code null} 或空列表返回空数组。
     */
    public static JsonArray lines(List<Component> lines) {
        JsonArray array = new JsonArray();
        if (lines == null) {
            return array;
        }
        for (Component line : lines) {
            array.add(line(line));
        }
        return array;
    }

    /**
     * 单个组件 → run 数组。合并后的样式由 {@link Component#visit} 给出。
     */
    public static JsonArray line(Component component) {
        JsonArray runs = new JsonArray();
        if (component == null) {
            return runs;
        }
        component.visit((style, text) -> {
            addRun(runs, style, text);
            return Optional.empty();
        }, Style.EMPTY);
        return runs;
    }

    /**
     * 把 {@code 0xRRGGBB} 的样式颜色转成页面使用的 {@code #RRGGBB}。
     */
    public static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    private static void addRun(JsonArray runs, Style style, String text) {
        if (text == null || text.isEmpty()) {
            // 空白 run 跳过：页面不需要空文本节点。
            return;
        }
        JsonObject run = new JsonObject();
        run.addProperty("t", text);
        TextColor color = style.getColor();
        if (color != null) {
            run.addProperty("c", hex(color.getValue()));
        }
        if (style.isBold()) {
            run.addProperty("b", true);
        }
        if (style.isItalic()) {
            run.addProperty("i", true);
        }
        if (style.isUnderlined()) {
            run.addProperty("u", true);
        }
        if (style.isStrikethrough()) {
            run.addProperty("s", true);
        }
        runs.add(run);
    }
}
