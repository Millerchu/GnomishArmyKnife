# GAK 绿联 NAS Docker Compose 部署手册

2026-10-15 按当前 Compose、前端 Nginx 和附件配置补充。以下为部署操作说明，不代表本次已操作或验收 NAS。

完整 GAK 工作区的目录名为 `repos/backend`、`repos/frontend`，不同于下文独立克隆示例。使用构建/上传脚本时应按脚本要求设置 `FRONTEND_ROOT` 为实际前端路径。脚本为 Bash，Windows 需具备相应 Bash、Docker、SSH 环境。

本文面向不熟悉 Docker 部署的使用场景，目标是在绿联 NAS 上同时部署：

- 前端：`gak-web`，Nginx 托管 Vue 静态文件，并把 `/api` 转发给后端。
- 后端：`gak-app`，Spring Boot 应用。
- 数据库：`postgres`，持久化到 NAS 磁盘。
- 预留中间件：`redis`，默认不启动，需要时一行配置启用。

## 一、部署结构

当前部署文件放在后端仓库：

```text
GnomishArmyKnife/
  deploy/nas/
    docker-compose.yml
    .env.example
    Dockerfile
    scripts/
GnomishArmyKnife-Web/
  Dockerfile
  nginx.conf
```

推荐在本地和 NAS 都保持这两个项目为同级目录：

```text
gak/
  GnomishArmyKnife/
  GnomishArmyKnife-Web/
```

如果你的前端目录不在默认位置，执行脚本时指定：

```bash
FRONTEND_ROOT=/你的路径/GnomishArmyKnife-Web ./deploy/nas/scripts/build-image-on-nas.sh
```

## 二、端口说明

默认端口如下：

| 服务 | 容器内端口 | NAS 对外端口 | 说明 |
| --- | --- | --- | --- |
| `gak-web` | `80` | `18080` | 浏览器访问入口 |
| `gak-app` | `8080` | `127.0.0.1:18081` | 默认只给 NAS 本机调试 |
| `postgres` | `5432` | `127.0.0.1:25432` | 默认只给 NAS 本机调试 |
| `redis` | `6379` | 不暴露 | 默认不启动 |

正常使用只需要访问：

```text
http://NAS_IP:18080
```

前端请求 `/api/auth/login` 时，Nginx 会转发到后端的 `/auth/login`，所以浏览器端不需要直接访问后端端口。

## 三、NAS 前置准备

1. 在绿联 NAS 的应用中心安装 Docker/容器管理相关套件。
2. 确认 NAS 支持 `docker compose`。如果 NAS Web 管理界面支持“项目/Compose”，也可以直接粘贴 `docker-compose.yml` 使用。
3. 准备一个部署目录，例如 SSH 登录 NAS 后看到的路径：

```bash
/volume1/Projects/GAK-App
```

4. 确保 SSH 可用。绿联 NAS 通常可在控制面板里开启 SSH，后续脚本会用到 `ssh` 和 `scp`。
5. 注意绿联 NAS 的 `scp` 上传路径和 SSH 登录后的真实路径可能不同。参考本项目旧前端脚本的做法，推荐使用：
   - `scp` 上传路径：`/Projects/GAK-App`
   - SSH 真实路径：`/volume1/Projects/GAK-App`

## 四、首次部署，推荐方式：本地构建后上传

这种方式更稳：构建镜像消耗本地电脑性能，NAS 只负责运行容器。

在本地后端仓库目录执行：

```bash
cd /Users/millerchu/workspace/gak/GnomishArmyKnife
./deploy/nas/scripts/package-and-upload.sh admin@NAS_IP /Projects/GAK-App /volume1/Projects/GAK-App 22
```

脚本使用 SSH BatchMode，所有 SSH/SCP 调用都不弹出密码提示。远端优先使用 `docker`，否则仅尝试 `sudo -n docker`；无免交互权限时在构建前失败。可用 `SSH_IDENTITY_FILE`、`SSH_KNOWN_HOSTS_FILE` 指定本机私钥和已核验的主机指纹文件，也可手动指定 Docker 命令：

