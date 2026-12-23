# AGENTS.md — DeepSeek(3rd) 维护指南与踩坑总结

非官方 DeepSeek 聊天 Android 客户端（Kotlin + Jetpack Compose），移植自官方 `deepseek-ai/chat-demo`（MIT）。
本文件沉淀本项目反复踩过的坑与既定约定，**接手前必读**，避免重犯。

---

## 0. 发布纪律（最重要，用户多次强调）

1. **先验证、再确认、后发布**。任何改动必须真机/模拟器 + 真实 API Key 验证，并**经用户明确确认（"发版/可以发"）后才发布**。严禁未验证就发、严禁猜诊断就发。
2. **绝不覆盖用户已填的真实 API Key**。debug 旁路 `--ez bypass_key true` 只在 `apiKey` 为空时写入测试值（见 `MainActivity`）。
3. 更新说明**默认短**（约 20 字，如"修复bug和新功能"），不写细节、不写"确认无bug"。个别版本用户允许写长时才写长。
4. 发布三处保持一致：国内云 `update.json`+APK、CF 官网、GitHub Release。发完核验 version/sha/size 一致。
5. 误发的版本要**删 Release**（`gh release delete vX --yes --cleanup-tag`）并改正官网/云清单说法。

## 1. 构建 / 发布命令

- JDK17: `C:\Users\OMEN\.gradle\jdks\eclipse_adoptium-17-amd64-windows.2`；ANDROID_HOME: `C:\Users\OMEN\AppData\Local\Android\Sdk`。
- 构建: `.\gradlew.bat --no-daemon testDebugUnitTest assembleDebug assembleRelease`（workdir `D:\dschat\DeepSeekChat`）。
- 版本: `app/build.gradle.kts` versionCode/versionName 递增；同步 `SettingsScreen` 版本文案。
- 发布脚本（**含密钥，只在 `D:\dschat` 本地，绝不进仓库**）:
  - `publish-cloud.ps1 -Version X -Notes "…" -Apk … -VersionCode N`（传 APK+update.json 到七牛 S3，url 指向 Worker 域名，并拷贝清单给 Worker 内嵌）
  - `build-worker.mjs`（node 生成 worker.mjs）→ `deploy-cf.ps1`（复用已有 Worker `deepseek3rd`，**不要新建**）
  - `publish-github.ps1`（REST 推源码，blob 上传带重试）→ `publish-release.ps1 -Version X`
- node: `C:\Users\OMEN\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\node\bin\node.exe`；python 同目录 `python\python.exe`。
- adb: `…\Sdk\platform-tools\adb.exe`。截图用 `shell screencap -p /sdcard/x.png` + `pull`（**不要** exec-out 重定向）。

## 2. 网络 / 分发坑

- **七牛 S3 直连不稳定，必须走 CF**。对象存 S3，对外下载/清单走 Worker 域名 `ds.imikufans.com`（Worker 服务端 SigV4 代取 S3）。
- `kodo.imikufans.com` CDN 套 Cloudflare **bot 人机验证**，okhttp/机房 IP 直接被拦。解法：给 `kodo…/ds.imikufans.com/ds3rd/*` 挂 **Worker 路由**（Worker 先于 bot 执行），旧版硬编码 kodo 也能拿到清单/下载。
- Worker 对**未知路径返回首页 HTML**！新增静态资源（如 whale.png）必须**既上传 S3 又加 Worker 路由**，否则返回 HTML（魔数 `3C21`）而非文件。PNG 魔数 `8950`、ZIP/APK `504B` 用来验真。
- S3 SigV4 用**原始字节 HMAC 链**（bat 里的 hex 链是错的）；path-style URL 需 `/imikufans/` 前缀。
- 更新检查顺序：Worker 清单 → kodo 清单 → GitHub；OkHttp 加**浏览器 UA 拦截器**防 bot 拦截。
- CF 部署 metadata 用 `@file` 保 JSON 引号；成功校验用 `-notmatch '"success":\s*true'`。GitHub blob 偶发 EOF/TLS 超时→**重试**。
- 账号有 `imikufans.com` zone 但 token **无 WAF/bot 编辑权**，别试图关 bot 验证，走 Worker 路由。

## 3. 数据 / 导入坑

