# ASMR 播放器 v3.5.45 审查与自检

版本：versionCode 132 / versionName 3.5.45  
包名：com.asmr.player

## 本轮修复

1. 翻译批次不再被单句失败“团灭”。
   - 原实现由 `index.html` 的 `Promise.all` 同时请求 8 句，任意一句抛出异常会使整批 8 句全部失败，日志表现就是“8 句翻译失败”。
   - 新增 `assets/bergamot/batch.js`：先并发翻译；只要有失败，就逐句重试，单句失败只留下该句空值，不再影响同批其他句子。
2. 翻译校验统一并放宽。
   - 新增 `TranslationValidator`，`OnlineTranslator` 与播放页 `JapaneseScript` 共用同一判定。
   - 中文译文保留片假名专名/拟声词时不再整句判失败；日文原文回声仍会被拒绝。
   - `validTranslation` 由“整批全部有效”改为“至少一句有效”，允许部分结果进入后续重试。
3. 播放页增加逐句兜底。
   - 分句段翻译失败后，除原有段级重试外，再按单条字幕逐句翻译一次，解决“段合并过长或分配失败导致整段保留日文”的情况。
   - 完成判定改为整份 SRT 级校验：时间轴、条数、逐句译文一起校验，避免重复时间戳或乱序时错误显示“已转简体”。
4. 翻译缓存路线增加有效性校验。
   - `SubtitleTranslationCache` 的键从 `hashCode + 长度` 改为文本 SHA-256，降低碰撞并让旧版本可能残留的无效缓存自然失效。
   - 播放页读取整份字幕缓存后，先校验时间轴、条数和逐句译文；不合格的缓存直接删除并重新翻译，避免旧缓存导致“标题已转简体、内容仍是日文”。
4. RJ 编号搜索按当前来源路由。
   - `searchWorkId()` 在 `ASMR_ONE` 下不再把 RJ 编号提前映射成 Hentai 合成 ID，而是走上游 `/api/search/{query}`。
   - `ASMR_HENTAI` 下仍直查 Hentai 合成 ID；纯数字 ID 仍直查详情。

## 真实数据测试

使用 Mozilla 官方 Bergamot 模型（jaen + enzh）在本机 Node 22 实际跑通，而不是只做静态检查。

输入 8 条日文字幕：

- `先生お待ちしていました`
- `ああこの香りですか`
- `先生がいらっしゃるからカモミールティーを入れておいたんです`
- `どうぞお召し上がりください`

实际输出（节选）：

- -> `老师,我一直在等你。`
- -> `哦,这气味?`
- -> `我把洋甘菊茶放进去,因为老师要来了。`
- -> `请尽情享受`

说明当前 `registry.json`、jaen/enzh 模型链、pivot 英语路径和批量封装都能产出中文，不是模型文件或注册表格式错误。

## 自动化验证

- `testDebugUnitTest`：66 个测试，0 失败，0 错误，0 跳过
- `assembleDebug`：成功
- `lintDebug`：0 error，21 warning
- APK：`ASMR播放器_v3.5.45.apk`，versionCode 132，versionName 3.5.45，28MB

新增/更新测试覆盖：

- 翻译校验：日文回声、含平假名残留、片假名中文译文、全假名输出、非日文源
- 翻译批处理：单句失败不影响同批、全失败时返回空值、逐句兜底
- Bergamot 页面：`index.html` 接入 `translateTexts`，不再使用整批 `Promise.all`
- 注册表结构：jaen/enzh 直接暴露 model/lex/vocab，符合 `translator.js` 读取方式
- 搜索路由：ASMR.one 下 RJ 不直查、Hentai 下 RJ 直查、页码 >1 不直查、纯数字直查
- 整份字幕缓存：时间轴/条数一致、日文回声拒绝、纯标点行保留、时间轴变化拒绝
- 字幕缓存键：同文本稳定、不同文本隔离

## 未完成与限制

- 当前环境无法直连 `api.asmr.one`：TLS 握手返回 `UNEXPECTED_EOF_WHILE_READING`，因此 RJ 搜索的上游返回值没有完成真机/真实接口验证。
- 没有 Android 真机或模拟器，Android WebView 内的 Bergamot 端到端链路未做 instrumentation；已用同一套模型和 JS 在 Node 中验证，但不能等同于真机 WebView 验证。
- 旧日志 v3.5.38 中“8 句翻译失败”的直接原因未能在真机复现；本轮已消除“单句失败拖垮整批”的结构性问题，并加上逐句兜底，但仍需在设备上抓一次新日志确认。
- 用户截图中底部仍显示日文、顶部显示“已转简体”的现象，可能同时涉及完成判定与失败句兜底；本轮已改完成判定和兜底逻辑，未在设备上复现确认。
