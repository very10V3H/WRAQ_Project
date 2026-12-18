# Mo’ Bends 动画接入

适用环境为 Minecraft 1.20.1、Forge 47.3.0、Mo’ Bends Modern Port 6.1.1（CurseMaven 文件 9551381）与 playerAnimator 1.0.2-rc1+1.20。本文记录 2026-12-18 工作区中的接入实现。

## 姿态与动作的分工

Mo’ Bends 负责基础姿态，包括步态、膝肘弯曲、躯干前倾和起伏。VMD 从 `assets/vmd/player_animation` 读取攻击、施法和待机关键帧，再把所需通道叠加到当前姿态上。动作请求、攻速缩放、命中和弹射物出手沿用原有服务端时序。

最初的换武器动作只有 `rightItem` 轨道，但写进 playerAnimator 的人物层后会激活整个动画栈。实机上表现为跑跳中翻转武器时，人物姿态短暂回到原版。剑普攻曾只放开腿部通道，实机确认接手的是原版步态。最终把物品动作移到持物绘制，把战斗动作直接交给 Mo’ Bends 的姿态合成。

## 换武器翻转

1. 客户端在 `ClientPlayerTickEvent.handleMainHandItemChange` 检测切换到 WRAQ 主手装备，并发送 `EquipRotateC2SPacket`。服务端沿用同维度、48 格内的广播。
2. `PlayerActionAnimation.play` 收到 `equip_rotate_0` 时转交 `EquipRotateAnimation`。每个玩家有独立的关键帧播放器，由客户端 tick 推进，攻击或技能开始时结束翻转。
3. `ItemInHandRendererMixin` 在第三人称主手物品绘制前应用 `rightItem` 的局部变换。此时原版或 Mo’ Bends 已设置好握持位置，绘制返回后由调用者恢复矩阵。左惯用手沿用同一轨道的镜像。

因此，疾跑起跳和落地可以连续进行，武器只相对握持位置转动。

[物品动画求值](../src/main/java/fun/wraq/render/entity/EquipRotateAnimation.java) · [持物渲染注入](../src/main/java/fun/wraq/mixin/ItemInHandRendererMixin.java) · [原始关键帧](../src/main/resources/assets/vmd/player_animation/equip_rotate_0.json)

## 玩家攻击、技能和待机

`AnimationS2CPacket`、`UseAnimationS2CPacket` 和 `AttackAnimationS2CPacket` 共用 `PlayerActionAnimation.play`。它按动画 ID 从 `vmd` 命名空间查资源，因此新增同目录的动作无需增加混合白名单。包里的 `speed` 仍由 `SpeedModifier` 应用，`none` 仍可清除循环待机。

Mo’ Bends 接管玩家时，动作保存在独立的 `ModifierLayer`。每个客户端游戏 tick 推进一次，每帧按插值时刻采样。`MoBendsPlayerActionMixin` 在 Mo’ Bends 的 `applyToPose` 和 `applyItemTransform` 取动作层，原有外部动作栈仍有优先权。Mo’ Bends 缺席、当前实体未启用 Mo’ Bends 或已有其他姿态接管时，使用 `vmd:animation` 作为回退。

| 动作 | 合成规则 |
| --- | --- |
| 剑、斧、弓、法杖、拳套普攻与技能 | 原地保留整段动作。移动时逐渐把双腿和躯干前倾、起伏交还移动姿态，动作继续控制手臂和转腰。 |
| `knuckle_idle_0` 等循环动作 | 使用同一套合成规则，循环和清除仍由现有播放请求控制。 |
| `rolling` | 同样由 Mo’ Bends 合成，保留收腿、俯身和翻身的全身关键帧。 |
| `equip_rotate_0` | 使用独立的第三人称持物变换。 |

[统一播放入口](../src/main/java/fun/wraq/render/entity/PlayerActionAnimation.java) · [Mo’ Bends 合成注入](../src/main/java/fun/wraq/mixin/MoBendsPlayerActionMixin.java)

### 移动混合

