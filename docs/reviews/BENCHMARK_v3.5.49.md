# v3.5.49 同类项目横向对比与优化记录

## 对比范围

检索 GitHub `asmr-one`、`asmr` 话题及项目 README，选取 11 个仍在维护、功能覆盖较完整的同类项目：

| 项目 | 平台/技术 | 主要能力 |
| --- | --- | --- |
| EaraAsmrPlayer | Android / Compose + Media3 | 本地库、在线源、EQ/混响/增益/声道平衡/空间化、双声道频谱、A-B 循环、字幕与 AI 翻译、睡眠定时、收听统计 |
| KikoFlu | Flutter 全平台 / Kikoeru | 后台播放、倍速、增益、字幕导入/编辑/调轴/翻译、字幕库、多账户、服务器延迟测试、悬浮字幕、更新检查 |
| Tsukiyo | Android / Compose + Media3 | 字幕自动与手动匹配、标题/文件名/字幕 AI 翻译、下载导出与路径整理 |
| asmr-one-flutter | Android / Flutter | 多线路故障转移、后台播放、离线下载、三语界面 |
| japaneseasmr-android | Android / Kotlin + Media3 | 智能章节映射、无损 remux、上下文翻译、cue sheet |
| Mikuku-Kawaii/ASMRplayer | Rust | 本地与在线作品、离线下载、断点续播、字幕、睡眠定时、音频调节 |
| koebox | Android / Kotlin | LRC/SRT/VTT/ASS 同步字幕、文件夹即专辑、自动封面 |
| NightingalePlayer | Android / Kotlin | 精确 seek、无损播放、VTT/LRC 字幕、睡眠定时、后台播放 |
| Whisper | iOS / SwiftUI | 本地库、倍速、字幕多格式、字幕时间微调、睡眠定时、书签路线图 |
| whisplayer | Android / Flutter | WebDAV 流播、歌词/VTT/SRT、队列与进度持久化、播放统计 |
| doujin-audio-player | macOS / SwiftUI | VTT 字幕、字幕导航、A-B 循环、当前字幕循环、书签、睡眠淡出、手机遥控 |
| Baimo1209/ASMR-Player | Android / Kotlin | 本地扫描、封面轮播、WebVTT 同步台词、歌词式台词页、点击台词跳转、作品/音轨拖动排序 |

参考入口：

- https://github.com/topics/asmr-one
- https://github.com/topics/asmr
- https://earaasmr.com/
- https://github.com/pa-jesusf/KikoFlu
- https://github.com/Zyakusen/tsukiyo
- https://github.com/MOAKIEE/asmr-one-flutter
- https://github.com/SayMaven/japaneseasmr-android
- https://github.com/Mikuku-Kawaii/ASMRplayer
- https://github.com/wan3/koebox
- https://github.com/Sunny-Jiang-chs/NightingalePlayer
- https://github.com/someone-tokki/Whisper
- https://github.com/DankFlumeMister/whisplayer
- https://github.com/leecode/doujin-audio-player
- https://github.com/Baimo1209/ASMR-Player

## 能力对照

| 能力 | 本项目 v3.5.48 | 同类项目覆盖 | 结论 |
| --- | --- | --- | --- |
| ASMR.one / ASMR Hentai 在线源 | 有，双来源 | Eara、KikoFlu、Tsukiyo 等 | 保持优势 |
| 字幕多格式解析 | LRC/SRT/VTT/ASS | KikoFlu、koebox、Whisper | 已对齐 |
| 字幕语言优先级与版本匹配 | 有 | Tsukiyo、KikoFlu | 保持优势 |
| 字幕整份/逐句翻译与缓存 | 有 | Eara、KikoFlu、Tsukiyo | 保持优势 |
| 后台扫描与预翻译 | 有 | KikoFlu、Eara | 保持优势 |
| 下载与断点续传 | 有 | asmr-one-flutter、Mikuku | 保持优势 |
| 倍速播放 | 有 | KikoFlu、Eara、Whisper | 已对齐 |
| 睡眠定时/淡出 | 有 | Eara、Whisper、doujin-audio | 已对齐 |
| 悬浮歌词 | 有 | KikoFlu、Eara | 已对齐 |
| 字幕时间偏移 | 有 | KikoFlu、Whisper | 已对齐 |
| 字幕句点击跳转 | 缺 | Baimo、doujin-audio | v3.5.49 已补 |
| A-B 循环 | 缺 | Eara、KikoFlu、doujin-audio | v3.5.49 已补 |
| 均衡器/混响/增益/声道平衡/空间化 | 缺 | Eara、KikoFlu、Mikuku | 待评估 |
| 双声道频谱 | 缺 | Eara | 待评估 |
| 书签/章节 | 缺 | Whisper、doujin-audio、japaneseasmr | 待评估 |
| 收听统计/热力图 | 缺 | Eara、whisplayer | 待评估 |
| WebDAV/自建库 | 缺 | whisplayer、KikoFlu | 不在当前产品范围 |
| 多账户/多服务器 | 缺 | KikoFlu | 不在当前产品范围 |
| 应用内更新检查 | 缺 | KikoFlu | 待评估 |

## 本轮落地

### 1. A-B 循环

- 播放页新增「A-B 循环」入口，可在当前播放位置分别标记 A、B，循环区间最短 1 秒。
- 循环由 `PlayerConnection` 的统一 ticker 驱动；A-B 激活时检查间隔从 400ms 收紧到 200ms，降低循环回跳越界。
- B 点自动夹取到当前曲目时长内；A/B 顺序无效时拒绝设置。
- 切歌、队列切换、播放服务断开时自动清除 A-B 区间，避免把上一首的区间带到下一首。
- 不改变 Media3 的 repeat mode；A-B 循环与单曲/列表循环可同时存在。

### 2. 字幕句点击跳转

- 字幕面板每句新增时间戳，点击后按「句首时间 - 当前字幕偏移」seek，偏移设置不会导致跳转错位。
- 保留原有自动滚动到当前句的行为，点击后由播放位置重新驱动高亮。

## 验证

- 单元测试：92 个，0 失败 / 0 错误 / 0 跳过。
- `assembleDebug`：通过，versionCode 136 / versionName 3.5.49。
- `lintDebug`：0 error / 21 warning。
- 新增 `AbLoopRangeTest` 覆盖最短区间、边界命中、时长夹取与无效区间。
- 未做 Android 真机验证；A-B 的实际回跳精度受播放器 ticker 与设备调度影响，需在真机复核。

## 后续优先级

1. 均衡器/增益/左右声道平衡：需要绑定 ExoPlayer audio session，先做可关闭的音频效果开关，再做预设。
2. 书签与章节：优先做单曲时间点书签，复用现有播放进度存储；章节解析依赖 cue sheet。
3. 收听统计：需要 Room 迁移与按日聚合，先做本地总时长与最近 7 天，不引入云同步。
4. 应用内更新检查：只读取 GitHub Releases API，不自动下载安装。
