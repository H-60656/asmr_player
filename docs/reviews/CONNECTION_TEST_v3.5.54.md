# v3.5.54 真实连接测试记录

测试时间：2026-11-23 02:20–02:35（UTC+8）
测试环境：云主机 Linux、Windows 本机、浏览器会话；无 Android 真机/模拟器

## 结果矩阵

| 目标 | 请求 | 结果 | 判断 |
|---|---|---|---|
| ASMR.one | `GET https://api.asmr.one/api/asmr/works?page=1` | TLS `unexpected eof`；浏览器 `ERR_CONNECTION_CLOSED` | 当前网络无法建立到 `api.asmr.one` 的 TLS |
| ASMR.one 备用域名 | `GET https://api.base-ent-page.cyou/api/asmr/works?page=1` | TLS `unexpected eof` | 同样不可达 |
| Hentai Discover | `POST https://newapi.asmrhentai.net/Core/Discover`，`Content-Type: f/s` | HTTP 200，5812 bytes，解码成功 | 真实可用 |
| Hentai Info | `POST /Core/Info`，作品 `RJ245055` | HTTP 200，23015 bytes，解码成功 | 真实可用 |
| Hentai Search | `POST /Core/Search`，关键词“先生” | HTTP 200，0 条 | 文本搜索无结果 |
| Hentai Search | 同上，关键词 `RJ245055` | HTTP 200，1 条 | 编号搜索可用 |
| Hentai 封面 | `GET /storage/RJ245055/cover.avif` | HTTP 200，`image/avif`，25621 bytes | 真实可用 |
| Hentai 音轨 | `GET /storage/RJ245055/a_x3n.opus`，无 Range | HTTP 404 | 直接 GET 被拒 |
| Hentai 音轨 | 同上，带 `Range: bytes=0-` | HTTP 206，`audio/ogg`，2368870 bytes | 真实可用；App 的 Range 逻辑与上游一致 |
| Moon 首页 | `GET https://asmrmoon.com/` | HTTP 403，`cf-mitigated: challenge` | Cloudflare 人机验证拦截 |
| Moon AList 列表 | `POST /api/fs/list` | HTTP 403，MoonShield HTML | 直接请求未取得业务 JSON |
| Moon AList 搜索 | `POST /api/fs/search` | HTTP 403，MoonShield HTML | 直接请求未取得业务 JSON |
| Moon AList 取址 | `POST /api/fs/get` | HTTP 403，MoonShield HTML | 直接请求未取得业务 JSON |
| Moon 列表（代理 GET） | `GET /api/fs/list` 经 AllOrigins | HTTP 200，`code=200`，`total=5` | 取得真实根目录 JSON |
| Moon English 分类（代理 GET） | `GET /api/fs/list?path=/English` 经 AllOrigins | HTTP 200，首个作品 `AngelikaRouge`；后续同类请求出现 522 | 分类/作品结构真实存在 |
| Moon 本机 Windows 直连 | `GET /` 与 `POST /api/fs/list` | 均 HTTP 403，`challenge` | 两个出口 IP 都被拦 |
| Moon CDN | `GET https://mooncdn.asmrmoon.com/中文音声/婉儿别闹/餐厅与望春楼小剧场.flac` | HTTP 200，`audio/flac`，578615424 bytes | CDN 与样本路径真实存在 |
| Moon 浏览器 | `https://asmrmoon.com/` | 页面标题“请稍候…”，Turnstile；人工点击持续失败 | 云端浏览器被判定为需验证 |
| 对照 AList 站 | `POST https://pan.lm379.cn/api/fs/list`、`/search`、`/get` | 200，字段与 `raw_url` 正常 | AList 协议本身可用 |

## 关键结论

