# VMD 装备图鉴、数值编辑器与 Wiki 数据方案

**状态**　P0–P3 首版已落地，详见[使用说明与覆盖边界](../tools/item-catalog/README.md)。下文保留目标设计，P4 尚未实施。

## 1. 目标与技术选择

策划在本地打开图鉴，搜索「灵魂救赎者」，悬停查看基础属性、被动和来源。将物理攻击从 10 改为 12 后，先看到修改前后的 Tooltip 和 Java 差异，确认后写回项目。再次导出仍为 12。玩家拿到同一版本的公开数据后，可以在 Wiki 查看这件装备。

推荐采用 **Java 静态导出器 + 本地编辑服务 + 共用 HTML 渲染器**。日常导出、浏览、编辑均无需启动 Minecraft。开发期可选用已运行的客户端采集对照样本，验证复杂 Tooltip。

| 需求 | 交付方式 | 数据权限 |
|---|---|---|
| 批量导出 | PowerShell 脚本调用独立 Java CLI | 读取源码、语言文件、模型与纹理，写入构建目录 |
| 双击离线浏览 | 单文件 HTML 内嵌图鉴数据和图片 | 只读，可复制物品 ID 和筛选结果 |
| 本地编辑 | 脚本启动本机 HTTP 服务，浏览器打开编辑页 | 通过字段白名单生成差异，确认后写入 |
| 玩家 Wiki | 静态 HTML、版本化 JSON 和图片资源 | 仅发布公开字段，无写入接口 |

以项目源码和资源文件为当前权威来源。导出文件是可重复生成的快照。网页保存时先修改来源、再从来源重新导出，避免单独维护 Java 和 JSON 两份数值。编辑器可另存草稿，但草稿不进入正式图鉴。

## 2. 项目接入点

下表路径以 `src/main/java/fun/wraq/` 为根。实现前应按当前工作区再次确认。

| 现有实现 | 导出器需要理解的内容 |
|---|---|
| `common/registry/ModItems.java`、`series/gems/GemItems.java` 等 | 各模块的 `DeferredRegister<Item>`、注册名、构造参数、稀有度和声明顺序 |
| `common/equip/WraqMainHandEquip.java`、`WraqOffHandItem.java`、`WraqArmor.java`、`WraqCurios.java` | 递归继承关系、主副手、防具部位、饰品槽位与附加说明 |
| `render/gui/illustrate/Display.java`、`IllustrateData.java`、`Illustrate.java` | 分类、系列合并、套装名、分页、来源面板，以及 `prepareStack` 设置的图鉴标记 |
| `common/attribute/BasicAttributeDescription.java`、`common/util/Utils.java` | 属性注册表、显示顺序、数值单位、等级需求、锻造品质与随机属性处理 |
| `common/util/ComponentUtils.java`、`AttributeIcons.java`、`common/fast/Te.java`、`render/toolTip/CustomStyle.java` | 属性名、颜色、图标、物品引用和富文本拼接 |
| `common/equip/RandomCuriosPreview.java`、`series/instance/series/castle/RandomCuriosAttributesUtil.java` | 默认无词条物品的候选池、抽取次数、倍率、重复规则和固定值 |
| `blocks/blocks/forge/ForgeRecipe.java`、`process/system/forge/ForgeEquipUtils.java`、`blocks/blocks/inject/InjectRecipe.java` | 锻造材料、地区、灌注关系。另需解析 `ForgeItem.forgeRecipe()`、`forgeZones()` 和获取说明 |

资源根目录为 `src/main/resources/assets/<namespace>/`。沿着语言键、物品模型和纹理引用解析显示名与图片。属性图标从 `vmd/font/attribute_icons.json` 定位到 PNG，网页无需安装游戏字体。

## 3. 导出器

### 3.1 文件与命令

建议在 `tools/item-catalog/` 中维护独立工具，使用 JavaParser 与 Symbol Solver 解析 Java 17 语法，使用 LexicalPreservingPrinter 或精确 token 区间替换保留源文件格式。工具依赖单独锁定，避免打入模组。前端使用 TypeScript、CSS 和本地静态资源，构建产物无需联网加载。

