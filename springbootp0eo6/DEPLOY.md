# 拍卖系统部署指南

## 目录

- [环境变量](#环境变量)
- [Docker 部署（推荐）](#docker-部署推荐)
- [systemd 裸机部署](#systemd-裸机部署)
- [context-path 与前端访问说明](#context-path-与前端访问说明)
- [数据库初始化](#数据库初始化)

---

## 环境变量

| 变量 | 说明 | 默认值 | 必填(prod) |
|------|------|--------|-----------|
| `SPRING_PROFILES_ACTIVE` | 激活的 profile（dev / test / prod） | dev | 是 |
| `DB_HOST` | MySQL 主机 | 127.0.0.1 | 是 |
| `DB_PORT` | MySQL 端口 | 3306 | — |
| `DB_NAME` | 数据库名 | springbootp0eo6 | — |
| `DB_USER` | 数据库用户 | — | 是 |
| `DB_PASSWORD` | 数据库密码 | — | 是 |
| `SERVER_PORT` | 应用端口 | 8080 | — |
| `UPLOAD_MAX_SIZE` | 上传文件大小上限 | 50MB | — |

---

## Docker 部署（推荐）

### 1. 一键启动（MySQL + 应用）

```bash
cd springbootp0eo6

# 设置数据库密码
export DB_PASSWORD=your_secure_password

# 构建并启动
docker-compose up -d --build

# 查看日志
docker-compose logs -f app
```

应用启动后访问：`http://<服务器IP>:8080/springbootp0eo6/`

### 2. 仅启动应用（连接外部 MySQL）

```bash
docker build -t auction-app .

docker run -d --name auction-app \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_HOST=your-mysql-host \
  -e DB_USER=your-user \
  -e DB_PASSWORD=your-password \
  -e UPLOAD_MAX_SIZE=100MB \
  -v /data/auction/upload:/app/static/upload \
  auction-app
```

### 3. 停止/重启

```bash
docker-compose down          # 停止（保留数据卷）
docker-compose down -v       # 停止并删除数据卷（慎用）
docker-compose restart app   # 仅重启应用
```

---

## systemd 裸机部署

### 前置条件

- JDK 8+
- MySQL 5.7+（已建库 `springbootp0eo6`）

### 1. 构建

```bash
cd springbootp0eo6
./mvnw package -DskipTests -B
# 产物：target/springbootp0eo6-0.0.1-SNAPSHOT.jar
```

### 2. 部署目录

```bash
sudo mkdir -p /opt/auction
sudo cp target/springbootp0eo6-0.0.1-SNAPSHOT.jar /opt/auction/app.jar
sudo mkdir -p /opt/auction/static/upload
sudo chown -R auction:auction /opt/auction   # 使用专用用户
```

### 3. 环境变量文件 `/opt/auction/app.env`

```bash
SPRING_PROFILES_ACTIVE=prod
DB_HOST=127.0.0.1
DB_PORT=3306
DB_NAME=springbootp0eo6
DB_USER=auction_user
DB_PASSWORD=your_secure_password
UPLOAD_MAX_SIZE=50MB
```

### 4. systemd Unit 文件

创建 `/etc/systemd/system/auction.service`：

```ini
[Unit]
Description=Auction System (springbootp0eo6)
After=network.target mysql.service
Requires=mysql.service

[Service]
Type=simple
User=auction
Group=auction
WorkingDirectory=/opt/auction
EnvironmentFile=/opt/auction/app.env
ExecStart=/usr/bin/java -Xms256m -Xmx512m -jar /opt/auction/app.jar
Restart=on-failure
RestartSec=10
StandardOutput=journal
StandardError=journal

[Install]
WantedBy=multi-user.target
```

### 5. 启停命令

```bash
sudo systemctl daemon-reload
sudo systemctl enable auction        # 开机自启
sudo systemctl start auction         # 启动
sudo systemctl status auction        # 查看状态
sudo journalctl -u auction -f        # 查看日志
sudo systemctl restart auction       # 重启
```

---

## context-path 与前端访问说明

应用的 `context-path` 为 `/springbootp0eo6`，**所有请求**（静态页面和 API）均在此路径下，天然同域、无跨域问题。

### 访问路径一览

| 内容 | URL |
|------|-----|
| 前台首页 | `http://host:8080/springbootp0eo6/front/front/index.html` |
| 后台管理 | `http://host:8080/springbootp0eo6/admin/admin/dist/index.html` |
| API 接口 | `http://host:8080/springbootp0eo6/<controller路径>` |
| 上传文件 | `http://host:8080/springbootp0eo6/file/upload` |

### 同域访问原理

```
浏览器请求
    │
    ▼
http://host:8080/springbootp0eo6/
    ├── front/front/index.html          ← Spring Boot 静态资源（classpath:static/）
    ├── admin/admin/dist/index.html     ← Spring Boot 静态资源（classpath:static/）
    └── yonghu/page  (API)              ← @RestController 处理
```

前端 HTML 页面中的 API 调用使用**相对路径**即可，例如：

```javascript
// 前台页面中调用 API（无需写全路径）
fetch('../yonghu/page?page=1&limit=10')

// 或使用统一的 base URL
var baseUrl = '/springbootp0eo6/';
fetch(baseUrl + 'yonghu/page?page=1&limit=10')
```

因为静态资源和 API 共享同一个 `context-path`，浏览器视为同源（same-origin），不存在 CORS 问题。

### Nginx 反向代理（可选）

如需通过 Nginx 暴露到 80/443 端口：

```nginx
server {
    listen 80;
    server_name auction.example.com;

    client_max_body_size 50m;   # 与 UPLOAD_MAX_SIZE 保持一致

    location /springbootp0eo6/ {
        proxy_pass http://127.0.0.1:8080/springbootp0eo6/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

---

## 数据库初始化

项目使用 **Flyway** 自动管理数据库版本。应用启动时会自动执行尚未应用的迁移脚本。

### 迁移脚本

| 版本 | 文件 | 内容 |
|------|------|------|
| V1 | `db/migration/V1__init_schema.sql` | 建立全部 10 张基础表 + 默认管理员 |
| V2 | `db/migration/V2__bid_feature.sql` | 竞价功能：开盘/结盘时间、最小加步、商品关联 |

### 全新数据库

无需手动操作。只需确保数据库已创建：

```sql
CREATE DATABASE IF NOT EXISTS springbootp0eo6
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

启动应用后 Flyway 会自动执行 V1、V2。

### 已有数据库

对于已有数据和表结构的数据库，Flyway 配置了 `baseline-on-migrate: true`，首次运行时会自动创建 `flyway_schema_history` 表并从 V0 基线开始。由于所有迁移脚本均做了幂等处理（`IF NOT EXISTS` / `information_schema` 检查），重复执行不会报错。

### 手动执行迁移（不通过应用）

```bash
cd springbootp0eo6
./mvnw flyway:migrate \
  -Dflyway.url="jdbc:mysql://host:3306/springbootp0eo6?serverTimezone=Asia/Shanghai" \
  -Dflyway.user=root \
  -Dflyway.password=yourpass
```
