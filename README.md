<div align="center">

# T课程表（T-class）

![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)
![Version](https://img.shields.io/badge/Release-v0.2.3-0A84FF.svg)
![Platform](https://img.shields.io/badge/Platform-Android_8.0%2B-3DDC84.svg)
![Host](https://img.shields.io/badge/CNB-Primary-FF6A00.svg)

基于 [拾光课程表 (ShiGuangSchedule)](https://github.com/ShiGuangSchedule/shiguangschedule) 深度改造的 **HyperOS 4 柔光玻璃 + Miuix** 安卓个人版课程表。

[CNB 主站 / Releases](https://cnb.cool/Number4444/T-class/-/releases) · [GitHub 镜像](https://github.com/Number444/T-class)

</div>

> **衍生说明（Apache License 2.0）**  
> 本项目（包名 `com.four.tclass`）基于上游开源项目 [ShiGuangSchedule/shiguangschedule](https://github.com/ShiGuangSchedule/shiguangschedule)（`Copyright (C) 2025 XingHeYuZhuan`，[Apache License 2.0](LICENSE)）进行个人二次开发与界面重构。本项目完整保留上游 [LICENSE](LICENSE) 与原作者版权声明，与原项目及原作者无官方隶属或背书关系。

---

## 界面预览

### 浅色模式（Light）

| 周课表 | 今日课表 | 课表设置 |
| :---: | :---: | :---: |
| <img src="picture/tclass/weekly_light.png" alt="周课表（浅色）" width="240" /> | <img src="picture/tclass/today_light.png" alt="今日课表（浅色）" width="240" /> | <img src="picture/tclass/settings_light.png" alt="课表设置（浅色）" width="240" /> |

### 深色模式（Dark）

| 周课表 | 今日课表 | 课表设置 |
| :---: | :---: | :---: |
| <img src="picture/tclass/weekly_dark.png" alt="周课表（深色）" width="240" /> | <img src="picture/tclass/today_dark.png" alt="今日课表（深色）" width="240" /> | <img src="picture/tclass/settings_dark.png" alt="课表设置（深色）" width="240" /> |

---

## 核心特性

### HyperOS 4 柔光玻璃 + Miuix 视觉体系
- **全量 Miuix 与 AGSL 玻璃重构**：基于 `Miuix` 与 Android AGSL 实时采样模糊/折射，重构主界面、底部悬浮胶囊导航栏、顶栏悬浮玻璃按钮、分段控制器、圆角分组卡片、`24.dp` 悬浮圆角胶囊 Snackbar 与全套设置二级页。
- **首页三位置自然平移**：将「今日 / 课表 / 设置」统一收进单画布 `HorizontalPager`，由底部柔光玻璃胶囊栏驱动无过冲弹簧平移（跨页自然滑过中间课表页），三页常驻零重建且不与课表页左右切周冲突。
- **弹窗防遮挡**：一级页弹出玻璃对话框 / 底部弹窗时自动平滑隐藏底栏，避免操作按钮被导航栏遮挡且不触发底层列表跳动。
- **全场景深浅色适配**：应用内所有页面与桌面小组件均完整适配浅色 / 深色模式。

### 课表网格与个性化
- **课表磨砂胶囊框架**：左上角年份/周次采用圆角方形磨砂玻璃底板，顶栏星期/日期与左侧节次时间轴采用自适应长度磨砂玻璃胶囊，当日采用内嵌 `14.dp` 圆角胶囊高亮，当前节次配备高亮边框与时间线提示。
- **无缝顶部背景**：课表内容与自定义壁纸无缝延伸至顶部状态栏区域，消除顶栏与网格间的视觉切割感。
- **壁纸高斯模糊**：个性化设置新增背景壁纸高斯模糊度滑块（`0–30 dp`），兼顾壁纸氛围感与课程文字可读性。
- **细粒度外观定制**：支持自定义格子高度、圆角、间距、透明度、课程块配色、文字样式以及自定义壁纸；未设置开学日期时日期选择器默认定位至本周一。

### 桌面小组件
- 全部 **4 款桌面小组件**同步适配 HyperOS 4 柔光玻璃质感，支持深浅色模式与明日预告（除 2×1 超小组件外）。

### 课程导入、同步与管理
- **AI 识图 JSON 导入**：内置专用 Prompt（一键复制）→ 将课表截图交给任意大模型生成 JSON → 粘贴后自动剥离 Markdown 代码块与冗余文本并校验 → 预览课表摘要，支持新建课表或覆盖已有课表。
- **教务适配自动同步**：直接连通拾光官方在线教务适配库（优先国内镜像，失败自动回退），实时共享上游高校适配脚本，一键导入课程与作息时间。
- **多格式备份与导出**：支持 JSON 导入/导出、通用 `.ics` 日程导出、系统日历同步与 WebDAV 云备份。
- **多课表与提醒**：支持多课表独立绑定作息时间与起始星期、全局课程管理、课程提醒与上课自动勿扰/静音、法定节假日自动同步。

---

## 下载与安装

前往 [CNB Releases](https://cnb.cool/Number4444/T-class/-/releases)（主站直连）或 [GitHub Releases](https://github.com/Number444/T-class/releases)（每日自动镜像）下载对应架构安装包：

| 安装包 | 适用设备 | 最新版直链（CNB） |
| :--- | :--- | :--- |
| `T-class-v*-arm64-v8a-release.apk` | 绝大多数现代安卓手机（**推荐**） | [下载 arm64-v8a](https://cnb.cool/Number4444/T-class/-/releases/latest/download/T-class-v0.2.3-arm64-v8a-release.apk) |
| `T-class-v*-armeabi-v7a-release.apk` | 旧款 32 位 ARM 安卓设备 | [下载 armeabi-v7a](https://cnb.cool/Number4444/T-class/-/releases/latest/download/T-class-v0.2.3-armeabi-v7a-release.apk) |
| `T-class-v*-x86_64-release.apk` | 安卓模拟器 / x86_64 设备 | [下载 x86_64](https://cnb.cool/Number4444/T-class/-/releases/latest/download/T-class-v0.2.3-x86_64-release.apk) |
| `SHA256SUMS.txt` | 安装包完整性校验清单 | [下载 SHA256SUMS](https://cnb.cool/Number4444/T-class/-/releases/latest/download/SHA256SUMS.txt) |

- **系统要求**：Android 8.0 及以上（AGSL 实时玻璃模糊效果推荐 Android 13+）。
- **独立包名共存**：使用独立包名 `com.four.tclass`，可与原版拾光课程表共存安装，互不覆盖数据；同系列版本支持原地覆盖升级。

---

## 从源码构建

需要 **JDK 21** 与 Android SDK：

```bash
# 运行核心单元测试
./gradlew :shared:jvmTest --max-workers=8

# 构建 Release 分架构 APK
./gradlew :androidApp:assembleRelease --max-workers=8
```

构建产物位于 `androidApp/build/outputs/apk/release/`。

---

## 致谢与上游项目

感谢原作者及社区贡献者的开源工作：

- 上游原项目：[ShiGuangSchedule/shiguangschedule](https://github.com/ShiGuangSchedule/shiguangschedule)
- 教务适配脚本仓库：[XingHeYuZhuan/shiguang_warehouse](https://github.com/XingHeYuZhuan/shiguang_warehouse)
- 适配文档 Wiki：[ShiGuangSchedule/shiguangschedule/wiki](https://github.com/ShiGuangSchedule/shiguangschedule/wiki)

## 开源协议

本项目遵循 [Apache License 2.0](LICENSE) 开源协议。
