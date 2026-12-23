# 灵绘描图 (PicoTracePaper)

基于 **PICO Spatial SDK 6.3.4（Android / Kotlin / SpatialUI）** 开发的 MR 透视描图、字帖临摹、春联书写与壁画上墙应用。在真实纸面或墙面上通过透视（VST）叠加参考图、线稿、字帖笔顺或春联，并支持原生平面检测自动吸附。

## 核心功能

### 1. 双模式透视与壁画上墙（Mixed MR Stage）
- **Planar 悬浮透明画板**：关闭窗口默认材质底（`materialbackground = 0`），自动隐藏标题栏，直接悬浮在真实纸面与画板上。
- **桌面描图模式（`DESK`）**：自动识别 `TABLE` 语义桌面 / 水平面并平铺吸附在桌面 `+4 mm` 处（宽度 `0.12m – 0.90m`）。
- **大型壁画 / 涂鸦上墙模式（`WALL_MURAL`）**：自动识别 `WALL` 语义墙面 / 垂直面并吸附在墙面 `+8 mm` 处；参数上限放开至 **宽度 `0.50m – 5.00m`、距离 `0.50m – 5.00m`、偏移 `±2.00m`**；支持 `1.5m / 2.5m / 4.0m` 快捷尺寸、**四角 L 型定位角标 + 十字准星 + 物理米尺虚线网格**（`0.25m / 0.5m / 1m`）、一键荧光青/纯白高对比线条，以及锁定冻结防漂移。

### 2. 图库、在线公有领域图库与本地图片导入
- 内置 8 款原创矢量线稿模板：柴犬线稿、玫瑰枝叶、樱花折枝、凤蝶标本、古典拱门、咖啡拉花、几何静物、人物比例。
- **在线名画/素描图库**：免 API Key 接入 **Art Institute of Chicago API**（CC0 公有领域），零第三方库（原生 `HttpURLConnection` + `LruCache`），支持关键词搜索与快捷词（`drawing` / `flower` / `bird` / `portrait` / `japanese print`）；桌面模式导入 `1200px`，壁画模式优先导入 `2400px`（失败自动降级 `1200px`）。
- 支持通过系统文件/相册选择器（`ACTION_OPEN_DOCUMENT`）导入本地图片。

### 3. 实时图像处理滤镜
- 支持 **原图 / 线稿（Sobel 边缘提取）/ 二值 / 灰度 / 反色** 5 种模式。
- 可调线条阈值、对比度、**白色背景透明（仅保留线条）**，以及 6 种线条染色（原色 / 墨黑 / 炭灰 / 荧光青 / 暖红 / 纯白）。

### 4. 字帖描红、笔顺引导与春联临摹
- **开源书法字体（SIL OFL 1.1）**：内置 **马善政毛笔楷书** 与 **钟齐志莽行书**（详见 `THIRD_PARTY_NOTICES.md`）。
- **字帖描红**：7 套内置范本 + 自定义文字（单字自动满版），6 种格型（无格 / 田字格 / 米字格 / 九宫格 / 回宫格 / 横线格），淡色描红 / 空心轮廓。
- **笔顺编号 / 逐笔高亮描红**：接入开源 **hanzi-writer-data**（内存 `LruCache` + `cacheDir` 磁盘两级缓存，失败后 30 秒冷却自动重试，非汉字/离线自动降级为字体渲染），支持笔顺编号显示与 **上一笔 / 下一笔 / 全部** 逐笔引导。
- **春联临摹**：6 副内置春联 + 自定义上联/下联/横批，支持上联、下联、横批（传统右起）、福字斗方（支持倒福）及全副预览；提供透明描金 / 透明墨黑 / 透明纯白 / 红底描金配色。

### 5. 对齐与防误触
- 支持单指拖拽、双指缩放/旋转，以及工具栏精调（透明度、缩放、旋转 `-1° / +1° / 90°`、水平/垂直翻转）。
- 提供纸张比例角标（自由 / A4 竖 / A4 横 / A5 竖 / 1:1）与比例网格（三分法 / 4×4 / 8×8）。
- 支持 **纯净透视（Ghost Mode）** 与 **锁定描图**（锁定时收起面板并屏蔽画布手势，防止临摹误触）。

