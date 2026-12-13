package fun.wraq.process.system.skill.skillv2;

/**
 * AI-Generated, 2026-12-12
 * 「即时技能」标记接口。
 * <p>
 * 语义：施放不占用动画槽，可以在任何动画（普攻 / 其它技能）播放期间直接施放。
 * 只应加在 {@code releaseOperation} 内部<b>不调用</b> {@code DelayOperationWithAnimation.addToQueue} 的技能上；
 * 需要播动画或需要打断普攻的技能不要实现此接口。
 */
public interface SkillV2InstantCast {
}