1. Hentai 的 Discover、Info、封面、音轨链路均通过真实请求验证。音轨必须带 `Range` 才返回 206，App 中 `Upstream.media` 对 `.opus` 自动补 `Range` 的逻辑是正确的。  
2. Hentai 的文本搜索在当前站点/接口下返回 0 条，编号搜索 `RJ245055` 返回 1 条。站内搜索页同样没有返回文本搜索结果，暂不能确认是客户端参数错误还是上游搜索服务本身异常。  
3. Moon 的 API 主机被 Cloudflare Turnstile 拦截，Linux 与 Windows 两个出口 IP 均返回 403，直接用 POST 没有取得业务 JSON。你点击持续不成功不是操作问题，是出口 IP 被验证策略拦住；继续重复点击没有意义。  
4. 通过 AllOrigins 代理的 GET 请求，实际取得了 Moon 根目录真实 JSON：`code=200`、`total=5`，内容为 `README.md`、`中文音声`、`日韩音声`、`English`、`使用说明`。这与当前 `AsmrMoonSource.loadCategories()` 的过滤逻辑一致：过滤 README 和“使用说明”后正好得到 3 个分类。  
5. 通过同一代理还取得了 `/English` 分类的真实列表，首个作品为 `AngelikaRouge`，路径为 `/English/AngelikaRouge`，说明“分类/作品”两层结构和 `name`/`is_dir`/`path` 字段真实存在。代理对后续分类和 `fs/get` 多次返回 522，因此搜索、取址、音轨仍未完整抓包。  
6. Moon 的媒体 CDN 可直连，样本路径返回完整 FLAC。说明资源与 CDN 路径真实存在，当前卡点是 API 入口的 Cloudflare 验证，而不是 Moon 没有内容或路径规则错误。  
7. ASMR.one 在当前云网络无法完成 TLS 握手，浏览器和 curl 都失败；App 内置 ECH 隧道只存在于 Android native 环境，当前环境无法复现，不能据此判断 App 内 ECH 链路也失败。  
8. 对照 AList 站点 `pan.lm379.cn` 的 `/api/fs/list`、`/api/fs/search`、`/api/fs/get` 均返回 200，`raw_url` 形如 `https://.../p/...?sign=...:0`，说明当前实现对 AList 字段和取址方式的理解是对的。  
9. Moon 根目录已取得真实响应，首页分类解析可以判定正确；但搜索、`fs/get`、音轨与字幕仍未完成真实闭环，不能宣称 Moon 全链路已验证。

## 对 App 的影响

- Hentai：首页、详情、封面、播放、下载均有真实上游依据。
- ASMR.one：当前测试网络不可达，需要真机/手机网络验证 ECH 链路。
- Moon：在直接网络下首页、搜索、详情都会卡在 API 的 Cloudflare 验证；媒体 CDN 可达，但必须先拿到 `raw_url` 或可用直链。根目录真实 JSON 已证明分类解析规则正确；当前版本会在 UI 显示“Cloudflare 人机验证拦截”，不会把验证 HTML 当数据解析。
- 这次复查没有改动 App 代码。Moon 的问题不是解析器不认识字段，而是 App 的直连请求拿不到 API 响应。
- 如果目标是让 Moon 在当前网络也可用，需要增加 App 内 WebView 完成 Turnstile 并共享 `cf_clearance` Cookie；仅靠外部浏览器验证无法把 Cookie 交给 OkHttp。该改动涉及验证页、CookieJar、失败回退和隐私边界，需单独确认后实施。

## 尚未闭环的边界

- 对照 AList 站 `pan.lm379.cn` 的搜索返回 `parent=/guest_dir/Book/...`，但 `fs/get` 只接受 `/Book/...`。这说明部分 AList 站的搜索 `parent` 可能带虚拟前缀。Moon 的根目录没有看到 `guest_dir`，但 Moon 搜索是否也有类似前缀尚未验证；当前 `AsmrMoonSource.search()` 直接使用 `parent + name`，若 Moon 存在虚拟前缀，搜索结果的详情会打不开。  
- Moon 的 `/api/fs/get`、音轨、字幕、封面尚未通过真实代理取得完整数据；代理多次 522，不能继续扩大结论。  
- 当前没有 Android 真机/模拟器，无法验证 App 内 OkHttp 是否也会被 Turnstile 拦住，以及手机移动网络是否能直接通过。

## 下一步建议

1. 在真实手机上安装 `ASMR播放器_v3.5.54.apk`，用移动网络分别切换 Hentai、Moon、ASMR.one，记录首页是否加载、错误文案和 HTTP 状态。  
2. 若 Moon 在手机上也返回 403，保留响应头和页面截图，再决定是否做内嵌验证页。  
3. 若 ASMR.one 在手机上正常而云端失败，说明是云端出口网络问题，不应改 App 请求逻辑。  
4. Hentai 文本搜索需要进一步用站点前端抓包确认参数；当前不贸然修改搜索编码。