- 官方导出 ZIP 的图片是 **STORED+EXT**：必须用 `java.util.zip.ZipFile`（读中央目录），**ZipInputStream 在 Android 读 0 字节**（曾致 `'file' is empty`）。
- 导入附件 `serverId=null`，首次发送才补传 → 大会话（上百图）首send 很慢，属正常；**不要**为此截断上下文。
- **上下文与官方 demo 一致：全量可用轮次，不截断**（曾误加截断被用户要求 revert）。
- **prompt caching**：须显式加 `cache_control:{type:ephemeral}` 断点（system 块数组 + 末轮助手末块），0.4.4 真机长会话实测 cacheRead=34944>0 确认有效。短会话（前缀<阈值）cacheRead=0 属正常。前缀保持稳定（system 常量、latest_reminder 放历史之后）。用 AppLog usage 埋点核对；验证用真实 Key 连发两轮看 cache_read。
- 消息树：流式回写**保留 parentId/selectedChildId**；新增用 `appendRound`；否则回复不可见/错误分叉。
- 个别图片上传失败→**跳过该图不阻断发送**（`localPath=null` 排除出请求）。
- **单对话 JSON**（`SessionJson`）：导出 `{format:"ds3rd-session",session,attachments:base64}`；导入**合并为新会话**（新 id、附件落盘、serverId 置空），不覆盖。入口：抽屉「导出为 JSON」、设置「导入单个对话(JSON)」。
- **反馈邮件**（`FeedbackHelper.emailFeedback(context, sessionFiles)`）：可勾选问题会话，`ACTION_SEND_MULTIPLE` 附日志+会话 JSON。
- **长按用户消息复制**：`UserMessageView` `combinedClickable`（需 `@OptIn(ExperimentalFoundationApi)`）+ 剪贴板 + Toast。

## 4. 渲染 / 媒体坑

