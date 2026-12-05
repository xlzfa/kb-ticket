# KB-Ticket（知识库问答 + 工单流转系统）

## 一、系统边界与核心用户故事

**系统只做三件事**：
1. 用户上传文档，系统解析后存入知识库。
2. 用户基于知识库提问，系统用 RAG 返回答案（带引用来源）。
3. 当系统判断“答不了”或用户主动要求时，生成工单，异步流转给人工处理。

**三个用户故事（按优先级）**：

| 优先级 | 用户故事                                                     | 验收标准                                                   |
| ------ | ------------------------------------------------------------ | ---------------------------------------------------------- |
| P0     | 作为用户，我上传一个 PDF，系统处理完后我能针对它提问         | 上传后状态从“处理中”变为“就绪”，提问返回基于文档内容的答案 |
| P1     | 作为用户，我问一个文档里没有的问题，系统告诉我“无法回答”，并允许我转人工 | 返回“知识库中未找到相关信息”，同时创建工单                 |
| P2     | 作为客服，我能看到待处理的工单列表，并标记处理完成           | 工单状态流转：待处理 → 处理中 → 已完成                     |

**明确不做的事**（防止你跑偏）：多租户、权限体系、前端精美 UI（用 Postman/curl 演示即可）、流式输出（第一版不做）、向量库集群部署。

---

## 二、技术选型（定死，不再纠结）

| 层        | 选型                                                         | 理由                                                       |
| --------- | ------------------------------------------------------------ | ---------------------------------------------------------- |
| 框架      | Spring Boot 3.2.x + Java 17                                  | 你熟悉的版本，稳定                                         |
| AI 框架   | **LangChain4j 0.35.x**                                       | 比 Spring AI 成熟，文档全，Java 生态 RAG 首选              |
| LLM API   | DeepSeek（OpenAI 兼容协议）                                  | 便宜，中文好，注册快                                       |
| Embedding | 阿里百炼 `text-embedding-v2`（或 DeepSeek 兼容的 embedding） | 走 API，不在服务器跑本地模型                               |
| 向量存储  | **Chroma**（Docker 部署）                                    | 比 InMemory 持久化，比 Milvus 轻量，LangChain4j 有官方集成 |
| 关系库    | MySQL 8                                                      | 存文档元数据、工单元数据、chunk 文本                       |
| 缓存      | Redis 7                                                      | 问答结果缓存 + 接口限流                                    |
| 消息队列  | RabbitMQ 3.x                                                 | 文档异步处理 + 工单通知                                    |
| 部署      | Docker Compose（服务器上编排中间件 + 最终两个服务）          | 你已有云服务器                                             |

**关键约束**：第一周不引入 LangChain4j，先用 `RestTemplate` 裸调 LLM API，把链路跑通。第二周再换成 LangChain4j 做 RAG。这样你不会一开始就被框架的抽象层卡住。

---

## 三、数据库设计

### 表 1：`document`（文档元数据）

| 字段        | 类型           | 说明                            |
| ----------- | -------------- | ------------------------------- |
| id          | BIGINT PK AUTO |                                 |
| file_name   | VARCHAR(255)   | 原始文件名                      |
| file_path   | VARCHAR(500)   | 服务器存储路径                  |
| file_hash   | CHAR(64)       | SHA-256，用于去重               |
| status      | TINYINT        | 0=待处理 1=处理中 2=就绪 3=失败 |
| chunk_count | INT            | 分块数量，处理完后更新          |
| created_at  | DATETIME       |                                 |
| updated_at  | DATETIME       |                                 |

**索引**：`file_hash` 唯一索引（上传去重）。

### 表 2：`chunk`（文档分块）

| 字段        | 类型           | 说明                                                         |
| ----------- | -------------- | ------------------------------------------------------------ |
| id          | BIGINT PK AUTO |                                                              |
| document_id | BIGINT FK      | 关联 document                                                |
| chunk_index | INT            | 在文档中的序号                                               |
| content     | TEXT           | 分块文本内容                                                 |
| vector_id   | VARCHAR(100)   | Chroma 中的向量 ID（用 `doc_{documentId}_chunk_{index}` 格式） |

**索引**：`document_id` 普通索引。

**为什么 chunk 文本存 MySQL 而不只存 Chroma**：Chroma 负责相似度检索，但检索回来需要拿到原文拼 Prompt。存 MySQL 方便你调试、重建向量库、以及做关键词粗筛（第一周用）。

### 表 3：`ticket`（工单）