## 目录结构

```text
PicoTracePaper/
├── app/
│   └── src/main/
│       ├── assets/fonts/                   # 内置 SIL OFL 1.1 书法字体（马善政楷书、志莽行书）
│       ├── java/com/pico/tracepaper/
│       │   ├── Main.kt                     # Spatial 容器与 Stage 入口
│       │   ├── content/HomePage.kt         # 主页面与 Stage 生命周期管理
│       │   ├── data/
│       │   │   └── HanziStrokeRepository.kt# hanzi-writer-data 笔顺拉取、两级缓存与失败冷却重试
│       │   ├── graphics/
│       │   │   ├── CopybookRenderer.kt     # 字帖、练字格与笔顺渲染引擎
│       │   │   ├── CoupletRenderer.kt      # 春联与福字斗方渲染引擎
│       │   │   ├── TraceImageProcessor.kt  # Sobel 线稿提取与图像处理
│       │   │   └── TraceTemplates.kt       # 内置 8 款矢量线稿模板
│       │   ├── model/TraceModels.kt        # 状态与枚举定义
│       │   ├── network/
│       │   │   └── ArticApiClient.kt       # Art Institute of Chicago 公有领域图库客户端
│       │   ├── platform/                   # LaunchActivity / Application / 权限与图片选择桥接
│       │   ├── stage/DeskProjectionStage.kt# Mixed MR 桌面/墙面自动吸附与壁画校准舞台
│       │   ├── state/TraceStateStore.kt    # 全局共享状态（StateFlow）
│       │   └── ui/
│       │       ├── ControlDock.kt          # 顶部工具栏、面板外壳、Tab 栏与路由分发
│       │       ├── TraceCanvas.kt          # 透明交互式描图画布
│       │       ├── components/
│       │       │   └── DockComponents.kt   # 复用卡片、滑杆、开关与色彩常量
│       │       └── tabs/
│       │           ├── ImageTab.kt         # 内置模板、本地导入与在线图库
│       │           ├── CopybookTab.kt      # 字帖与笔顺引导
│       │           ├── CoupletTab.kt       # 春联临摹
│       │           ├── FilterTab.kt        # 滤镜与线条配色
│       │           ├── LayoutTab.kt        # 构图网格与纸张比例
│       │           └── StageTab.kt         # 桌面投射 / 壁画涂鸦模式
│       ├── res/                            # 应用图标、3D 图层/SDF 资源与字符串
│       └── AndroidManifest.xml
├── gradle/                                 # Gradle Wrapper 与依赖目录（libs.versions.toml）
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew / gradlew.bat
├── THIRD_PARTY_NOTICES.md                  # 开源字体许可证声明
├── vibelab.yaml                            # PICO VibeLab 应用配置
└── README.md
```

## 技术栈与构建

- **SDK**：PICO Spatial SDK `6.3.4`（Android `minSdk 35` / `targetSdk 35`，`arm64-v8a`）
- **语言与 UI**：Kotlin `2.1.20` + PICO OS 6 原生 SpatialUI（单层 `Material.Regular` 磨砂玻璃）
- **网络与数据**：零第三方网络/图片库，使用原生 `HttpURLConnection` + `org.json.JSONObject` + `BitmapFactory` + `LruCache`
- **构建工具**：Gradle Wrapper（AGP `8.13.2`）

```bash
# 调试构建
./gradlew assembleDebug

# 发布构建（VibeLab 云端打包标准命令）
./gradlew assembleRelease
```

Windows PowerShell 下请使用 `.\gradlew.bat assembleDebug` / `.\gradlew.bat assembleRelease`。

## 许可证与说明

本仓库遵循 PICO VibeLab 代码提交规范，根目录即为 Android Spatial 工程根目录，保留完整 `gradle/` 与 Wrapper 文件，不包含 `local.properties`、`*.apk`、密钥文件及 `.vibelab/` 本地缓存。
