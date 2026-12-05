# KB-Ticket 部署指南（MVP）

## 0. 前端是 Vue，为什么还能放进 jar？

前端源码在 `frontend/`，是 **Vue 3 + Vite** 工程。Vue 在运行时并不存在"Vue 服务"这种东西：
`npm run build` 之后产物就是普通的 `index.html + assets/*.js/css`，可以由任何静态服务器托管。

所以有两种部署方式，任选其一：

```
方式 A（单 jar，最省事）
浏览器 ──> Spring Boot :8080（同时托管 Vue 构建产物 + API）──> MySQL

方式 B（前后端分离）
浏览器 ──> Nginx :80（Vue 静态文件 + /document、/qa、/ticket 反向代理）──> Spring Boot :8080 ──> MySQL
```

本项目默认走方式 A：`npm run build:static` 会把构建产物复制到 `src/main/resources/static/`，
随 `mvn package` 一起打进 jar。想改成方式 B 也只需要不执行那一步，直接把 `frontend/dist` 传上 Nginx。

---

## 1. 接口清单（前端已经在用）

| 方法   | 路径                        | 说明                                   |
| ------ | --------------------------- | -------------------------------------- |
| POST   | `/document/upload`          | 上传文档（multipart，字段名 `file`）   |
| GET    | `/document/list`            | 文档列表                               |
| GET    | `/document/{id}/status`     | 单个文档状态                           |
| POST   | `/qa/ask`                   | 问答，body `{"question": "..."}`       |
| POST   | `/ticket/create`            | 创建工单，body `{"question": "..."}`   |
| GET    | `/ticket/list?status=0`     | 工单列表，`status` 可省略              |
| PUT    | `/ticket/{id}/processing`   | 待处理 → 处理中                        |
| PUT    | `/ticket/{id}/complete`     | 完成工单，body `{"answer": "..."}`     |

统一返回体：

```json
{ "code": 200, "message": "success", "data": { } }
```

> `/qa/ask` 目前是**占位实现**（RAG 未接入），固定返回提示且 `canCreateTicket=true`，
> 用于演示"转人工"流程。接入 LLM 后只需替换 `QaServiceImpl`。

---

## 2. 本地开发

需要 JDK 17、Node.js 18+（建议 20+）。

### 2.1 初始化数据库

```bash
mysql -u root -p < src/main/resources/db/schema.sql
```

脚本可重复执行，会创建 `kb_ticket` 库和四张表。

### 2.2 启动后端

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

后端监听 `http://localhost:8080`。

### 2.3 启动前端（开发模式，热更新）

```bash
cd frontend
npm install
npm run dev
```

打开 <http://localhost:5173>。Vite 已配置代理，
`/document`、`/qa`、`/ticket` 会自动转发到 `localhost:8080`，不存在跨域问题。

### 2.4 想直接用后端端口预览生产构建

```bash
cd frontend
npm run build:static     # 构建并复制到 src/main/resources/static
cd ..
mvnw.cmd spring-boot:run
```

打开 <http://localhost:8080>。

---

## 3. 部署前准备（服务器）

1. 安装 **JDK 17**：`java -version` 确认。
2. 服务器上初始化数据库（或连已有的 MySQL）：

   ```bash
   mysql -u root -p < schema.sql
   ```

3. 云服务器安全组 / 防火墙放行 8080（方式 A）或 80/443（方式 B）。
4. 不要提交 `application-local.yml` 和 `.env`（都已在 `.gitignore` 中），
   服务器通过环境变量注入数据库配置。

---

## 4. 方式 A：单 jar + systemd（推荐，最快）

### 4.1 本地构建（先构建前端，再打包 jar）

```bash
cd frontend
npm install                 # 第一次需要
npm run build:static        # 产物复制到 src/main/resources/static

cd ..
# Windows
mvnw.cmd clean package -DskipTests
# Linux / macOS
./mvnw clean package -DskipTests
```

产物：`target/kb-ticket-0.0.1-SNAPSHOT.jar`（已包含 Vue 前端）。

可以用下面的命令确认前端真的进 jar 了：

```bash
jar tf target/kb-ticket-0.0.1-SNAPSHOT.jar | grep static
# BOOT-INF/classes/static/index.html
# BOOT-INF/classes/static/assets/index-xxxx.js
```

### 4.2 上传并试运行

```bash
ssh root@服务器IP "mkdir -p /opt/kb-ticket"
scp target/kb-ticket-0.0.1-SNAPSHOT.jar root@服务器IP:/opt/kb-ticket/app.jar

ssh root@服务器IP
cd /opt/kb-ticket

SPRING_PROFILES_ACTIVE=prod \
DB_URL='jdbc:mysql://127.0.0.1:3306/kb_ticket?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai' \
DB_USER='root' \
DB_PASSWORD='你的密码' \
java -jar app.jar
```

浏览器打开 `http://服务器IP:8080/`，能看到 Vue 页面即成功。`Ctrl+C` 停掉后配置 systemd。

### 4.3 systemd 常驻

创建 `/etc/systemd/system/kb-ticket.service`：