| 字段       | 类型           | 说明                       |
| ---------- | -------------- | -------------------------- |
| id         | BIGINT PK AUTO |                            |
| question   | TEXT           | 用户原始问题               |
| status     | TINYINT        | 0=待处理 1=处理中 2=已完成 |
| answer     | TEXT           | 人工填写的答案（可空）     |
| created_at | DATETIME       |                            |
| updated_at | DATETIME       |                            |

**索引**：`status` 普通索引（查待处理列表）。

### 表 4：`qa_cache_meta`（问答缓存元数据，可选但建议）

| 字段            | 类型           | 说明                           |
| --------------- | -------------- | ------------------------------ |
| id              | BIGINT PK AUTO |                                |
| question_hash   | CHAR(64)       | 问题文本的 SHA-256             |
| answer          | TEXT           | 缓存的答案                     |
| cited_chunk_ids | VARCHAR(500)   | 引用的 chunk id 列表，逗号分隔 |
| created_at      | DATETIME       |                                |

这个表不是必须的（缓存可以纯 Redis），但**有了它你面试时能讲“缓存失效策略”**：当某个 document 被删除或更新时，根据 cited_chunk_ids 反查并删除相关缓存。这是 RAG 缓存失效的加分项。

---

## 四、模块划分（单体阶段）

包结构按未来服务边界划分，但第一版全部在一个 Spring Boot 应用里：

```
com.kbticket
├── common/           # 统一返回体、异常处理、工具类
├── doc/              # 文档模块
│   ├── controller/   # POST /doc/upload, GET /doc/{id}/status
│   ├── service/      # 文件存储、解析、分块、发 MQ
│   ├── consumer/     # RabbitMQ 消费者：文档处理
│   └── repository/
├── qa/               # 问答模块
│   ├── controller/   # POST /qa/ask
│   ├── service/      # 缓存检查、检索、LLM 调用、限流
│   └── config/       # LLM 配置、Embedding 配置
├── ticket/           # 工单模块
│   ├── controller/   # GET /ticket/list, PUT /ticket/{id}/complete
│   ├── service/      # 创建工单、状态流转、发 MQ
│   └── consumer/     # RabbitMQ 消费者：工单创建通知（可选）
└── config/           # 全局配置（Redis、RabbitMQ、数据源）
```

**关键规则**：`qa` 模块不直接调 `doc` 的 Repository。问答需要检索 chunk 时，通过 `doc` 模块暴露的 `ChunkQueryService` 接口查。这样后面拆服务时，把这个接口调用换成 HTTP 调用即可。

---

## 五、核心链路设计

### 链路 A：文档上传与处理（异步）

```
用户 POST /doc/upload (MultipartFile)
  │
  ├─ 1. 计算文件 SHA-256
  ├─ 2. 查 document 表，hash 已存在 → 返回“已存在”，结束
  ├─ 3. 保存文件到 /data/uploads/{hash}.pdf
  ├─ 4. 插入 document 记录，status=0
  ├─ 5. 发送 MQ 消息：{documentId, filePath}
  └─ 6. 返回 {documentId, status: “处理中”}
```

```
MQ 消费者（doc.consumer.DocumentProcessConsumer）
  │
  ├─ 1. 更新 document.status = 1
  ├─ 2. 解析文件（PDFBox / POI）得到全文
  ├─ 3. 分块（按段落，512 token / 块，重叠 64 token）
  ├─ 4. 逐块调 Embedding API 得到向量
  ├─ 5. 批量写入 Chroma（vector_id = doc_{id}_chunk_{index}）
  ├─ 6. 批量插入 chunk 表
  ├─ 7. 更新 document.status = 2, chunk_count = N
  └─ 8. 手动 ACK
```

**可靠性设计**：
- 消费者**手动 ACK**：处理成功（status=2）后才确认消息。处理失败则 `nack` 并进入死信队列（或重试 3 次后进死信）。
- **幂等**：消费者入口先查 `document.status`，如果已经是 2，直接 ACK 跳过（处理重复消息）。
- **先落库后 ACK**：更新完 MySQL 和 Chroma 后再 ACK，确保状态持久化。

### 链路 B：问答（同步 + 缓存 + 限流）

