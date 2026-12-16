# ASMR 播放器 v3.5.59 审查与修复报告

- 包名：`com.asmr.player`
- 版本：`versionCode 146` / `versionName 3.5.59`
- SDK：compileSdk 35 / targetSdk 35 / minSdk 26
- 构建：`assembleDebug`，BUILD SUCCESSFUL
- 单测：148 tests / 0 failures / 0 errors（28 个测试类）
- Lint：0 error / 37 warning
- APK：`ASMR播放器_v3.5.59.apk`，Android Debug 签名
- APK MD5：`f95e61ea169dbee642609c7b1c2dfe44`

## 本轮目标

用户要求优化“本地已下载内容的打开速度”，使其接近本地查询的即时性；明确不再把转写字幕作为目标。本轮只修改本地打开路径，不接入 ASR。

## 修改内容

1. `LibraryViewModel.playProject` 不再在主线程对每个下载记录执行 `DownloadStorage.isReadable`。点击下载项目后直接按 `DownloadState.DONE` 记录构建本地播放队列，文件存在性由队列构建阶段处理。
2. `PlaybackQueue.build` 在所选音轨全部存在 DONE 下载记录时，跳过为补字幕发起的 `asmr.detail(workId)` 请求。该请求原先最多等待 6 秒，是本地首播的直接阻塞点。
3. `PlaybackQueue.build` 删除多余的 `library.downloadsOf(workId)` 查询，改用本次批量查询结果判断作品是否已下载。
4. `DetailViewModel.load` 改为并行执行远端详情与 `library.offlineDetail`。离线详情先返回并立即渲染，远端详情在后台刷新；远端失败时保留已展示的离线详情，不再让网络结果决定首屏是否可用。
5. `LibraryViewModel.downloadProjects` 的 `DownloadProject.of` 文件可读性统计通过 `flowOn(Dispatchers.IO)` 移出主线程，避免下载项目较多时阻塞列表。
6. 收藏、历史入口增加本地优先读取：`offlineDetail` 的离线音轨数量达到离线清单轨道数时才走本地队列，否则回退远端详情，避免部分下载时只播放已下载音轨。
7. 下载作品没有本地字幕时，不再为播放队列联网补取远端字幕。该行为符合“本轮不再考虑转写字幕”的约束。

## 验证结果

- `testDebugUnitTest`：BUILD SUCCESSFUL，148 tests / 0 failures / 0 errors。
- `lintDebug`：0 error / 37 warning。
- `assembleDebug`：BUILD SUCCESSFUL，APK 经 `aapt` 校验为 `146 / 3.5.59`。
- APK 签名：Android Debug 证书 SHA-256 `7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`。

## 仍需真机验证

当前环境没有 Android 真机或模拟器，未完成以下实测：

- 下载项目整行点击后的首播延迟、播放器首帧耗时
- 队列图标进入详情页后的首屏耗时与远端刷新覆盖时序
- 大下载量（数十条音轨）下 ContentResolver/SAF 文件查询的真实耗时
- 下载文件缺失、SAF 权限失效时的在线回退是否仍符合预期
- 收藏/历史在部分下载、清单缺失时的本地/远端回退路径

## 已知未改项

- 本次未增加首播/详情页耗时埋点或基准测试，无法给出毫秒级前后对比。
- 本地队列构建仍会批量读取下载记录、字幕与元数据，未改为“先播首轨、后台建剩余队列”。
- 下载项目整行点击不再预检所有文件可读性；若某条文件实际缺失，会在队列构建时回退在线 URL，并记录“离线记录存在但文件不可读”日志。
