# Bill Tracker (记账本)

一款基于 Android Jetpack Compose 开发的本地记账应用，旨在提供纯净、流畅、美观的个人财务管理体验。本项目完全本地化运行，注重隐私与数据安全。

## ✨ 特性 (Features)

- **日历视图 (Calendar View)**: 直观查看每月的每日收支情况与建议消费可用余额。支持平滑贴手的月份切换动画，点击即可查看当日流水并进行快速补录。
- **统计图表 (Statistics)**: 采用 Material 3 现代堆叠卡片设计 (Layered Card Design)。内置饼图和收支趋势图，帮你清晰、直观地分析财务状况。
- **丝滑交互**: 深度集成了 Jetpack Compose 的动画能力 (如 `AnimatedContent`, `slideInHorizontally`, `fadeIn/fadeOut` 等)，提供符合日常直觉操作的丝滑过渡动效。
- **纯本地数据**: 依托于 Android Room 构建本地 SQLite 数据库，记录均留存本地，账单数据只属于你。
- **Material 3 体验**: 提供了新版的底部弹窗 (BottomSheet)、悬浮按钮定位以及自定义的可滑动日期范围选择器，移除了多余 Emoji 以保持严肃清爽的 UI 风格。

## 🛠️ 技术栈 (Tech Stack)

- **开发语言**: Kotlin (1.9.0)
- **UI 声明式框架**: Jetpack Compose (Material 3)
- **本地持久化存储**: Room (SQLite)
- **构建系统**: Gradle

## 🚀 编译与运行 (Build & Run)

确保你已经安装了较新的 Android Studio (或包含相应的 SDK Build Tools)：

1. 克隆 / 下载本项目到本地。
2. 使用 Android Studio 打开该工程。
3. 等待 Gradle 依赖同步完成。
4. 点击顶部的 `Run` 按钮，或者在终端中执行以下命令以构建 Debug 版本的 APK：

   ```bash
   ./gradlew assembleDebug
   ```

5. 如果连接了 Android 手机或已启动 AVD 模拟器，可直接安装：

   ```bash
   ./gradlew installDebug
   ```

## 📝 近期更新 (Recent Updates)
- 在统计屏幕 (StatsScreen) 引入了分层/块状设计的现代化视图。
- 为日历屏幕 (CalendarScreen) 的月份切换补充了丝滑的平移+淡入动画，并重构以维持视图树结构的稳定运行。
