# VMD 装备图鉴开发工具

## 使用

Windows 下双击 [edit.cmd](edit.cmd) 启动编辑器，在浏览器中操作，退出时在终端按 Ctrl+C。生成与编辑使用 Node.js 24 和完整 JDK（本机验证为 21），确保 node、java、javac 在 PATH 中。无需 npm、Gradle 或游戏客户端。只浏览已生成的 HTML 时仅需近期版本的 Edge 或 Chrome。

从项目根目录执行以下命令，PowerShell 也可使用 .\tools\item-catalog\catalog.ps1 加相同子命令。

```cmd
node tools/item-catalog/catalog.mjs export
node tools/item-catalog/catalog.mjs browse
node tools/item-catalog/catalog.mjs edit
node tools/item-catalog/catalog.mjs check
node tools/item-catalog/tests/transactions.mjs
```

- export 重新生成 build/item-catalog/current/。browse 打开最近成功生成的 catalog.html，首次会自动导出。单文件内嵌图片与数据，可以复制到离线环境。
- edit 重新导出并在 127.0.0.1 随机端口启动编辑服务。加 --no-open 可仅打印地址。服务运行时不要再启动第二个写入进程。
- check 额外核对 tests/samples.json 中 13 个固定样本。调整游戏平衡后，旧基准可能不再匹配，核实差异再维护样本。日常重新导出用 export。
- transactions.mjs 在临时副本中验证多文件保存、同步倍率、撤销、外部修改冲突、中断恢复与 HTTP 接口。用例依赖灵魂救赎者的基准数值。

## 浏览与编辑

按名称、注册 ID、属性或效果搜索。可筛选类型、等级、区域和待核对条目，切换系列及分页。悬停时按住 Shift 展开来源，点击固定详情。选两件装备加入对比。随机饰品展示无 NBT 时的候选范围。

编辑模式下选中装备，点击「编辑」，按显示单位输入。技能急速填 8 对应源码 0.08。海葬倍率填 60 会同时预览 0.6 与 60% 两处变更。核对左右详情和文件差异后再确认。五分钟内令牌一次有效。刷新页面会重新检查磁盘快照，外部改动后请刷新并重新编辑。

保存会实际修改项目文件，并重新导出。可撤销上一次未撤销的保存，受影响文件已被其他程序改写时会拒绝。工具不提交 Git，不热更新游戏。备份与历史在 build/item-catalog/history，未完成事务在 pending.json，下一次启动时检查恢复。清理 build 会丢失历史，发生中断时请先恢复再清理。不要将开发快照和备份直接公开。

## 数据与限制

- P0 样本覆盖主副手、防具部位、随机饰品与多等级宝石。P1 通过 JDK Compiler Tree API 按 Java 17 解析源码，结合注册表达式、继承、构造参数、条件、资源文件与项目专用规则提取。仅编译工具自身的 Index.java。前端为原生 JavaScript 与 CSS。
- items.json 含装备、原始属性值、分段效果、来源和质量标记。details.json 供材料引用。resources.json 与 assets 提供属性字典、样式和图片。manifest.json 记录版本和覆盖计数。bindings.json 保存开发字段定位。diagnostics.json 收录未归类和解析问题。schema 下记录物品列表与预览请求结构。
- P2 的 static 表示静态提取未发现已知问题，不保证与游戏运行时逐行一致。复杂动态效果、部分来源、特殊随机池和模型可能缺失。partial 表示已知缺项，仍可浏览。未接入实物 NBT 或运行时采样。
- P3 仅开放已绑定的中文名称、部分固定属性、等级、配方数量和 SeaSword、HuskSword 的配对倍率。共享公式、随机池与其他复杂效果只读，尚不支持整组改写和任意 Java 文案。新增规则时应补充样本和隔离回写测试。P4 公开 Wiki 未实施。