```bash
REMOTE_DOCKER_CMD="sudo -n docker" ./deploy/nas/scripts/package-and-upload.sh admin@NAS_IP /Projects/GAK-App /volume1/Projects/GAK-App 22
```

参数含义：

- `admin@NAS_IP`：你的 NAS SSH 用户和 IP。
- `/Projects/GAK-App`：`scp` 上传时使用的 NAS 路径。
- `/volume1/Projects/GAK-App`：SSH 登录 NAS 后看到的真实部署目录。
- `22`：SSH 端口，如果你改过端口就替换成实际值。

上传完成后，SSH 登录 NAS：

```bash
ssh admin@NAS_IP
cd /volume1/Projects/GAK-App
cp .env.example .env
vi .env
```

至少修改这些值：

```env
WEB_PORT=18080
POSTGRES_PASSWORD=换成强密码
REDIS_PASSWORD=换成强密码
```

启动：

```bash
./scripts/up.sh
```

如果当前 NAS 用户没有直接执行 Docker 的权限：

```bash
DOCKER_CMD="sudo docker" ./scripts/up.sh
```

查看状态：

```bash
docker compose --env-file .env -f docker-compose.yml ps
```

浏览器访问：

```text
http://NAS_IP:18080
```

## 五、可选方式：在 NAS 上直接构建

如果你想把源码上传到 NAS，让 NAS 自己构建镜像，需要保持两个项目同级：

```text
/volume1/docker/gak-source/
  GnomishArmyKnife/
  GnomishArmyKnife-Web/
```

进入后端仓库执行：

```bash
cd /volume1/docker/gak-source/GnomishArmyKnife
./deploy/nas/scripts/build-image-on-nas.sh
cd deploy/nas
cp .env.example .env
vi .env
./scripts/up.sh
```

这种方式会在 NAS 上下载 Maven、npm 和 Docker 基础镜像，首次执行会比较慢。

## 六、`.env` 配置说明

```env
TZ=Asia/Shanghai
IMAGE_TAG=1.0.0

WEB_PORT=18080
APP_BIND=127.0.0.1
APP_PORT=18081
JAVA_OPTS=-Xms256m -Xmx768m

POSTGRES_BIND=127.0.0.1
POSTGRES_PORT=25432
POSTGRES_DB=mydb
POSTGRES_USER=gak
POSTGRES_PASSWORD=change_me_strong_password

SPRING_SQL_INIT_MODE=always

GAK_FUEL_PRICE_JUHE_API_KEY=在聚合数据申请的接口Key
GAK_FUEL_PRICE_CACHE_MINUTES=30

ENABLE_REDIS=false
REDIS_PASSWORD=change_me_redis_password
```

建议：

- `POSTGRES_PASSWORD` 和 `REDIS_PASSWORD` 必须改成强密码。
- `WEB_PORT` 如果与 NAS 其他服务冲突，可以改为 `18088` 等端口。
- `POSTGRES_PORT` 默认是 `25432`，只用于 NAS 本机调试数据库。如果该端口也被占用，可以继续改成其他未占用端口，例如 `25433`。
- `APP_BIND` 和 `POSTGRES_BIND` 默认是 `127.0.0.1`，表示只允许 NAS 本机访问。若确实需要局域网访问数据库，可改为 `0.0.0.0`，但不建议长期开放。
- `SPRING_SQL_INIT_MODE=always` 会在每次后端启动时执行 `schema.sql`。当前 SQL 基本按幂等方式编写，生产稳定后也可以改成 `never`，避免启动时反复检查结构和种子数据。
- `GAK_FUEL_PRICE_JUHE_API_KEY` 用于调用聚合数据“今日国内油价”接口。未配置或第三方暂时不可用时，油价页面会明确降级为本地快照。
- `GAK_FUEL_PRICE_CACHE_MINUTES` 控制在线油价的内存缓存时间，默认 30 分钟，避免频繁消耗第三方接口调用额度。

