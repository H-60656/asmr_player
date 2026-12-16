# v3.5.54 项目审查与修复记录

## 审查范围

- 三个资源站（ASMR.one、ASMR Hentai、ASMR Moon）的首页、搜索、详情、音轨、封面、播放与下载。
- 设置页切换来源后，首页与搜索是否立即跟随，是否残留旧来源数据。
- Moon 的真实上游接口、作品 ID 与缓存键隔离。
- 字幕显示链路复检。
- 单元测试、lint、APK 构建与版本号。

## 核心发现

v3.5.53 把 `asmrmoon.com` 当成 ASMR.one 风格的 `/api/asmr/works|search|work|tracks` JSON 接口站，这个方案是错的。

`asmrmoon.com` 实际是 AList 文件站。依据开源客户端 WeAsmr（`TOBugCoding/WeAsmr`）：

- `server/data/sites.json` 中 `moon` 的 `mainUrl=https://asmrmoon.com`，`apiType=alist`。
- 请求均走 AList：
  - `POST /api/fs/list`，body `{path,password,page,per_page,refresh}`
  - `POST /api/fs/search`，body `{parent,keywords,page,per_page,password}`
  - `POST /api/fs/get`，body `{path,password}`，播放地址取 `data.raw_url`
- 列表项字段为 `name`、`is_dir`、`size`、`modified`、`sign`；搜索项额外有 `parent`。
- 源码注释中的播放地址为 `https://mooncdn.asmrmoon.com/中文音声/婉儿别闹/餐厅与望春楼小剧场.flac?sign=...`，目录结构为“分类/作品/音频文件”。
- 证书透明度记录显示 `asmrmoon.com` 有 `cdn`、`mooncdn`、`img.moonchat` 等子域，没有 `api.asmrmoon.com`。

因此本轮不再沿用 v3.5.53 的推断接口，改为 AList 真实协议。

## 本轮修复

### 1. Moon 数据源重写为 AList

- 根目录列出分类，过滤 `使用说明` 等说明目录；每个分类再列子目录作为作品。
- 首页按分类顺序聚合并分页，UI 每页 20 个作品，AList 请求 `per_page=100`，避免一次拉全站。
- 搜索调用 `/api/fs/search`：文件结果取 `parent` 目录为作品，目录结果取自身；路径深度不足 2 层的结果丢弃，按路径去重。
- 详情递归扫描作品目录，最多 3 层；音频文件转 `TrackNodeDto(type="audio")`，`.lrc`/`.srt` 转 `type="text"`，子目录转 `type="folder"`。
- 音频、字幕、封面均通过 `/api/fs/get` 获取 `raw_url`；失败时用 `https://mooncdn.asmrmoon.com/<编码路径>?sign=<sign>` 兜底。
- 封面取作品目录第一张图片，无图片则留空，不再拼旧版 `/api/asmr/cover/{id}` 地址。

### 2. Moon 作品 ID 与缓存键

- AList 目录没有原生数字 ID，App 全链路使用 `Long` 作品 ID。新增 `MoonPathIndex`，把目录路径映射为稳定递增序号，写入独立 `SharedPreferences("moon_index")`。
- 作品 ID 使用 `MOON_SEQUENCE_BASE=20_000_000_000L` 起始的序号命名空间，避免 v3.5.53 旧 Moon ID 与新目录序号撞车。
- `SourceId` 新增 `moonSequenceId()`、`moonSequence()`，并提供 `isMoon()` 判断。
- Moon 音轨 hash 改为 `moon_` + SHA-256 前 12 字节 hex，避免与 ASMR.one 同名文件共用缓存、字幕和播放进度。
- 重启后通过持久化索引恢复作品路径；索引缺失时提示刷新首页，不再把错误当成网络异常。

### 3. 来源切换竞态

- `AsmrRepository.works()`、`search()`、`recommendations()`、`health()` 改为显式接收 `SourceId`，不再在异步方法内部重新读取 DataStore 的“当前来源”。
- `HomeViewModel` 将当前来源固定传入分页、推荐与刷新请求；`SearchViewModel` 的分页与多关键词回退也使用同一来源。
- `SettingsViewModel` 的“检测当前通道”按当前来源检测，Moon/Hentai 不再误测 ASMR.one。
- `OfflineCacheSync` 的联网判断改为遍历本地作品的实际来源，任一来源健康即继续，避免只使用 Moon 时被 ASMR.one 的健康状态卡住。
- `LanguageVersionAdvisor` 的搜索显式使用作品所属来源，缓存 key 加来源前缀，避免跨来源复用语言版本推荐。

### 4. 查询与提示

- `WorkIdQuery.searchWorkId()` 对 Moon 返回 `null`。Moon 序号对用户不可见，输入数字不再被误判为作品 ID，改为正常关键词搜索。
- `ApiUrls.coverPath()` 对 Moon 返回空字符串，停止生成旧版封面地址。
- Moon 的 Cloudflare 验证页、`cf-mitigated: challenge`、HTTP 403/429/503 HTML 统一抛 `MoonVerificationException`，提示切换网络或稍后重试；应用不绕过验证。
- AList 业务错误改为 `IllegalStateException`，保留上游返回的错误文案，不再被统一映射成“网络异常”。

## 字幕显示复检

- 本轮没有修改字幕解析、时间轴、译文切换、字号/透明度/颜色、A-B 循环跳转和系统悬浮歌词代码。
- 资源站切换只影响作品、音轨与字幕来源，不改变字幕渲染管线。
- v3.5.52 的字幕修复仍保留：系统悬浮歌词优先当前字幕、翻译状态标签分离、后台预翻译、SRT/LRC 兼容、可取消渲染任务。
- Moon 的 `.lrc`/`.srt` 字幕会作为 `text` 节点进入现有解析链路；无法解析的格式不会被当成音频。

## 验证结果

- 单元测试：128 个，0 失败，0 错误。
- 新增/重写测试：Moon 分类作品列表、作品音轨与字幕、搜索目录与文件、Cloudflare 验证异常、`fs/get` 失败回退 CDN、Moon 序号 ID 回环且不与旧 ID 冲突。
- lint：0 error / 21 warning。
- APK：`ASMR播放器_v3.5.54.apk`，28MB，versionCode 141 / versionName 3.5.54，MD5 `72409ee758ad249985f72753167af1a9`。
- 项目包：`ASMR播放器_v3.5.54_项目包.zip`，13MB，366 files，排除 `app/build`、`app/.cxx`、`.gradle`、`.kotlin`、`local.properties`。

## 已知限制

- 本机 IP 访问 `https://asmrmoon.com/api/fs/list` 返回 HTTP 403，`cf-mitigated: challenge`，无法取得真实 JSON。接口结构依据 WeAsmr 源码与另一 AList 实例响应确认，仍需可验证网络或真机复核。
- 当前环境没有 Android 真机或模拟器，Moon 首页、搜索、来源切换、详情、封面、播放、下载、字幕均未做真实设备回归。
- App 未实现内嵌 WebView 人机验证或 `cf_clearance` Cookie 共享；若手机网络同样被 MoonShield 拦截，只能切换网络或稍后重试。
- Moon 搜索单次向 AList 请求 100 条，搜索结果页一次可能展示多于 20 条；分页语义与首页不完全一致。
- Moon 详情会对每个音频、字幕、封面逐个调用 `fs/get`，超大作品首次加载可能较慢。