`LocomotionActionAnimation` 同时服务玩家和皮肤怪。它按当前渲染帧的 `walkAnimation.speed` 取样，低于或等于 `0.05` 时使用原动作，高于或等于 `0.35` 时双腿采用基础姿态。中间用平滑曲线混合。这里的阈值是步态归一化速度，单位与 blocks/tick 无关。以实际渲染帧时间取样，可让步态过渡独立于攻速。

腿部的旋转、位移和弯曲都会混合。Mo’ Bends 路径也混合躯干位移、前倾、侧倾和弯曲，保留动作的转腰。交还通道时直接返回输入的基础值。Mo’ Bends 会用不同输入值判断哪些通道受动作影响，因此把腿的旋转写成零仍会覆盖迈步和屈膝。

[共享混合实现](../src/main/java/fun/wraq/render/entity/LocomotionActionAnimation.java)

## VmdSkinMonster、普莱尼和信徒

1. 客户端加载 Mo’ Bends 时，`ClientModEventSubscriber.OnClientSetup` 注册 `SkinMobMoBends`。人形骨架以 `VmdSkinMonster` 为基类并覆盖其子类，复用 Mo’ Bends 的 `CustomNpcData`、`NpcBipedController`、`CustomNpcMutator` 和 `BipedRenderer`。这一组实体由 Mo’ Bends 的 `vmd:skin_monster` 开关控制。
2. `SkinMobMoBends.Data` 按实体保存动作播放器，读取原有的动作 ID 与序号。同一个 ID 再次播放时，序号变化会重开动作。渲染多帧不会重复推进，同屏多只怪物各自维持时间轴。
3. Mo’ Bends 计算移动姿态后，经相同的合成注入采样动作层。普莱尼边走位边施法、信徒边接近边刺击时，移动中的双腿继续迈步。静止施法或挥击时，原动作仍可驱动站姿。
4. `SkinMobPlayerModel.setupAnim` 保留原版的模型准备步骤。Mo’ Bends 实际接管当前渲染时，跳过旧的 VMD 循环层与动作层，避免两次写入。关闭兼容时继续使用 `HumanoidActionAnimator`，由 `idle_standing`、`walking`、`running` 铺基础层，再叠加动作。

皮肤与装备沿用原有渲染器，普莱尼信徒也继续读取各自的模型缩放。站立剧情 NPC 由自己的渲染器处理。

[皮肤怪接入与动作状态](../src/main/java/fun/wraq/render/entity/SkinMobMoBends.java) · [模型接管判定](../src/main/java/fun/wraq/render/entity/SkinMobPlayerModel.java) · [回退求值器](../src/main/java/fun/wraq/render/entity/HumanoidActionAnimator.java)

## 回归检查

用户实机确认了跑跳中换武器、移动剑普攻由 Mo’ Bends 接管、通用动作接入以及皮肤怪接入的整体效果。以下场景可用于后续版本回归。

| 场景 | 观察点 |
| --- | --- |
| 第三人称疾跑起跳，空中换武器再落地 | 武器完成翻转，起跳到落地保持连续。测试左右惯用手和旁观者视角。 |
| 疾跑连砍两刀，挥剑到一半松开方向键 | 膝盖仍随 Mo’ Bends 步态弯曲，停步时自然恢复站姿。 |
| 走跑中施法或射击，拳套待机接普攻 | 武器跟随手部，循环待机可被攻击替换并正常恢复。 |
| 移动中翻滚 | 收腿和躯干翻转完整，结束后恢复步态。 |
| 普莱尼后撤放法球，多只信徒同时追击 | 移动与出招可以同时表现，动作序号彼此独立。观察持物、盔甲和缩放。 |
| 客户端关闭或移除 Mo’ Bends | 玩家回到 playerAnimator 路径，皮肤怪回到旧求值器。 |

更换 Mo’ Bends 版本后，检查 `PlayerAnimationLibCompat.applyToPose` 和 `applyItemTransform` 是否仍调用 `getActiveStack`。这两个调用点由客户端 Mixin 接入，签名变化需要同步适配。开发机可运行 `.\gradlew.bat compileJava --offline --console=plain` 检查编译，实际混合和模型外观以游戏内回归为准。

[客户端 Mixin 注册](../src/main/resources/vmd.mixins.json) · [资源目录](../src/main/resources/assets/vmd/player_animation/)
