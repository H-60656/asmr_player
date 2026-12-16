# ASMR 播放器 v3.5.60 审查与修复报告

- 包名：`com.asmr.player`
- 版本：`versionCode 147` / `versionName 3.5.60`
- SDK：compileSdk 35 / targetSdk 35 / minSdk 26
- 构建：`assembleDebug`，BUILD SUCCESSFUL
- 单测：150 tests / 0 failures / 0 errors（28 个测试类）
- Lint：0 error / 37 warning
- APK：`ASMR播放器_v3.5.60.apk`，Android Debug 签名
- APK MD5：`770e767b048ba172fa99c75ff3598f91`
- 签名证书 SHA-256：`7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`

## 本轮目标

用户要求优化首页排序，并补充三条约束：

1. 切换排序必须重新向资源站请求，不能只在本地重排已有列表。
2. 首页当前音频内容固定、缺乏多样性。
3. 社团名要支持作为标签点击。

## 修改内容

1. 首页默认排序改为“随机”。`HomeUiState.sortMode` 默认 `HomeSort.RANDOM`，排序条为“随机 / 最新 / 标题 / 时长 / 评分”。
2. `HomeViewModel.setSortMode` 不再只更新状态：切换时清空当前列表、推荐、页码和分页状态，调用 `refresh()` 重新请求第一页；切换同一排序直接返回。
3. `HomeSort` 增加服务端排序映射 `queryFor(mode)`：
   - 随机：`order=random`
   - 最新：`order=release` + `sort=desc`
   - 标题、时长：先按 `release desc` 拉取，再在客户端排序
   - 评分：`order=rate_average_2dp` + `sort=desc`
4. `AsmrApi.works`、`AsmrBridge.works`、`AsmrRepository.works` 增加 `order` / `sort` 参数；`AsmrApi` 使用 Retrofit `@Query`，`AsmrBridge` 使用 URL 编码拼接。
5. ASMR.one 排序请求失败时，`AsmrRepository` 自动回退无排序参数的默认列表，避免上游拒绝 `order=random` 时首页直接报错。
6. 首页请求成功后按当前排序模式处理：随机模式对每页结果执行一次 `shuffled()`，再按 ID 去重合并；非 ASMR.one 源或不支持服务端排序时也能获得首屏变化。
7. `WorkCard` 增加可选 `onCircleClick` 回调，社团文本变为可点击标签；首页普通卡片和推荐卡片都接入 `onOpenSearch(work.circleName)`，详情页社团名也接入 `onTagClick`。
8. `AppRoot` 为 `HomeScreen` 增加 `onOpenSearch`，点击社团后走现有 `Routes.search`，由 `SearchScreen` 的 `initialQuery` 自动提交社团名搜索。

## 验证结果

- `testDebugUnitTest`：BUILD SUCCESSFUL，150 tests / 0 failures / 0 errors。
- `assembleDebug`：BUILD SUCCESSFUL，APK 经 `aapt2` 校验为 `147 / 3.5.60`。
- APK 签名校验：Android Debug 证书 SHA-256 `7f41cdd17397275c5123fece51209d05dea17e2e78e4de8cbf28adaf9edbcfcb`。
- 新增/更新 `HomeSortTest`：覆盖随机模式保持源顺序、`queryFor` 映射、中文日期和同日 ID 排序、字幕筛选。
- 上游参数依据：ASMRManager 2.6.14 的 `BrowseParams` 明确向 `/api/works` 发送 `page`、`pageSize`、`subtitle`、`order`、`sort`；`order` 可选值包含 `random`、`release`、`rate_average_2dp`。本机直接访问 `api.asmr.one` 仍被 TLS 断开，未能取得真实 JSON 响应，因此排序参数的真实返回行为仍需 App 内隧道或真机验证。

## 仍需真机验证

当前环境没有 Android 真机或模拟器，未完成以下实测：

- 切换“随机/最新/标题/时长/评分”后是否每次都发出新请求，且列表在响应前不保留旧排序结果
- ASMR.one `order=random` 在 App 内 ECH/BoringSSL 隧道下是否返回随机页，翻页是否出现大量重复
- 随机模式下 `endReached` 的终止条件是否会导致无限加载
- 点击首页卡片社团名是否只触发搜索、不误触作品卡片
- 社团名搜索在 ASMR.one 上游是否真正匹配社团字段，而不是标题或标签误命中

## 已知未改项

- Hentai 的 `/Core/Discover` 和 Moon 的分类目录没有接入服务端排序；本轮只做客户端打乱，不能保证跨刷新一定出现全新作品集合。
- 随机模式翻页仍按页请求；若上游随机页重复，依靠 `distinctBy(id)` 去重，可能出现单页新增作品少于预期。
- 未增加首页排序请求的埋点，无法给出每次切换的实际网络耗时。
