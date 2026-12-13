# 精通 GUI（MCEF HTML）改造契约

本文档是「用 MCEF HTML 重绘精通 GUI」的实现契约，Java 端与 HTML 端必须严格按本文档实现，
两端独立开发时以本文档为唯一接口定义。

## 1. 目标与文件

| 端 | 文件 | 作用 |
|---|---|---|
| Java | `src/main/java/fun/wraq/render/gui/html/MasteryHtmlScreen.java` | 新的精通界面（MCEF 浏览器 + 数据/逻辑） |
| Java | `src/main/java/fun/wraq/render/gui/html/HtmlTextRuns.java` | `Component` → JSON 富文本行（tooltip 用） |
| Java | `src/main/java/fun/wraq/render/gui/html/HtmlScreen.java` | 不引用 MCEF 类型的标记接口，供按键过滤安全判断 |
| Java | `src/main/java/fun/wraq/render/gui/skills/MasteryScreen.java` | 保留旧界面，仅把 `tryOpen` 改为优先打开新界面 |
| Java | `src/main/java/fun/wraq/events/client/KeyInput.java` | `isModScreen` 增加 `screen instanceof HtmlScreen` 判断 |
| HTML | `src/main/resources/assets/vmd/html/mastery/index.html` | 自包含页面（HTML + CSS + JS，无外部资源） |

MCEF 是可选依赖。MCEF 未安装或尚未初始化（首次启动要下载 CEF 运行时）时，
`MasteryScreen.tryOpen` 回退到旧界面，不允许因为缺少 MCEF 导致类加载错误。

## 2. 通信架构

```
Java MasteryHtmlScreen
  │  executeJavaScript("if(window.vmd){vmd.setViewport(w,h,s);vmd.setState(<json 字符串>);}")
  ▼
CEF 页面 window.vmd
  │  window.cefQuery({request: "vmd-mastery:" + JSON, ...})
  ▼
CefMessageRouter（静态强引用，注册在 MCEF.getClient().getHandle()）
  │  onQuery → Minecraft.getInstance().execute(() -> screen.onCommand(json))
  ▼
MasteryHtmlScreen.onCommand
```

- 页面加载完成后先发 `{"seq":1,"t":"ready"}`；Java 收到后立刻推送一次完整状态。
- 推送失败/页面未就绪时，Java 在头 1 秒内按 tick 重试（`executeJavaScript` 对
  `window.vmd` 做存在性判断，未就绪时什么也不做）。
- 页面自己的命令上报采用**双通道同时发送**（两路互不影响，Java 按 `seq` 去重）：
  1. `window.cefQuery` 存在时用 `cefQuery({request: "vmd-mastery:" + json, onFailure: fail})`；
  2. 同时把命令写入 `location.hash = "#cmd=" + encodeURIComponent(json)`；
  3. Java 每 tick 轮询 `browser.getURL()` 里 `#cmd=` 之后的内容作为兜底通道。
- 每条命令都带自增的 `seq`。Java 只处理 `seq` 更大的命令，用于两条通道去重。
- `CefMessageRouter` 必须保存在静态字段里（否则被 GC 后页面里的 `cefQuery` 会失效）。

## 3. 状态 JSON（Java → 页面）

`window.vmd.setState(json)`，参数是 **JSON 字符串**（页面内部 `JSON.parse`）。

