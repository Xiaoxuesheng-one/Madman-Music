# 悦听音乐（YueTing Music）

> Android 音乐播放应用 · Kotlin + Jetpack Compose (Material 3) + Room + Media3/ExoPlayer · MVVM
> 已按《移动端音乐APP开发文档》V1.0（2026-12-25）完成对齐与补充修改，并于 v1.4.0 完成五项体验优化，当前版本 **v1.4.0**。
> 仓库：`Xiaoxuesheng-one/Madman-Music` · 默认分支 `main` · 公开仓库

## 一、项目简介

「悦听音乐」是一款覆盖 **发现 → 播放 → 收藏 → 离线收听** 完整闭环的 Android 音乐应用：

- 首页四级内容层级（每日推荐 hero 单一焦点 → 猜你喜欢 → 发现聚合 Tab → 最近播放）；
- 全屏播放页（模糊封面背景 + 旋转黑胶 + 琥珀播放键 + 歌词偏移校正 + **底部直接操作栏**：收藏/下载/加入歌单/歌词）与全局迷你播放条（实时进度线）；
- 我的页 Tab 枢纽（我的收藏 / 我的歌单 / 离线与上传）统一内容管理，消除功能交叉；
- 曲库浏览（曲风筛选 / 排序 / 榜单 / 新歌上架）、搜索（防抖联想 / 热搜 / 歌词维度 / 仅搜本地）；
- 歌单管理（创建 / 编辑 / 删除 / 曲目排序 / 批量添加）、收藏（独立 Favorite 实体）；
- 离线缓存（下载队列 / 容量上限 / LRU 淘汰 / 仅 Wi-Fi 策略）、音频上传（白名单校验 / 进度 / 取消重试）；
- 播放状态机（IDLE→LOADING→READY→PLAYING⇄PAUSED→…→ERROR）与统一错误码（E_*）；
- 播放状态持久化续播、偏好中心（主题 / 音质 / 个性化开关 / 歌词偏移）、首次启动引导与隐私说明。

界面为独立品牌视觉语言（v1.4.0）：**Aurora Teal `#00A896` + Amber `#FFB703`** 双品牌色、波形视觉母题、青黑播放页、白卡浅青灰底；保留成熟交互骨架（黑胶播放页、迷你条、宽播放钮）。演示音源为内置合法合成音频（`app/src/main/assets/music/`，8 段 WAV）与程序化生成封面，无版权风险。

## 二、功能模块（对应开发文档 M1–M11）

| 模块 | 实现位置 | 说明 |
|---|---|---|
| M1 音乐播放 | `player/PlaybackService` | Media3 前台服务、解码、seek、倍速位预留、缓冲态 |
| M2 曲库与歌单 | `data/` + `ui/library` `ui/playlist` | 曲目元数据唯一来源；歌单 CRUD / 排序 / 收藏 |
| M3 搜索 | `ui/search` | 防抖 300ms、请求取消、去重、历史、热词、歌词维度 |
| M4 歌词 | `util/LyricsProvider` + 播放页 | 时间轴同步、偏移持久化校正 |
| M5 音频上传 | `ui/downloads` + `data/UploadTaskRow` | 格式/大小白名单、进度、取消、重试 |
| M6 离线缓存 | `data/MusicRepository`（CacheEntry） | 队列、200MB 上限、LRU、Wi-Fi 策略、E_QUOTA |
| M7 播放控制 | MediaSession + 通知 | 通知栏/锁屏/媒体键、元数据下发 |
| M8 用户偏好 | `preferences` 表 | 主题/音质/个性化/循环模式/歌词偏移 |
| M9 推荐服务 | `util/Recommendations` + feedback | 编辑位+规则推荐、不感兴趣反馈、个性化开关 |
| M10 认证与同步 | 路线图 | 客户端预留墓碑删除与版本字段，云同步待服务端 |
| M11 平台适配 | `data/NetworkMonitor` 等 | 网络状态、前台服务、权限最小化 |

页面覆盖 P01 引导、P02 首页、P03 曲库、P04 搜索、P05 播放页、P06 迷你条/队列、P07 歌单详情、P08 我的歌单与收藏、P09 个人中心、P10 设置与缓存、P12 上传与下载管理。

## 三、版本与变更记录

