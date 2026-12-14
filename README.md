# ARCANA · 塔罗秘境与 AI 多轮解牌平台

<p align="center">
  <strong>Spring Boot 4.2 · Java 17 · AgentScope Java 2.0.4 · PostgreSQL · Redis · Flyway · MyBatis-Plus</strong>
</p>

一个集 **纯 CSS/SVG 78 张韦特塔罗牌动态渲染**、**正逆位 RAG 深度知识文档库**、**AgentScope 多轮记忆推理**、**纯白极简前台（仿 Ouranic 视觉风格）**、**类 Halo 后台管理控制台** 与 **全链路反爬虫/黑名单/Token 成本防护** 于一体的完整全栈项目。

- 在线演示前台：`https://clementgan.online/`
- 管理后台入口：`https://clementgan.online/admin`

---

## 目录

- [一、页面效果展示](#一页面效果展示)
- [二、核心特性与模块设计](#二核心特性与模块设计)
- [三、系统架构与请求链路](#三系统架构与请求链路)
- [四、塔罗知识文档库（RAG 核心资产）](#四塔罗知识文档库rag-核心资产)
- [五、预设牌阵与数据库设计（Flyway V1~V6）](#五预设牌阵与数据库设计flyway-v1v6)
- [六、安全防御、反爬虫与 AI 成本治理](#六安全防御反爬虫与-ai-成本治理)
- [七、仓库目录结构](#七仓库目录结构)
- [八、环境变量配置（.env 示例）](#八环境变量配置env-示例)
- [九、本地编译运行与生产部署](#九本地编译运行与生产部署)
- [十、核心 API 接口速查](#十核心-api-接口速查)

---

## 一、页面效果展示

### 1. 纯白极简首页纵深展廊（默认浅色）
参照 Ouranic 的极简交互布局，采用 `#ffffff` 纯白背景与 `scroll-snap-type: y mandatory` 纵向吸附画廊，左侧固定中线索引栏（`01`–`04`）通过 `IntersectionObserver` 与 `每日单牌`、`多牌占卜`、`七八典籍`、`占卜档案` 实时联动。

![纯白极简首页展廊](docs/screenshots/home.png)

### 2. 游客免登录单牌 3D 翻牌与 RAG 深度解析
无需注册登录即可抽取每日单牌，通过纯前端 JS + CSS/SVG 牌面绘制引擎完成 3D 翻牌、正/逆位自动旋转与角标标识，并直接加载本地知识文档库的 5 章节结构化解析。

![游客单牌 3D 翻牌与 RAG 解析](docs/screenshots/single-card.png)

### 3. 登录后多牌阵 AI 解读与多轮追问
支持 5 种预设牌阵及自定义牌数（上限 10 张）。登录并获取单次调用凭证（`X-Oracle-Ticket`）后，系统注入 RAG 上下文由 DeepSeek / DashScope 智能体解牌，并支持同一会话内连续追问。

![多牌阵占卜台](docs/screenshots/reading-spreads.png)

### 4. 七八典籍与语义检索详情抽屉
支持按「全部 78 张 / 大阿卡纳 / 权杖 / 圣杯 / 宝剑 / 星币」筛选与中文语义检索；点击任意牌面从右侧滑出纯白详情抽屉，可零网络请求即时切换「正位 / 逆位」对比解析。

![78 牌典籍列表与纯白滑出详情抽屉](docs/screenshots/library-drawer.png)

### 5. 磨砂白登录 / 邮箱验证码 / 注册弹窗
采用低干扰磨砂白遮罩搭配实心黑主按钮，支持密码登录、6 位 HTML 邮件验证码免密登录与账号注册（内置保留词与管理员撞名防护）。

![纯白磨砂登录与注册弹窗](docs/screenshots/auth-modal.png)

### 6. 类 Halo 后台管理控制台（`/admin`）
独立管理端提供仪表盘 PV/UV 趋势图、牌阵分布、全站问答详情抽屉、网站访问明细、AI 调用与真实 Token 监控、**爬虫与 IP/设备黑名单管理**、RAG 索引重建与用户权限控制。

![类 Halo 管理员控制台登录门户](docs/screenshots/admin-console.png)

---

## 二、核心特性与模块设计

- **纯代码塔罗牌面绘制引擎**：不依赖外部图片资源，由 `tarot-card-art.js` 与 `tarot-cards.css` 动态生成 78 张牌（22 张大阿卡纳意象徽章 + 56 张小阿卡纳点数网格与宫廷符号）以及 3D 翻牌与逆位旋转动效。
- **每日单牌一次限额**：离线单牌抽取（`GET /api/tarot/draw?count=1`）与已登录 AI 单牌牌阵（`single_card`）均按自然日限制每日一次（游客双重绑定 `X-Device-Id` 与来源 IP，已登录用户绑定 `userId`，Redis 定时至次日 `00:00`；页面刷新自动回显今日已抽结果并锁定重抽按钮，AI 调用失败自动退还配额）。
- **AgentScope Java 多轮记忆与端到端 SSE 流式输出**：基于 `ReActAgent`、`PostgresAgentStateStore`（按 `(userId, sessionId)` 隔离与持久化状态）以及 `SimpleKnowledge` 实现多轮追问；提供 `/api/v1/arcana/oracle/invoke/stream` 与 `/continue/stream` 真流式接口（`text/event-stream`），首字毫秒级响应并在 `done` 事件中结算真实 `ChatUsage` Token 与入库，同时保留同步接口兼容。
- **双模式嵌入检索**：支持零外部模型成本的本地 384 维中文哈希嵌入（`local-hash` + `memory`），也可一键切换为 `openai-compatible` 嵌入模型配合 PostgreSQL `pgvector` 持久化向量存储。
- **权限分层与 AI 隐匿网关**：游客开放每日单牌与 78 牌 RAG 典籍；全部 AI 占卜及追问必须登录后调用隐匿路由 `/api/v1/arcana/oracle/**`，杜绝未授权消耗模型额度。

---

## 三、系统架构与请求链路

```mermaid
flowchart LR
    U["用户浏览器 / 客户端"] -->|"HTTPS / TLS 1.3 (Nginx · SSE proxy_buffering off)"| F1["RedisTokenAuthenticationFilter<br/>Bearer 令牌与用户上下文"]
    F1 --> F2["AntiCrawlerFilter<br/>黑名单 · 蜜罐 · UA · 突发频控"]
    F2 --> F3["SiteAccessTrackingFilter<br/>PV / UV / VisitorId 采集"]
    F3 --> C1["TarotController<br/>公共牌库 · 每日单牌(1次/日) · RAG 检索"]
    F3 --> C2["OracleController<br/>隐匿 AI 网关 · X-Oracle-Ticket · 同步 / SSE 流式"]
    F3 --> C3["AuthController / AdminController<br/>注册登录 · Halo 后台管理"]
    C2 --> S["TarotReadingService<br/>AgentScope ReActAgent + TarotContextWindowHook"]
    S --> RAG["TarotKnowledgeService<br/>80 篇 Markdown / 精简上下文组装"]
    S --> LLM["DeepSeek / DashScope LLM API<br/>流式输出 delta + 真实 ChatUsage Token"]
    S --> PG[("PostgreSQL 14+<br/>业务表 · Flyway V1~V6 · 会话状态")]
    F1 --> RD[("Redis 6+<br/>令牌 · 验证码 · 每日单牌锁 · 限流 · 分布式锁")]
    C2 --> GUARD["AiUsageGuardService<br/>Token 审计与 SMTP 异常告警"]
```

---

## 四、塔罗知识文档库（RAG 核心资产）

项目的塔罗牌义知识库位于 [`src/main/resources/knowledge/tarot/`](src/main/resources/knowledge/tarot/)，全部为结构化中文 Markdown 文档，共 **80 篇文档**（应用启动时由 `TarotKnowledgeService` 与 `TarotMarkdownKnowledgeParser` 自动切片为 **401 个语义分片** 载入向量库）。

### 1. 文档目录分布

| 目录 | 数量 | 涵盖范围 | 说明 |
| :--- | :---: | :--- | :--- |
| `major/` | 22 篇 | `00-the-fool.md` ~ `21-the-world.md` | 22 张大阿卡纳完整符号学与正逆位深度解析 |
| `minor/wands/` | 14 篇 | 权杖王牌 ~ 权杖十 + 侍从/骑士/王后/国王 | 火元素行动、创造与事业意志系列 |
| `minor/cups/` | 14 篇 | 圣杯王牌 ~ 圣杯十 + 侍从/骑士/王后/国王 | 水元素情感、直觉与亲密关系系列 |
| `minor/swords/` | 14 篇 | 宝剑王牌 ~ 宝剑十 + 侍从/骑士/王后/国王 | 风元素思维、真相与危机抉择系列 |
| `minor/pentacles/` | 14 篇 | 星币王牌 ~ 星币十 + 侍从/骑士/王后/国王 | 土元素财富、工作根基与长期积累系列 |
| `guides/` | 2 篇 | `elements-and-reading-principles.md`<br>`spreads-and-positions.md` | 四元素生克、数字学、宫廷牌维度、正逆位法则与五大牌阵解牌总则 |

### 2. 单张牌文档的 YAML 元数据与 5 章节规范

每张牌文档通过 YAML Front-Matter 与 `tarot_cards.rag_doc_key` 精确绑定，并固定包含 **5 个标准化 `##` 二级章节**（按二级标题切分分片，兼顾检索精度与抽屉展示阅读体验）：

```markdown
---
rag_doc_key: tarot/major/00-the-fool
code: major_00_fool
card_number: 0
arcana_type: MAJOR
suit: NONE
suit_rank: 0
name_zh: 愚者
name_en: The Fool
element: AIR
astrology: 风元素（Aleph / 现代占星对应天王星）
upright_keywords: 新的开始、自由、冒险、纯真
reversed_keywords: 鲁莽、逃避、盲目冒进
---

## 牌面意象与象征
（描述韦特原版画面元素、色彩隐喻与核心象征物）

## 核心牌义与正位解析
（正位能量流向、核心课题与正向发展提示）

## 逆位解析与课题
（能量延迟/内收/过度失衡的多重逆位视角）

## 分场景深度指引
- **感情与亲密关系**：正位与逆位对照建议
- **事业与学业**：执行路径与风险提醒
- **财务与物质**：资源与预算边界建议
- **身心状态与行动建议**：可落地的当下行动锚点

## 牌面组合与解牌要点
（同现其他典型牌面时的交叉解读与补充提醒）
```

### 3. 知识库运行与检索机制
- **直查与展示（完整 5 章节）**：前端访问 `GET /api/tarot/knowledge/cards/{code}` 或 `GET /api/tarot/knowledge/doc?key=...`（支持含 `/` 的 `rag_doc_key`），直接读取对应文档的结构化字段与全部 5 大章节，无需走大模型即可在游客每日单牌与 78 牌典籍抽屉中呈现专业解析。
- **AI 解牌精简注入（降本增效）**：为降低多牌阵上下文 Token 消耗，默认关闭 Agent 通用 RAG 二次注入（`tarot.agent.attach-agent-generic-rag=false`），统一由 `TarotKnowledgeService.buildCompactDrawnCardsReference(cards, question)` 按牌数与问题场景动态裁剪注入内容（1~3 张牌仅注入所抽正/逆位摘要与最匹配场景要点；4~5 张仅注入正/逆位核心摘要；6~10 张大牌阵仅保留牌面与牌位元信息）；管理员仍可在 `/admin`「RAG 知识库」页面随时点击「重建向量索引」或进行中文语义命中率测试。

---

## 五、预设牌阵与数据库设计（Flyway V1~V6）

### 1. 五大预设牌阵（`V3__seed_tarot_spreads.sql`）
后端在 `TarotReadingService` 中对预设牌阵强制锁定张数，防止恶意请求传入 `cardCount=78` 膨胀上下文 Token（自定义牌阵上限 10 张）。

| 牌阵编码 | 名称 | 张数 | 适用场景 | 牌位定义 |
| :--- | :--- | :---: | :--- | :--- |
| `single_card` | 单牌每日指引 | 1 | 日常提醒、单一小问题 | `1. 当下核心指引` |
| `three_card_time` | 时间之流三牌阵 | 3 | 事件演变与因果趋势 | `1. 过去` · `2. 现在` · `3. 未来` |
| `three_card_advice` | 现状建议三牌阵 | 3 | 困局突破与落地行动 | `1. 当前现状` · `2. 核心阻碍` · `3. 行动建议` |
| `love_five_card` | 恋爱关系五牌阵 | 5 | 亲密关系与情感评估 | `1. 你的状态` · `2. 对方状态` · `3. 关系现状` · `4. 潜在挑战` · `5. 发展趋势` |
| `celtic_cross` | 凯尔特十字牌阵 | 10 | 复杂决策、人生/事业转折 | `核心现状`、`交叉挑战`、`潜在根源`、`近期过去`、`显化目标`、`近期未来`、`自我态度`、`外部环境`、`希望与恐惧`、`最终走向` |

### 2. 数据库版本迁移与核心表清单

| 迁移版本 | 脚本文件 | 新增/变更表结构说明 |
| :---: | :--- | :--- |
| **V1** | `V1__init_schema.sql` | 初始化 `users`、`tarot_cards`、`tarot_spreads`、`tarot_spread_positions`、`tarot_sessions`、`tarot_session_cards`、`tarot_session_messages` |
| **V2** | `V2__seed_tarot_cards.sql` | 预置 78 张标准韦特塔罗牌（关联全部 `rag_doc_key`） |
| **V3** | `V3__seed_tarot_spreads.sql` | 预置 5 大预设牌阵及 22 个牌位定义 |
| **V4** | `V4__add_user_role_and_seed_admin.sql` | 为 `users` 扩展 `role` 角色字段及索引（已移除硬编码种子账号，按需在库中或通过管理端提权） |
| **V5** | `V5__add_site_access_and_ai_guard_logs.sql` | 新增全站访问流水表 `site_access_logs` 与 AI 防护及 Token 审计表 `ai_usage_logs` |
| **V6** | `V6__add_security_blacklist_and_crawler_events.sql` | 新增 IP/设备黑名单表 `security_blacklist` 与反爬虫审计日志表 `crawler_detection_logs` |

---

## 六、安全防御、反爬虫与 AI 成本治理

1. **隐匿 AI 网关与单次票据（`X-Oracle-Ticket`）**
   - 开启 `hide-legacy-paths=true` 后，旧显式路径 `/api/tarot/reading` 与 `/chat` 对已认证用户返回 `404`。
   - 前端调用同步路径 `/api/v1/arcana/oracle/invoke` / `/continue` 或流式路径 `/invoke/stream` / `/continue/stream` 前，均须先申请有效期 60 秒的一次性 `X-Oracle-Ticket`（Redis `GET + DEL` Lua 脚本原子消费，重放即拦截并审计）。
2. **LLM Token 深度降本与流式断连保护**
   - **消除重复注入与上下文裁剪**：默认关闭通用 RAG 二次挂载（`attach-agent-generic-rag=false`），首轮仅注入方向感知且按场景裁剪后的精简牌面参考；多轮追问通过 `TarotContextWindowHook` 在 `PreReasoningEvent` 拦截历史消息，自动剥离首轮 RAG 附录（`【参考牌面深度解析知识库】`）并启用滑动窗口（保留系统提示词 + 首轮锚点 + 最近 `max-history-rounds=4` 轮对话）。
   - **单步直出与输出封顶**：`max-iters=1` 跳过多余工具循环，`max-tokens=650` 控制单次输出长度，配合 `stream=true` 端到端 SSE 输出（`meta -> delta -> done / error`）；客户端中途断开时立即释放上游 Reactor 流连接，防止后台空跑消耗 Token。
3. **每日单牌一次限额与真实 Token 审计告警**
   - **每日单牌限额**：`DailySingleDrawService` 基于 Redis 自然日（有效期至次日 `00:00`）控制离线单牌抽取与 AI `single_card` 牌阵每天仅限 1 次，重复抽取返回 `HTTP 429`；游客同时校验 `X-Device-Id` 与 IP 双维配额，前端通过 `GET /api/tarot/draw/daily` 恢复今日已抽牌面并禁用按钮。
   - **真实 Token 审计与邮件告警**：`TarotReadingService` 在同步返回与 SSE `done` 阶段从 AgentScope `Msg.getChatUsage()` 读取大模型真实 `inputTokens` 与 `outputTokens` 落库 `ai_usage_logs`（仅未返回 `usage` 时回退本地估算）；支持单用户每分钟/小时、全站每分钟限流，以及单次 / 10 分钟 / 单日 Token 突增自动发送 HTML 邮件告警至管理员邮箱（内置冷却锁防轰炸）。
4. **反爬虫检查过滤链与管理员黑名单（`AntiCrawlerFilter` + `AntiCrawlerService`）**
   - **四道检查防线**：
     1. **黑名单拦截**：实时核对内存快照中的生效 `IP` 与 `DEVICE` 黑名单（同步识别客户端 `X-Device-Id`、`X-Visitor-Id` 及服务端哈希指纹 `fp_...`），过期条目自动忽略，命中后累加 `hit_count` 并返回 `HTTP 403`。
     2. **敏感蜜罐路径探测**：直接拦截对 `/.env`、`/.git`、`/wp-login.php`、`/phpmyadmin`、`/actuator` 等扫描路径的试探。
     3. **User-Agent 签名过滤**：拦截空 UA 以及 `python-requests`、`scrapy`、`curl/`、`wget`、`sqlmap`、`HeadlessChrome`、`selenium`、`playwright`、`puppeteer` 等自动化/扫描器客户端特征。
     4. **双维度突发频控与自动拉黑**：分别对来源 IP 与主设备 ID 统计 10 秒与 1 分钟滑动窗口请求数；10 分钟内违规达阈值自动将来源 IP 临时加入黑名单（`AUTO_BANNED`）。
   - **管理员自助防护**：管理员可在 `/admin`「🕷️ 爬虫与黑名单」面板或「访问统计 / AI 防护」表格中一键或手动拉黑/解封指定 IP 或设备，且接口拒绝拉黑管理员自己当前使用的 IP 或设备。
5. **认证与注册防护**
   - `POST /api/auth/email/code` 统一响应防范邮箱枚举，叠加单 IP/全站小时发信上限与先占冷却锁再发信机制。
   - `POST /api/auth/register` 对用户名与昵称实施保留词拦截（如 `admin`、`root`、`system`、`管理员`、`官方`、`客服` 等）及现存 `ADMIN` 账号/昵称碰撞检测，统一返回 `HTTP 400 {"error":"昵称不可用"}` 而不误伤邮箱字段。

---

## 七、仓库目录结构

本仓库通过 `.gitignore` 仅提交核心源码、知识文档、截图资源与构建配置，不包含 `.env` 密钥、编译产物或本地测试脚本：

```text
tarot/
├── pom.xml                                        # Maven 依赖与 Spring Boot 4.2 打包配置
├── README.md                                      # 项目完整说明文档
├── .gitignore                                     # 仅放行 src/main、pom.xml、README.md、.gitignore 与 docs/screenshots
├── docs/screenshots/                              # README 展示用页面截图（6 张）
└── src/main/
    ├── java/com/gyp/tarot/
    │   ├── TarotApplication.java                  # 启动入口
    │   ├── config/                                # AiConfig、RagConfig、SecurityConfig、MyBatis 及 Properties
    │   ├── controller/                            # PageView、Auth、Tarot、Oracle、Admin、Health、GlobalException
    │   ├── entity/                                # 业务与审计持久化实体（11 张表映射）
    │   ├── enums/                                 # 业务/路径/认证/RAG/AI防护/反爬虫全量常量枚举
    │   ├── mapper/                                # MyBatis-Plus Mapper 接口与聚合统计 SQL
    │   ├── model/                                 # Java Record 请求 DTO 与响应视图（含 DailySingleDrawStatusView）
    │   ├── rag/                                   # 本地哈希向量模型、TarotContextWindowHook 与知识模型
    │   ├── security/                              # RedisTokenAuthFilter、AntiCrawlerFilter、SiteAccessTrackingFilter
    │   └── service/                               # 占卜、抽牌、每日单牌限额、RAG、认证、邮件、AI防护、反爬虫与后台分析服务
    └── resources/
        ├── application.yml                        # 主配置（所有密钥与环境开关由环境变量注入）
        ├── db/migration/                          # Flyway V1 ~ V6 数据库迁移脚本
        ├── knowledge/tarot/                       # 80 篇中文 Markdown 塔罗牌义与解牌指南知识库
        └── static/                                # 前台（index.html + api.js/app.js/app.css 流式渲染 + 牌面引擎）与后台（admin.html）
```

---

## 八、环境变量配置（`.env` 示例）

> 出于安全规范，仓库不包含 `.env` 文件。部署时请在项目根目录创建 `.env` 并替换为真实配置：

| 变量名 | 默认值 | 说明 |
| :--- | :--- | :--- |
| `DEEPSEEK_API_KEY` | 无（必填） | DeepSeek API 密钥（或切换为 DashScope 配置） |
| `DEEPSEEK_BASE_URL` | `https://api.deepseek.com` | 模型接口基地址 |
| `DEEPSEEK_MODEL` | `deepseek-chat` | 默认对话模型名称 |
| `AGENT_MAX_ITERS` | `1` | Agent 最大推理迭代轮数（单步直出降低冗余 Token） |
| `AGENT_STREAM` | `true` | 是否启用底层大模型流式输出 |
| `AGENT_MAX_TOKENS` | `650` | 单次 AI 回复最大输出 Token 上限 |
| `AGENT_MAX_HISTORY_ROUNDS` | `4` | 多轮追问滑动窗口保留的历史对话轮数 |
| `AGENT_ATTACH_GENERIC_RAG` | `false` | 是否额外向 ReActAgent 挂载通用 RAG（默认关闭防重复注入） |
| `DB_URL` | `jdbc:postgresql://127.0.0.1:5432/tarot` | PostgreSQL 连接地址 |
| `DB_USERNAME` | `tarot` | 数据库用户名 |
| `DB_PASSWORD` | 无（必填） | 数据库密码 |
| `REDIS_HOST` / `REDIS_PORT` | `127.0.0.1` / `6379` | Redis 地址与端口（可选 `REDIS_PASSWORD`） |
| `MAIL_ENABLED` | `true` | 是否启用 SMTP 邮件验证码与安全告警 |
| `MAIL_HOST` / `MAIL_PORT` | `smtp.163.com` / `465` | SMTP SSL 服务器与端口 |
| `MAIL_USERNAME` / `MAIL_PASSWORD` / `MAIL_FROM` | 无 | 发件邮箱账号、授权码与发件人地址 |
| `AUTH_REQUIRE_REGISTER_CODE` | `true` | 是否强制要求注册验证码 |
| `AUTH_EXPOSE_DEV_CODE` | `false` | 生产环境务必设为 `false`，禁止接口回传验证码 |
| `AUTH_RESERVED_NAMES` | 空 | 额外禁止注册或作为昵称的保留词（逗号分隔） |
| `RAG_EMBEDDING_PROVIDER` / `RAG_STORE_TYPE` | `local-hash` / `memory` | 可选切换 `openai-compatible` + `pgvector` |
| `AI_GUARD_ALERT_EMAIL` | 空 | 接收 AI 高频刷量与 Token 突增告警的管理员邮箱 |
| `AI_GUARD_TRUST_PROXY_HEADERS` | `false` | 位于 Nginx 等可信反向代理后建议设为 `true` |
| `ANTI_CRAWLER_ENABLED` | `true` | 是否启用反爬虫与黑名单拦截 |
| `ANTI_CRAWLER_BLOCK_EMPTY_UA` | `true` | 是否拦截空 `User-Agent` |
| `ANTI_CRAWLER_BLOCK_SUSPICIOUS_UA` | `true` | 是否拦截已知爬虫/无头/扫描器签名 |
| `ANTI_CRAWLER_MAX_10S` / `ANTI_CRAWLER_MAX_1M` | `25` / `90` | 单 IP/设备 10 秒与 1 分钟请求上限 |
| `ANTI_CRAWLER_AUTO_BAN_THRESHOLD` / `MINUTES` | `3` / `60` | 10 分钟内累计触发次数达阈值后自动封禁时长（分钟） |

---

## 九、本地编译运行与生产部署

### 1. 编译与本地运行

```bash
# 1. 使用 Maven 打包（由于 Git 仓库精简忽略了 src/test，拉取仓库后建议跳过测试或自备测试集）
mvn -DskipTests package

# 2. 导入环境变量并启动服务（默认监听本地回环）
set -a && source .env && set +a
java -jar target/tarot-1.0-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=8080
```

### 2. 初始管理员初始化说明
`V4` 脚本仅维护 `role` 列结构而不再内置硬编码密码。首次启动并注册个人账号后，可在 PostgreSQL 中将其提权为管理员即可登录 `/admin`：

```sql
UPDATE users SET role = 'ADMIN' WHERE username = '<your_admin_username>';
```

### 3. 生产环境部署要点（Nginx + HTTPS + Systemd）
1. **进程托管**：配置 `systemd` 服务以 `127.0.0.1:8080` 守护运行，并绑定 `postgresql` 与 `redis-server` 开机自启。
2. **HTTPS 反向代理与 SSE 流式配置**：使用 Nginx + Let's Encrypt 启用 TLS 1.2/1.3 与 HTTP->HTTPS `301` 重定向，代理层覆盖写入 `X-Real-IP` 与 `X-Forwarded-For`，并在 `.env` 中设置 `AI_GUARD_TRUST_PROXY_HEADERS=true`；针对 `/api/v1/arcana/oracle/` 路由需配置 `proxy_buffering off;`、`proxy_cache off;`、`chunked_transfer_encoding on;` 与 `proxy_read_timeout 180s;`（且 Spring Security 放行 `DispatcherType.ASYNC`），避免网关缓冲导致 SSE 流式输出阻塞。

---

## 十、核心 API 接口速查

| 模块 | 方法与路径 | 鉴权 | 作用描述 |
| :--- | :--- | :--- | :--- |
| 健康检查 | `GET /api/health` | 公开（豁免反爬） | 返回 `{status, service}` |
| 用户认证 | `POST /api/auth/email/code` / `register/code` | 公开 | 发送登录/注册 6 位 HTML 邮件验证码（防枚举） |
| 注册登录 | `POST /api/auth/register` / `login` / `login/email` | 公开 | 注册（含保留词保护）、密码登录、邮箱验证码登录 |
| 牌库抽牌 | `GET /api/tarot/cards` / `spreads` / `draw` / `draw/daily` | 公开 | 78 张牌元信息、5 大牌阵、每日单牌抽取（1 次/日）及今日状态查询 |
| 知识直查 | `GET /api/tarot/knowledge/cards/{code}` / `doc?key=...` / `search` | 公开 | 单牌 5 章节深层解析与中文语义检索 |
| 隐匿 AI | `GET /api/v1/arcana/oracle/ticket` | 已登录 | 签发 60 秒单次有效 `X-Oracle-Ticket` |
| AI 解牌 | `POST /api/v1/arcana/oracle/invoke` / `continue` | 已登录+单次票据 | 同步执行牌阵解牌或延续会话追问并记录真实 Token |
| AI 流式 | `POST /api/v1/arcana/oracle/invoke/stream` / `continue/stream` | 已登录+单次票据 | SSE 实时流式解牌与追问（`meta`/`delta`/`done`/`error` 事件） |
| 个人档案 | `GET/DELETE /api/tarot/sessions/{sessionId}` | 已登录 | 查看个人历史占卜会话与清理记录 |
| 后台统计 | `GET /api/admin/analytics/overview` / `logs` / `ai-usage` | 管理员 | 仪表盘趋势、全站访问流水与 AI Token 日志 |
| 后台审计 | `GET/DELETE /api/admin/sessions` / `users` | 管理员 | 全用户占卜问答详情抽屉与用户封禁/角色管理 |
| 反爬黑名单 | `GET/POST/DELETE /api/admin/security/blacklist` / `crawlers` / `summary` | 管理员 | IP/设备手动与自动黑名单管理及爬虫拦截日志 |
