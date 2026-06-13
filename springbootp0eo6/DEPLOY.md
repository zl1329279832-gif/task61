# Auction System - Deployment Guide

## Table of Contents

1. [Prerequisites](#1-prerequisites)
2. [Configuration Profiles](#2-configuration-profiles)
3. [Database Setup (Flyway)](#3-database-setup-flyway)
4. [Build](#4-build)
5. [Deployment Option A: systemd (Bare Metal / VM)](#5-deployment-option-a-systemd)
6. [Deployment Option B: Docker / docker-compose](#6-deployment-option-b-docker)
7. [context-path Routing: Static Pages + API](#7-context-path-routing)
8. [Nginx Reverse Proxy (Optional)](#8-nginx-reverse-proxy)
9. [Environment Variables Reference](#9-environment-variables-reference)
10. [Troubleshooting](#10-troubleshooting)

---

## 1. Prerequisites

| Component | Version | Notes |
|-----------|---------|-------|
| Java (JDK / JRE) | 8 | `java -version` must show 1.8.x |
| MySQL | 5.7+ / 8.0 | **8.0 recommended**; `default-time-zone = '+08:00'` |
| Maven | 3.6+ | Only needed for building from source |
| OS | Linux (CentOS 7+ / Ubuntu 18.04+) or Windows Server | systemd instructions for Linux |

### JDBC Driver Note

The project has been upgraded from the deprecated `com.mysql.jdbc.Driver` to
**`com.mysql.cj.jdbc.Driver`** (MySQL Connector/J 8.x). The `serverTimezone` is
set to `Asia/Shanghai` in all profiles, which resolves the "Server returns an
invalid timezone" error.

---

## 2. Configuration Profiles

The configuration is split into four files under `src/main/resources/`:

```
application.yml           # shared base (server, mybatis-plus, flyway)
application-dev.yml       # local development  (port 8080, upload 100 MB)
application-test.yml      # test / staging     (port 8081, upload 50 MB)
application-prod.yml      # production         (port 8080, upload 20 MB, SSL on)
```

### Activating a Profile

```bash
# Via command-line argument
java -jar app.jar --spring.profiles.active=test

# Via environment variable
SPRING_PROFILES_ACTIVE=prod java -jar app.jar

# Via Maven (for running tests)
mvn test -Dspring.profiles.active=test
```

### Overriding Database Credentials

All profiles read from environment variables with sensible defaults:

```bash
export DB_HOST=192.168.1.100
export DB_PORT=3306
export DB_NAME=springbootp0eo6
export DB_USER=auction_app
export DB_PASSWORD='your-secure-password'

# Override multipart upload limits
export UPLOAD_MAX_FILE_SIZE=50MB
export UPLOAD_MAX_REQUEST_SIZE=50MB
```

---

## 3. Database Setup (Flyway)

### How It Works

Flyway migrations live in `src/main/resources/db/migration/`:

| File | Description |
|------|-------------|
| `V1__init_schema.sql` | Creates all 10 tables (idempotent: uses `IF NOT EXISTS`) |
| `V2__bid_feature.sql` | Adds bid-feature columns + index (idempotent: checks before ALTER) |

On application startup, Flyway automatically:
1. Creates a `flyway_schema_history` table (if not present)
2. Runs any unapplied migrations in order
3. Records each migration's checksum so tampering is detected

### Running Migrations Manually (Optional)

```bash
cd springbootp0eo6

# Using the Flyway Maven plugin
mvn flyway:migrate \
  -Dflyway.url=jdbc:mysql://127.0.0.1:3306/springbootp0eo6 \
  -Dflyway.user=root \
  -Dflyway.password=123456

# Using the Flyway CLI (download from flywaydb.org)
flyway -url=jdbc:mysql://127.0.0.1:3306/springbootp0eo6 \
       -user=root -password=123456 \
       migrate
```

### Baselining an Existing Database

If you have an **existing database** that already has the schema and bid-feature
columns, tell Flyway to skip V1 and V2:

```bash
mvn flyway:baseline \
  -Dflyway.baselineVersion=2 \
  -Dflyway.url=jdbc:mysql://127.0.0.1:3306/springbootp0eo6 \
  -Dflyway.user=root \
  -Dflyway.password=123456
```

This creates `flyway_schema_history` with a baseline entry at version 2, so
future migrations (V3+) will still be applied.

---

## 4. Build

```bash
cd springbootp0eo6

# JAR (standalone, recommended)
mvn clean package -DskipTests

# WAR (for deploying to external Tomcat)
mvn clean package -f pom-war.xml
```

The JAR will be at: `target/springbootp0eo6-0.0.1-SNAPSHOT.jar`

---

## 5. Deployment Option A: systemd

### Step 1: Create Application Directory

```bash
sudo mkdir -p /opt/auction
sudo useradd -r -s /sbin/nologin auction

# Copy the built JAR
sudo cp target/springbootp0eo6-0.0.1-SNAPSHOT.jar /opt/auction/app.jar

# Create upload directory (persistent across restarts)
sudo mkdir -p /opt/auction/static/upload
sudo chown -R auction:auction /opt/auction
```

### Step 2: Create Environment File

```bash
sudo tee /etc/default/auction > /dev/null << 'EOF'
SPRING_PROFILES_ACTIVE=prod
DB_HOST=127.0.0.1
DB_PORT=3306
DB_NAME=springbootp0eo6
DB_USER=auction_app
DB_PASSWORD=CHANGE_ME
UPLOAD_MAX_FILE_SIZE=20MB
UPLOAD_MAX_REQUEST_SIZE=20MB
JAVA_OPTS=-Xms256m -Xmx512m
EOF

sudo chmod 600 /etc/default/auction
```

### Step 3: Create systemd Unit

```bash
sudo tee /etc/systemd/system/auction.service > /dev/null << 'UNIT'
[Unit]
Description=Online Auction System (Spring Boot)
After=network.target mysql.service
Wants=mysql.service

[Service]
Type=simple
User=auction
Group=auction
WorkingDirectory=/opt/auction
EnvironmentFile=/etc/default/auction
ExecStart=/usr/bin/java $JAVA_OPTS -jar /opt/auction/app.jar
ExecStop=/bin/kill -TERM $MAINPID
Restart=on-failure
RestartSec=10
SuccessExitStatus=143

# Security hardening
NoNewPrivileges=true
ProtectSystem=strict
ReadWritePaths=/opt/auction/static/upload

[Install]
WantedBy=multi-user.target
UNIT
```

### Step 4: Start Service

```bash
sudo systemctl daemon-reload
sudo systemctl enable auction          # start on boot
sudo systemctl start auction           # start now
sudo systemctl status auction          # verify running
sudo journalctl -u auction -f          # follow logs
```

---

## 6. Deployment Option B: Docker

### Quick Start with docker-compose

```bash
cd springbootp0eo6

# Start MySQL + App (dev profile)
docker-compose up -d

# Check logs
docker-compose logs -f app

# Stop everything
docker-compose down

# Stop and remove all data
docker-compose down -v
```

### Custom Configuration via .env File

Create a `.env` file next to `docker-compose.yml`:

```env
SPRING_PROFILES_ACTIVE=prod
DB_NAME=springbootp0eo6
DB_USER=auction_app
DB_PASSWORD=your-secure-password
DB_ROOT_PASSWORD=root-secure-password
APP_PORT=8080
UPLOAD_MAX_FILE_SIZE=20MB
UPLOAD_MAX_REQUEST_SIZE=20MB
JAVA_OPTS=-Xms512m -Xmx1024m
```

### Build and Run Docker Image Manually

```bash
cd springbootp0eo6

# Build image
docker build -t auction-app:latest .

# Run (requires external MySQL)
docker run -d \
  --name auction \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_HOST=your-mysql-host \
  -e DB_PORT=3306 \
  -e DB_NAME=springbootp0eo6 \
  -e DB_USER=auction_app \
  -e DB_PASSWORD=your-password \
  -v /data/auction/upload:/app/static/upload \
  auction-app:latest
```

### Start MySQL Only (for Local Development)

```bash
docker-compose up -d db

# Then run the app locally:
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

---

## 7. context-path Routing

The application is configured with:

```yaml
server:
  servlet:
    context-path: /springbootp0eo6
```

This means **all** requests (static pages and API) are prefixed with
`/springbootp0eo6`. Both the frontend HTML and backend API are served from the
**same Spring Boot application on the same port**, so there are **no CORS
issues** and no separate deployment needed.

### URL Structure

Assuming the server runs at `http://localhost:8080`:

#### Backend Admin Panel (Vue.js SPA)

| Page | URL |
|------|-----|
| Admin login | `http://localhost:8080/springbootp0eo6/admin/admin/dist/index.html` |
| Admin index | `http://localhost:8080/springbootp0eo6/admin/admin/public/index.html` |

#### Customer-Facing Frontend (Static HTML)

| Page | URL |
|------|-----|
| Homepage | `http://localhost:8080/springbootp0eo6/front/front/pages/index.html` |
| Login | `http://localhost:8080/springbootp0eo6/front/front/pages/login.html` |
| Auction list | `http://localhost:8080/springbootp0eo6/front/front/pages/paimaishangpin/list.html` |
| Auction detail | `http://localhost:8080/springbootp0eo6/front/front/pages/paimaishangpin/detail.html?id=1` |
| Bid form | `http://localhost:8080/springbootp0eo6/front/front/pages/lishijingpai/add.html` |
| User register | `http://localhost:8080/springbootp0eo6/front/front/pages/register.html` |

#### REST API Endpoints

All API paths are relative to the context-path:

```
GET  /springbootp0eo6/paimaishangpin/list        # list auction products
GET  /springbootp0eo6/paimaishangpin/detail?id=1  # product detail
POST /springbootp0eo6/paimaishangpin/jingpai      # place a bid
POST /springbootp0eo6/file/upload                 # upload image (multipart)
GET  /springbootp0eo6/file/download?fileName=xx   # download uploaded file
POST /springbootp0eo6/yonghu/login                # user login (returns token)
POST /springbootp0eo6/users/login                 # admin login
GET  /springbootp0eo6/news/list                   # auction announcements
```

#### How the Frontend Calls the API

The frontend JavaScript uses **relative paths** or the same origin, so the API
calls automatically include the context-path. For example:

```javascript
// In front/front/modules/http.js or similar
// The base URL is resolved relative to the current page location
// Since both HTML and API share the same origin, no special config is needed
fetch('/springbootp0eo6/paimaishangpin/list')
```

### Static Resource Mapping (Internal)

The `InterceptorConfig.java` maps these classpath resources to `/**`:

```
classpath:/resources/
classpath:/static/       → uploaded files (static/upload/)
classpath:/admin/        → admin Vue.js SPA
classpath:/front/        → customer HTML pages
classpath:/public/
```

This means a request to `/springbootp0eo6/front/front/pages/login.html`
resolves to `classpath:/front/front/pages/login.html` inside the JAR.

---

## 8. Nginx Reverse Proxy

For production, place Nginx in front of the Spring Boot app:

```nginx
server {
    listen 80;
    server_name auction.example.com;

    # Redirect HTTP to HTTPS (recommended)
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl http2;
    server_name auction.example.com;

    ssl_certificate     /etc/ssl/certs/auction.crt;
    ssl_certificate_key /etc/ssl/private/auction.key;

    # Max upload size (must be >= app's multipart max-request-size)
    client_max_body_size 25m;

    # Proxy all requests to Spring Boot (context-path is preserved)
    location /springbootp0eo6/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        # WebSocket support (if needed for real-time bid updates)
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }

    # Optional: redirect root to the frontend
    location = / {
        return 302 /springbootp0eo6/front/front/pages/index.html;
    }
}
```

---

## 9. Environment Variables Reference

| Variable | Default | Description |
|----------|---------|-------------|
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile (`dev` / `test` / `prod`) |
| `DB_HOST` | `127.0.0.1` | MySQL hostname |
| `DB_PORT` | `3306` | MySQL port |
| `DB_NAME` | `springbootp0eo6` | Database name |
| `DB_USER` | `root` | MySQL user |
| `DB_PASSWORD` | `123456` | MySQL password |
| `UPLOAD_MAX_FILE_SIZE` | per profile | Single file upload limit |
| `UPLOAD_MAX_REQUEST_SIZE` | per profile | Total request size limit |
| `JAVA_OPTS` | `-Xms256m -Xmx512m` | JVM arguments |
| `APP_PORT` | `8080` | Host port mapping (Docker only) |

---

## 10. Troubleshooting

### Communications link failure

**Symptom:** `com.mysql.jdbc.exceptions.jdbc4.CommunicationsLinkFailureException`

**Fix:**
1. Ensure MySQL is running: `systemctl status mysql`
2. Check the JDBC driver is `com.mysql.cj.jdbc.Driver` (not the old `com.mysql.jdbc.Driver`)
3. Verify `DB_HOST` and `DB_PORT` are correct
4. Check MySQL `bind-address` allows connections from the app host

### Server returns an invalid timezone / serverTimezone error

**Symptom:** `The server time zone value 'xxx' is unrecognized`

**Fix:** The `serverTimezone=Asia/Shanghai` parameter is now set in all profile
YAML files. Ensure you're using `com.mysql.cj.jdbc.Driver` (not the legacy
driver). If MySQL's `default-time-zone` is not `+08:00`, set it in
`/etc/mysql/mysql.conf.d/mysqld.cnf`:

```ini
[mysqld]
default-time-zone = '+08:00'
```

### File upload rejected (> 10 MB)

**Symptom:** `MaxUploadSizeExceededException`

**Fix:** The multipart limits are now per-profile and overridable:

```bash
# Override at runtime
export UPLOAD_MAX_FILE_SIZE=100MB
export UPLOAD_MAX_REQUEST_SIZE=100MB
```

If using Nginx, also set `client_max_body_size` to match.

### Flyway migration checksum mismatch

**Symptom:** `Migration checksum mismatch for migration V2`

**Fix:** If you edited a migration file after it was applied:

```bash
mvn flyway:repair -Dflyway.url=... -Dflyway.user=... -Dflyway.password=...
```

Then re-run the application.