| 版本 | 变更 |
|---|---|
| v1.4.0 | 体验优化五件套：首页四级内容层级；播放页直接操作栏；我的页 Tab 枢纽统一内容管理；搜索-推荐联动闭环（相关推荐/收藏曲风词/搜索信号回灌）；独立品牌视觉（Aurora Teal+Amber、波形母题、青黑播放页） |
| v1.3.0 | 对齐开发文档 V1.0：数据模型对齐（Favorite 独立实体、Track 扩展字段、CacheEntry 字段、SearchHistory/Preference/UploadTask/Feedback/PlaybackState 表、Room v1→v2 迁移）；播放状态机与 E_* 错误码；续播恢复；歌词偏移；缓存容量/LRU/清理；上传任务；推荐反馈与个性化开关；P01/P03/P06/P10/P12 页面补齐；搜索歌词维度与历史单条删除；歌单排序与批量操作；主题三态 |
| v1.2.0 | 网易云风格视觉重构：红色品牌规范、黑胶播放页、迷你条进度线、宽播放钮+圆图标操作行、卡片与封面重做 |
| v1.1.0 | 四模块基础功能：播放与发现、歌单管理、搜索与推荐、收藏与离线 |

## 四、目录结构

```
YueTingMusic/
├── app/src/main/
│   ├── java/com/yueting/music/
│   │   ├── data/          # Room 实体/DAO/迁移/仓库（M2/M3/M6/M8/M9 数据侧）
│   │   ├── player/        # PlaybackService、状态机、错误码、队列状态、续播
│   │   ├── download/      # 下载队列与音质设置
│   │   ├── util/          # 推荐算法、歌词、封面缓存、格式化
│   │   └── ui/            # home/library/playlist/search/mine/downloads/
│   │                      # player/queue/settings/components/theme
│   ├── assets/music/      # 内置演示音源（8 段合成 WAV）
│   └── res/               # 封面 drawable、主题、图标
├── docs/                  # 产品设计方案、开发文档 V1.0（对齐基线）
├── build.gradle.kts / settings.gradle.kts / gradle.properties
└── gradlew(.bat)          # Gradle Wrapper 8.9
```

## 五、构建与安装

环境要求：JDK 17、Android SDK（platform 34 / build-tools 34）、Gradle 8.9（或 Wrapper）。

```bash
# 编译 debug APK
./gradlew assembleDebug            # Windows: gradlew.bat assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk（已被 .gitignore 排除，不入库）

# 安装到设备/模拟器（Android 8.0+，API 26+）
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.yueting.music/.MainActivity
```

本机参考工具链（D 盘）：`D:\Software\Android\{SDK,jdk17,gradle-8.9}`，环境变量 `ANDROID_HOME / JAVA_HOME / GRADLE_USER_HOME` 均指向 D 盘；模拟器 AVD：`YueTing`（Pixel 5 / API 34 / google_apis x86_64 / WHPX 加速）。

**CI 自动构建**：`.github/workflows/android-ci.yml` 在 push main / 推送 tag / 手动 dispatch 时自动构建 debug APK 并上传 Workflow Artifact；推送 `v*` tag 时自动将 APK 附到对应 GitHub Release（如 v1.4.0 的 `app-debug.apk`）。APK 属构建产物，按 `.gitignore` 策略不入库、仅经 Release/Artifact 分发。

## 六、与《移动端音乐APP开发文档》V1.0 的对应关系

| 文档章节 | 本仓库实现 |
|---|---|
| 2 平台能力边界 | Android 主端全能力；前台服务+通知后台播放；离线缓存含配额与 LRU |
| 4.2 模块划分 M1–M11 | 见「二、功能模块」表；M10 云同步列路线图 |
| 4.4 页面 P01–P12 | 全部落地（P11 登录随 M10 路线图） |
| 5.2/5.3 数据模型 | Track/Playlist/Favorite/Lyric/Preference/CacheEntry/PlaybackState + User 预留；snake_case 与本地 Room 映射见 `data/Entities.kt` |
| 7.3 状态机与错误码 | `player/PlaybackStatus.kt`、`PlaybackErrorCode` |
| 7.4 权限与异常 | 最小权限（通知按需申请）；E_* 异常矩阵映射见播放服务与仓库层 |
| 9 验收清单 | v1.3.0 模拟器实测：P01/P03/P08/P09/P10/P12、续播、歌单排序、批量操作；v1.4.0 实测：首页层级、播放页操作栏、我的页枢纽、搜索联动、新品牌色 |
| 9.5/路线图 | 账号云同步、真实个性化模型、服务端 entitlements/DRM、iPhone 网页版对照端 |

详细对齐说明见 `docs/悦听音乐APP产品设计方案.md` 第九章；v1.4.0 五项体验优化说明见第十章。

## 七、合规声明

仅处理合法授权音源与用户自有/上传音频；不含 DRM 绕过与盗版分发；播放/搜索历史仅存储于本设备，可在「设置」中清除。
