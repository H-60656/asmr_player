# v3.5.49 审查记录

## 变更

- 新增 `AbLoopRange` 与 `AbLoopRangeTest`。
- `PlayerUiState` 增加 A/B 起止字段与 `abLoopActive` 派生状态。
- `PlayerConnection`：
  - 新增 `setAbStart`、`setAbEnd`、`clearAbLoop`。
  - ticker 在 A-B 激活时以 200ms 检查位置，命中 B 点后回跳到 A 点。
  - `onMediaItemTransition` 与播放服务断开时清除 A-B 区间。
- `PlayerViewModel` 暴露 A-B 操作。
- `PlayerScreen`：
  - 播放页新增「A-B 循环」胶囊与设置面板。
  - 字幕面板每句显示时间戳并支持点击跳转，跳转位置扣除当前字幕偏移。

## 验证结果

- 单元测试：92 个，0 失败 / 0 错误 / 0 跳过。
- `assembleDebug`：成功。
- `lintDebug`：0 error / 21 warning，均为既有警告，无新增 error。
- APK：versionCode 136 / versionName 3.5.49。

## 风险与限制

- A-B 回跳依赖 200ms ticker，高倍速下仍可能有数百毫秒越界；未用 `ClippingConfiguration`，避免改变 Media3 时间线与队列行为。
- A-B 区间不持久化，切歌或服务重连后清除。
- 字幕跳转按当前字幕偏移反算播放位置；若字幕本身时间轴错误，跳转也会沿用该偏移。
- 当前环境无 Android 真机/模拟器，本轮未做真机交互与音频回跳验证。
- 对比报告中的其他能力缺口未在本轮实现，见 `BENCHMARK_v3.5.49.md` 后续优先级。

## 自检

- A/B 值小于 1 秒时拒绝设置。
- B 点超过曲目时长时夹取到时长末尾。
- `abStartMs=-1` 的初始状态不会误判为激活。
- 切歌时 `onMediaItemTransition` 清除区间，避免跨曲目串用。
- 字幕点击使用 `coerceAtLeast(0)`，不会传入负数 seek。
