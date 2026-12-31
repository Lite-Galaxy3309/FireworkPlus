# FireworkPlus

为 **Paper / Spigot 1.12.2** 实现的高版本烟花插件。烟花几何、粒子运动、颜色淡出、拖尾、闪烁和爆炸音效按 **Java Edition 1.20.1** 的 `FireworkParticles` / `FireworkRocketEntity` 逻辑逐行移植；受 1.12.2 客户端粒子能力限制的部分（着色、闪光表现）采用等效粒子方案实现。

- 版本：`0.2.0`
- 测试环境：Paper 1.12.2 build 1620 + Temurin JDK 8u514
- 生产 jar：`build/libs/fireworkplus-0.2.0.jar`
- 最终验证：**45 个 JUnit 测试全部通过；27 个 1.12.2 协议机器人端到端检查全部通过**

---

## 1. 核心行为

### 从命令到爆炸

一次发射的流程是：

```text
执行命令
  -> 所有在线玩家看到 ActionBar 倒计时（2 -> 1 -> 烟花发射！）
  -> 单粒子弹头从爆炸点下方升空（1.20.1 火箭运动公式，24 tick，约 1.2 秒）
  -> 到达坐标，开始爆炸（一个或多个爆炸层，层间 2 tick）
  -> 闪烁层额外等待 15 tick 后播放 Twinkle 音效
```

- **坐标表示爆炸中心**。未给坐标时默认在玩家上方 18 格。
- **倒计时是发射前等待时间**，不是爆炸时间。`0` 也照样升空，不会直接爆炸。
- **升空阶段不使用真实的火箭/TNT 实体**；每个 tick 推进一步粒子弹头，并发出原版每 tick 一颗的白色 `FIREWORKS_SPARK` 尾迹。到达目标后按火花的原版物理扩散并爆炸。
- **倒计时广播给所有在线玩家**，不区分世界；玩家、控制台和命令方块执行命令都会广播。倒计时由模拟 tick 驱动，延迟或卡顿不会导致文字和实际发射错位。
- `次数` 是发射几发烟花；第 1 发在倒计时结束后发射，之后每隔 `--interval` 秒再发射一发。每发都完整升空后爆炸。

### 原版 1.20.1 移植内容

- 5 种形状：`small_ball`（Type 0）、`large_ball`（Type 1）、`star`（Type 2）、`creeper`（Type 3）、`burst`（Type 4）。
- 形状坐标表、粒子数量、旋转副本与球壳遍历逻辑逐行照搬 1.20.1 的 `Starter`。精确粒子数（随机抖动后）：

  | 形状 | 粒子数 |
  |---|---:|
  | `small_ball` | 98 |
  | `large_ball` | 386 |
  | `star` | 121 |
  | `creeper` | 265 |
  | `burst` | 70 |

- 火花物理：寿命 `48 + random(12)` tick，重力 `0.1`，每 tick 先减速度 `0.04 * gravity`，再移动，再乘摩擦 `0.91`。
- 颜色：每颗粒子从 `Colors` 随机取主色，从 `FadeColors` 随机取淡出色；寿命过半后每 tick 向淡出色插值 20%。
- `Trail`：寿命前半段每隔 2 tick 在当前位置生成一颗静止拖尾火花。
- `Flicker`：寿命前 1/3 始终显示；之后按 `(age + lifetime) / 3 % 2` 明暗交替。
- 多个爆炸层：第 i 层在 `2 * i` tick 后触发；闪烁层令整场爆炸的 `Twinkle` 音效延后 15 tick。
- 爆炸音效：普通/大型 Blast，16 格以内使用正常版本，16 格外使用 `_far` 版本；有闪烁层时再播放 Twinkle；火箭发射时播放 Launch。
- 火箭运动：`vx/vz *= 1.15`、`vy += 0.04`、初始 `vy = 0.05`；插件反推发射点和水平初速度，使火箭恰好落在指定爆炸坐标。
- `burst` 形状使用爆炸瞬间的火箭速度，与 1.20.1 一致。

**严格复刻原版火花的示例**（几何和标志位完全一致；1.12.2 的着色/贴图见第 6 节）：

```mcfunction
/firework star 0 80 0 2 1 --colors 1E1B1B --fade none --no-trail --no-flicker
```

内置样式的默认颜色是鲜艳调色板，默认 `trail=false`、`flicker=false`；你可以用 `--colors` / `--fade` 等方式改成任意 NBT 组合。

---

## 2. 安装

