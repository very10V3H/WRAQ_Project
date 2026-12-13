# tools/ime/ — 把模组中文名词导出成输入法词库

把 `src/main/resources/assets/vmd/lang/zh_cn.json` 里的中文名词（物品名、药水效果名、按键名、方块名、实体名）
以及 Java 源码里的**怪物名**，导出成搜狗、Rime（小狼毫/雾凇）、微软拼音、QQ/百度拼音等可以直接导入的词表。

## 为什么做这个

游戏里的专有名词不在输入法词库里：想打「平原短匕」「维瑞阿契」只能逐字翻页选字，
聊天、搜索、写攻略都很痛苦。把这些名字灌进输入法后，输入 `pingyuanduanbi` 或 `weirui` 就能整词上屏。

数据来自两处：

- `zh_cn.json` 的 **value**（约 2500 个 key、2300+ 条不重复 value）；
- Java 源码里的怪物名：`String mobName = "..."`，以及
  `extends MobSpawnController / NoTeamInstance / NewTeamInstance` 的类里
  `super(... Te.s("..."))` 的第一个字面量（当前 87 个不重复名字，`Drowned` 这类纯英文会被过滤）。

只收名词：含句号/逗号/百分号等句子或格式化字符的条目会被丢掉，tooltip 长句不会混进来。
当前共 2420 条词条。

## 生成

脚本只依赖 Python 标准库，`pypinyin` 是**可选**依赖，只用于生成拼音产物。

首次使用（或换机器后）先建本地 venv 并装依赖：

```powershell
cd E:\new wraq2Project
python -m venv tools\ime\.venv
tools\ime\.venv\Scripts\python.exe -m pip install -r tools\ime\requirements.txt
```

之后每次重新生成：

```powershell
cd E:\new wraq2Project
$env:PYTHONIOENCODING='utf-8'   # 控制台是 GBK，避免中文输出乱码

# 推荐：仓库内 venv（带 pypinyin，会生成拼音 TSV 与 Rime 词典）
tools\ime\.venv\Scripts\python.exe -X utf8 tools\ime\vmd_ime_dict.py

# 系统 Python（没有 pypinyin）：仍会生成纯词表，自动跳过拼音产物并打印警告
C:\Users\Administrator\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe -X utf8 tools\ime\vmd_ime_dict.py
```

> 系统 Python 的路径以本机实际安装为准；只要是 Python 3.8+（脚本按 3.12 验证），
> 用 `python -X utf8 tools\ime\vmd_ime_dict.py` 也可以。脚本用
> `Path(__file__).resolve().parents[2]` 定位仓库根，因此**在任意 cwd 运行都能找到数据源与输出目录**。

### pypinyin 的作用与降级

- 有 pypinyin：用 `lazy_pinyin`（`Style.NORMAL`，**无声调**）为每个纯汉字词条生成
  `词<TAB>wei rui a qi` 形式的拼音，产出 `vmd_words_pinyin.tsv` 与 `rime/vmd.dict.yaml`。
- 没有 pypinyin：`--pinyin auto`（默认）会打印一条警告并跳过这两个产物，**不报错退出**，
  `vmd_words.txt` / `vmd_sogou_cell*.txt` / `MANIFEST.txt` / zip 照常生成。
- `--pinyin on` 与 `auto` 行为一致（缺失时同样降级）；`--pinyin off` 明确不生成拼音产物。

### 参数

| 参数 | 默认值 | 说明 |
|---|---|---|
| `--lang PATH` | `src/main/resources/assets/vmd/lang/zh_cn.json` | 语言文件（相对仓库根解析） |
| `--out DIR` | `build/ime` | 输出目录（相对仓库根解析） |
| `--version X` | 从 `build.gradle` 的 `version = '...'` 解析 | 写进 Rime 词典、MANIFEST 和 zip 文件名 |
| `--max-len N` | `20` | 词条最大字符数（超出丢弃） |
| `--min-len N` | `2` | 词条最小字符数 |
| `--categories item,effect,...` | 全部 | 按 key 前缀过滤 |
| `--drop-ascii` | 关 | 丢弃含 `[A-Za-z0-9]` 的词条（如 `圣光之刃III`） |
| `--no-java` | 关（默认扫描） | 不扫描 Java 源码里的怪物名 |
| `--java-root PATH` | `src/main/java/fun/wraq` | Java 源码根目录（相对仓库根） |
| `--pinyin auto\|on\|off` | `auto` | 是否生成拼音产物 |
| `--encoding utf-8\|gbk` | `utf-8` | 只影响 `vmd_words.txt` 的编码；其它文件编码固定 |