- **回复正文改用内置 KaTeX WebView 渲染**（`RichMarkdown` + `assets/render.html` + markdown-it + KaTeX + mermaid），对齐官方，支持 array/颜色/中文/复杂块。JLatexMath(Markwon) 只用于思考块。
- **markdown-it 会转义 `\\` 破坏 LaTeX**：render.html 必须先把公式段（$$/$/\(/\[）stash 保护，markdown 渲染后再回填给 KaTeX auto-render。
- **KaTeX 方言差异**（`MathNormalizer.normalizeForKatex`）：模型可能输出 `\bgcolor/\fgcolor`→映射 `\colorbox/\textcolor`；`\scalebox` KaTeX 不支持→解包保留内容；颜色裸 hex 需补 `#`；`\(...\)`→`$`、`\[...\]`→`$$` 前置转换。
- WebView 高度由页面 `Android.setHeight` 回传自适应；`setTheme`/`renderMarkdown` 只能在 `onPageFinished` 后调用（否则 ReferenceError）。
- **每条回复只建一个 WebView**：模型搜索穿插会产生多个 Text 块，若每块各建 WebView 会 OOM 闪退（导入/聊天崩溃）。`AssistantMessageView` 须把非模板 Text 块合并成一段再交给单个 `RichMarkdown`。
- **长图**：Files API 能传但模型拒收超长图（`unsupported image`）→**上传前缩到 ≤4096**（`ImageResize`）。全屏看长图也要限制解码尺寸（超 Android 纹理上限会崩）。
- **公式（JLatexMath 路径）**：只认 `$$`；转换 `\(...\)`、`\[...\]`、单 `$`；裸公式行包裹且去首尾 `$$` 防漏；`\fcolorbox/\colorbox/\textcolor`→`\fgcolor/\bgcolor`；`[HTML]/[rgb]` 与 `#hex`；基线反射 `ALIGN_BASELINE`。
- **TTS 爆音**：PCM 16-bit 奇数字节跨块错位→carry 尾字节、只写偶数字节（`TtsPlayer`）。
- **滚动贴底**：`lastTick` 必须计入 **Thinking 块长度**，否则思考阶段不跟随（`ChatScreen`）。

## 5. 工具 / 环境坑

- **真机自测（必做）**：用户真机通过 adb 连接，**锁屏 PIN = 0831**。每次改完**主动**解锁自测，不要等用户提醒：
  `input keyevent KEYCODE_WAKEUP` → `input swipe 480 2000 480 600 200` → `input text 0831` → `input keyevent KEYCODE_ENTER` → `am start -n com.dschat.app/.MainActivity`。
  截图若全黑/是锁屏，先按此流程解锁再截图，不要直接让用户去解锁。

- PowerShell 5.1：`Get-Content -Raw` 把 UTF-8-no-BOM 当 ANSI→**中文乱码**；改文件用 edit 工具或 `[IO.File]::WriteAllText(…,UTF8-no-BOM)`；`Set-Content -Encoding UTF8` 带 BOM 会坏 gh JSON。
- 模拟器：首帧白等 ~6s；点击偶尔需重试；debug 与 release 签名冲突→先 `uninstall` 再装。
- `adb shell input text` 对 `+ = 空格` 等特殊字符会截断→测试输入用纯 ASCII 无空格。
- 真实报错要靠**真实 Key 调 API 复现**（如 unsupported image），不要凭空猜。

## 6. 验证清单（发布前）

- [ ] `testDebugUnitTest` 全过。
- [ ] 真机/模拟器 + 真实 Key：发送、思考贴底、长图会话不报错、公式无漏 `$$`。
- [ ] 三处 version/sha/size 一致；logo/静态资源魔数验真。
- [ ] 用户明确确认后才执行发布脚本。

---

## 7. 0.6.0（尚未发布）Miuix 重构、多服务商、模型与思考等级

> 状态：本地 `versionName = "0.6.0"` / `versionCode = 25`，Settings 文案同步为 0.6.0。
> 已真机自测主要路径，**尚未发版/尚未更新云端与官网**；先等用户验收并明确说可以发，才走三处发布。

- **依赖 / 工具链升级**：Miuix `0.8.8`（`top.yukonga.miuix.kmp:miuix-android:0.8.8`，Miuix 0.9.x 要 compileSdk 37 不适合）。Kotlin/Android/Compose/序列化插件均升到 **2.3.20**，AGP 保持 8.11.1，Gradle 8.14；`compileSdk = 36`、minSdk 26、targetSdk 35。app 里原有 `kotlinOptions` 改为 `kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }`，`resourceConfigurations` 改 `androidResources.localeFilters += listOf("zh", "en")`。`settings.gradle.kts` 的两处 repositories **先加阿里云镜像**（gradle-plugin/google/public），再 google/mavenCentral/gradlePluginPortal——原海外仓偶发 TLS handshake 失败。依赖新增 **`androidx.navigationevent:navigationevent-compose:1.0.2`**（必须显式添加，Miuix 的 runtime scope 不会传递）。
- **Miuix 坑（血泪）**：
  - 只要用了 `SuperBottomSheet` / `SuperDialog` / 任何 Miuix 弹层，根部必须提供 `NavigationEventDispatcherOwner`，否则后台就是 `IllegalStateException: No NavigationEventDispatcher was provided via LocalNavigationEventDispatcherOwner`。MainActivity：
    `val owner = rememberNavigationEventDispatcherOwner(parent = null)` → `CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) { … }`。**parent 必须显式 null**，不传会报 `No NavigationEventDispatcherOwner provided`。
  - Miuix `SmallTopAppBar` / `TopAppBar` 不管 `defaultWindowInsetsPadding` 是什么，都会再套 `WindowInsets.systemBars.only(Top)`。外层 Miuix `Scaffold` 若已经 `.padding(padding)`，还必须 `.consumeWindowInsets(padding)`，否则顶部出现双倍大缺口。当前 MainActivity 是 `.fillMaxSize().padding(padding).consumeWindowInsets(padding)`。
  - Miuix `TextButton` 只有 `(text: String, onClick: …)`，没有 Material 的 trailing content；本项目 `ui/MiuixCompat.kt` 提供同包适配 `TextButton(onClick,..){ content }` 和 `AlertDialog(...)`（内部就是 Miuix Button / SuperDialog），旧调用不用逐个改。若新写页面可以用 `MiuixCompat` 或直接 `Button{…}`。
  - Miuix `TextField(useLabelAsPlaceholder = true)` 在已有输入值时 label 完全不显示，必填字段（如 API Key）会“没有标题”；要用 `useLabelAsPlaceholder = false` 让 label 浮到上方，或者另加说明文字。
  - 组件层要 Miuix（basic/extra/theme），只保留 `androidx.compose.material.icons.*` 的矢量图标；不要再引入 material3 可见组件（旧的 Material3 依赖仍在但 UI 已清空）。
  - Theme：`Theme.kt` 的 `DsLight/DsDark` 已换成 Miuix 默认配色（light primary #3482FF、surface #F7F7F7、surfaceContainer 白、tertiaryContainer #EAF2FF、secondaryContainer #F0F0F0、error #E94634；dark 对应 #277AF7 / 黑 / #242424 等），`MiuixTheme(controller=ThemeController(ColorSchemeMode…))` 包住 MaterialTheme（兼容旧 Text 颜色 token）。Miuix 原生风格 = 灰底 + 白分组卡片 + 左对齐大标题 TopAppBar + tonal 按钮，不要再回退成白底/居中标题/细描边胶囊。
  - ChatScreen 顶部 `TopAppBar` + `MiuixScrollBehavior()`，外层 Column/滚动容器要 `.nestedScroll(behavior.nestedScrollConnection)` 才会滚动收起；`Scaffold` 内容要按 innerPadding 走，模型/设置页也一样。抽屉是自定义 `AnimatedVisibility` + `Surface(300.dp)`，不是 Material ModalDrawer。
  - Miuix `Card(onClick=…, insideMargin=…)` 的点击重载存在；`Surface(onClick=…, shape=…, color=…)` 用来做按钮 / 卡片。`InfiniteProgressIndicator(modifier,color,size,strokeWidth)` 等无旧 Material `color=` 参数。
  - **完全 Miuix 视觉（用户两次要求后定型）**：不要只换组件——按官方样例 `D:\dschat\miuix-example` 与 README 截图。使用 `top.yukonga.miuix.kmp:miuix-icons-android:0.8.8`（`MiuixIcons` + `top.yukonga.miuix.kmp.icon.extended.*`，如 `MiuixIcons.Add/Sidebar/VolumeUp/VolumeOff/More/Messages/Thinking`；`MiuixIcons.Menu` 不存在用 `Sidebar`，`VisibilityOff→Hide`）。聊天页顶栏去掉左侧汉堡，改为右对齐 Miuix `Sidebar/Volume/More` 三图标 + `TopAppBar` 大标题；More 打开“对话选项”SuperBottomSheet（开新对话/压缩/设置）。模型条、设置项、空会话开始页用 `Card` + `BasicComponent` 分组行；设置页每组一张 Card、组间 `SmallTitle`，主题用 Miuix `TabRow`；抽屉分组 Card 行。官方参考图在 `D:\dschat\miuix-example\shots`。
  - **启动图标**：按用户要求将 `res/drawable-nodpi/ic_launcher_foreground.png`（432×432 自适应前景）与各 `mipmap-*dpi/ic_launcher[_round].png` 的原图整体按 Lanczos 缩至 75% 并居中，画布/白色背景不变（1/4 缩小）。缩前原图备份在 `D:\dschat\backups\icon-before-shrink-20261223-080844`。以后改图标继续保留自适应前景安全区，不要把图案重新贴满。
  - **系统返回键**：`NavigationEventDispatcherOwner` 只保证 Miuix 弹层可渲染，并不会自动接管 Activity 返回；曾经在 SuperBottomSheet/设置页按返回直接退 Activity。为此页面里要明确加 activity `BackHandler`，按顺序关闭：provider picker → API 页面；聊天页 sheets（model/thinking/more）→ 摘要/编辑/语音 dialog → 抽屉；设置页 spec dialogs（导入确认/链接/反馈/删除/许可）→ settings；SessionDrawer 里 menu/rename/delete 先关；最后才由 `onBack`。顺带保存按钮需显式 `ButtonDefaults.buttonColors(color=primary, contentColor=onPrimary, disabledColor=disabledPrimaryButton…)` 才是 Miuix 蓝主按钮（默认按钮是灰色）。
  - **0.6.0 后续 UI 迭代（同样未发布）**：`AppPredictiveBack` 统一替代 Activity `BackHandler`（`PredictiveBackHandler` + progress 缩放/淡出；Manifest `enableOnBackInvokedCallback=true`）；各层返回顺序保留（sheet→dialog→drawer→页面）。主题支持 `system/light/dark/amoled`：普通深色用非纯黑（DsDark `#1A1A1D` 系），`纯黑` AMOLED 用 `DsAmoled`（真实画布 `#000000`）。`ThemeAccent/ThemeAccents` + `DsColors.withAccent` 提供蓝/紫/绿/橙/粉/青，`SettingsStore.themeColor` → `ChatViewModel.themeColor` → `DeepSeekTheme(theme, themeColor)`；主题标签缩为“系统/浅色/深色/纯黑”（Miuix `TabRow` 4 项否则被截断），`clip(RoundedCornerShape(14.dp))` 修直角。MiSans 只按系统字体目录自动检测（AppFonts→TextStyles；MarkdownText/`render.html` 亦优先 MiSans），Pixel 9 Pro 无 MiSans 时保持系统默认，不内置字体、设置不显示字体项。
  - **0.6.0 模型/思考交互**：聊天页顶栏模型条删除；模型按钮移到底部输入区 Add 与 Mic 之间，使用锚定 `SuperListPopup`（`ModelPickerButton`），卡片宽 280dp（搜索 TextField `insideMargin=DpSize(10,7)`、LazyColumn 最大约 190dp、maxHeight 520dp），内含模型 `SuperSpinner` 思考等级与模型服务商切换；搜索不缩成小 sheet。TopBar 左侧 `navigationIcon` 是 `MiuixIcons.Sidebar`，右侧只 Volume/More；More 必须用锚定 `SuperListPopup` + `ListPopupColumn`，且 `ListPopupColumn` 内不能用 `BasicComponent`（会 intrinsic crash）——用简单 Row/Text/Icon。左缘/内容区右滑拉抽屉（`pointerInput(edgeSwipeEnabled)`，y 在输入区上方，dx>10dp 起手，>=72dp 打开）。抽屉 Surface 全屏背景铺到导航栏，wrapper `.statusBarsPadding().navigationBarsPadding()`；聊天页由 MainActivity 直接全屏（不套外层 padding），TopAppBar 自行 statusInset，输入列 navigationBarsPadding。空会话只显示居中的“今天有什么可以帮到你？”纯文字，不放卡片/“开始对话”标题/“对话设置”卡。思考等级从空会话移到底部输入框正上方 `SuperSpinner`（`ThinkingLevels.options`，DS=关闭/低/高/最高；其它=自动/关闭/低/中/高）；`RequestBuilder.buildBody(..., reasoningEffort)` DeepSeek 用 `output_config.effort`，其它 provider 用现有映射。`ChatInputBar` 仍带未用旧参数（provider/thinkingLevel/onOpenThinking）可后续清。
- **多提供商（核心新增能力）**：
  - `data/Providers.kt`：`AiProvider`（DEEPSEEK、XIAOMI、OPENROUTER、VERCEL、OPENCODE_GO、OPENCODE_ZEN、COMMAND_CODE、CUSTOM）带 label/defaultBaseUrl/modelsUrl/docsUrl/defaultModel/protocol/hint、`fromId`、`supportsWebSearch`（仅 DeepSeek）、`ProviderProtocol`（DEEPSEEK/OPENAI_CHAT/RESPONSES/COMMAND_CODE）；`ModelOption(id,displayName,supportsReasoning,contextLength,endpoints)`；`ThinkingLevels` AUTO/OFF/LOW/MEDIUM/HIGH（DeepSeek 仅 关闭/开启；外部 自动/关闭/低/中/高）。
  - 入口：`ApiKeyScreen` 顶部服务商卡片点击弹 SuperDialog 选 8 家；DeepSeek Key 永远必填，切外部时额外显示该服务商 Key（Custom 还要 API 根地址）；文案说明 DeepSeek Key 用于联网搜索/语音/朗读，其他家 Key 仅用于该服务商对话与列表。验证由 `ChatViewModel.verifyAndSaveKeys(deepseekKey, target, providerKey, customBaseUrl)`：先 `DeepSeekClient.verifyApiKey`，再 `ProviderClient.fetchModels(target,…)`，**全部成功后才写 settings**；错误会带是哪一把 Key（DeepSeek API Key：… / 外部 label：…）。
  - `SettingsStore` 新键：`provider_id`、`thinking_level`（兼容旧 `thinking` 布尔）、`custom_base_url`、`provider_key_<id>`、`provider_model_<id>`；**DeepSeek Key 仍复用 `apiKey`**，语音/摘要/压缩始终用 `settings.apiKey`（DeepSeek），不能用当前外部 provider Key。
  - `net/ProviderClient.kt`：`fetchModels` 各家 `/models`（OpenRouter 列表公开，另 GET `/api/v1/key` 验证；Xiaomi 无 key 401；Vercel 过滤 type=="language"；OpenCode 过滤 type=="chat"；CommandCode 过滤 supported_endpoints）。`stream(...)` 把 OpenAI Chat SSE、OpenAI Responses SSE、CommandCode Claude 的 Anthropic `/messages` SSE 统一成 `StreamEvent` 给原 ChatViewModel 状态机。外部用 Chat Completions（OpenRouter/Vercel/OpenCode Go/Zen/小米/CommandCode 非 Claude）或 Responses（Custom）；CommandCode Claude 必须 `/messages`，且 Chat 与 Messages 都带稳定的 `CommandCode-Session-Id: <本地 session id>`（文档要求，否则 400）。OpenRouter 用 `reasoning:{enabled:false}/{effort:…}`，其他 Chat 用 `reasoning_effort`（off→none），Responses 用 `reasoning.effort`，AUTO 不传；CommandCode Claude 用 Anthropic budget_tokens 低 1024/中 4096/高 8192，`max_tokens = 8192 + budget`。外部不支持工具调用/联网搜索；图片转 data URL、文本附件内联≤120000 字、其他文档发占位提示；DeepSeek 仍走 Files API 原路径。
  - 端点备忘：OpenRouter `https://openrouter.ai/api/v1` + `/models`；Vercel `https://ai-gateway.vercel.sh/v1/models`；OpenCode Zen base `https://opencode.ai/inference/openai/v1`、列表 `/inference/v1/models`；Go base `https://opencode.ai/inference/go/openai/v1`、列表 `/inference/go/v1/models`；CommandCode base `https://api.commandcode.ai/provider/v1`；Xiaomi base `https://api.xiaomimimo.com/v1`；Custom 用户填根地址（`cleanBaseUrl` 会去尾 `/responses`、`/chat/completions`、`/models`）。外部仅用公开 /models + 无 key 探测过；OpenRouter/Vercel/OpenCode 无效 Key → 401；**CommandCode `/models` 对任意 key 都 200，没法靠列表验 Key**，保留未知风险。真机只验证过 DeepSeek Key，外部聊天需用户自己真 Key 再验。
  - 模型列表：聊天页顶栏模型条（provider.label + 当前 model）点击开 SuperBottomSheet：搜索框、刷新、loading/error、LazyColumn、支持思考 / 上下文长度徽标、当前对勾；选中写 settings.modelFor。`refreshModels(showErrors)` 随时拉列表，默认模型顺序为已存→provider.defaultModel→首项。OpenRouter/Vercel 列表 500+ 条，需 LazyColumn。
  - 思考等级：聊天页输入区“思考：<label>”按钮打开 SuperBottomSheet，按 provider 给 `ThinkingLevels.options`；当前 state `_thinkingLevel`，设置 `thinking_level` 并同步旧 `thinking` 布尔。DeepSeek v4-pro 等非 flash 模型限制见下。
  - **DeepSeek 模型能力坑（0.6.0 真机证的）**：`deepseek-v4-pro` 不接受 `server-side tool calls (deepseek_web_search, deepseek_read_url)` 和 `title` 生成，也不能收 `latest_reminder` 消息；只有 `deepseek-flash` 支持这些。RequestBuilder.buildBody 新增 `includeServerTools: Boolean = true`（false 时完全省略 tools 与 title）；toRequestMessages 原有 `includeReminder: Boolean = true`。ChatViewModel `deepSeekServerToolsAvailable(provider,model) = provider==DEEPSEEK && model.startsWith("deepseek-flash")`；send/edit/regenerate/continue 的 assistant.search / buildBody(includeServerTools, search, requestTitle) 与 toRequestMessages(includeReminder) 都按能力门控；ChatScreen `searchAvailable` 控制“智能搜索”按钮样式，不可用时 toast 提示选 DeepSeek 的 deepseek-flash。非 flash 模型用本地 `fallbackTitle`（提问首行/附件名前 24 字）补会话标题。v4-pro 纯聊天/思考正常；flash 的搜索 + 服务端标题已验证。以后新增模型一律按能力探测，不能假设 DeepSeek 模型都支持完整工具协议。
  - 外部 401 文案：`errorMessage(e, provider)` 会带外部 provider.label；`ProviderClient.fetchModels` OpenRouter `/key` 401 细分“OpenRouter API Key 无效”。`ProviderClient` 里外部错误 kind HTTP/STREAM/PROTOCOL/NETWORK，ChatViewModel 的 retry 逻辑仍共用。
- **测试备注**：本次 0.6.0 真机在 `54141FDAP0036A`（960×2142，PIN 0831；adb 路径见 §1/§5）。测试生成过 5 个会话，均已 force-stop 后用 `run-as com.dschat.app rm files/sessions/<id>.json` 清理；**用户原有 2 个会话（2026-11-27，efe5e123…/118a9da6…）完整保留**。再次测试别删用户旧会话；测试新建会话做完应清理。当前只做本地/真机验收，未发布、未动 docs/index.html 的版本号/官网下载与 update.json。