| 路径 | 用途 |
|---|---|
| `tools/item-catalog/catalog.ps1` | 统一命令入口，支持含空格的项目路径 |
| `tools/item-catalog/exporter/` | 解析、类型索引、表达式求值、写入适配器、本机服务 |
| `tools/item-catalog/rules/` | 分类规则、属性字典、效果绑定、特殊物品适配 |
| `tools/item-catalog/schema/` | 物品、资源、编辑请求、公开数据的 JSON Schema |
| `tools/item-catalog/web/` | 共用图鉴组件、编辑面板、只读入口 |
| `build/item-catalog/current/` | 当前开发快照与离线 HTML，可删除重建 |
| `build/item-catalog/wiki/<version>/` | 可独立部署的静态站点 |

拟议用法，在项目根目录执行。

```powershell
.\tools\item-catalog\catalog.ps1 export
.\tools\item-catalog\catalog.ps1 browse
.\tools\item-catalog\catalog.ps1 edit
.\tools\item-catalog\catalog.ps1 check
.\tools\item-catalog\catalog.ps1 wiki -Version 1.0.0
```

`browse` 打开最近一次成功导出的离线文件。`edit` 先校验快照新鲜度，再启动本机服务。`check` 检查引用、覆盖率和可回写字段。首次安装可下载工具依赖，后续浏览不依赖 Gradle、游戏或网络。

### 3.2 扫描与分类

1. 索引所有 Java 源集中的项目类、父类、接口、字段、方法和注册调用。默认扫描 `src/main/java`，排除构建缓存。以注册调用发现物品，以继承关系判断类型。
2. 解析命名空间和注册路径，生成主键，例如 `vmd:seasword0`。追踪 lambda、工厂、注册别名及构造器参数。一个类注册四个等级就生成四条记录；未注册的抽象类只参与继承分析。
3. 沿继承链归类。主手细分近战、弓、权杖等，防具取构造器部位，副手独立分类，饰品覆盖 `WraqCurios` 与直接实现 `ICurioItem` 的类型。宝石、器灵和特殊注册使用独立规则。未知类型保留在待核对列表。
4. 依据 `Display` 和 `IllustrateData.buildEntries` 复现可见性、系列、套装和顺序。分别记录注册顺序与图鉴顺序。跨模块无可靠初始化顺序时，使用显式顺序表并标注推断来源。隐藏物品默认不进入玩家版。
5. 输出注册总数、分类数、未分类 ID、同 ID 冲突、无法解析的工厂和缺图清单。统计分母包含发现但未能展开的注册点，单独列出未知数量，避免虚报完整率。

### 3.3 属性、效果与资源

- **基础属性**　按父类到子类的真实构造顺序，展开 `this(...)`、`super(...)`、常量、数组索引和可判定的等级分支。识别 `Utils.*.put(this, value)`、宝石 `AttributeMapValue` 等写法。区分覆盖与累加。保留原始单位和显示单位，例如技能急速原值 0.05 显示为 5 点。
- **说明**　提取 `getAdditionalComponents`、`additionHoverText`、`getAdditionDescription`、`appendHoverText` 等方法，识别主动、被动、套装、冷却、消耗、限制、来源和后缀。解析 `Component.literal/translatable`、`append`、`withStyle`、`Te.s` 与属性辅助函数。保留每段样式和图标，避免提前调用 `getString()` 丢失信息。
- **随机属性**　默认采用图鉴空白物品。展示候选词条、每次抽取上下界、次数和能否重复。普通词条按 `基础值 × 倍率 × [0.25, 1)`，特殊池另按实际规则。生机项链的技能急速单次为 `0.15 × 0.4 × [0.25,1) × 100`，即 1.5 至不足 6 点。预览不随机生成实物。若载入带词条的样本，改显实值。
- **动态状态**　默认 `context=illustrate`，对应图鉴中的默认栈与 `DISPLAY_FLAG`。按键、玩家等级、当前生命、NBT 或世界状态无法静态确定时，展示条件与公式，提供可选样本切换。禁止把未知值显示成 0。无法展开的 Java 分支进入诊断报告。
- **来源**　锻造、灌注、掉落和交易分别建模，材料均引用物品 ID。建立反向索引，支持从材料跳转到用途。游戏图鉴与实际锻造界面选择配方的优先级不一致时，标记两处来源并提示核对。
- **图片**　解析模型父链、纹理别名、`layer0…n` 和动画元数据，保持透明通道及像素边缘。自定义渲染器或缺失资源使用明确的占位图，并允许补充审核过的缩略图。