1. 服务端使用 **Java 8**（1.12.2 的要求）。
2. 把 `fireworkplus-0.2.0.jar` 放入服务端的 `plugins/`。
3. 重启服务器。控制台应出现：

   ```text
   [FireworkPlus] 已加载自定义样式 aurora（2 层）
   [FireworkPlus] FireworkPlus 已启用，共 18 种烟花样式。
   ```

4. 如果要用**命令方块**执行 `/firework`，确认 `server.properties` 中：

   ```properties
   enable-command-block=true
   ```

   命令方块所在区块还必须被玩家加载；否则 1.12.2 本身不会让它 tick。这是 Minecraft 的机制，不是插件问题。

---

## 3. 命令

主命令：`/firework`，别名 `/fw`。

### 3.1 发射

```text
/firework <类型> [x y z] [倒计时] [次数] [选项]
```

位置参数规则：

| 写法 | 含义 |
|---|---|
| `/firework star` | 在玩家上方 18 格爆炸；倒计时 2 秒；1 发 |
| `/firework star 2 3` | 没有坐标时，`2` 是倒计时、`3` 是次数；仍在上方 18 格 |
| `/firework star 100 64 200` | 坐标是爆炸中心；默认倒计时 0 秒（立即升空）；1 发 |
| `/firework star 100 64 200 3 5` | 坐标 + 倒计时 3 秒 + 5 发 |
| `/firework star ~ ~12 ~ 2 3` | 相对坐标 + 倒计时 + 次数 |
| `/firework star --pos 100 64 200 --delay 2 --count 3` | 命名参数，完全无歧义 |

- 相对坐标以命令执行时的坐标为准，`~10` 表示在当前 Y 基础上加 10。
- 控制台（RCON/后台）必须写坐标和 `--world`；命令方块会自动使用自身所在方块的世界和位置作为来源，因此命令方块里可以直接写绝对坐标、相对坐标，或省略坐标。
- 支持小数坐标和负数坐标；`-10` 等不会被误判成选项。
- 坐标范围：X/Z 绝对值 ≤ 30,000,000；Y 范围 -2048..4096。

### 3.2 选项

| 选项 | 说明 |
|---|---|
| `--colors <列表>` / `--color` | 覆盖所有层的主色，逗号分隔，如 `red,gold,#00FFD1` |
| `--fade <列表>` | 覆盖淡出色；`none` 表示不淡出，例如 `--fade white`、`--fade none` |
| `--trail` / `--no-trail` | 打开/关闭拖尾 |
| `--flicker` / `--no-flicker` | 打开/关闭闪烁 |
| `--scale <0.05..4.0>` | 额外缩放爆炸扩散速度 |
| `--interval <秒>` | 多发的发射间隔，默认 0.35 秒 |
| `--world <世界名>` | 指定世界；控制台必须使用 |
| `--silent` | 静音（Launch/Blast/Twinkle），粒子仍然发送 |
| `--pos <x> <y> <z>` | 用命名方式指定坐标；之后仍可跟 `[倒计时] [次数]` |
| `--delay <秒>` | 发射前等待时间，覆盖位置参数中的倒计时 |
| `--count <次数>` | 覆盖位置参数中的次数 |
| `-p` / `-d` / `-c` / `-i` / `-w` | `--pos` / `--delay` / `--count` / `--interval` / `--world` 的短写 |
| `-h` / `--help` | 显示帮助 |

同一个数值字段如果同时用位置参数和命名参数指定，会报“重复指定”，不会默默选择一个。

颜色格式：

- 英文名：`red`、`gold`、`aqua`、`green`、`blue`、`light_purple`、`white`、`yellow`、`orange`、`pink`、`purple`、`rainbow` 等。
- 中文名：`红`、`金`、`青`、`绿`、`蓝`、`紫`、`白`、`黄`、`橙`、`粉`，以及带“色”的写法。
- 十六进制：`#RRGGBB`、`0xRRGGBB`、`RRGGBB`，三位简写如 `#F00` 也支持。
- `rainbow` / `彩虹` 会展开为 12 色。

颜色完全可自定义，既可在命令里覆盖，也可在 `config.yml` 的每个 layer 中设置；层级越多，每层都可以有独立的主色和淡出色。

### 3.3 子命令

| 命令 | 说明 |
|---|---|
| `/firework help` 或 `/firework` | 游戏内帮助 |
| `/firework list` | 列出全部样式 |
| `/firework info <类型>` | 查看某样式的层数、形状、颜色、拖尾/闪烁等 |
| `/firework reload` | 重载 `config.yml`，重建样式表；会停止进行中的烟花 |
| `/firework stop` | 停止全部进行中的烟花、待发射队列和 ActionBar 倒计时 |