可选的手工补充词写在 `tools/ime/extra_terms.txt`：一行一词，`#` 开头为注释，不存在则忽略；
目前补了模组名「维瑞阿契」（它不在 `zh_cn.json` 的词条里）。脚本按源顺序去重，重复运行结果稳定
（`MANIFEST.txt` 里的生成时间与 zip 内的清单除外）。

## 产物清单（都在 `build/ime/`，`build/` 已被 `.gitignore` 忽略）

| 文件 | 内容 | 用途 / 目标输入法 |
|---|---|---|
| `vmd_words.txt` | 全量中文名词，一行一词，最宽松（可含字母、括号） | 搜狗/QQ/百度「每行一词」txt 导入、其它转换工具的输入 |
| `vmd_sogou_cell.txt` | 严格版：纯汉字、2–10 字、一行一词（UTF-8） | 搜狗细胞词库上传 / 严格导入 |
| `vmd_sogou_cell_gbk.txt` | 同上，GBK 编码 | 中文 Windows 下搜狗导入 UTF-8 乱码时的兜底 |
| `vmd_words_pinyin.tsv` | `词<TAB>wei rui a qi`（无音调） | QQ/百度拼音「词 TAB 拼音」、深蓝词库转换器的输入 |
| `rime/vmd.dict.yaml` | 合法 Rime 词典（`name: vmd`），只收纯汉字且音节数=字数 | 小狼毫 / 雾凇拼音 |
| `vmd_win10mspy.dat` | 微软拼音「用户定义的短语」导入文件（`mschxudp`，由 `gen_win10mspy.py` 生成） | 微软拼音 |
| `vmd_win10mspy.txt` | 上者的可读版（`编码<TAB>词`） | 核对导入内容 |
| `MANIFEST.txt` | 生成时间、版本、各文件条数、各过滤原因计数 | 核对数量、排查「为什么少了某条」 |
| `README.md` | 本文件的副本 | 随 zip 一起发出去 |
| `vmd-ime-dict-<version>.zip` | 以上 1–7 全部文件（保留 `rime/` 子目录） | 分发给别人 |

所有文本产物均为 **UTF-8 无 BOM + LF**（`vmd_sogou_cell_gbk.txt` 为 GBK + LF）。

## 各输入法导入步骤

### 搜狗拼音（Windows）

1. 右键任务栏输入法图标 →「属性设置」→「词库」→「导入词库」；
2. 支持 `.scel` 细胞词库和「每行一个词」的 `.txt`——**优先选 `vmd_sogou_cell.txt`**（纯汉字、2–10 字，
   最稳）；`vmd_words.txt` 里含空格/字母/符号的条目较多，更适合转换工具或其它输入法；
3. 导入后若中文显示乱码，改用 `vmd_sogou_cell_gbk.txt`（GBK 编码）。

