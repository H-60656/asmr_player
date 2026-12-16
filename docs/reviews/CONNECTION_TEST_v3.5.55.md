# ASMR Moon 真实连接测试 v3.5.55

测试时间：2026-11-23（UTC+8）
测试出口：云主机直连，未使用 HTTP 代理（`curl --noproxy '*'`）；另有一次普通出口复测。

## 结论

Moon 的人机验证只发生在根域 `asmrmoon.com`，同一站点的 `www.asmrmoon.com` 可直接返回 AList JSON。v3.5.55 已把 Moon 主接口切到 `https://www.asmrmoon.com/`，`https://asmrmoon.com/` 作为兼容回退，并保留应用内验证页处理回退域仍被拦截的情况。

## 接口实测

### 1. 根域仍被 Cloudflare 拦截

```text
POST https://asmrmoon.com/api/fs/list
HTTP 403
cf-mitigated: challenge
body: MoonShield / challenge-platform HTML
```

### 2. `www` 域直接返回真实 JSON

```text
POST https://www.asmrmoon.com/api/fs/list
body: {"path":"/","password":"","page":1,"per_page":100,"refresh":false}
HTTP/2 200
content-type: application/json; charset=utf-8
content-length: 1429
```

连续 3 次请求均为 `200`，耗时约 0.65 秒：

```text
1:200 0.657314s 1429
2:200 0.654794s 1429
3:200 0.660469s 1429
```

根目录 `code=200`、`total=5`，内容与代理观测一致：`README.md`、`中文音声`、`日韩音声`、`English`、`使用说明`。

### 3. 分类目录

```text
POST /api/fs/list  path=/中文音声
code=200  total=345
首项：爱露可（目录），随后 葉月、露姆ルム、小鸟大王、其实是椰子啦、兰兰小苍、二呆啾、乌梅子酱

POST /api/fs/list  path=/中文音声/婉儿别闹
code=200  total=241
含 .mp3 与子目录，例如 ntr人妻家政妇.mp3、师生杂烩…mp3、牛全家系列（目录）

POST /api/fs/list  path=/English
code=200
首项：AngelikaRouge（目录）

POST /api/fs/list  path=/日韩音声
code=200
首项：Nareun（目录）
```

`/English/AngelikaRouge` 返回的是 AList 业务码，不是网络拦截：

```json
{"code":403,"message":"insufficient membership tier:2","data":{"reason":"tier","required_tier":2}}
```

说明该作品需要站点会员等级 2，App 会按业务错误提示，不应误判成 Cloudflare 验证失败。

### 4. 搜索

```text
POST /api/fs/search
body: {"parent":"/","keywords":"婉儿","page":1,"per_page":50,"password":""}
code=200  total=26
```

返回项包含：

```text
parent=/中文音声            name=婉儿别闹             is_dir=true
parent=/中文音声/婉儿别闹    name=婉儿老婆今天很想要.mp3  is_dir=false
parent=/中文音声/婉儿别闹    name=婉儿夫人             is_dir=true
parent=/中文音声/婉儿别闹/婉儿夫人 name=婉儿夫人7完结.mp3 is_dir=false
```

`parent + name` 拼接后就是可用的真实路径，未出现对照站 `pan.lm379.cn` 那种 `/guest_dir` 虚拟前缀。

### 5. 取播放地址与 CDN

```text
POST /api/fs/get
path=/中文音声/婉儿别闹/餐厅与望春楼小剧场.flac
code=200
raw_url=https://mooncdn.asmrmoon.com/%E4%B8%AD%E6%96%87%E9%9F%B3%E5%A3%B0/...flac?sign=...
```

对 `raw_url` 发 `HEAD`：

```text
HTTP 200
content-type: audio/flac
content-length: 578615424
```

与 v3.5.54 记录的 CDN 样本一致。CDN 不保证正确处理 Range，播放器仍按渐进下载处理。

## 代码对应

- `AsmrMoonSource.BASE_URL` 改为 `https://www.asmrmoon.com/`
- `AsmrMoonSource.VERIFY_URL` 保留 `https://asmrmoon.com/`
- `BASE_URLS` 顺序尝试主域与回退域；只有 Cloudflare 挑战/HTML 才切回退，AList 业务 `code != 200` 不切换
- `MoonCookieStore` 的 WebView Cookie 同步读取 `VERIFY_URL`，Cookie 域覆盖 `asmrmoon.com` 与 `www.asmrmoon.com`
- `MoonVerifyActivity` 加载 `VERIFY_URL`，完成验证后把 `cf_clearance` 写入 OkHttp CookieJar
- `Upstream.api` 与 `Upstream.media` 共用该 CookieJar

## 未闭环

- 当前云环境无 Android 真机/模拟器，WebView 验证页、`cf_clearance` 实际写入和 OkHttp 放行只能编译验证，未做真机运行验证。
- Cloudflare 可能把 `cf_clearance` 绑定到 TLS 指纹；WebView 获取的 Cookie 交给 OkHttp 不保证一定通过。主域 `www` 已可直接用，因此这条路径只作为回退域的兜底。
- `.m3u8` 未纳入音频扩展名，Moon 中含 `.m3u8` 的作品仍可能只显示目录或空音频列表。
- `English` 分类存在会员等级限制，App 只能提示上游业务错误，不能绕过。