别名 `+` 可以组合样式，例如：

```mcfunction
/firework star+burst ~ ~18 ~ 3 2 --interval 0.5
/firework creeper+heart ~ ~20 ~ 2 1
```

`random` 会随机选择一个已注册样式。组合时会检查爆炸层数是否超过 `max-layers`。

### 3.4 权限

| 权限 | 默认 | 说明 |
|---|---|---|
| `fireworkplus.use` | `true` | 玩家发射烟花；`help/list/info` 也向所有人开放 |
| `fireworkplus.admin` | `op` | 玩家执行 `reload` / `stop` |

控制台、RCON 和命令方块这类非玩家来源视为管理员来源，不受玩家权限检查阻断。普通玩家没有 `fireworkplus.admin` 时无法重载或停止。

### 3.5 示例

```mcfunction
# 默认：在头顶 18 格，2 秒后发射一发生存者（creeper）
/firework creeper

# 花开在绝对坐标，0 秒等待，立即升空
/firework star 100 64 200

# 2 秒后发射 3 发爱心，每发间隔 0.5 秒，带拖尾/闪烁
/firework heart ~ ~20 ~ 2 3 --interval 0.5 --trail --flicker

# 换成完全自定义颜色
/firework heart ~ ~20 ~ 2 1 --colors 红,#FF7AA2 --fade 白 --flicker

# 静音展示
/firework burst ~ ~20 ~ 0 1 --silent

# 主色红色、淡出粉紫的爆裂
/firework burst ~ ~20 ~ 0 1 --colors red --fade light_purple

# 组合样式
/firework star+burst ~ ~20 ~ 0 2 --interval 0.5 --fade none
```

---

## 4. 内置样式

### 原版 5 种形状

| ID | 名称 | 说明 |
|---|---|---|
| `small_ball` | 小球 | 1.20.1 Type 0 |
| `large_ball` | 大球 | 1.20.1 Type 1 |
| `star` | 星形 | 1.20.1 Type 2 |
| `creeper` | 苦力怕 | 1.20.1 Type 3 |
| `burst` | 爆裂 | 1.20.1 Type 4 |

### 扩展样式

| ID | 名称 | 说明 |
|---|---|---|
| `heart` | 爱心 | 两个相互垂直的爱心，前后左右都能看到心形 |
| `ring` | 圆环 | 带拖尾/闪烁的竖直圆环 |
| `double_ring` | 双环 | 两个垂直方向圆环 |
| `globe` | 地球 | 球面均匀光点，支持别名 `sphere` |
| `peony` | 牡丹 | 无拖尾的密集多色球面 |
| `chrysanthemum` | 菊花 | 金色长拖尾 |
| `willow` | 柳 | 低速、高重力、长寿命的下垂金色光点 |
| `snowflake` | 雪花 | 六角主臂 + 真实偏移分枝 |
| `cube` | 立方体 | 线框立方体 |
| `spiral` | 螺旋 | 双臂银河螺旋（俯视最清晰） |
| `palm` | 棕榈 | 七条向上伸展的棕榈枝 |
| `saturn` | 土星 | 金色星球 + 两条倾斜的冰蓝/浅金环带 |

配置文件默认还带一个可运行的自定义样式 `aurora`（极光，2 层：圆环 + 螺旋），所以启动时显示 **18 种样式**。

中文别名可用，例如 `苦力怕`、`爱心`、`圆环`、`雪花`、`土星`、`极光`。

---

## 5. 自定义样式

内置样式在代码中；`config.yml` 的 `styles:` 可以新增样式，也可以用同名 ID 覆盖内置样式。每个样式由若干 layer 组成：

```yaml
styles:
  my_heart:
    display-name: "&d我的爱心"
    description: "可任意修改颜色和层"
    aliases: [我的爱心]
    layers:
      - shape: heart
        count: 90
        speed: 0.55
        jitter: 0.02
        plane: xy
        colors: ["#FF4D6D", "#FF7AA2"]
        fade: ["#FFFFFF"]
        trail: true
        flicker: true
      - shape: custom
        speed: 0.5
        jitter: 0.02
        vectors:
          - [0.0, 1.0, 0.0]
          - [1.0, 0.0, 0.0]
          - [0.0, -1.0, 0.0]
          - [-1.0, 0.0, 0.0]
        colors: [红, 金, "#7FDBFF"]
        fade: [白]
        trail: true
```

