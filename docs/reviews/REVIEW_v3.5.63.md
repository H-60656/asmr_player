# ASMR 播放器 v3.5.63 审查与修复报告

- 包名：`com.asmr.player`
- 版本：`versionCode 150` / `versionName 3.5.63`
- SDK：compileSdk 35 / targetSdk 35 / minSdk 26
- 构建：`assembleDebug`，BUILD SUCCESSFUL
- 单测：168 tests / 0 failures / 0 errors（30 个测试类）
- Lint：0 error / 37 warning
- APK：`ASMR播放器_v3.5.63.apk`，Android Debug 签名
- APK MD5：`220b576ecea09aee236d7c6f51846480`
- APK 签名：Android Debug，证书 SHA-256 `7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`

## 本轮目标

用户要求“有无字幕同样交给上游处理”。本轮把首页“有字幕”筛选从只过滤已加载列表，改为随请求发送上游 `subtitle` 参数，并让切换筛选时重新请求第一页。

## 修改内容

1. `AsmrApi.works` 增加可选 `subtitle` 查询参数；`AsmrBridge.works` 在 `/api/works` 查询串中写入 `subtitle`。
2. `HomeSort.subtitleQuery` 映射：
   - `全部字幕` → 不发送
   - `有字幕` → `subtitle=1`
   - `无字幕` → 不发送，由上游返回的 `has_subtitle=false` 排除
3. `HomeViewModel.setSubtitleFilter` 改为与排序切换一致：清空列表、推荐、页码、分页状态和错误，重新请求第一页。
4. `HomeViewModel.load` 同时传递 `order`、`sort` 和 `subtitle`；排序与字幕筛选可以在同一次上游请求中生效。
5. 推荐接口同步传递字幕参数：
   - 直连 `popular(page, subtitle)`
   - 代理 `PopularRequest(page = 1, subtitle = subtitle)`
6. `AsmrRepository.works` 在上游拒绝参数时保留回退逻辑，避免带 subtitle 的请求失败后整页不可用。

## 上游参数依据

ASMRManager 2.6.14 的 `BrowseParams` 中 `subtitle` 为布尔值，序列化为 `str(int(subtitle))`，即只有 `0` / `1`：

- `0`：不按字幕筛选
- `1`：只返回有中文字幕的作品

上游没有“无字幕”查询值，因此不能把“无字幕”作为服务端过滤条件；本轮仍用上游返回的 `has_subtitle` 字段做排除，不根据文件名、扩展名或本地扫描推断。

## 验证结果

- `testDebugUnitTest`：BUILD SUCCESSFUL，168 tests / 0 failures / 0 errors。
- 新增 `HomeSortTest.subtitleQuerySendsOnlySubtitleFilterToUpstream`：
  - 全部 → null
  - 有字幕 → 1
  - 无字幕 → null
- `assembleDebug`：BUILD SUCCESSFUL，APK 经 `aapt2` 校验为 `150 / 3.5.63`。
- Lint：0 error / 37 warning。

## 仍需真机验证

当前环境没有 Android 真机或模拟器，且本机直连 `api.asmr.one` 仍 TLS 断开，未完成：

- 真实上游 `subtitle=1` 返回的作品是否全部 `has_subtitle=true`
- 代理链路 `/api/asmr/works` 是否完整转发 `subtitle` 参数
- 切换“有字幕”后分页是否仍能继续加载、总数是否准确
- “无字幕”在仅有一页数据时的列表密度是否符合预期

## 已知未改项

- 上游没有“无字幕”查询参数，因此“无字幕”仍是客户端按上游 `has_subtitle` 排除，不是服务端查询。
- 推荐接口的 `subtitle` 参数实际是否被上游推荐服务采用，需真机抓包确认。
- 本地 Moon 目录的字幕存在性仍由目录扫描产生，因为 Moon 没有独立的作品级 `has_subtitle` 元数据。