```jsonc
{
  "synced": true,              // 服务端数据是否已同步
  "total": 45,                 // 总精通点
  "used": 12,                  // 当前草稿已用
  "available": 33,             // 当前草稿可用
  "dirty": true,               // 草稿与已保存基线不同
  "page": 0,                   // 当前选中的精通页（0 起）
  "pages": ["配置 1", "配置 2", "配置 3", "配置 4", "配置 5"],
  "treeCount": 5,
  "rows": [                    // 固定 6 项，index 即排号
    { "name": "第一排", "cap": 10, "nodes": 3 },
    { "name": "第二排", "cap": 5,  "nodes": 2 },
    { "name": "第三排", "cap": 10, "nodes": 3 },
    { "name": "第四排", "cap": 5,  "nodes": 2 },
    { "name": "第五排", "cap": 10, "nodes": 3 },
    { "name": "基石（强力）", "cap": 5, "nodes": 3 }
  ],
  "trees": [                   // 固定 5 项，index 即树号（0~4 对应界面从左到右）
    {
      "name": "精密",
      "sigil": "精",
      "color": "#D8BE82",      // 主色（描边/节点）
      "deep": "#8A7350",       // 深色（文字）
      "nameColor": "#D9A94E",  // 名称颜色
      "desc": "强化攻击和持久能力",
      "points": [ /* 36 个 int，index = row * 6 + node */ ],
      "total": 12,
      "cap": 45,
      "keystone": { "name": "征服者", "selected": 0 } // 未选基石时 name 为 ""、selected 为 0
    }
  ],
  "nodes": {                   // 普通排（row 0~4）节点的名称与当前档位描述
    "0-0-0": {
      "name": "欢欣",
      "alloc": 0,
      "desc": [ [ /* run */ ] ]  // 行数组，行内是 run 数组
    }
  },
  "keystones": {               // 基石排（row 5）每个选项
    "0": {
      "selected": 0,
      "options": [
        { "name": "征服者", "alloc": 0, "desc": [ [ /* run */ ] ] }
      ]
    }
  },
  "modal": {
    "keystone": { "open": false, "tree": 0 },
    "warning": { "open": false, "cleared": 0 },
    "rename": { "open": false, "page": 0, "name": "配置 1" }
  },
  "notice": { "id": 7, "text": "已保存到精通页 1" }  // 可为 null；id 变化即新提示
}
```

run 的结构：

```jsonc
{ "t": "文本", "c": "#55FF55", "b": true, "i": true, "u": true, "s": true }
```

- `t` 必有；`c/b/i/u/s` 可选，缺省表示继承默认样式。
- `desc` 的档位：普通节点用当前 `alloc`；基石选项用 `alloc > 0 ? alloc : rows[5].cap`（与旧界面一致）。

约束：

- Java 不得把 `Component` 直接塞进 JSON，必须先经 `HtmlTextRuns` 转成 run。
- 页面必须容忍未知字段和缺失字段（例如 `notice` 为 null、`nodes` 里缺少某个键）。
- 页面的所有动态数字（点数、进度、名称、描述）只能来自该状态，不得在页面里写死数值。

## 4. 命令 JSON（页面 → Java）

统一格式 `{ "seq": 自增整数, "t": 命令名, ... }`。

| t | 参数 | 触发 | Java 行为（与旧界面一致） |
|---|---|---|---|
| `ready` | — | 页面加载完成 | 推送完整状态 |
| `add` | `tree,row,node` | 左键节点 / 滚轮上 | `increasePoint` |
| `sub` | `tree,row,node` | 右键节点 / 滚轮下 | `decreasePoint` |
| `openKeystone` | `tree` | 点击基石节点 | `openKeystoneModal` |
| `keystonePick` | `tree,i` | 基石弹窗内左键选项 / 滚轮切换 | `selectKeystone(i)`（tree 仅做校验） |
| `keystoneClear` | `tree` | 基石弹窗「清空」/ 右键选项 | `clearKeystone` |
| `keystoneConfirm` | — | 基石弹窗「确定」 | `closeKeystone(true)` |
| `keystoneCancel` | — | 基石弹窗「取消」 | `closeKeystone(false)` |
| `save` | — | 底部「保存」 | `saveDraft`（可能打开 warning） |
| `reset` | — | 底部「重置」 | `resetDraft` |
| `warningSave` | — | 警告弹窗「保存」 | `sanitize` 后 `commitDraft` |
| `warningCancel` | — | 警告弹窗「取消」 | 关闭 warning |
| `preset` | `page` | 左键精通页标签 | `switchPreset(page)` |
| `renameOpen` | `page` | 右键标签 / 点击页名 | `openRename(page)` |
| `renameSubmit` | `page,name` | 重命名弹窗「确定」/ Enter | `MasteryPresetRenameC2SPacket` + notice |
| `renameCancel` | — | 重命名弹窗「取消」 | 关闭重命名 |
| `close` | — | 右上角 × | `onClose()`（回到 parent） |