当前 Compose 还固定设置 `GAK_ATTACHMENT_STORAGE_ROOT=/app/data`，并把 `./data/app` 挂载至该目录。统一附件应随整个应用数据目录持久化，不能只备份旧的图标和健康文件子目录。

前端 Nginx 已为 `/api/messages/stream` 单独关闭缓冲与缓存，读取超时 90 秒。如果 NAS 外层还有代理，应保留流式转发并使超时长于 20 秒心跳。当前后端 Token 和 SSE 为单实例内存机制，应用重启后需重新登录；启用 Redis profile 不会自动改造这两项能力。

### 安全邮箱与密码找回

默认关闭 SMTP。用户仍可从登录页向其他启用的管理员发送站内密码重置申请。

已有环境使用 `SPRING_SQL_INIT_MODE=never` 时，升级前由库表所有者执行 [找回功能增量 SQL](../../docs/sql/20261221-password-reset-recovery.sql)。如果应用使用独立数据库角色，再用 `psql -v app_role=实际应用角色 -f` 执行 [权限脚本](../../docs/sql/20261221-password-reset-recovery-privileges.sql)。使用 `always` 的环境会在启动时通过 `schema.sql` 创建两张表。

在邮箱服务商的设置中开启 SMTP 并生成授权码，在 NAS 的 `.env` 中填写以下配置。发件账号与邮件发件地址使用同一邮箱。

```dotenv
GAK_MAIL_ENABLED=true
GAK_MAIL_FROM_NAME=侏儒军刀
SPRING_MAIL_HOST=smtp.qq.com
SPRING_MAIL_PORT=465
SPRING_MAIL_USERNAME=你的发件邮箱
SPRING_MAIL_PASSWORD=邮箱服务商生成的授权码
SPRING_MAIL_SSL_ENABLE=true
```

使用 163 邮箱时将主机改为 `smtp.163.com`。NAS 需要能出站连接邮箱服务商的 TCP 465 端口。按下节命令重新创建应用容器以加载环境变量，并保持 `APP_BIND=127.0.0.1`，由 Web 反代覆盖真实客户端地址。通过其他反代访问时也应覆盖面向后端的客户端 IP 头。

用户登录后可在个人中心验证安全邮箱，原有资料邮箱需要完成一次验证。部署验收时可依次验证邮件到达、找回后旧会话失效和新密码登录。QQ 邮箱用户已开启微信「QQ 邮箱提醒」时，可同时核对微信提醒。再用一个未绑定安全邮箱的启用账号发起站内申请，并确认其他启用管理员收到通知。若唯一管理员遗忘密码且无法通过邮箱找回，需要通过 NAS 运维途径恢复。

## 七、常用运维命令

进入 NAS 部署目录：

```bash
cd /volume1/Projects/GAK-App
```

启动：

```bash
./scripts/up.sh
```

停止：

```bash
./scripts/down.sh
```

查看日志：

```bash
./scripts/logs.sh
```

查看容器状态：

```bash
docker compose --env-file .env -f docker-compose.yml ps
```

只看后端日志：

```bash
docker logs -f --tail=200 gak-app
```

只看前端 Nginx 日志：

```bash
docker logs -f --tail=200 gak-web
```

## 八、升级发布

推荐直接执行一键升级脚本：

```bash
cd /Users/millerchu/workspace/gak/GnomishArmyKnife
./deploy-greennas.sh
```

这个脚本会使用当前绿联 NAS 的默认配置：

