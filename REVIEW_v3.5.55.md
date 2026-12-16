# v3.5.55 审查与修改记录

## 目标

在 `com.asmr.player` 工程内解决 `asmrmoon.com` 的真实连接问题，并保留应用内 Cloudflare 验证兜底。

## 根因

v3.5.54 的 Moon 数据源本身按 AList 协议实现，字段和取址逻辑正确，但主接口域名 `https://asmrmoon.com/` 被 Cloudflare 人机验证拦截。真实抓包发现：

- `https://asmrmoon.com/api/fs/list`：HTTP 403，`cf-mitigated: challenge`，MoonShield HTML。
- `https://www.asmrmoon.com/api/fs/list`：HTTP 200，真实 AList JSON。
- 同一路径的 `/api/fs/search`、`/api/fs/get` 在 `www` 域同样返回 200；`fs/get` 的 `raw_url` 指向 `mooncdn.asmrmoon.com`。

因此主问题不是接口结构，而是入口域名。

## 修改

### 1. Moon 主域切换与回退

`AsmrMoonSource.kt`：

- `BASE_URL` 改为 `https://www.asmrmoon.com/`。
- 新增 `VERIFY_URL = https://asmrmoon.com/`，保留原被挑战域。
- 新增 `BASE_URLS`，`post()` 按顺序尝试主域和回退域。
- 只有 Cloudflare 挑战、`cf-mitigated: challenge`、`MOONSHIELD`、`challenge-platform`、`cf_chl`、403/429/503 HTML 才切换；AList 业务 `code != 200` 直接抛出上游文案，避免把会员等级限制误判为网络问题。
- 验证异常文案改为提示使用应用内验证页，不再声称“暂未接入”。

### 2. 应用内验证页与 Cookie 共享

新增：

- `MoonCookieStore.kt`：实现 OkHttp `CookieJar`，从 WebView `CookieManager` 同步 Cookie，存储 `SharedPreferences("moon_cookie")`，只对 Moon 域回传，30 分钟 TTL。
- `MoonVerifyActivity.kt`：WebView 加载 `VERIFY_URL`，启用 JS/DOM Storage/第三方 Cookie，UA 与 OkHttp 一致；完成后同步 Cookie，检测到 `cf_clearance` 才返回 `RESULT_OK`。

接线：

- `Upstream.api`、`Upstream.media` 的 `OkHttpClient.Builder` 加 `.cookieJar(MoonCookieStore)`。
- `AndroidManifest.xml` 注册 `.ui.screens.moon.MoonVerifyActivity`，`exported=false`。
- `Common.kt` 的 `ErrorPanel` 增加可选 `actionLabel` / `onAction`。
- `HomeScreen` 在 Moon 错误面板显示“验证 Moon”，空状态文案改为先完成人机验证。
- `SettingsScreen` 在 Moon 来源下显示“打开 Moon 验证页”。
- `AppRoot` 用 `Intent` 启动验证页。
- `MoonCookieStore` 的 `syncFromWebView()` 读取 `VERIFY_URL` 的 Cookie，WebView 也加载 `VERIFY_URL`。

### 3. 版本

- `versionCode 141 → 142`
- `versionName 3.5.54 → 3.5.55`

## 验证

```text
./gradlew compileDebugKotlin --offline --no-daemon   BUILD SUCCESSFUL
./gradlew testDebugUnitTest --offline --no-daemon    129 tests / 0 failures / 0 errors
./gradlew lintDebug --offline --no-daemon            0 error / 28 warning
./gradlew assembleDebug --offline --no-daemon        BUILD SUCCESSFUL
```

新增测试 `usesReachableHostWithLegacyFallback` 固定主域与验证域，防止回退到错误域名。

APK 校验：

```text
package com.asmr.player
versionCode 142
versionName 3.5.55
minSdk 26 / targetSdk 35
签名 Android Debug
```

## 已知限制

- 无 Android 真机/模拟器，WebView 验证页未做运行验证；`cf_clearance` 是否能被 OkHttp 接受仍取决于 Cloudflare 的 TLS/UA 绑定策略。
- 主域 `www` 已能直接返回 AList JSON，因此正常路径不依赖 WebView 验证。
- Moon 的 `.m3u8` 文件未纳入音频扩展名，相关作品可能没有可播放音轨。
- `English` 分类的部分作品有会员等级限制，属于上游业务限制。
- 主域和回退域的可用性可能随 Cloudflare 配置变化，代码保留顺序回退，但不做代理绕过。