- 所有命令在处理后都会触发状态推送（含 notice、dirty、草稿点数变化）。
- `!synced` 时 `add/sub/openKeystone/save` 等只提示「正在同步精通数据，请稍候」，不改数据。
- ESC / E 键盘由 Java 处理，页面不处理：Java 在重命名弹窗打开时把按键转发给浏览器（保证输入框可用），
  其余情况 ESC / E 关闭界面或关闭当前弹窗。

## 5. 页面 API（必须实现）

```js
window.vmd = {
  /** 逻辑视口尺寸 + GUI 缩放；页面根节点按 scale 缩放，坐标单位 = GUI 逻辑像素 */
  setViewport: function (width, height, scale) {},
  /** 接收状态 JSON 字符串；幂等，可高频调用，不得丢掉已输入的重命名文本 */
  setState: function (json) {}
};
```

页面加载完成（DOMContentLoaded 之后的第一个宏任务）发送一次 `ready`。

## 6. 视觉与交互规范

整体定位：**VMD 浅蓝色（light glass）**，与仓库里身份卡 / 图鉴 / 旧精通界面同一套视觉语言；
配色基准见 `MasteryScreen` 与 `Illustrate` 顶部常量：
主文字 `#1E2D44`、次级 `#4A5B70`、弱化 `#7C8DA1`、金色 `#B7791F`、强调蓝 `#2E9BD6`、深蓝 `#1F6F9C`、
链接蓝 `#7FB6D9`、错误红 `#C0392B`。

- 背景：**正式模式页面背景完全透明**（`html/body/#bg` 一律透明），由 Java 侧在浏览器纹理下绘制
  与旧精通界面相同的浅蓝灰压暗层 `0xAA7E9BB8 → 0xCCB8CBDD`，面板四周能看见游戏画面；
  demo 模式才给 `#bg` 加模拟游戏背景（`radial-gradient(#8FA9C2 → #6E8DB0)`）方便截图。
- 主面板：浅蓝→近白渐变（`#DCF0FD → #FBFEFF`），1px `#2E9BD6` 描边 + 白色内高光，
  圆角 16px，蓝灰柔和阴影；顶端 3px 渐变条使用五条路径的颜色。
  面板尺寸与旧界面一致：上限 **820×510**，居中，四周留出空间；视口更小时按 `min(820, w-2*pad)`
  收缩（pad 12–18），布局档位按**面板实际尺寸**判定（compact / micro / normal），不要按视口宽度判定。
- 头部：标题「精通」+ 副标题；页名 chip（白底 `#7FB6D9` 边，可点击重命名）；
  5 个精通页标签（左键切换 / 右键重命名；未选白底蓝边、选中 `#2E9BD6` 白字）；
  可用点数 pill（白底蓝边，大号数字 `#B7791F` + 「总点数 / 已用」小字）；右上角关闭 ×。
- 五列：每列是一张浅蓝白卡片（`#E9F5FD` 或白色半透明），`rgba(46,155,214,.38)` 描边，
  顶部 3px 路径色条 + 更浅的列头带；圆形徽记 + 路径名（`deep` 色）+ `已投入 / 45`。
- 六排：排与排之间是 2px 竖向连接线（未点亮 `#A9C0D4`，该排点满时用路径色点亮）；
  节点为圆形：**已投入** = 白色圆心 + 2.5px 路径 `deep` 色环 + `deep` 色数字；
  **已解锁未投入** = 白底 + 2px 半透明蓝环 + 实心 `#2E9BD6` 圆点；
  **未解锁** = `#D9E7F3` 底 + `#A8BED2` 环 + `#8FA3B8` 点；第 6 排基石用菱形表示（同一套描边规则）。
  每排下方显示 `本排合计 / 上限`（`#4A5B70`），不满足前置时用 `#C0392B`。