- `REMOTE_DOCKER_CMD="docker"`（当前账号已加入 NAS 的 docker 组）
- `NAS_USER=millerchu`
- `NAS_HOST=greennas`
- `NAS_SCP_DIR=/Projects/GAK-App`
- `NAS_SSH_DIR=/volume1/Projects/GAK-App`
- `SSH_PORT=22`

当前 Mac 的一键入口默认使用 `~/.ssh/id_ed25519_gak_nas` 专用私钥，以及工作区 `.local/nas_known_hosts` 中已核验的 NAS 指纹；可通过 `SSH_IDENTITY_FILE`、`SSH_KNOWN_HOSTS_FILE` 覆盖。密钥和主机指纹文件保留在本机，不提交仓库。

先运行只读预检查（不构建、不上传、不重启）：

```bash
bash deploy-greennas.sh --check
```

预检查要求 NAS 密钥登录、Docker 和 Compose 可用；本机 Docker 引擎已启动，并安装 Node.js/npm。脚本可自动找到这台 Mac 的 Docker Desktop CLI 和 Homebrew Node 22，但不会自动启动 Docker Desktop。检查成功后执行 `bash deploy-greennas.sh` 进行完整前后端升级；该入口会重新构建并重启服务，并非只更新前端。

私钥或主机指纹缺失、权限不足或引擎未启动时，脚本直接报错退出。首次连接或 NAS 更换后的指纹须在部署前核验，脚本不会自动接受未知主机。

完整部署会备份已有 `.env`，并把本次 `IMAGE_TAG` 写入 `.env` 后启动，保证 Compose 使用本次构建的版本。数据库等其他环境配置保留。

如需临时覆盖镜像版本或 NAS 参数，可以在命令前加环境变量：

```bash
IMAGE_TAG=1.0.1 ./deploy-greennas.sh
```

如果只想上传镜像和部署文件，不自动重启容器，可以执行上传脚本：

```bash
cd /Users/millerchu/workspace/gak/GnomishArmyKnife
./deploy/nas/scripts/package-and-upload.sh millerchu@greennas /Projects/GAK-App /volume1/Projects/GAK-App 22
```

上传后需要手动在 NAS 上重启：

```bash
cd /volume1/Projects/GAK-App
DOCKER_CMD="sudo docker" ./scripts/up.sh
```

`./data/postgres` 和 `./data/app` 是持久化目录，不会因为镜像升级丢失。

## 九、数据持久化与备份

Compose 会在部署目录下创建：

```text
data/
  postgres/          # PostgreSQL 数据
  app/
    app-icons/       # 应用图标上传文件
    data-migrations/ # 数据迁移导出包
    health-records/  # 健康档案附件
  redis/             # Redis 数据，启用后出现
```

以下是停机文件备份示例。不能对运行中的 PostgreSQL 数据目录直接打包并假定得到一致备份；先停止应用和数据库，再备份整个目录：

```bash
cd /volume1/Projects/GAK-App
./scripts/down.sh
cd /volume1/Projects
tar -czf gak-backup-$(date +%Y%m%d_%H%M%S).tar.gz GAK-App/.env GAK-App/data
cd GAK-App
./scripts/up.sh
```

恢复时：

备份包含数据库凭据与业务文件，应限制读取权限。恢复数据库文件时保持兼容的 PostgreSQL 主版本；上线前在隔离环境验证。业务菜单中的迁移 ZIP 只覆盖已注册资源，不能替代此类完整备份。

1. 停止容器：`./scripts/down.sh`
2. 解压备份覆盖 `.env` 和 `data`
3. 启动容器：`./scripts/up.sh`

## 十、启用 Redis

当前后端还没有强依赖 Redis，所以 Compose 中把 Redis 放在 profile 里，默认不启动。

需要 Redis 时：

1. 修改 `.env`：

```env
ENABLE_REDIS=true
REDIS_PASSWORD=换成强密码
```

2. 启动：

```bash
./scripts/up.sh
```

3. 后续如果后端代码接入 Redis，建议新增环境变量：

