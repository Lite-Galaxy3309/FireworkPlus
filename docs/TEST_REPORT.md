# FireworkPlus 测试报告

- 日期：2026-12-30
- 插件：FireworkPlus 0.2.0（Paper / Spigot 1.12.2）
- 测试服务端：Paper 1.12.2 build 1620
- Java：Temurin JDK 8u514
- 构建：Gradle 8.14.3，`gradlew clean build`

## 结论

| 层次 | 结果 |
|---|---|
| 主代码编译、打包 | 通过 |
| JUnit 单元测试 | **45 / 45 通过** |
| 真实 Paper 1.12.2 启动与插件加载 | 通过（18 种样式） |
| 1.12.2 协议机器人端到端检查 | **27 / 27 通过** |
| 图案自检（引擎真实采样预览） | 18 种样式全部出图并逐项检查（17 个内置 + `aurora`） |

## JUnit 用例分布

| 测试类 | 数量 | 覆盖 |
|---|---:|---|
| `ColorUtilTest` | 5 | 英文/中文颜色名、十六进制、简写、彩虹、非法颜色 |
| `ShapeSamplerTest` | 6 | 5 种原版形状粒子数、缩放、自定义向量、雪花分枝、倾斜、Burst 火箭速度 |
| `SparkParticleTest` | 5 | 首 tick 物理、寿命、拖尾子粒子、20%/tick 淡出、闪烁显示条件 |
| `FireworkSimulationTest` | 6 | 即时爆炸、0 秒倒计时仍升空 24 tick、倒计时只延迟发射、层间隔/闪烁/音效时序、拖尾、容量与取消 |
| `FireworkCommandParserTest` | 12 | 默认值、绝对/相对坐标、位置参数、全部命名选项、负数坐标、控制台规则、重复参数、上限 |
| `StyleRegistryTest` | 7 | 内置 17 样式、别名、组合、层数上限、随机、覆盖、中文别名 |
| `StyleLoaderTest` | 4 | 默认 `config.yml`、`aurora`、无效样式跳过、覆盖内置、settings 读取 |

共 7 个测试类、45 个用例，0 failure / 0 error / 0 skipped。证据见 `docs/test-logs/TEST-*.xml` 与 `docs/test-logs/junit-report.html`。

## 端到端机器人测试

机器人脚本：`projects/FireworkPlus-test/bot/bot_test.js`。它使用 `minecraft-protocol` 1.68.0 以离线玩家身份连接真实 Paper 1.12.2 服务端，通过聊天发送玩家命令，通过 RCON 放置/触发命令方块并执行控制台命令，抓取：

- `world_particles`（粒子 ID、位置、RGB 字段、发射粒子数）
- `named_sound_effect`（音效名与播放次数）
- `chat`（聊天反馈；`position=2` 为 ActionBar 倒计时）

### 通过的检查

1. 帮助命令返回完整用法与类型列表。
2. `list` 显示所有样式（包括 `aurora`）。
3. `info creeper` 显示样式详情。
4. `info` 对未知类型返回错误。
5. 玩家默认发射会以 ActionBar 显示 `2 秒后发射`、`1 秒后发射`、`烟花发射！`。
6. 默认发射真的有升空粒子（`FIREWORKS_SPARK` = 24）。
7. 默认发射真的有彩色爆炸（`REDSTONE` > 0；实测 14k+ 个，含 265 个主火花及其逐 tick 更新）。
8. 默认发射播放 Launch 与 Blast/Far 音效（机器人距爆炸约 20 格，正确使用 `blast_far`）。
9. 倒计时为 0 时仍然有 24 个升空粒子。
10. 倒计时为 0 时仍然产生彩色爆炸粒子。
11. 倒计时为 0 时立即显示 `烟花发射！`（不跳过升空）。
12. 自定义主色（red）确实进入粒子包（包内 RGB = 1.00,0.33,0.33）。
13. 淡出颜色逐 tick 过渡到 `light_purple`（包内颜色从红色向 1.00,0.33,1.00 逐步变化）。
14. `--silent` 不发送任何音效包。
15. `--silent` 仍发送粒子。
16. 2 秒倒计时完整显示 2 -> 1 -> 发射。
17. 2 秒倒计时结束后有 24 个升空粒子。
18. 2 秒倒计时结束后有 Blast 音效。
19. 组合样式 `star+burst` 发射 2 发，共 48 个升空粒子。
20. 组合样式有多层爆炸与 Flash（CRIT）粒子。
21. 普通玩家不能执行 `/firework reload`。
22. 普通玩家不能执行 `/firework stop`。
23. **命令方块执行 `/firework` 能发射烟花**（24 个升空粒子、彩色粒子）。
24. **命令方块执行时倒计时同样广播给所有在线玩家**（2 / 1 / 发射）。
25. 控制台 `firework reload` 成功，样式数仍为 18。
26. `firework stop` 能取消尚未发射的倒计时烟花（之后无粒子）。
27. 命令执行期间机器人聊天中无异常/错误文本。