layer 字段：

| 字段 | 说明 |
|---|---|
| `shape` | `small_ball`、`large_ball`、`star`、`creeper`、`burst`、`ring`、`heart`、`star5`、`sphere`、`cube`、`spiral`、`snowflake`、`palm`、`custom` |
| `colors` / `fade` | 主色 / 淡出色；支持颜色名、中文名和十六进制；`fade: []` 或省略默认不淡出 |
| `trail` / `flicker` | 是否拖尾 / 是否闪烁 |
| `count` | 过程形状采样粒子数，1..500；原版 5 种形状忽略此值 |
| `speed` | 过程形状基础速度 0.05..2.0；原版 5 种形状使用自身精确速度 |
| `scale` | 额外速度倍率 0.05..4.0，对所有层生效 |
| `jitter` | 径向随机抖动 0..1 |
| `gravity` | 重力值 0..1，默认 0.1 |
| `lifetime` | 基础寿命 8..400，实际再加 0..11 tick，默认 48 |
| `delay` | 当前层相对上一层的额外延迟 tick（0..200）；第一层的延迟不生效 |
| `plane` | `xy` / `xz` / `yz`，适用于 ring、heart、star5、snowflake |
| `yaw` | 绕 Y 轴旋转角度（度） |
| `tilt` | 绕 X 轴倾斜角度（度）；土星环带使用它从地面看呈椭圆 |
| `vectors` | 仅 `shape: custom`：`[[x,y,z], ...]`，最多 2000 个方向向量 |

默认层间 2 tick；`delay` 会在该默认间隔上再加 tick。多层样式在最后一层后 2 tick 结束；只要任一层有 `flicker`，Twinkle 音效再延后 15 tick。这个时间轴与原版多爆炸 NBT 一致。

修改 `config.yml` 后使用 `/firework reload`（或重启）。无效的样式会被跳过并写入日志，不会阻止其他样式或插件启动。

---

## 6. 1.12.2 的视觉映射与限制

1.12.2 客户端没有 1.20.1 的 `spark_0..7` 动画贴图、`flash` 粒子，也没有给彩色粒子单独设置 alpha 的协议字段。本插件采用：

| 1.20.1 效果 | 1.12.2 实现 |
|---|---|
| 彩色烟花火花（spark + 颜色） | `REDSTONE` 单粒子包，RGB 作为颜色；每 tick 按原版物理精确重发位置和当前颜色 |
| 火箭升空白色尾迹 | 原版 `FIREWORKS_SPARK`，每 tick 一颗，携带原版初速度 |
| 拖尾 Trail 子粒子 | 在父粒子轨迹上生成静止子粒子，颜色继承；网络上创建时与 8 tick 后各刷新一次，之后由客户端红石粒子自行淡出 |
| 闪烁 Flicker | 按原版 `(age + lifetime) / 3 % 2` 跳过隐藏阶段的数据包 |
| Flash | 用白色 `CRIT` 粒子群近似 1.20.1 的短暂爆闪；无法做到原版 `flash` 贴图的尺寸/透明度 |
| 淡出 FadeColors | 逐 tick 进行 20% 颜色插值，完全按原版；1.12.2 红石粒子没有 alpha，因此透明度衰减和 `spark_*` 贴图动画由客户端粒子自然收缩/颜色过渡近似 |
| 爆炸/发射音效 | 使用 1.12.2 同名音效事件 `entity.firework.*`；音量、音高与 16 格远近版本选择按原版 |

因此：**形状、粒子数量、运动、颜色、淡出颜色、拖尾/闪烁标志、多层时间轴和音效选择与 1.20.1 一致**；但 1.12.2 上无法做到完全相同的贴图和 alpha 透明效果。预览图由真实的 `ShapeSampler` 生成，展示 12 tick 时的主火花（不含拖尾子粒子和 1.12.2 的客户端粒子收尾），用于核对图案轮廓。

性能提示：每次爆炸的粒子都会按寿命逐 tick 发送，单发大型/拖尾样式的包量较高。`settings.max-active-particles`、`max-scheduled-fireworks`、`particle-view-distance` 可以限流。超出粒子上限时，整层会被跳过并在内部计数，避免半截图案。

---

## 7. 配置

主要设置都在 `config.yml` 的 `settings:` 下：