```env
SPRING_DATA_REDIS_HOST=redis
SPRING_DATA_REDIS_PORT=6379
SPRING_DATA_REDIS_PASSWORD=你的Redis密码
```

并在 `docker-compose.yml` 的 `gak-app.environment` 中同步添加。

## 十一、绿联 NAS Web 界面部署提示

如果你更习惯用 NAS 的图形界面：

1. 先使用本地脚本把镜像和部署包上传到 NAS。
2. 在 NAS 终端执行 `docker load -i gak-images-1.0.0.tar`。
3. 在容器管理界面创建 Compose/项目。
4. 项目目录选择 `/volume1/Projects/GAK-App`。
5. Compose 内容使用 `docker-compose.yml`。
6. 环境变量使用 `.env` 中的内容。
7. 启动项目后，访问 `http://NAS_IP:18080`。

图形界面的字段名称可能随绿联系统版本变化；如果找不到 Compose 项目入口，直接使用本文命令行方式最稳定。

## 十二、排错

端口被占用：

```bash
docker compose --env-file .env -f docker-compose.yml ps
```

如果 `gak-web` 起不来，改 `.env` 里的 `WEB_PORT` 后重启。

如果 `gak-postgres` 提示 `127.0.0.1:25432` 或其他 PostgreSQL 端口被占用，改 `.env` 中的 `POSTGRES_PORT`，例如：

```env
POSTGRES_PORT=25432
```

这个端口只影响从 NAS 主机访问数据库，不影响后端容器连接 PostgreSQL。

数据库密码改错：

```bash
docker logs -f --tail=200 gak-app
```

如果看到数据库认证失败，检查 `.env` 中的 `POSTGRES_USER`、`POSTGRES_PASSWORD`，并确认已有数据库数据目录是否用的是旧密码。已有数据目录不会因为 `.env` 改密码自动重置。

Docker socket 权限不足：

```text
permission denied while trying to connect to the Docker daemon socket
```

短期处理方式是在命令前加 `sudo`：

```bash
REMOTE_DOCKER_CMD="sudo -n docker" ./deploy/nas/scripts/package-and-upload.sh admin@NAS_IP /Projects/GAK-App /volume1/Projects/GAK-App 22
DOCKER_CMD="sudo docker" ./scripts/up.sh
```

长期处理方式是在 NAS 上把部署用户加入 `docker` 组，然后重新登录 SSH：

```bash
sudo usermod -aG docker 你的NAS用户名
```

前端页面打开但接口失败：

```bash
docker logs -f --tail=200 gak-web
docker logs -f --tail=200 gak-app
```

重点确认 `gak-web` 和 `gak-app` 都在运行，且前端访问地址是 `http://NAS_IP:WEB_PORT`，不要直接打开后端端口。

重新初始化数据库：

```bash
./scripts/down.sh
mv data/postgres data/postgres.bak.$(date +%Y%m%d_%H%M%S)
./scripts/up.sh
```

这会生成一个全新的数据库目录。旧目录只是改名保留，没有删除。

## 十三、每日 Release 更新

GitHub 从两个 main 锁定提交，按变化运行测试并构建 linux/amd64 镜像。每天北京时间 01:17 检查一次，也可以在后端仓库的 Actions 中手动运行 **NAS release**。成功的版本组合以正式 Release 的 `nas-release.json` 为准。GitHub 的调度时间可能延迟。

### 配置发布权限

