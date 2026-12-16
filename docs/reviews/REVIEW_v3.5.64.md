# ASMR 播放器 v3.5.64 审查与修复报告

- 包名：`com.asmr.player`
- 版本：`versionCode 151` / `versionName 3.5.64`
- SDK：compileSdk 35 / targetSdk 35 / minSdk 26
- 构建：`:app:assembleDebug`，BUILD SUCCESSFUL
- 单测：173 tests / 0 failures / 0 errors（32 个测试类）
- Lint：0 error / 37 warning
- APK：`ASMR播放器_v3.5.64.apk`，Android Debug 签名
- APK MD5：`c199969679b3c50c501633b0eb9cc952`
- APK 签名：Android Debug，证书 SHA-256 `7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`

## 审查范围

- `app/src/main/java` 共 116 个 Kotlin 文件，`app/src/test/java` 共 32 个测试类。
- 数据源与路由：`data/remote` 的 `AsmrBridge`、`AsmrApi`、`SourceRouter`、`EchTunnel`、ASMR.one / Hentai / Moon 三个数据源。
- 仓库与本地缓存：`data/repo/AsmrRepository`、`LibraryRepository`、`WorkCache`、`WorkDetailCache`、`OfflineManifest`。
- 下载与离线：`DownloadManager`、`DownloadService`、`DownloadStorage`、`OfflineCacheSync`、`LocalImporter`。
- 播放与字幕：`PlaybackService`、`PlayerConnection`、`PlaybackQueue`、字幕预取与翻译缓存。
- UI 与设置：首页、搜索、详情、播放器、资料库、设置、备份。
- 构建与安全：Gradle 配置、CMake/BoringSSL、Manifest、网络安全设置、Release 混淆配置。

## 已确认并修复

### 1. 首页/搜索触底分页可能停在已加载页

原实现使用一个 `LaunchedEffect(shouldLoadMore)`；当列表被筛选得很稀疏时，`shouldLoadMore` 会一直为 `true`，Compose 不会因为布尔值没有变化而重新启动 effect，导致后续页不再请求。

修复：新增统一 `PaginationEffect`，以 `nearEnd / page / loading / endReached` 作为 effect key，首页和搜索共用。列表未填满或筛选后仅剩少量结果时会继续补齐；加载中或已到末页时不再请求。

### 2. 字幕缓存“有字幕”只增不减

`WorkCache.saveLibraryMeta` 原先把新值与旧值做 OR，导致上游后来返回 `hasSubtitle=false` 时，本地仍显示有字幕。

修复：参数改为显式可空 `Boolean?`。上游列表、详情、下载元数据、本地导入都传入明确值；只有调用方确实不知道时才保留旧值。这样上游的“无字幕”可以正确覆盖旧缓存。离线清单新增 `hasSubtitle` 字段，旧清单按轨道是否带字幕回填。

### 3. 离线清单写回时丢失字幕标记

`OfflineManifest.metaJson` 原先不输出 `hasSubtitle`，`OfflineCacheSync` 写回 `WorkCache` 时会覆盖掉已有字幕状态。

修复：`WorkManifest` 增加并持久化 `hasSubtitle`，`metaJson` 同步输出；本地导入、下载完成、离线重建清单、旧清单解析均补齐该字段。

### 4. 断点续传在未知长度响应下误报不完整

下载服务器返回 `206` 但 `Content-Length: -1` 时，旧逻辑把总长度算成续传起点，下载完成后必然判定 `downloaded != expected`。

修复：优先读取 `Content-Range` 的总长度；没有时使用响应长度；再退回已记录的 `entity.totalBytes`。未知长度响应不再被误判。

### 5. 刷新后旧推荐请求继续运行

首页刷新只取消了主列表任务，推荐任务仍可能在后台完成并占用请求。

修复：增加 `recommendationJob`，在刷新、切换排序、切换字幕筛选或切换来源时取消旧推荐请求；token 校验仍保留。

### 6. 缓存读写可能阻塞主线程

`AsmrRepository.cachePage`、`cacheDetail` 和详情缓存读取原先可能在主线程做文件与 JSON 操作。

修复：缓存写入与详情缓存读取移到 `Dispatchers.IO`；`WorkCache.saveMeta`、`saveLibraryMeta` 增加串行化，避免并发读改写互相覆盖。

### 7. 删除暂停下载后暂停状态残留

`DownloadRuntime.clear` 只清理取消标记，不清理暂停标记，删除一个暂停任务后本次进程内仍保留该 hash 的暂停状态。

修复：`clear` 同时清理 `paused` 与 `cancelled`，并补充单测。

## 验证

- `:app:testDebugUnitTest`：173 tests / 0 failures / 0 errors / 0 skipped。
- `:app:lintDebug`：0 error / 37 warning。
- `:app:assembleDebug`：BUILD SUCCESSFUL。
- `aapt2 dump badging`：`versionCode 151`、`versionName 3.5.64`。
- `apksigner verify`：Android Debug 签名。

## 尚未覆盖

- 当前环境没有 Android 真机或模拟器，实际播放、下载、SAF 落盘、字幕加载、悬浮窗与后台恢复未做设备级回归。
- 本机直连 `api.asmr.one` 仍无法取得真实响应，上游排序、字幕、推荐参数只按已取得的接口定义和既有代码验证，未做本轮真实抓包。
- Lint 37 个 warning 主要是依赖版本、targetSdk 35、字符串资源、Compose Modifier 参数顺序和静态 Context 提示，本轮没有为了清零 warning 做无关重构。
- `WorkCache` 和离线清单的文件写入仍是直接覆盖，未改为临时文件加原子重命名；进程在写入瞬间被杀仍可能留下损坏缓存，属于低概率容错项。
- 上游 `/api/works` 的 `subtitle` 仍只有 0/1，没有“无字幕”查询值；“无字幕”只能由客户端按 `hasSubtitle` 过滤。
