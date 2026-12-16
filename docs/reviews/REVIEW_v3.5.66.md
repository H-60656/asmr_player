# ASMR 播放器 v3.5.66 审查与修复报告

- 包名：`com.asmr.player`
- 版本：`versionCode 153` / `versionName 3.5.66`
- SDK：compileSdk 35 / targetSdk 35 / minSdk 26
- 构建：`:app:assembleDebug`，BUILD SUCCESSFUL
- 单测：175 tests / 0 failures / 0 errors（33 个测试类）
- Lint：0 error / 37 warning
- APK：`ASMR播放器_v3.5.66.apk`，Android Debug 签名
- APK MD5：`3bc03e6662e5b84916f8538add6582a7`
- APK 签名：Android Debug，证书 SHA-256 `7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`

## 本轮方向

把 v3.5.65 报告里剩下的可落地项补齐：缓存写入原子性、删除下载与落盘完成之间的竞态，并补上真实 Android 设备上的安装与启动回归。

## 已确认并修复

### 1. 缓存文件仍是非原子覆盖

`WorkCache.saveMeta`、`saveScripts`、`saveCover`、`WorkDetailCache.save`、`OfflineManifest.write` 原来直接 `writeText` / `writeBytes`。进程在写入完成前被杀，目标文件可能只剩半截 JSON、半截字幕或损坏封面。

修复：新增 `AtomicWrites`，统一写入同目录临时文件、`fsync`，再用 `ATOMIC_MOVE + REPLACE_EXISTING` 替换目标；文件系统不支持原子移动时退回普通替换。临时文件名带纳秒后缀，避免并发写同一路径时互相覆盖。

### 2. 下载落盘后、登记完成前仍可被删除

`DownloadManager.delete` 已经会发送取消信号，但下载线程可能在最后一次读取完成后、`finishDownload` 之前完成写文件。此时删除记录和文件已经发生，任务仍可能把该条登记为完成。

修复：`downloadToDocument` 与 `downloadToPublic` 在写入完成后、`finishDownload` 之前再次检查 `DownloadRuntime.isCancelled`；如果已取消，删除刚创建的目标文档并抛出 `DownloadCancelled`，不再登记完成。

### 3. 补充原子写入测试

新增 `AtomicWritesTest`，覆盖覆盖旧文件、写入新文件、临时文件清理。

## 真机/设备回归

在 Windows 侧连接的 Android 设备上完成：

- 设备：`DCO-AL00`，Android 12，`x86_64`，`primaryCpuAbi=arm64-v8a`。
- v3.5.65 安装成功：`versionCode 152` / `versionName 3.5.65`。
- v3.5.66 安装成功：`versionCode 153` / `versionName 3.5.66`。
- `am start -W` 冷启动成功，进入首页；v3.5.66 冷启动总耗时约 4.9 秒，未发现 `FATAL` / `AndroidRuntime` 崩溃。
- 设备日志显示 `api.asmr.one` 的 ECH 隧道握手失败，错误为 `tls handshake failed: error:00000000:invalid library (0):OPENSSL_internal:invalid library (0)`；首页最终提示上游 HTTP 502，未取得真实作品列表。

这是测试设备 ABI 与 native 库不匹配导致的环境问题，不是本轮代码回归。APK 仍只打包 `arm64-v8a` 的 `asmr_ech` 与 BoringSSL 静态库；`x86_64` 设备即使通过 ARM 兼容层安装，native TLS 也不可用。要支持 `x86_64` 需要补编译对应的 BoringSSL 静态库，本轮未做。

## 仍未覆盖

- `api.asmr.one` 在 Windows 侧 `curl` 也出现连接重置；设备侧通过 ECH 隧道同样失败。本轮没有取得真实上游成功响应，排序、字幕筛选、推荐参数仍未完成真实抓包验证。
- Lint 37 个 warning 未清零：主要是依赖版本可升级、targetSdk 35、`x86_64` ABI 缺失、Compose Modifier 参数顺序、`MoonVerifyActivity` 的 `setText` 国际化、静态 Context 提示和未使用资源。`x86_64` ABI 是实际设备问题；其余多为依赖/风格项，没有为本轮做无关升级。
- 下载删除与文件落盘之间仍有极端窄窗口：取消检查与 `finishDownload` 之间如果再次被删除，仍可能留下一个已写出的文件；数据库不会登记完成，文件由 `FileSweeper` 后续清理。
- 原子写入解决的是目标文件半截问题，不负责清理进程被杀时遗留的临时文件；临时文件可能留在同目录，等待后续清理。
- 播放、字幕加载、SAF 落盘、悬浮窗、后台恢复仍没有在可用的 ARM64 设备上做完整操作回归。