**细胞词库上传要求**（[搜狗细胞词库制作页](https://pinyin.sogou.com/dict/create_personal.php)）：
一行一词、每行不超过 10 个汉字、不能含字母/数字/标点——这就是额外生成严格版
`vmd_sogou_cell.txt` 的原因（全量词表里有 155 条带 ASCII 字母/数字、36 条带括号，不能直接传）。

### Rime（小狼毫 / 雾凇拼音）

1. 把 `rime/vmd.dict.yaml` 复制到 `%APPDATA%\Rime\`（和你的方案、词典放同一层）；
2. 打开当前方案的 `*.dict.yaml`（如 `rime_ice.dict.yaml`），在 `import_tables:` 下追加一行：

   ```yaml
   import_tables:
     - rime_ice
     - vmd
   ```

3. 右键小狼毫托盘图标 →「重新部署」，之后 `weirui` 就能出「维瑞阿契」。

> 词典文件名必须与 `name:` 一致（这里都是 `vmd`）；不要改 TAB 分隔，否则 Rime 会解析失败。

### 微软拼音（Windows 10/11）

微软拼音的用户短语库就是 `%APPDATA%\Microsoft\InputMethod\Chs\ChsPinyinEUDPv1.lex`，
内容为 `mschxudp` 格式（和设置界面「导出」的 `.dat` 同构），所以**不需要打开设置界面**，
脚本直接写即可。先生成 `.dat`：

```powershell
tools\ime\.venv\Scripts\python.exe -X utf8 tools\ime\gen_win10mspy.py
```

再用脚本导入（会先备份旧词库 → 结束 `ChsIME.exe` → 写入 → 回读校验）：

```powershell
pwsh tools/ime/import_ms_pinyin.ps1
# 可选：-Dat 其它.dat  -NoBackup  -KeepIme（不结束输入法，可能因占用失败）
```

产物 `build/ime/vmd_win10mspy.dat`（当前 1539 条，编码 = 词条汉字的无声调全拼，如
`yanmangchong → 焰芒虫`；编码超过 32 字符的词条会被跳过）。`ChsIME.exe` 会在下次输入时
自动重启并加载新词库。

图形界面导入（备用）：

1. 设置 → 时间和语言 → 语言和区域 → 点「中文(简体，中国)」这一行展开 →「选项」；
2. 「键盘」→ 点「微软拼音 输入法」展开 →「选项」；
3. 「词库和自学习」→ 确认「开始使用用户定义的短语」开关是打开的；
4. 「添加或编辑自定义短语」→「导入」→ 选择 `vmd_win10mspy.dat` → 打开；

之后在任意输入框输入 `pingyuanduanbi` / `yanmangchong` 应能直接打出「平原短匕」/「焰芒虫」。
21 字以上的超长名词不会进这个文件。

### QQ拼音 / 百度拼音

「属性设置」→「词库」→「导入」，选择：

- `vmd_words.txt`（每行一词），或
- `vmd_words_pinyin.tsv`（每行「词 TAB 拼音」）。

### 深蓝词库转换（imewlconverter）——统一转换器

[studyzy/imewlconverter](https://github.com/studyzy/imewlconverter) 支持几十种格式，
可以把 txt/tsv 转成搜狗 `.scel`、微软 DAT、QQ、百度等：

```powershell
dotnet ImeWlConverterCmd.dll -i sgpy -o scel -O out.scel vmd_words_pinyin.tsv
```

> 输入/输出格式代码（`sgpy`、`scel` 等）以该工具 `--list-formats` 的实际输出为准，不同版本会变。

### 分发给别人

- 把 `vmd-ime-dict-<version>.zip` 传到 GitHub Release、群文件或网盘；
- 想让更多人直接搜到，可用上面的工具转成 `.scel`，上传到搜狗词库平台公开；
- 提醒对方：**导入后要重新加载/切换输入法**（或注销重登）才会生效。

## 注意事项

- **多音字只取常用读音**：pypinyin 默认读法可能与专有名词设定不同（如「契」默认 `qi`）。
  需要精确定制时，直接改 `rime/vmd.dict.yaml` 里对应条目的 code，或在 Rime 里写自定义短语。
- **带等级/型号后缀的词**（`圣光之刃III`、`平原短匕+1` 之类）默认会进全量词表；
  只要干净名词时加 `--drop-ascii`，代价是连纯英文名（如 `VMD`）也一起丢掉。
- **不要收录 tooltip 长句**：脚本只取语言文件的 value，并丢弃含句读标点的条目；
  往 `tools/ime/extra_terms.txt` 里补词时也请只写名词。
- 搜狗细胞词库限 10 字，`vmd_words.txt` 里的 11–20 字长名词只能走普通 txt 导入或 Rime。
- `--encoding gbk` 只影响 `vmd_words.txt`：GBK 无法表示的字符（如 `¹²³` 上标，当前约 280 条）
  会被跳过，脚本会在 stdout 与 `MANIFEST.txt` 里报出数量；UTF-8 无此问题。
- 重复运行会先清掉 `build/ime/` 下的旧产物再重写，避免 `--pinyin off` 时残留上次的拼音文件。
- 微软拼音脚本导入会结束 `ChsIME.exe`（下一次输入时自动重启），正在进行的候选输入会中断；
  导入前脚本会把旧词库备份成 `ChsPinyinEUDPv1.lex.bak-<时间戳>`，需要回滚直接改名覆盖回去即可。
- 产物在 `build/ime/`，`build/` 不进版本库；`tools/ime/.venv/` 也在 `.gitignore` 里。