- 悬停：节点放大 + 低透明度柔和蓝光（不要暗色主题的霓虹辉光）；原生 tooltip 改为 HTML tooltip（跟随鼠标、贴边翻转），
  内容包含：路径名 · 排名 · 节点名、已投入点数、效果描述（富文本 run）、本排进度、
  未解锁提示 / 操作提示。基石节点 tooltip 显示当前基石名称与描述。
- tooltip 刻意保持深海军蓝（`#0F1A2B`）底：状态里的效果描述是原版浅色 run（`#55FF55` / `#FFFF55` / `#AAAAAA` 等），
  浅底会失去可读性；深色 tooltip 与浅色 GUI 并存是允许的。
- 属性图标：`ComponentUtils.AttributeDescription` 的属性行不再使用 `Utils.Emoji` 的 Unicode emoji，
  改为 `AttributeIcons` 的私有区码点（U+E100–U+E119）。客户端通过自定义 bitmap 字体
  `vmd:attribute_icons` 渲染：`assets/vmd/font/attribute_icons.json` 把每个码点映射到
  `assets/vmd/textures/hud/*0.png` 等 **16×16 原色**图标（`height/ascent = 12/9`，
  以 12 逻辑像素绘制），`AttributeIcons.icon` 显式使用白色文字色，
  因此 glyph 以贴图原色渲染、不会被属性行颜色染色；图标形状/配色与 HUD 一致。
  页面收到这些码点时用 `<img class="attr-ico">` 渲染 **16×16 原始图标**（`ATTR_ICONS`），
  显示尺寸约 1.35em，`image-rendering: pixelated` 保证 guiScale 放大时是清晰像素块；
  不要给图标加 `filter: drop-shadow`（会形成柔光晕，放大看像模糊）。
- 旧 emoji 兜底：页面仍保留 **Noto Emoji 极小子集**（7.5 KB woff2，OFL-1.1，
  授权文本见 `docs/licenses/noto-emoji-OFL.txt`）用于非属性 emoji；**不要把 VmdEmoji 放进全局字体栈**：
  实测会让 CJK 出现异常字间距。
- 弹窗：基石选择（选项菱形 + 名称 + 悬停描述、清空/取消/确定）、重命名（输入框、最多 16 字、
  取消/确定、Enter 提交）、保存警告（红色强调、「保存时将清空 N 点精通」）。
- 提示：notice 以顶部居中的 toast 出现，`id` 变化才重新弹出，约 2.2 秒后淡出。
- 同步中：面板上覆盖「正在同步精通数据…」遮罩；`synced=false` 时同样显示。
- 响应式：必须在 640×360、960×540、1280×720、1920×1080 逻辑像素下都不溢出、不重叠；
  小尺寸时可压缩间距与字号（旧的旧界面在高度 < 420 时切 compact 布局）。
- 交互细节：禁用文本选择与浏览器右键菜单；可交互元素 `cursor: pointer`；
  所有点击/滚轮/右键必须 `preventDefault` 并上报命令；不要触发页面跳转。
- 动画：只做轻量 CSS 过渡（hover、弹窗入场、toast、辉光），不影响点击命中。

## 7. 演示模式（仅用于本地截图验证，允许保留）

`index.html` 在 URL 带 `demo` 查询参数时，用内置 mock 数据调用 `setState`，并支持：

- `?demo`：默认演示（部分加点、dirty、notice）
- `?demo&node=0-0-0`：额外显示该节点的 tooltip
- `?demo&modal=keystone|rename|warning`：打开对应弹窗
- `?demo&syncing=1`：显示同步中遮罩
- `?demo&compact=1`：以 640×360 逻辑视口渲染

演示模式不得依赖网络资源；页面正式运行时不得自动进入演示模式。

## 8. 验证

- Java：`./gradlew.bat compileJava --offline --console=plain` 输出 `BUILD SUCCESSFUL`。
- HTML：用 Edge headless 截图检查（`--headless=new --screenshot` + `--window-size`），
  至少覆盖 1280×720、960×540、640×360 三种尺寸，以及 tooltip / 基石弹窗 / 重命名弹窗 / 警告弹窗。
- 不启动游戏客户端，不执行 Git 提交。