- 允许后端 Actions 发布仓库 Release 和写入对应 GHCR 包。前端为私有时，将仅能读取前端仓库 Contents 的 token 存为后端 Actions secret `NAS_FRONTEND_READ_TOKEN`。已有同名 GHCR 包时，检查包对后端仓库的 Actions 访问权限。
- NAS 以任务账户 `millerchu` 登录 GHCR，私有包使用可读取这两个包的凭据和 `docker login ghcr.io --password-stdin`。私有 Release 的只读 token 保存在部署目录的 `.nas-release/github.token`，目录权限 700、文件权限 600。更新器也支持由任务环境提供 `GH_TOKEN`。
- 首次手动发布后，在 NAS 用同一账户下载清单并手动拉取其中的两个摘要，记录耗时。后续流水线对可能涉及 SQL、初始化、存储或部署配置的差异留给人工复核。准备发布前已核实**升级和回退均兼容**时，可在手动工作流输入 `reviewed_transition`，格式为 `上一版tag/后端完整SHA/前端完整SHA`。允许自动切换的组合还须通过用上版数据库升级及回退的 CI 探活。

### 首次接管

1. 在维护窗口复核实机项目名、运行版本和挂载。保留旧 Compose、权限为 600 的生产环境文件、当前两个镜像；备份数据库和应用数据到受保护目录，并从一致备份恢复到独立实例抽查记录及附件。归档备份与对应镜像 ID。生产使用 `SPRING_SQL_INIT_MODE=never`，显式 SQL 另行安排。
2. 将仓库两个 service 的 image 表达式合入**当前实机**的 Compose，把 `release-api.sh`、`release-health.sh`、`update-from-release.sh` 和更新后的 `up.sh` 装入原项目的 scripts 目录，保证更新入口可执行。保留生产 Compose 的其余配置。停用以前构建的单次部署包、直接 Compose up 的任务和 GUI 自动更新。旧上传/部署客户端同步升级，以识别接管锁。
3. 从原目录执行 `docker compose --env-file .env -f docker-compose.yml config --images`，应仍解析出当前两个本地标签。执行 `./scripts/update-from-release.sh check`，记录候选。核对源码、备份、候选镜像和恢复方式后，运行 `./scripts/update-from-release.sh adopt "$release_tag"`，其中 release_tag 为已检验的具体 tag。若该版本的启动会造成无法随镜像回退的数据变更，先在独立维护窗口完成数据改造和恢复验证。
4. 检查首页、登录、业务数据、附件及 PostgreSQL 容器启动时间，再执行一次 `apply` 验证幂等。接管期间 `.gak-release-lock/digest-managed` 保持存在，手工启动统一用当前 `scripts/up.sh`。它与更新器读取同一份 `.nas-release/images.env`。在 UGOS 界面操作前也须确认使用相同镜像配置。
5. 演练通过后用当前账户 `crontab -e` 增补下列条目，保留已有任务。核对系统时区、次日执行记录和 NAS 重启后的实际运行；需要通知时让任务调度器将非零退出状态通知维护者。

```cron
30 3 * * * /volume1/Projects/GAK-App/scripts/update-from-release.sh apply
```

### 日常运行与恢复

| 入口或状态 | 操作方式 |
| --- | --- |
| `check` | 查询正式 Release，核对当前运行镜像，输出是否需要首次接管或人工兼容性审查。 |
| `apply` | 对允许的前版执行更新，保留上一组镜像和状态。相同 Release 跳过。日志位于 `.nas-release/logs/`，保留约 30 天。 |
| `approve TAG` | 只在已确认当前组合和指定目标可以双向切换时使用，例如错过中间版或已修复环境故障；仍按摘要和 revision 校验镜像。 |
| `rollback` | 恢复上一组镜像并探活，阻止次日再次部署刚撤回的版本。 |
| `pending.json` 或 `halted` | 切换中断后，下一次 apply 优先恢复上次成功组合并返回非零，供运维复核。恢复失败时保留状态并暂停自动切换，检查日志、原镜像和挂载，修复原因后运行 rollback 重试。 |
| 退出自动接管 | 停用 cron，确认没有进行中的切换；在维护窗口核对并恢复归档的 Compose、环境文件和镜像组合，再归档受保护的状态目录与接管锁，验证旧发布入口。生产数据库回退需另行确认停写窗口及新增数据的处理。 |
