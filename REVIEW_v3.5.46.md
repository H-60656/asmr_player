# ASMR 播放器 v3.5.46 审查说明

## 版本

- versionCode 133
- versionName 3.5.46
- 包名 com.asmr.player

## 本次需求

播放中、下载中或退到后台时，应用仍能自动发现字幕并预翻译，不再只依赖前台播放页手动触发。

## 实现

### 1. 串行预翻译队列

`player/QueueSubtitlePrefetcher.kt`

- 新增 `PrefetchQueue`，按 URL 去重，成功的 URL 保持 active，失败才释放以便重试。
- 队列上限 64，超限时后台任务直接拒绝，下一轮扫描重试，避免一次性塞入整库。
- 新增单一 `drain` 协程：同一时间只执行一条字幕翻译，避免每 60 秒重复触发后产生大量并行翻译。
- 新增优先级：当前播放项进 priority 队列，后台下载/其余队列进 normal 队列；满队列时后台项让位，当前播放项优先。
- `reset()` 清空 pending 与 active，供清理翻译缓存时调用。

### 2. 下载完成后的后台检测

`player/TranslationBackgroundMonitor.kt`、`AsmrApp.kt`

- 应用启动后启动独立 IO 协程，每 60 秒读取一次下载库。
- 仅在 `autoTranslateJapanese` 开启且翻译配置 `ready` 时执行。
- 扫描 `state == DONE` 的下载项，取 `scripts`；没有 `scripts` 时回退到 `scriptPath`，生成 `file://` 或保留 `content:` URI。
- 复用现有 `SubtitleTranslationCache` 整份缓存判定，命中缓存不会重复翻译。

### 3. 播放服务后台检测

`player/PlaybackService.kt`

- `onCreate` 在 `restoreSession()` 之后启动 60 秒周期任务。
- 每轮读取当前播放队列，当前 `currentMediaItemIndex` 作为第一优先项，其余作为普通项。
- 服务由 `mediaPlayback` 前台服务承载，退到后台但仍在播放时周期任务继续。

### 4. 下载服务完成触发

`download/DownloadService.kt`

- 单个音频下载成功后立即以 `DONE` 状态触发一次预翻译。
- 与下载入队前的 `prefetchTracks` 形成两道触发，避免只依赖入队时刻。

### 5. 缓存清理联动

`ui/screens/settings/SettingsViewModel.kt`

- 清理字幕翻译缓存时同步 `QueueSubtitlePrefetcher.reset()`，避免 active 集合继续挡住已清空缓存的重译。

## 自检中发现并修复的问题

1. `PlaybackService.startBackgroundTranslation()` 最初放在 `player` 初始化之前，协程在主线程立即执行会访问未初始化的 `player`；已移到 `restoreSession()` 之后。
2. 每次触发都 `scope.launch` 遍历全部队列，多个周期会叠加出大量并行翻译；已改为单 drain + 有界队列。
3. 同一 URL 在多次扫描中重复入队；已用 active 集合在入队阶段去重。
4. 下载库较大时当前播放项排在后台任务之后；已增加 priority 队列，当前项优先且可挤掉普通项。
5. `scriptPath` 已是 `file://` 时会被再次拼前缀；已按 `content:` / `file:` / 普通路径分支处理。
6. 单条字幕异常会终止整个 drain 协程并让 active 永久占位；已用 `runCatching` 隔离到单条，失败释放 active。

## 测试

新增单测：

- `player/DownloadPrefetchTrackTest.kt`
  - 远端 scripts 保留并识别语言
  - 本地 `scriptPath` 生成 `file://`
  - 已是 `file://` 不重复加前缀
  - `content:` URI 保留
  - 无字幕返回 null
  - 后台扫描只取 DONE 且带字幕的下载项
- `player/PrefetchQueueTest.kt`
  - 同 URL 去重
  - 成功后保持去重
  - 失败后可重试
  - 队列满时拒绝且可重试
  - 优先级先于后台任务，满队列时挤掉普通项
  - 清空后重新可用

全量结果：

- `testDebugUnitTest`：79 个测试，0 失败 / 0 错误 / 0 跳过
- `assembleDebug`：成功
- `lintDebug`：0 error / 21 warning

## 真实模型复测

使用项目内 `build/bergamot-test` 的 Mozilla jaen + enzh 模型，Node 22.23.4 跑 8 条日文：

- `先生お待ちしていました` → `老师,我一直在等你。`
- `どうぞお召し上がりください` → `请尽情享受`
- `今日も一緒に寝ましょうね` → `今天我们一起睡觉吧。`
- `また明日` → `明天见。`

说明后台复用的本地翻译链路仍可产出中文，不是只通过单测。

## 未验证项（明确说明）

- 当前环境没有 Android 真机或模拟器，无法验证真实退后台、息屏、Doze、省电策略下的周期任务。
- 未引入 WorkManager；进程被系统杀死后不会继续后台翻译。
- 后台周期为 60 秒，首次检测最多延迟 60 秒；下载完成和播放队列设置有即时触发作为补充。
- 后台翻译没有单独进度通知，只在现有下载/播放前台通知下运行。
- 上游 `api.asmr.one` 在当前环境仍被 TLS 阻断，未做真实 RJ 搜索验证，与本次改动无关。

## 构建产物

- APK：`app/build/outputs/apk/debug/app-debug.apk`
- 版本：versionCode 133 / versionName 3.5.46