### 命令方块测试条件

- 测试服 `server.properties`：`enable-command-block=true`。
- 机器人经 RCON 固定传送到命令方块同一区块，保证区块被玩家加载、命令方块会 tick。
- 命令方块命令：`firework creeper 977 80 -587 2 1`。
- 测试最初因测试服关闭了命令方块而失败；改为开启后才真正验证到插件的命令方块来源处理。最终插件会从 `BlockCommandSender` 推导世界和坐标，支持绝对坐标、相对坐标与省略坐标。

## 图案自检

使用 `ShapeSampler` 的真实输出，在 12 tick 时投影到正视、侧视、俯视、斜视四个视角，生成：

- `docs/previews/contact_front_all.png`：全部 18 种样式的正视图
- `docs/previews/contact_iso_all.png`：全部 18 种样式的斜视图
- `docs/previews/FireworkPlus_style_previews.pdf`：每个样式一页四视图
- `docs/previews/shape_*.png`：单个样式的四视图

自检中发现并修正的图案问题：

- **雪花**最初的分枝方向与相邻主臂重合，正视只看到六条直线；已改为“从主臂上的点沿 ±60° 偏移分叉”，现在能看出完整六角雪花。
- **土星**最初只有水平环，从地面看环是一条线；已增加 `tilt` 旋转参数，改造成“金色星球 + 两条明显倾斜的冰蓝/浅金环带”，正/斜视都读作土星。
- 爱心正面有垂直心形的侧视线；将第二层粒子数从 70 降到 48，减弱中央亮线，同时保留侧面可见性。
- 苦力怕和星形按固定比例渲染正视图，以核对图案；实际游戏里它们仍按原版随机绕 Y 轴朝向旋转。

预览只包含主火花快照，不包含拖尾子粒子和 1.12.2 客户端粒子的自然收尾；它们用于核对轮廓和相对尺寸，不代表 1.12.2 的最终贴图与 alpha 效果。

## 发现并修复的实际问题

1. 小球粒子数曾手算为 80，实际 1.20.1 循环结果为 **98**；实现正确，测试/文档已改正。
2. 自定义/过程形状的 `scale` 曾在采样和统一缩放中各乘一次（平方）；已移除重复缩放。
3. 颜色解析原只支持英文名，而帮助文档使用“红/白”中文名；已补充中文颜色名与“彩虹”。
4. 倒计时原被实现为“距离爆炸的时间”，到 0 会跳过升空；已按“单粒子升空然后爆炸”改为发射前等待，任何非零升空时间下都会完整升空（默认 24 tick），到 0 也开始升空。
5. 命令方块来源因 `SourcePosition` 为空而要求 `--world`；已从 `BlockCommandSender` 推导世界/位置。
6. 命令方块这类非玩家来源的权限判断过严；已改为玩家需权限、控制台/RCON/命令方块直接放行。
7. 倒计时加入后，`stop` 和 `reload` 均清理待发射队列与倒计时，避免停止后仍有后续发射。

## 复现测试

```powershell
# 单元测试
cd projects\FireworkPlus
$env:JAVA_HOME = '...\jdk8'
.\gradlew.bat test

# 端到端（测试服需运行在 25566，RCON 25575，enable-command-block=true）
cd projects\FireworkPlus-test\bot
node bot_test.js
```

最终证据：

- `docs/test-logs/bot-run-final.log`：27 PASS / 0 FAIL
- `docs/test-logs/bot-result.json`：机器人结果明细
- `docs/test-logs/junit-report.html`：JUnit HTML 报告
- `docs/test-logs/TEST-*.xml`：JUnit XML
