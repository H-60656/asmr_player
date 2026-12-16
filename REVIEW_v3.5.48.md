# ASMR 播放器 v3.5.48 审查说明

## 版本

- versionCode 135
- versionName 3.5.48
- 包名 com.asmr.player

## 问题

用户反馈「通道状态检测结果与实际使用不符，结果显示部分节点可用」。

上传日志（3.5.47，OnePlus PJE110，Android 16）显示：

- `15:52:27 NET 诊断 节点 3/3 可连；隧道=可尝试`
- 同一时间前后持续出现 `TUNNEL api.asmr.one@... 打开失败：tls handshake failed`
- `15:53:15 TUNNEL api.asmr.one 隧道全部失败`
- `15:53:18 NET 诊断 节点 2/3 可连`，但 ECH 请求仍失败

根因是旧检测只做 TCP 443 连接，TCP 端口可达被当成“节点可用”；实际 ECH 握手失败，真实请求走不通。

## 修复

### 1. 检测改为真实 ECH 请求

`data/remote/EchTunnel.kt`

- 新增 `probe(host)`：对每个节点调用 `EchNative.open()`，请求 `/api/works?page=1`，读取真实 HTTP 状态后关闭句柄。
- 返回 `TunnelProbeNode(ip, handshake, status, error)` 与 `TunnelProbe(nodes, dynamicEch)`。
- 只有 ECH 握手成功且 HTTP 2xx 才算可用。
- 探测复用现有节点顺序、ECH 配置与串行 gate，不另建一套连接逻辑。

### 2. 诊断结论改为 ECH 可用数

`data/remote/NetworkDiagnostics.kt`

- `ProbeResult` 字段改为 `usable / total / tcpReachable / tunnel / text`。
- `healthy` 只看 ECH 可用数，不再看 TCP 可达数。
- 文本改为：
  - `ECH 通道 0/3 可用`
  - `TCP 端口可达 3/3（仅端口连通，不代表通道可用）`
  - 失败节点标注连接失败 / ECH 握手失败 / HTTP 状态
- 旧 `probe()` 保留，`OfflineCacheSync` 不受影响。

### 3. 状态卡按真实请求结果着色

`data/remote/SourceRouter.kt`、`data/repo/AsmrRepository.kt`、设置页

- `SourceRouter` 新增 `RouteResult`：`IDLE` / `BUILTIN_OK` / `BACKUP_OK` / `FAILED`。
- 每次请求结束记录真实结果，区分内置通道成功、备用接口成功、全部失败。
- 设置页「内置通道」不再只显示本地代理就绪：
  - 本地就绪但最近请求失败 → 红色“本地就绪 · 请求失败”
  - 内置请求成功 → “本地就绪 · 请求成功”
  - 备用接口胜出 → 黄色“本地就绪 · 备用胜出”
  - 未发起请求 → “就绪 · 未验证上游”
- 「上次请求通道」追加成功/失败结果，失败时显示红色。
- ASMR Hentai 来源不误用 ASMR.one 的内置请求结果，避免切换来源后显示错误的红色失败状态。

## 测试

新增/更新：

- `data/remote/ProbeResultTest.kt`
  - TCP 3/3 可达但 ECH 0/3 时 `healthy=false`
  - 至少 1 个 ECH 成功时 `healthy=true`
  - 连接失败、TLS/ECH 握手失败、HTTP 502 分类正确
- `ui/screens/settings/ChannelStatusTest.kt`
  - 请求失败不会显示为成功
  - 内置成功、备用成功、站点直连标题正确

全量结果：

- `testDebugUnitTest`：87 个测试，0 失败 / 0 错误 / 0 跳过
- `assembleDebug`：成功
- `lintDebug`：0 error / 21 warning

## 未验证项

- 没有 Android 真机/模拟器，无法在当前环境执行 native ECH 探测；实际探测逻辑依据项目现有 `EchNative.open` 与日志中的失败路径实现。
- 探测会占用 `openGate` 并可能耗时数秒，期间可能延迟并发请求。
- 状态卡只展示最近一次请求结果，不做持续健康检查；下一次请求会刷新。
- 源切换后旧的 ASMR.one 请求结果会保留在数据层，但 Hentai 来源的界面不再引用它。

## 构建产物

- APK：`app/build/outputs/apk/debug/app-debug.apk`
- 版本：versionCode 135 / versionName 3.5.48