静态分析仅解释白名单中的表达式，不直接实例化 Forge 物品或执行任意项目代码。对难以静态还原的条目，先增加可测试适配器，再考虑由开发客户端采集默认 Tooltip。采集样本记录版本与来源，仅用于只读展示和比对。

## 4. 数据契约

每个快照包含 `manifest.json`、`items.json`、`assets/`、`bindings.json`、`diagnostics.json` 和 `catalog.html`。清单记录 Schema 版本、模组版本、语言、导出器版本、输入内容摘要和资源校验值。工作区可能有未提交改动，因此不能只用 Git 提交号判断是否过期。

以下为 `items.json` 中单条物品的简化示例，省略来源和资源清单。字段使用稳定键，数值保留原始精度。Tooltip 通过引用读取数值，避免显示文本与数值分离。

```json
{
  "id": "vmd:seasword0",
  "nameKey": "item.vmd.seasword0",
  "name": "灵魂救赎者",
  "category": "main_hand",
  "subtype": "sword",
  "level": 30,
  "stats": [
    {"key": "attackDamage", "raw": 10, "unit": "flat", "icon": "attack"},
    {"key": "coolDownDecrease", "raw": 0.05, "unit": "haste", "icon": "cooldown"}
  ],
  "effects": [{
    "key": "sea_burial",
    "kind": "passive",
    "name": "海葬",
    "params": {"ratio": 0.5},
    "lines": [
      [{"text": "释放技能后的下一次普通攻击附带", "style": "white"}],
      [{"icon": "attack"}, {"param": "ratio", "format": "percent"},
       {"text": "物理攻击", "style": "physical"}, {"text": "的"},
       {"text": "真实伤害", "style": "sea"}]
    ]
  }],
  "quality": "static"
}
```

开发版 `bindings.json` 用 `物品 ID + 字段路径` 关联源码位置。例如 `stats.attackDamage.raw` 指向 `SeaSword` 构造器的 `Utils.attackDamage.put(this, 10d)`。记录相对路径、声明符号、表达式结构、旧值、文件摘要、依赖物品和写入策略。行号只用于跳转。只读字段保存原因。公开版剔除全部绑定。

## 5. HTML 浏览与交互

桌面默认三栏，左侧分类和筛选，中间图鉴卡片，右侧固定详情。支持按名称、注册 ID、效果文字、等级、装备槽和锻造区域搜索。提供游戏式每页 2 列 × 5 行视图，系列卡可展开单件。窄屏使用列表与可返回的详情页。

鼠标悬停或键盘聚焦显示 Tooltip，单击固定，触屏点按打开详情。按游戏顺序展示名称、槽位、基础属性、额外属性、主动和被动、套装、来源与后缀。属性图标用 PNG，颜色从样式表映射，真实伤害使用 `styleOfSea`。支持 Shift 扩展说明、长内容滚动、材料跳转与两件装备对比。

单文件版构建时内嵌经转义的 JSON 和去重图片，不依赖 `file://` 下的跨文件请求。Wiki 与本机服务使用同一渲染器，按需加载资源。所有说明按文本节点渲染，样式和引用类型使用白名单。首版验收以内容、单位、图标、顺序和交互一致为准，像素差异用截图样本单独跟踪。

## 6. 编辑与同步回写

### 6.1 字段权限

| 字段 | 默认策略 | 注意事项 |
|---|---|---|
| 本地化名称、独立字符串 | 可编辑 | 仅更新指定语言键，保留内部 ID |
| 固定属性、等级、独立配方数量 | 可编辑 | 校验数值类型及单位，保留 Java 字面量后缀 |
| 主动、被动参数 | 有完整绑定时可编辑 | 同时覆盖战斗逻辑、Tooltip 和必要的关联常量 |
| 公共常量、系列公式、共享随机池 | 先列影响范围 | 明确选择整组变更，无法独立修改单件时禁用单件保存 |
| 玩家状态推导值、运行时样本、任意 Java 行为 | 只读 | 显示来源、限制与源码跳转，增加专用适配器后再开放 |

**海葬示例**　当前 `SeaSword.consumeNextAttackTrueDamage` 使用 `0.5`，被动说明另写了 `50%`。编辑为 60% 时，适配器必须同时定位两处并生成 `0.6` 与 `60%` 的差异。任一处缺失或原值不一致时，阻止保存并列出冲突。后续可提取共享常量，让同一参数驱动战斗与说明。纯文案编辑不能伪装成实际效果修改。

