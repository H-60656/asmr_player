# ASMR 播放器 v3.5.47 审查说明

## 版本

- versionCode 134
- versionName 3.5.47
- 包名 com.asmr.player

## 本次需求

增加通道状态显示。

## 实现

### 1. ECH 通道状态

`data/remote/EchTunnel.kt`

- 新增 `EchState`：`STARTING` / `READY` / `UNAVAILABLE`。
- `state: StateFlow<EchState>` 对外暴露，端口通过 `localPort` 读取。
- 本地监听建立后置为 `READY`；native 不可用、监听失败或退出时置为 `UNAVAILABLE`。

### 2. 请求通道状态

`data/remote/SourceRouter.kt`、`data/repo/AsmrRepository.kt`

- 新增 `requested: StateFlow<Boolean>`，首次调用 `call()` 时置 true。
- 保留原有 `mode`，用于区分内置直连与备用接口胜出。
- `AsmrRepository` 暴露 `routed`，供设置页观察。

### 3. 设置页通道状态卡

`ui/screens/settings/SettingsScreen.kt`、`SettingsViewModel.kt`

新增「通道状态」卡片，显示：

- 内置通道：启动中 / 就绪（含本地端口）/ 不可用
- 上次请求通道：等待首次请求 / 内置 ECH 直连 / 备用接口 / ASMR Hentai 站点直连
- 备用接口：未配置 / 已配置未测试 / 测试通过 / 测试失败
- 「检测节点通道」按钮，调用 `NetworkDiagnostics` 探测内置节点与隧道冷却状态

状态来源：

- ECH：`EchTunnel.state`
- 请求通道：`AsmrRepository.routed` + `AsmrRepository.mode`
- 备用接口：当前输入地址与已有测试结果

### 4. 诊断结果结构化

`data/remote/NetworkDiagnostics.kt`

- 新增 `ProbeResult(reachable, total, tunnel, text)` 与 `healthy`。
- 新增 `diagnose()`；原 `probe()` 保留并返回 `text`，不影响下载离线同步调用。

## 自检

1. `EchTunnel` 原来只有 `ready` 布尔值，UI 无法观察启动中/不可用；本次补状态流，不改变原有 `wrap()` 行为。
2. `SourceRouter.mode` 初始值就是 `DIRECT`，直接显示会误导为已走内置通道；新增 `routed` 区分「尚未请求」。
3. ASMR Hentai 不经过 `SourceRouter`，状态卡按当前来源单独显示站点直连。
4. 备用接口状态基于输入框当前值和已有测试结果，不伪造在线状态。
5. 诊断结果同时返回可读文本和可达节点数，UI 不再靠解析字符串判断成功。

## 测试

新增 `ui/screens/settings/ChannelStatusTest.kt`：

- Hentai 来源始终显示站点直连
- 首次请求前显示等待
- 内置直连与备用接口可区分
- 通道标题与 ECH 状态标题正确

全量结果：

- `testDebugUnitTest`：83 个测试，0 失败 / 0 错误 / 0 跳过
- `assembleDebug`：成功
- `lintDebug`：0 error / 21 warning

## 未验证项

- 当前环境没有 Android 真机或模拟器，设置页状态卡的实际渲染、按钮交互和实时刷新未做真机验证。
- ECH 状态只反映本地代理监听是否建立，不额外发起真实上游请求验证通道可用性；真实可用性仍以请求结果和「检测节点通道」为准。
- 备用接口状态依赖用户手动测试，不会自动周期探测。

## 构建产物

- APK：`app/build/outputs/apk/debug/app-debug.apk`
- 版本：versionCode 134 / versionName 3.5.47
