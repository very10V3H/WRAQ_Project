/** AI-Generated, 2026-12-12 */
package fun.wraq.common.impl.entity;

/**
 * 「正在播放的人形动作」的数据来源（服务端 → 客户端的同步通道）。
 * <p>
 * 只用两个值对齐两端：
 * <ul>
 *     <li>{@link #getActionId()}：动作资源 id，对应
 *         {@code assets/vmd/player_animation/<id>.json}（可带命名空间，也可只写文件名）；</li>
 *     <li>{@link #getActionSeq()}：单调递增的序号。同一个 id 连续播放两次时，
 *         只有 seq 变化才能让客户端知道「要重播」，否则两段动画在客户端看起来毫无区别。</li>
 * </ul>
 * <b>职责边界</b>：这里只存字符串与整数，<b>不存</b>任何 {@code KeyframeAnimation} 对象。
 * 动画对象由 {@code PlayerAnimationRegistry} 在客户端按需查表，服务端引用它会
 * {@code NoClassDefFoundError}（专用服务器没有客户端类）。
 * <p>
 * 动作是纯运行时状态，不进 NBT：区块重载后动作丢失、实体回到 idle 是期望行为——
 * 一个被存档下来的「正在施法」没有任何意义，服务端的判定窗口早已随 tick 消失。
 */
public interface ActionSource {

    /** 当前动作 id（空串表示 idle）。 */
    String getActionId();

    /** 动作序号，变化即「重新开始播放」。 */
    int getActionSeq();
}
