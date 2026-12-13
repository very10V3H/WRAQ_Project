/** AI-Generated, 2026-12-13 */
package fun.wraq.render.gui.html;

/**
 * AI-Generated, 2026-12-13
 *
 * <p>MCEF HTML 界面的标记接口。MCEF 是可选依赖：如果直接对实现类做
 * {@code instanceof}（例如在按键过滤里判断 {@code MasteryHtmlScreen}），
 * 缺少 MCEF 时类链接阶段可能抛 {@link NoClassDefFoundError}。</p>
 *
 * <p>因此所有「当前界面是 HTML 界面吗」的判断都改为
 * {@code screen instanceof HtmlScreen}，接口本身不引用任何 MCEF 类型。</p>
 */
public interface HtmlScreen {
}