### 6.2 保存流程

1. 网页通过 `GET /api/catalog` 读取当前快照和可编辑字段。编辑后先在内存中实时预览，标记未保存项。
2. `POST /api/preview` 提交快照摘要、物品 ID、字段路径、期望旧值和新值。服务端重新定位绑定，换算单位，生成受影响物品清单、源码差异和预期导出差异，返回短期变更令牌。
3. 用户确认后，`POST /api/apply` 只接受该令牌。串行写入，重新校验输入文件摘要和旧值。外部改动返回冲突及重新加载入口，禁止覆盖 IDE 中已保存的新修改。
4. 在暂存目录应用最小补丁，保留 UTF-8、换行、缩进和注释。重新解析并重新导出受影响的依赖闭包。对照预期值和影响范围，禁止未声明的物品变化。验证失败时工作区不动。
5. 记录事务日志和逐文件写前备份，按文件原子替换，最后切换快照清单。多文件写入失败时按日志回滚；进程中断后恢复未完成事务。恢复前核对写后摘要，避免覆盖其他人的后续修改。
6. 返回新快照，刷新页面、离线 HTML 与编辑历史。撤销使用反向补丁及相同冲突检查。保存不会自动提交 Git、发布 Wiki 或热更新游戏。Java 修改按现有构建流程生效。

本机服务仅监听 `127.0.0.1`，校验 Host、Origin 和随机会话令牌，停用跨域写入。只允许绑定指向工作区内受控源码和资源，解析真实路径并检查目录边界。浏览器不得提交文件路径、源码片段或命令。独立 HTML 与公开站点不加载编辑模块。

## 7. Wiki 复用

从验证通过的快照按公开字段白名单生成发布数据，移除工作区路径、诊断、草稿、隐藏物品和内部备注。对非公开来源、未授权图片和未开放内容单独审查。发布前检查公开物品引用，避免通过配方、搜索索引或图片泄露隐藏条目。

按版本保留 `/wiki/<version>/zh_cn/items/vmd/seasword0/` 等稳定地址。静态生成可直接访问的物品详情页、索引和搜索文件。共用 Tooltip 组件可嵌入攻略、怪物掉落表和合成树。资源按内容摘要缓存。版本切换以注册 ID 对齐，并提供属性增减、配方变更和效果文本差异。

## 8. 交付顺序与验证

| 阶段 | 工作 | 验收标准 |
|---|---|---|
| P0 样本 | 建立主手、副手、防具、饰品、宝石和多等级物品基准 | 每个样本记录中文名、属性、效果、图标、来源及预期编辑权限 |
| P1 导出 | 注册扫描、继承解析、基础属性与说明、诊断 | 相同输入重复导出内容一致；漏项与未解析表达式可追踪 |
| P2 浏览 | 单文件图鉴、系列、来源、筛选、对比 | 断网且不启动游戏即可浏览；按样本逐行核对 Tooltip |
| P3 编辑 | 先做独立数值和名称，再做联动效果与配方 | 变更可预览、保存、重新导出和撤销；断电恢复与外部修改冲突有测试 |
| P4 Wiki | 静态详情页、版本索引、公开数据过滤 | 离线站点抽查、无编辑接口、无本机路径、资源和链接校验通过 |

首批回归样本建议采用灵魂救赎者、灵魂收割者、一个实际注册的带主动技能副手、一套多部位防具、生机项链、薰衣草水晶手环、紫晶之心四个等级。重点测试以下情况。

- 灵魂救赎者攻击 10 → 12 → 撤销，物品 ID、其他属性、文件中无关改动保持不变。
- 技能急速 5 → 8，源码从 0.05 变为 0.08；海葬倍率 50% → 60% 时效果和文本同步。
- 随机项链无 NBT 时显示候选范围，实物样本只显示实际值；预览过程不写入 NBT。
- 同一构造器注册多个等级时，编辑公共值提示所有受影响版本。拒绝冲突后文件内容逐字节不变。
- 无法解析的主动效果明确提示缺失，仍能浏览其余信息。发布前对玩家可见的重大缺失单独审核。

建议首个可演示版本打通一件真实武器的完整流程，并同时纳入随机饰品作为只读样本。先证明「数值修改 → Java 差异 → 重新导出 → 网页一致」可逆，再扩大可编辑范围。
