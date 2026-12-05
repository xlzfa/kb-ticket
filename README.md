# kb-ticket

个人知识库：知识库问答 + 工单流转。

- 后端：Spring Boot 3.5 + MyBatis-Plus + MySQL 8
- 前端：Vue 3 + Vite（`frontend/`）

## 快速开始

### 1. 初始化数据库

```bash
mysql -u root -p < src/main/resources/db/schema.sql
```

会创建 `kb_ticket` 库和 `document` / `document_chunk` / `ticket` / `qa_cache_meta` 四张表。

### 2. 配置本地数据库

编辑 `src/main/resources/application-local.yml`（已被 gitignore，不会提交）。

### 3. 启动后端（JDK 17）

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

后端地址：<http://localhost:8080>

### 4. 启动前端（Node.js 18+）

```bash
cd frontend
npm install
npm run dev
```

打开 <http://localhost:5173>。开发服务器已配置代理，
`/document`、`/qa`、`/ticket` 会转发到 `localhost:8080`。

### 5. 打包成单 jar（可选）

```bash
cd frontend
npm run build:static     # 构建 Vue 并复制到 src/main/resources/static
cd ..
mvnw.cmd clean package -DskipTests
```

启动后访问 <http://localhost:8080>，此时前端由 Spring Boot 直接托管。

## 前端功能

- **文档上传**：上传文件、查看文档列表与处理状态（5 秒自动刷新）
- **知识库问答**：提问、查看引用来源、转人工创建工单
- **工单管理**：按状态筛选，开始处理、填写答案完成工单
- 底部"接口调用日志"面板可以查看每次请求的原始 JSON 响应

## 接口

统一返回体为 `{ code, message, data }`，`code=200` 表示成功。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/document/upload` | 上传文档（multipart，字段名 `file`） |
| GET | `/document/list` | 文档列表 |
| GET | `/document/{id}/status` | 文档状态 |
| POST | `/qa/ask` | 问答，`{"question":"..."}` |
| POST | `/ticket/create` | 创建工单，`{"question":"..."}` |
| GET | `/ticket/list?status=0` | 工单列表 |
| PUT | `/ticket/{id}/processing` | 待处理 → 处理中 |
| PUT | `/ticket/{id}/complete` | 完成工单，`{"answer":"..."}` |

> 问答模块的 RAG 链路（Embedding / Chroma / LLM）尚未接入，`QaServiceImpl` 目前是占位实现。

## 部署

见 [DEPLOY.md](DEPLOY.md)，包含：

- 方式 A：Vue 打进 jar，单进程 + systemd
- 方式 B：Docker Compose
- 方式 C：Nginx 托管 Vue，反向代理后端 API
