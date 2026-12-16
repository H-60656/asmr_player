# v3.5.53 项目审查与修复记录

## 审查范围

- 资源来源隔离：ASMR.one、ASMR Hentai、ASMR Moon 的首页、搜索、详情、音轨、封面、播放与下载。
- 字幕显示链路：解析、时间轴、双语/译文、样式设置、系统悬浮歌词与播放页字幕叠加。
- 设置页来源切换、通道状态、搜索历史与备份恢复。
- 单元测试、lint、APK 构建与版本号。

## 本轮修复

### 1. Moon 音轨来源归属

- `AsmrMoonSource.tracks()` 现在把当前作品 ID 作为根节点上下文递归下传。
- 上游音轨节点缺少 `work` 字段时，音频轨会继承 Moon 作品 ID 与 `asmr_moon` 来源，不再退化成 `workId=0`。
- 避免播放和下载在 `workId=0` 时误套 ASMR.one 代理或备用接口。

### 2. Moon 封面缓存串用

- `CoverImage.resolveCoverWithCache()` 识别 `asmrmoon.com` 封面路径后，优先使用 Moon 命名空间 ID 查询本地封面，再回退原始 ID。
- 修复 Moon 原始 ID 与 ASMR.one 同号时可能命中另一来源本地封面的问题。

### 3. Moon 请求头与字幕

- `Upstream.media` 为 `asmrmoon.com` 统一补充 `Referer` 与 `Accept`，覆盖封面、播放、下载和 Coil 图片加载。
- `ScriptHttp` 抓取 Moon 字幕时补充 `Referer`。
- Moon 403/429/503 的 Cloudflare 验证页统一映射为用户可读的人机验证提示。

### 4. 分页与未知总数

- 首页和搜索在 `totalCount=0` 时不再直接判定已到末页，改为继续加载直到空页。
- 展示文案区分“共 N 个作品”和“已加载 N 个作品”，避免未知总数显示为 0。

### 5. 每个资源站独立搜索历史

- 搜索历史改为按 `SourceId` 分键存储，切换资源站后最近搜索同步切换。
- 旧版 `recent_searches` 自动兼容为 ASMR.one 的历史。
- 备份导出新增 `searchHistory` 对象，同时保留旧 `recentSearches` 字段；导入兼容新旧两种格式。

### 6. 设置页检测当前来源

- “检测当前通道”改为按当前来源检测：ASMR.one 仍走节点诊断，Hentai/Moon 调用对应站点的健康检查。
- 不再在 Moon/Hentai 选中时误报 ASMR.one 的通道结果。

### 7. 来源相关提示

- 首页、搜索空状态与搜索占位符按当前来源显示对应提示。
- Moon 明确提示先在浏览器打开 `asmrmoon.com` 完成人机验证；Hentai 提示检查站点连接。

## 字幕显示复检

- 本轮没有修改字幕解析、时间轴、译文切换、字号/透明度/颜色、A-B 循环跳转和系统悬浮歌词代码。
- 资源站切换只影响作品与音轨来源，不改变字幕渲染管线。
- v3.5.52 的字幕修复仍保留：系统悬浮歌词优先当前字幕、翻译状态标签分离、后台预翻译、SRT/LRC 兼容、可取消渲染任务。

## 验证结果

- 单元测试：125 个，0 失败。
- 新增测试：Moon 音轨缺少 `work` 时继承根作品 ID。
- lint：0 error / 21 warning。
- APK：`ASMR播放器_v3.5.53.apk`，versionCode 140 / versionName 3.5.53。

## 已知限制

- `asmrmoon.com` 受 Cloudflare “月盾 MOONSHIELD” 人机验证保护，当前环境用 curl 与浏览器均未取得真实业务 JSON。
- Moon 的 `/api/asmr/*` 与 `/api/*` 路径仍是兼容性推断，尚未通过真实抓包确认。
- 当前环境没有 Android 真机或模拟器，无法验证真实手机网络下的 Turnstile 行为。
- App 不会绕过人机验证；拦截时只显示“先在浏览器打开 asmrmoon.com 完成验证”的降级提示。
