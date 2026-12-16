# ASMR 播放器 v3.5.65 审查与修复报告

- 包名：`com.asmr.player`
- 版本：`versionCode 152` / `versionName 3.5.65`
- SDK：compileSdk 35 / targetSdk 35 / minSdk 26
- 构建：`:app:assembleDebug`，BUILD SUCCESSFUL
- 单测：173 tests / 0 failures / 0 errors（32 个测试类）
- Lint：0 error / 37 warning
- APK：`ASMR播放器_v3.5.65.apk`，Android Debug 签名
- APK MD5：`5f9c28bc1331930a59ee87682a246311`
- APK 签名：Android Debug，证书 SHA-256 `7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`

## 本轮方向

v3.5.65 没有继续扩功能，而是以“下载资料库的真实状态”和“下载库操作不卡主线程”为方向。v3.5.64 已经修完分页、字幕缓存、断点续传等基础问题，本轮选择用户最容易遇到、但之前又不会主动暴露的异常：文件已经被系统清理或用户删除，界面却仍显示“已下载”；以及下载项目播放、修复和删除时，文件和数据库操作与后台任务之间的状态不一致。

## 已确认并修复

### 1. 下载资料库的“完成”没有校验真实文件

原 `DownloadProject.of` 只按数据库 `state == DONE` 统计完成数，并直接取第一条 DONE 记录作为可播放入口。文件被系统清理、用户手动删除或 SAF 授权失效后，列表仍显示完成，进度条仍满，点击项目后播放器才发现文件不存在。

修复：`DownloadProject.of` 在 `Dispatchers.IO` 中逐条调用 `DownloadStorage.isReadable`，只有数据库状态为 DONE 且音频/字幕仍可读的记录才计入 `done`、`bytes` 和 `readableEntries`。`playable` 也改为第一条真实可读记录。这样下载库显示、进度条和点击入口与磁盘状态一致。

### 2. 下载项目缺少“文件已丢失”提示

文件不存在时，原界面只会表现为“已完成但点不动”，没有原因提示。

修复：`DownloadProject` 新增 `missing` 字段，统计状态为 DONE 但文件不可读的条数。下载行新增“N 条文件已丢失 · 可点修复重新下载”，用户能直接看到异常，并继续通过项目“修复”补下缺失音轨。

### 3. 播放项目时仍可能把缺失文件加入队列

原 `LibraryViewModel.playProject` 直接过滤 `state == DONE`，即使某些文件已丢失，也会构建完整队列；播放到该条时才失败。

修复：项目播放改为使用 `DownloadProject` 在 IO 线程预先算好的 `readableEntries`，缺失文件的记录不再进入队列；队列构建也放到 IO 线程，避免文件检查阻塞主线程。单条 `playDownload` 在打开前先校验文件可读性，文件丢失时直接返回。项目内嵌字幕路径也只在字幕文件可读时才加入 `ScriptRef`。

### 4. 删除单个下载记录不会停止正在运行的任务

原 `DownloadManager.delete` 调用 `DownloadRuntime.clear`，只清理取消/暂停标记，不发送取消信号。若该条正在下载，删除记录后后台任务仍会继续写入文件，并可能在删除后继续更新数据库。

修复：`delete` 改为调用 `DownloadRuntime.cancel`，先让下载循环在下一个检查点抛出 `DownloadCancelled`，再删除文件与记录。`deleteProject` 原本已逐条 `cancel`，本轮保持。

### 5. “修复项目”在主线程读取和写回清单

原 `repairProject` 在 `viewModelScope` 默认主线程中读取离线清单、写回 `WorkCache`、校验缓存、逐条检查文件可读性，下载库页面容易卡顿。

修复：清单读取、文件可读性检查、清单写回、`OfflineCacheSync.verifyAll`、`repairScriptsNow` 都移到 `Dispatchers.IO`；远端详情仍走仓库的挂起请求，不占主线程。

### 6. 多标签搜索显示错误的上游总数

多标签查询先按整串请求，再本地做“全部包含”过滤。原状态仍把上游 `totalCount` 写进 UI，列表被过滤后会出现“共 N 条”但实际只剩少量结果。

修复：多标签查询把 `totalCount` 置 0，界面显示已加载数量；单标签查询仍使用上游总数。分页结束判断继续使用上游 `pageData.totalCount`，不影响触底加载。

## 验证

- `:app:testDebugUnitTest`：173 tests / 0 failures / 0 errors / 0 skipped。
- `:app:lintDebug`：0 error / 37 warning。
- `:app:assembleDebug`：BUILD SUCCESSFUL。
- `aapt2 dump badging`：`versionCode 152`、`versionName 3.5.65`。
- `apksigner verify --print-certs`：Android Debug 签名。

## 尚未覆盖

- 当前环境没有 Android 真机或模拟器，文件被删除后的下载库状态、项目修复、播放拦截、SAF 失效场景未做设备级回归。
- 本机直连 `api.asmr.one` 仍无法取得真实响应，上游排序、字幕、推荐参数没有本轮真实抓包。
- 删除正在下载的记录时，取消信号与文件删除之间仍存在极小竞态；最坏情况可能留下一个孤儿临时文件，需由 `FileSweeper` 后续清理，数据库记录不会保留。
- Lint 37 个 warning 主要是依赖版本、targetSdk 35、字符串资源、Compose Modifier 参数顺序和静态 Context 提示，本轮未为清零 warning 做无关重构。
- `WorkCache` 和离线清单仍是直接覆盖写入，未改为临时文件加原子重命名；进程在写入瞬间被杀仍可能留下损坏缓存。