```
用户 POST /qa/ask  { question: "..." }
  │
  ├─ 1. Redis 限流检查：key = “rate:{userId}”, 滑动窗口 10次/分钟
  │     超限 → 返回 429
  │
  ├─ 2. 计算 question 的 SHA-256
  ├─ 3. Redis 查缓存：key = “qa:{hash}”
  │     命中 → 返回缓存答案（带 cited_sources）
  │
  ├─ 4. 调 Embedding API，得到 question 向量
  ├─ 5. Chroma 相似度检索，topK=5
  ├─ 6. 如果最高相似度 < 阈值（如 0.7）→ 判定“知识库无法回答”
  │     └─ 返回 { answer: “未找到相关信息”, canCreateTicket: true }
  │
  ├─ 7. 拼接 Prompt：
  │     “基于以下文档片段回答问题。如果片段中没有答案，说‘无法回答’。
  │      片段1: ...
  │      片段2: ...
  │      问题: {question}”
  ├─ 8. 调 LLM API
  ├─ 9. 解析返回，提取引用的 chunk 来源
  ├─ 10. 写 Redis 缓存（TTL 30分钟），同时写 qa_cache_meta（可选）
  └─ 11. 返回 { answer, sources: [{documentName, chunkIndex}] }
```

**限流实现**：用 Redis 的 `ZSET` 做滑动窗口。`ZADD key timestamp timestamp`，每次请求前 `ZREMRANGEBYSCORE` 清理窗口外记录，`ZCARD` 统计。用 Lua 脚本保证原子性。**面试时你能讲清楚为什么选滑动窗口而不是固定窗口**：固定窗口在窗口边界会有双倍突发问题。

**缓存设计的关键决策**：只缓存“成功且有引用来源”的答案。`canCreateTicket=true` 的“无法回答”结果**不缓存**，因为知识库更新后同一问题可能变得可回答。这就是你面试时讲“缓存什么、不缓存什么”的抓手。

### 链路 C：工单创建与流转（异步）

```
用户 POST /ticket/create  { question: "..." }
  │
  ├─ 1. 插入 ticket 记录，status=0
  ├─ 2. 发送 MQ 消息到 ticket.exchange（可选，用于通知）
  └─ 3. 返回 { ticketId }
```

```
客服 GET /ticket/list?status=0  → 返回待处理列表
客服 PUT /ticket/{id}/complete  { answer: "..." }
  │
  ├─ 1. 更新 ticket.status=2, answer=人工答案
  └─ 2. 返回成功
```

**MQ 在工单链路中的作用**（第二周加）：工单创建后发一条消息到 `ticket.created.queue`，一个简单的消费者记录日志或发送通知（模拟“通知客服”）。**不要为了用 MQ 而把工单状态流转也异步化**，那会增加不必要的复杂度。MQ 只用在“一件事发生了，需要通知别人但不关心结果”的场景。

---

## 六、Redis 的使用边界（面试重点）

| 用途                   | Key 格式                | 数据结构         | TTL             | 为什么用 Redis                       |
| ---------------------- | ----------------------- | ---------------- | --------------- | ------------------------------------ |
| 问答缓存               | `qa:{sha256(question)}` | String（JSON）   | 30 min          | LLM 调用贵且慢，相似问题重复问概率高 |
| 限流                   | `rate:{userId}`         | ZSET             | 窗口大小（60s） | 保护 LLM API 额度，防止单用户刷爆    |
| （第二周）文档处理进度 | `doc:progress:{id}`     | String（百分比） | 1 h             | 前端轮询进度用，可选                 |

**Redis 不该做的事**：不存 chunk 原文（MySQL 才是事实源），不存向量（Chroma 负责），不存工单状态（MySQL 事务保证一致性）。

---

## 七、MQ 的使用边界

| 队列                   | 生产者       | 消费者                           | 消息内容             | 可靠性要求                         |
| ---------------------- | ------------ | -------------------------------- | -------------------- | ---------------------------------- |
| `doc.process.queue`    | 上传接口     | DocumentProcessConsumer          | documentId, filePath | **高**：手动 ACK + 死信队列 + 幂等 |
| `ticket.created.queue` | 工单创建接口 | TicketNotifyConsumer（模拟通知） | ticketId, question   | 低：自动 ACK 即可                  |

**死信队列配置**：`doc.process.queue` 绑定 `x-dead-letter-exchange`，重试 3 次后进死信。你面试时讲“消息处理失败怎么办”就有了具体答案。

---

## 八、微服务拆分设计（第二周做，但设计先定）

**只拆两个服务**：

