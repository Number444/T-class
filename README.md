<div align="center">

# T课程表（T-class）

![GitHub Release](https://img.shields.io/github/v/release/Number444/T-class)
![GitHub Downloads (all assets, all releases)](https://img.shields.io/github/downloads/Number444/T-class/total)
![GitHub License](https://img.shields.io/github/license/Number444/T-class)
![GitHub Repo stars](https://img.shields.io/github/stars/Number444/T-class)

基于 [拾光课程表 (ShiGuangSchedule)](https://github.com/ShiGuangSchedule/shiguangschedule) 深度改造的 **HyperOS 4 柔光玻璃 + Miuix** 安卓个人版课程表。

</div>

> **衍生说明（Apache License 2.0）**  
> 本项目（包名 `com.four.tclass`）基于上游开源项目 [ShiGuangSchedule/shiguangschedule](https://github.com/ShiGuangSchedule/shiguangschedule)（`Copyright (C) 2025 XingHeYuZhuan`，[Apache License 2.0](LICENSE)）进行个人二次开发与界面重构。本项目完整保留上游 [LICENSE](LICENSE) 与原作者版权声明，与原项目及原作者无官方隶属或背书关系。

---

## 核心特性

### HyperOS 4 柔光玻璃 + Miuix 视觉体系
- **全量 Miuix 与 AGSL 玻璃重构**：基于 `Miuix` 与 Android AGSL 实时采样模糊/折射，重构主界面、底部悬浮导航栏、顶栏悬浮玻璃按钮、分段控制器、圆角分组卡片与全套设置二级页。
- **弹窗防遮挡**：一级页弹出玻璃对话框 / 底部弹窗时自动平滑隐藏底栏，避免操作按钮被导航栏遮挡且不触发底层列表跳动。
- **全场景深浅色适配**：应用内所有页面与桌面小组件均完整适配浅色 / 深色模式。

### 课表网格与个性化
- **课表磨砂胶囊框架**：左上角年份/周次采用圆角方形磨砂玻璃底板，顶栏星期/日期与左侧节次时间轴采用自适应长度磨砂玻璃胶囊，当日与当前节次配备微溢出玻璃透镜高亮。
- **无缝顶部背景**：课表内容与自定义壁纸无缝延伸至顶部状态栏区域，消除顶栏与网格间的视觉切割感。
- **壁纸高斯模糊**：个性化设置新增背景壁纸高斯模糊度滑块（`0–30 dp`），兼顾壁纸氛围感与课程文字可读性。
- **细粒度外观定制**：支持自定义格子高度、圆角、间距、透明度、课程块配色、文字样式以及自定义壁纸。

### 桌面小组件
- 全部 **4 款桌面小组件**同步适配 HyperOS 4 柔光玻璃质感，支持深浅色模式与明日预告（除 2×1 超小组件外）。

### 课程导入、同步与管理
- **AI 识图 JSON 导入**：内置专用 Prompt（一键复制）→ 将课表截图交给任意大模型生成 JSON → 粘贴后自动剥离 Markdown 代码块与冗余文本并校验 → 预览课表摘要，支持新建课表或覆盖已有课表。
- **教务适配自动同步**：首次进入教务适配页自动从国内镜像拉取最新在线教务适配库（优先 ITDONG 镜像，失败自动回退 Gitee），一键导入高校课程与作息时间。
- **多格式备份与导出**：支持 JSON 导入/导出、通用 `.ics` 日程导出、系统日历同步与 WebDAV 云备份。
- **多课表与提醒**：支持多课表独立绑定作息时间与起始星期、全局课程管理、课程提醒与上课自动勿扰/静音、法定节假日自动同步。

---

## 下载与安装

前往 [Releases](https://github.com/Number444/T-class/releases) 下载对应设备架构的安装包：

| 安装包 | 适用设备 |
| :--- | :--- |
| `T-class-v*-arm64-v8a-release.apk` | 绝大多数现代安卓手机（**推荐**） |
| `T-class-v*-armeabi-v7a-release.apk` | 旧款 32 位 ARM 安卓设备 |
| `T-class-v*-x86_64-release.apk` | 安卓模拟器 / x86_64 设备 |

- **系统要求**：Android 8.0 及以上（AGSL 实时玻璃模糊效果推荐 Android 13+）。
- **独立包名共存**：使用独立包名 `com.four.tclass`，可与原版拾光课程表共存安装，互不覆盖数据。

---

## 从源码构建

需要 **JDK 21** 与 Android SDK：

```bash
./gradlew :androidApp:assembleRelease --max-workers=8
```

构建产物位于 `androidApp/build/outputs/apk/release/`。

---

## 致谢与上游项目

感谢原作者及社区贡献者的开源工作：

- 上游原项目：[ShiGuangSchedule/shiguangschedule](https://github.com/ShiGuangSchedule/shiguangschedule)
- 教务适配脚本仓库：[ShiGuangSchedule/shiguang_warehouse](https://github.com/ShiGuangSchedule/shiguang_warehouse)
- 适配文档 Wiki：[ShiGuangSchedule/shiguangschedule/wiki](https://github.com/ShiGuangSchedule/shiguangschedule/wiki)

## 开源协议

本项目遵循 [Apache License 2.0](LICENSE) 开源协议。