```ini
[Unit]
Description=KB-Ticket
After=network.target

[Service]
Type=simple
WorkingDirectory=/opt/kb-ticket
Environment=SPRING_PROFILES_ACTIVE=prod
Environment=DB_URL=jdbc:mysql://127.0.0.1:3306/kb_ticket?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
Environment=DB_USER=root
Environment=DB_PASSWORD=你的密码
ExecStart=/usr/bin/java -Xms256m -Xmx512m -jar /opt/kb-ticket/app.jar
Restart=on-failure
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

```bash
systemctl daemon-reload
systemctl enable --now kb-ticket
systemctl status kb-ticket
journalctl -u kb-ticket -f     # 看日志
```

---

## 5. 方式 B：Docker Compose（单 jar）

服务器安装 Docker + Compose 插件。

### 5.1 本地构建

与方式 A 相同，先 `npm run build:static`，再 `mvn clean package -DskipTests`。

### 5.2 上传这些文件

```
Dockerfile
docker-compose.yml
target/kb-ticket-0.0.1-SNAPSHOT.jar
```

最省事：整个项目目录 `scp -r` 上去，或者 `git clone` 后把本地构建好的 jar 传上去。

### 5.3 配置 `.env`

在 `docker-compose.yml` 同目录：

```ini
DB_URL=jdbc:mysql://host.docker.internal:3306/kb_ticket?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
DB_USER=root
DB_PASSWORD=你的密码
JAVA_OPTS=-Xms256m -Xmx512m
```

- MySQL 在宿主机：用 `host.docker.internal`（compose 里已配 `extra_hosts`）。
- MySQL 在另一台机器：直接写那台机器的 IP。

### 5.4 启动

```bash
docker compose up -d --build
docker compose ps
docker compose logs -f kb-ticket
```

访问 `http://服务器IP:8080/`。

---

## 6. 方式 C：前后端分离（Nginx 托管 Vue）

适合想把前端放 CDN / 独立静态服务器，或后端要多实例的场景。

### 6.1 构建

```bash
cd frontend
npm install
npm run build          # 只构建，产物在 frontend/dist
```

### 6.2 上传静态文件

```bash
ssh root@服务器 "mkdir -p /var/www/kb-ticket"
scp -r frontend/dist/* root@服务器:/var/www/kb-ticket/
```

### 6.3 Nginx 配置

```nginx
server {
    listen 80;
    server_name your.domain.com;

    root /var/www/kb-ticket;
    index index.html;
    client_max_body_size 50m;   # 与 Spring 的上传限制保持一致

    # 前端路由（当前是单页，不需要 history 路由，但保留更稳）
    location / {
        try_files $uri $uri/ /index.html;
    }

    # API 反向代理
    location ~ ^/(document|qa|ticket)(/|$) {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 120s;
    }
}
```

```bash
nginx -t && systemctl reload nginx
```

### 6.4 HTTPS

```bash
apt install -y certbot python3-certbot-nginx
certbot --nginx -d your.domain.com
```

---

## 7. 日常更新

### 方式 A / B（单 jar）

```bash
cd frontend && npm run build:static && cd ..
mvnw.cmd clean package -DskipTests

scp target/kb-ticket-0.0.1-SNAPSHOT.jar root@服务器:/opt/kb-ticket/app.jar
ssh root@服务器 "systemctl restart kb-ticket"
```

### 方式 C（前后端分离）

```bash
cd frontend && npm run build
scp -r dist/* root@服务器:/var/www/kb-ticket/
```

后端接口有改动时，再按方式 A 更新后端 jar。

---

## 8. 常见问题

| 现象 | 排查 |
| ---- | ---- |
| 打开 8080 是 404 / 空白 | 是否执行过 `npm run build:static`；`jar tf app.jar \| grep static` 检查产物是否进 jar |
| `npm install` 慢 | 临时用镜像：`npm install --registry=https://registry.npmmirror.com` |
| 接口返回 `code:500`，日志有 `Unknown database` | 先执行 `schema.sql` 建库建表 |
| 接口返回 `Access denied` / `Communications link failure` | 数据库账号密码、安全组 / 防火墙 |
| 启动报 `Unsupported class file major version` | 服务器 JDK 不是 17 |
| 上传大文件报错 | `application.yml` 已放宽到 50MB；走 Nginx 时还要改 `client_max_body_size` |
| 中文乱码 | 数据库和表使用 `utf8mb4`；JDBC URL 带 `characterEncoding=utf8` |
| Docker 连不上宿主机 MySQL | 用 `host.docker.internal`，确认 compose 的 `extra_hosts`；MySQL 需监听 `0.0.0.0` |
| 前端页面能开但所有接口 404 | 方式 C 检查 Nginx 的 `location ~ ^/(document\|qa\|ticket)`；开发模式检查 Vite proxy |
| 想清空缓存重新构建 | `mvnw clean package -DskipTests`（不要只 `package`） |

---

## 9. 后续接入 Redis / RabbitMQ / Chroma

`pom.xml` 已带 Redis、RabbitMQ 的 starter，但当前代码没有用到，**不装也能正常启动**。
以后接入时在 `docker-compose.yml` 追加：

```yaml
  redis:
    image: redis:7-alpine
    restart: unless-stopped
    command: ["redis-server", "--appendonly", "yes"]
    volumes:
      - redis-data:/data

  rabbitmq:
    image: rabbitmq:3-management-alpine
    restart: unless-stopped
    ports:
      - "15672:15672"
    volumes:
      - rabbitmq-data:/var/lib/rabbitmq

volumes:
  redis-data:
  rabbitmq-data:
```

容器内地址分别写 `redis:6379`、`rabbitmq:5672`。
