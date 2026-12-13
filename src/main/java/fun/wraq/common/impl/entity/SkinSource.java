/** AI-Generated, 2026-12-12 */
package fun.wraq.common.impl.entity;

import java.util.UUID;

/**
 * 「玩家皮肤外形」的数据来源。
 * <p>
 * 设计成接口而不是抽象类，是因为它要同时被两类互不继承的实体实现：
 * {@link fun.wraq.entities.entities.npc.VmdStandingNpc}（展示用 NPC，无 AI、无敌）
 * 与 {@link fun.wraq.entities.entities.skinmob.VmdSkinMonster}（真正的敌对怪物）。
 * 二者只在「皮肤怎么解析」这一件事上共享代码，不应共享战斗 / AI 语义。
 * <p>
 * <b>职责边界</b>：本接口只描述「皮肤从哪来」，<b>不负责解析</b>。
 * 解析（内置 PNG → textures 属性 → 在线玩家名 → 兜底）全部集中在
 * {@code fun.wraq.render.entity.NpcSkinCache#resolve(SkinSource)}，且只在客户端运行。
 * 服务端只负责把字符串写进实体的同步字段，永远不读取贴图。
 * <p>
 * 6 个 getter 与 {@code VmdStandingNpc} 现有实现同名同义，因此 NPC 侧只需要
 * 在类声明上加 {@code implements SkinSource}，行为零改动。
 */
public interface SkinSource {

    /** 皮肤所属玩家名（仅用于「在线玩家」兜底，可为空串）。 */
    String getSkinName();

    /** 皮肤 {@code textures} 属性值（base64，可为空串）。 */
    String getSkinProperty();

    /** 皮肤 {@code textures} 属性签名（可为空串）。 */
    String getSkinSignature();

    /** 内置贴图文件名（不带 {@code .png}、不带路径），解析到 {@code textures/entity/npc/<name>.png}。 */
    String getSkinFile();

    /** 是否使用 Alex（细臂）模型。 */
    boolean isSlim();

    /**
     * 实体大小（等比缩放）。
     * <p>
     * <b>同一个值同时驱动两件事</b>：{@code SkinMobRenderer#scale} 用它缩放模型（视觉），
     * {@code VmdSkinMonster#getDimensions} 用它缩放 AABB（判定）。两者必须读同一个值，
     * 否则会出现「模型大、判定小」。
     * <p>
     * 给默认实现而不是抽象方法，是为了让 {@code VmdStandingNpc} 保持零改动：
     * NPC 的缩放（以及坐姿下移）由它自己的 {@code VmdStandingNpcRenderer#scale} 用
     * {@code getScale()} 处理，皮肤层不参与；只有怪物渲染器 / 怪物碰撞箱需要这个参数。
     */
    default float getSkinScale() {
        return 1.0F;
    }

    /**
     * 实体 UUID，仅用于最后一级兜底（{@code DefaultPlayerSkin#getDefaultSkin(UUID)}）。
     * {@code Entity} 已经实现，声明在这里是为了让 {@code NpcSkinCache} 只依赖接口、不依赖具体实体类。
     */
    UUID getUUID();
}