```yaml
settings:
  default-target-height: 18.0      # 无坐标时玩家上方的爆炸高度
  default-countdown: 2.0           # 无坐标时发射前等待秒数
  default-countdown-with-position: 0.0
  default-count: 1
  default-interval: 0.35
  max-count: 32
  max-countdown-seconds: 120.0
  max-interval-seconds: 10.0
  max-total-seconds: 300.0
  max-layers: 24
  max-active-particles: 20000
  max-scheduled-fireworks: 96
  particle-view-distance: 256.0
  sound-view-distance: 320.0
  rocket-enabled: true
  rocket-flight-ticks: 24          # 升空时间；0 才关闭升空阶段
  flash-enabled: true
  default-colors: [red, gold, aqua, green, blue, light_purple]
  default-fade-colors: []
```

- `max-total-seconds` 计算的是：第一发的发射前等待 + 后续发数间隔 + 升空时间。
- `max-active-particles` 只统计模拟主火花；拖尾子粒子也受它约束。
- `rocket-flight-ticks` 默认 24 tick；即使倒计时为 0，也会完整升空这 24 tick 后才爆炸。

---

## 8. 构建与测试

```powershell
# 使用 JDK 8
$env:JAVA_HOME = 'C:\path\to\jdk8'
.\gradlew.bat build
```

产物：`build/libs/fireworkplus-0.2.0.jar`。

- JUnit：`45` 个测试，覆盖颜色、5 种原版形状数量、扩展形状、雪花分枝、倾斜、延迟、命令语法、配置加载/覆盖、物理、淡出、闪烁、拖尾、多层时序、容量与取消。
- 端到端：真实 **Paper 1.12.2 build 1620** + `minecraft-protocol` 1.12.2 机器人。机器人实际执行玩家与命令方块命令，抓取 `world_particles`、`named_sound_effect` 和聊天/ActionBar 包。
- 测试服必须设置 `enable-command-block=true`，命令方块所在区块必须被玩家加载。最终验证正是按这两个条件执行的。

测试证据位于 [`docs/test-logs`](docs/test-logs)：

- [`bot-run-final.log`](docs/test-logs/bot-run-final.log)
- [`bot-result.json`](docs/test-logs/bot-result.json)
- [`junit-report.html`](docs/test-logs/junit-report.html) 及每个测试类的 XML

详细说明见 [`docs/TEST_REPORT.md`](docs/TEST_REPORT.md)。

---

## 9. 预览图

所有预览均由仓库中实际的形状采样代码生成，不是手绘示意图：

![全部样式正视图](docs/previews/contact_front_all.png)

![全部样式斜视图](docs/previews/contact_iso_all.png)

- 每个样式四视图（front/side/top/isometric）的 PDF：[`FireworkPlus_style_previews.pdf`](docs/previews/FireworkPlus_style_previews.pdf)
- 单个样式 PNG 位于 [`docs/previews`](docs/previews)，例如：
  - [苦力怕](docs/previews/shape_creeper.png)
  - [星形](docs/previews/shape_star.png)
  - [爱心](docs/previews/shape_heart.png)
  - [圆环](docs/previews/shape_ring.png)
  - [双环](docs/previews/shape_double_ring.png)
  - [雪花](docs/previews/shape_snowflake.png)
  - [螺旋](docs/previews/shape_spiral.png)
  - [棕榈](docs/previews/shape_palm.png)
  - [土星](docs/previews/shape_saturn.png)
  - [极光（config.yml 示例样式）](docs/previews/shape_aurora.png)

预览脚本：[`tools/preview/ShapePreviewDump.java`](tools/preview/ShapePreviewDump.java)、[`tools/preview/render_previews.py`](tools/preview/render_previews.py)。

---

## 10. 源码结构

```text
src/main/java/com/minec/fireworkplus/
  FireworkPlusPlugin.java        JavaPlugin 入口
  command/                       命令、解析器与请求对象
  config/                        settings 与样式加载
  style/                         样式、图层、形状枚举、内置样式
  sim/                           纯 Java 形状采样、粒子物理、时间轴（可单测）
  bukkit/                        1.12.2 NMS 粒子包、音效、ActionBar、调度适配
  util/                          颜色与向量
src/main/resources/
  plugin.yml
  config.yml
src/test/java/                   JUnit 4 测试
tools/preview/                   形状预览生成脚本
docs/                            预览与测试报告
```

核心设计是纯 Java 的 `FireworkSimulation` 不依赖 Bukkit；Bukkit 适配层只负责把抽象粒子/音效事件转换为 1.12.2 数据包。

---

## 11. License

This project is licensed under the **MIT License** — see [`LICENSE`](LICENSE).

Copyright (c) 2026 Lite-Galaxy3309.