| 服务               | 包含模块                           | 职责                                     | 为什么独立                                 |
| ------------------ | ---------------------------------- | ---------------------------------------- | ------------------------------------------ |
| **api-service**    | `qa` + `ticket` 的 controller      | 对外 HTTP 接口、限流、问答链路、工单查询 | 同步、低延迟、用户直接感知                 |
| **worker-service** | `doc` 全部 + `ticket` 的 MQ 消费者 | 文档解析/分块/向量化、工单异步通知       | 异步、耗时、资源消耗大，故障不影响用户提问 |

**服务间通信**：
- api-service 需要查 chunk 做检索时，通过 HTTP 调 worker-service 的 `GET /internal/chunks/search`（传入向量或 question）。
- 或者更简单：**Chroma 两个服务都能访问**，api-service 直接查 Chroma，MySQL 的 chunk 表用只读账号查。这样不需要服务间 HTTP 调用，但面试时要讲清楚“这是基于共享存储的耦合，生产环境应该用 API 收敛”。

**拆分的叙事（面试用）**：“文档处理和问答链路的资源模型不同。文档解析是 CPU/IO 密集型、可延迟；问答是延迟敏感型、调外部 API。拆开后 worker 可以独立扩容，LLM 超时或文档积压不影响用户浏览已有问答。”

---

## 九、Prompt 设计（RAG 的核心，别小看）

系统 Prompt 固定如下：

```
你是一个知识库问答助手。请严格基于以下提供的文档片段回答问题。

规则：
1. 如果文档片段中包含答案，请直接回答，并在末尾用 [来源: 片段N] 标注。
2. 如果文档片段中不包含答案，只输出：“根据知识库中的信息，无法回答该问题。”
3. 不要编造任何文档片段中没有的信息。

文档片段：
{chunks}

问题：{question}
```

**为什么这样设计**：
- 规则 2 是“证据门禁”的简化版：让模型自己判断能否回答，配合检索相似度阈值做双重保险。
- 规则 3 防止模型幻觉。面试时你能讲“我用了 Prompt 约束 + 相似度阈值两层机制减少幻觉”。
- `[来源: 片段N]` 让答案可追溯，这是 RAG 相对于纯 LLM 的核心价值。

---

## 十、配置文件结构（application.yml 的关键部分）

```yaml
spring:
  datasource:
    url: jdbc:mysql://${MIDDLEWARE_HOST}:3306/kbticket
  rabbitmq:
    host: ${MIDDLEWARE_HOST}
    listener:
      simple:
        acknowledge-mode: manual   # 关键：手动 ACK

app:
  llm:
    base-url: https://api.deepseek.com/v1
    api-key: ${LLM_API_KEY}
    model: deepseek-chat
  embedding:
    base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
    api-key: ${EMBEDDING_API_KEY}
    model: text-embedding-v2
  chroma:
    host: ${MIDDLEWARE_HOST}
    port: 8000
  rag:
    top-k: 5
    similarity-threshold: 0.7
    chunk-size: 512
    chunk-overlap: 64
  redis:
    host: ${MIDDLEWARE_HOST}
```

`MIDDLEWARE_HOST` 在你本地开发时指向云服务器 IP，最终 Docker Compose 部署时指向容器名。

---

## 十一、面试可讲的四个“设计决策”（提前想好）

1. **为什么文档处理用 MQ 而不是同步**：解析+向量化耗时数十秒到数分钟，同步会让上传接口超时。MQ 解耦后上传秒回，处理失败可重试，消费者可独立扩容。

2. **为什么缓存问答结果而不缓存检索结果**：检索结果依赖向量库，缓存检索结果在文档更新后失效逻辑复杂；缓存最终答案更简单，且 LLM 调用是最大的成本项。代价是“同一问题不同表述”缓存不命中，但这是可接受的权衡。

3. **为什么限流用 Redis 滑动窗口而不是 Guava RateLimiter**：Guava 是单机限流，你的服务可能部署多个实例；Redis 是分布式限流，且滑动窗口比固定窗口边界更平滑。

4. **为什么只拆两个服务不拆三个**：拆分的标准是“资源模型是否不同 + 能否独立扩缩容”。问答和文档处理符合这个标准；工单和文档处理同属异步消费模型，拆开没有独立扩容收益，反而增加运维成本。

---

设计到此为止。你照着这份文档，第一天先把 `document`、`chunk`、`ticket` 三张表和 `POST /doc/upload` 的骨架写出来，中间件用服务器上的 Docker 跑，Spring Boot 在本地 IDEA 跑。遇到设计里没覆盖的细节，先按最简单的方案实现，跑通后再回头优化。

