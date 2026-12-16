# v3.5.50 同类项目横向对比与补齐记录

## 对比结论

对比 EaraAsmrPlayer、KikoFlu、Tsukiyo、asmr-one-flutter、japaneseasmr-android、Mikuku-Kawaii/ASMRplayer、koebox、NightingalePlayer、Whisper、whisplayer、doujin-audio-player、Baimo1209/ASMR-Player 后，本项目在双在线源、字幕语言优先级、整份/逐句翻译缓存、后台预翻译、断点续传、通道诊断方面仍有优势；v3.5.49 已补 A-B 循环和字幕句跳转。

本轮针对最影响日常使用的三个缺口继续补齐：

| 缺口 | 同类覆盖 | v3.5.50 状态 |
| --- | --- | --- |
| 音频增益/均衡 | Eara、KikoFlu、Mikuku | 已补：0–12 dB 增益 + 4 套均衡预设 |
| 单曲书签 | Whisper、doujin-audio、Baimo | 已补：添加/跳转/删除，按媒体持久化 |
| 收听统计 | Eara、whisplayer | 已补：累计时长 + 当日时长 |

仍未补齐、且属于更大改造范围的能力：

- 左右声道平衡、空间化、混响、多段自定义 EQ：需要更完整的 AudioEffect 链路和真机调参，当前只做增益与预设均衡。
- 章节/cue sheet：需要解析上游章节或本地 cue，本轮未做。
- 书签跨设备同步、备份导出：当前书签独立存储，不进入现有设置备份。
- 7 天收听热力图/每日明细：当前只有累计与今日汇总。
- WebDAV/自建库、多账户、应用内更新检查：仍不在当前产品范围。

## 实现要点

### 音频增强

- `AudioPreset` 定义 `OFF`、`BASS`、`VOCAL`、`NIGHT`，`gainForFrequency` 负责按频段选择增益。
- `PlaybackAudioEffects` 使用 `LoudnessEnhancer` 应用 0–12 dB 增益，使用 `Equalizer` 按设备实际频段匹配目标频率。
- `PlaybackService` 监听 audio session 变化并重建效果器；服务销毁时释放。
- 设备不支持或设置异常时捕获并写日志，不阻断播放。

### 书签

- `BookmarkStore` 按 `mediaId` 保存时间点，编码为 `position\tcreatedAt\tURLEncoder(label)` 的按行文本。
- 单曲最多 100 条；新增点与已有书签距离小于 1 秒时合并，避免重复。
- 播放页新增书签胶囊与 `BookmarkSheet`，支持添加、跳转、删除。

### 收听统计

- `ListeningStatsStore` 保存总时长与按日期时长，播放服务在 `isPlaying` 时每 4 秒累加。
- 写入按 60 秒批量落盘，降低 SharedPreferences 写入频率。
- 设置页「数据」展示累计收听与今日收听。

## 验证

- 单元测试：102 个，0 失败 / 0 错误 / 0 跳过。
- `assembleDebug`：通过，versionCode 137 / versionName 3.5.50。
- `lintDebug`：0 error / 21 warning。
- 新增测试：`AudioTuningTest`、`BookmarkCodecTest`、`ListeningStatsTest`。
- 未做 Android 真机验证；Equalizer/LoudnessEnhancer 的实际听感、A-B 回跳精度和后台统计准确性仍需真机复核。
