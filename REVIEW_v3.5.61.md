# ASMR 播放器 v3.5.61 审查与修复报告

- 包名：`com.asmr.player`
- 版本：`versionCode 148` / `versionName 3.5.61`
- SDK：compileSdk 35 / targetSdk 35 / minSdk 26
- 构建：`assembleDebug`，BUILD SUCCESSFUL
- 单测：161 tests / 0 failures / 0 errors（30 个测试类）
- Lint：0 error / 37 warning
- APK：`ASMR播放器_v3.5.61.apk`，Android Debug 签名
- APK MD5：`66c71e566b7aab36ca7a20040dfca3d3`
- APK 签名：Android Debug，证书 SHA-256 `7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`
- 项目包：`ASMR播放器_v3.5.61_项目包.zip`，367 文件，约 13 MB

## 本轮目标

用户要求增强音轨识别。本轮不改变首页和播放流程，只收紧音轨格式、序号、音质标签和文件名清理的识别规则。

## 修改内容

1. 新增 `AudioFormats` 统一维护音频/字幕扩展名、音质分数和尾部扩展名正则：
   - 音频扩展名覆盖 `wav/mp3/flac/m4a/m4b/aac/ogg/opus/aiff/aif/dsf/ape/wma/alac/amr`
   - 字幕扩展名覆盖 `vtt/lrc/txt/srt/ass/ssa`
2. `AudioOrdering` 改为复用 `AudioFormats`：
   - 音轨序号新增 `Chapter01`、`Track03`、`Disc1 Track02`、`Vol.1`、`No.1`、`A01` 等标签/字母编号识别
   - 保留 `S01E02`、`第01话`、日期标题、中文序号和多段编号
   - 音质分数增加 AAC、AIFF、DSF、ALAC、APE、M4B、WMA、AMR
3. 音质标签从“任意包含”改为完整词匹配，避免 `waves` 被识别成 WAV；扩展名识别优先取流地址或下载地址中的已知音频扩展名，标题文本只作为回退。
4. `AudioOrdering` 的无 SE 识别补充繁体 `無SE`、`無效果`、`無音效`。
5. `TrackNames` 支持堆叠扩展名（如 `.flac.vtt`）和大小写 hex hash 前缀；新增 `stripHashPrefix`，本地导入标题不再残留 `ABCDEF..._`。
6. `LocalImporter`、`AsmrMoonSource`、`Models.scriptTitleKey`、`DownloadFiles.sanitize` 统一复用 `AudioFormats`，删除重复的扩展名集合。
7. 下载文件名清理的尾部扩展名覆盖新增 `aac/aiff/aif/dsf/ape/wma/m4b/alac` 等格式。

## 验证结果

- `testDebugUnitTest`：BUILD SUCCESSFUL，161 tests / 0 failures / 0 errors。
- 新增测试覆盖：
  - `Chapter01 / Track03 / Disc1 Track02` 无分隔编号
  - `A01 / B02` 字母编号、`OP01 / ED02 / BGM03` 编号
  - AAC、AIFF 扩展名标签
  - `waves` 不误判为 WAV
  - 堆叠扩展名与大小写 hash 前缀
  - `AudioFormats.extensionOf` 从带 query/fragment 的 URL 取扩展名
- `assembleDebug`：BUILD SUCCESSFUL，APK 经 `aapt2` 校验为 `148 / 3.5.61`。
- Lint：0 error / 37 warning。

## 仍需真机验证

当前环境没有 Android 真机或模拟器，未完成以下实测：

- 真实 ASMR.one、Hentai、Moon 目录中含 `Chapter01`、`Disc1 Track02`、`A01` 等命名时，音轨列表的实际顺序
- AAC、AIFF、DSF、APE、WMA 等格式在 Android 播放器中是否可播放；本轮只增强识别，不保证解码器支持
- 本地导入目录含 `.flac.vtt`、大小写 hash 前缀时的标题和字幕匹配
- 下载文件名清理后，与已存在的旧文件是否会产生重名覆盖

## 已知未改项

- 未按语言（中文/日文/英文）拆分音频版本组，版本组仍按音质与无 SE 标签划分。
- 未加入罗马数字、`OP/ED` 以外的特殊章节命名识别。
- 新增扩展名中部分格式可能仅用于识别和下载，Android 系统/ExoPlayer 是否支持播放取决于设备解码器。
