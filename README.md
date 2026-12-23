# 灵绘描图 (PicoTracePaper)

基于 **PICO Spatial SDK 6.3.4（Android / Kotlin / SpatialUI）** 开发的 MR 透视描图与字帖临摹应用。在真实纸面上方通过透视（VST）叠加参考图、线稿或传统练字格，帮助用户轻松完成手绘描摹与硬笔/毛笔练字。

## 核心功能

### 1. 双模式透视描图
- **Planar 悬浮透明画板**：关闭窗口默认材质底（`materialbackground = 0`），自动隐藏标题栏，直接悬浮在真实纸面与画板上。
- **3D 桌面投射模式（Mixed MR Stage）**：以真实物理尺寸（默认 A4 宽度 `0.297 m`）将透明线稿或字帖投射为 3D 平面，支持 **平铺桌面 90° / 画板 30° / 墙面 0°** 快捷倾角、距离、高度、偏航与旋转微调及姿态锁定。

### 2. 图库、在线公有领域图库与本地图片导入
- 内置 8 款高分辨率矢量线稿模板：柴犬线稿、玫瑰枝叶、樱花折枝、凤蝶标本、古典拱门、咖啡拉花、几何静物、人物比例。
- **在线名画/素描图库**：免 Key 接入 **Art Institute of Chicago API**（CC0 公有领域），原生 `HttpURLConnection` + `LruCache` 内存缓存，支持关键词搜索与快捷词（`drawing` / `flower` / `bird` / `portrait` / `japanese print`）一键导入 1200px 作品。
- 支持通过系统文件/相册选择器（`ACTION_OPEN_DOCUMENT`）导入本地图片。

### 3. 实时图像处理滤镜
- 支持 **原图 / 线稿（Sobel 边缘提取）/ 二值 / 灰度 / 反色** 5 种模式。
- 可调线条阈值、对比度、**白色背景透明（仅保留线条）**，以及 6 种线条染色（原色 / 墨黑 / 炭灰 / 荧光青 / 暖红 / 纯白）。

### 4. 字帖描红与春联临摹
- **开源书法字体（SIL OFL 1.1）**：内置 **马善政毛笔楷书** 与 **钟齐志莽行书**（详见 `THIRD_PARTY_NOTICES.md`）。
- **字帖描红**：7 套内置范本 + 自定义文字（单字自动满版），6 种格型（无格 / 田字格 / 米字格 / 九宫格 / 回宫格 / 横线格），淡色描红 / 空心轮廓。
- **春联临摹**：6 副内置春联 + 自定义上联/下联/横批，支持上联、下联、横批（传统右起）、福字斗方（支持倒福）及全副预览；提供透明描金 / 透明墨黑 / 透明纯白 / 红底描金配色。

### 5. 对齐与防误触
- 支持单指拖拽、双指缩放/旋转，以及工具栏精调（透明度、缩放、旋转 `-1° / +1° / 90°`、水平/垂直翻转）。
- 支持 **原生平面检测自动吸附桌面**（`PlaneTrackingManager` + `PlaneAnchor`，优先识别 `TABLE` 语义平面并平铺于桌面 `+4 mm` 处）。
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
│       │   ├── graphics/
│       │   │   ├── CopybookRenderer.kt     # 字帖与练字格渲染引擎
│       │   │   ├── CoupletRenderer.kt      # 春联与福字斗方渲染引擎
│       │   │   ├── TraceImageProcessor.kt  # Sobel 线稿提取与图像处理
│       │   │   └── TraceTemplates.kt       # 内置 8 款矢量线稿模板
│       │   ├── model/TraceModels.kt        # 状态与枚举定义
│       │   ├── network/
│       │   │   └── ArticApiClient.kt       # Art Institute of Chicago 公有领域图库客户端
│       │   ├── platform/                   # LaunchActivity / Application / 权限与图片选择桥接
│       │   ├── stage/DeskProjectionStage.kt# Mixed MR 3D 桌面自动吸附与投影舞台
│       │   ├── state/TraceStateStore.kt    # 全局共享状态（StateFlow）
│       │   └── ui/                         # TraceCanvas / ControlDock（原生 OS 6 毛玻璃 UI）
│       ├── res/                            # 应用图标、3D 图层/SDF 资源与字符串
│       └── AndroidManifest.xml
├── gradle/                                 # Gradle Wrapper 与依赖目录（libs.versions.toml）
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew / gradlew.bat
├── vibelab.yaml                            # PICO VibeLab 应用配置
└── README.md
```

## 技术栈与构建

- **SDK**：PICO Spatial SDK `6.3.4`（Android `minSdk 35` / `targetSdk 35`，`arm64-v8a`）
- **语言与 UI**：Kotlin `2.1.20` + SpatialUI / Jetpack Compose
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
