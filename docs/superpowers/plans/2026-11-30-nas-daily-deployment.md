# GAK 绿联 NAS 每日自动部署实施方案

**目标**：GitHub Actions 测试并构建两个 main 的指定提交；UGOS 上的 Docker Compose 每天在北京时间 03:30 检查已发布版本，有变化才更新对应应用。电脑可以关机，NAS 只需出站访问 GitHub 和 GHCR。

**状态**：已完成本地实现和 NAS 隔离演练，生产接管待完成。下文的时间、文件名和保留策略是建议值。2026-12-01 已通过 SSH 复核 NAS 运行环境，建议开始 CI 改造，首次生产接管以第 6 节放行条件为准。第 6 节列出生产基线和分阶段接管步骤，首次切换前须再次核对实机。

## 1. 交付范围

| 位置 | 实施时的改动 |
| --- | --- |
| 后端 `.github/workflows/nas-release.yml`（新增） | 定时解析两个仓库的 main，锁定 SHA，运行测试、构建镜像、验证组合并发布清单 |
| 后端 `deploy/nas/docker-compose.yml` | 允许用 `GAK_APP_IMAGE`、`GAK_WEB_IMAGE` 指定完整镜像引用；兼容现网 `WEB_IMAGE_TAG` 和旧脚本的 `IMAGE_TAG` |
| 后端 `deploy/nas/scripts/update-from-release.sh`（新增） | 下载和验证清单、预拉镜像、按需重建、探活、回退、记录日志；提供 `check`、`apply`、`rollback` 三种入口 |
| 后端 `deploy/nas/README.md` | 增补首次接管、UGOS 定时、凭据和手工恢复步骤 |
| 前端仓库 | 复用 package-lock、测试、Dockerfile.prebuilt 和 nginx.conf。由后端的发布工作流检出锁定版本，一次发布覆盖两个仓库 |

线上基础配置以现有 [Compose](../../../deploy/nas/docker-compose.yml) 和 [部署手册](../../../deploy/nas/README.md) 为起点。生产数据、密钥和定时任务留在 NAS。业务接口及快速新增无修改。

## 2. 实机预检与首次接管

- [ ] 以计划任务执行账户运行以下只读命令，记录结果。以后从同一项目目录运行 Compose，显式传入原项目名和实际 Compose 文件。若线上由单独容器或另一份 Compose 管理，先比对端口、网络、挂载、环境变量来源，并单独安排迁移。

```bash
uname -m
docker compose version
docker inspect -f '{{index .Config.Labels "com.docker.compose.project"}} {{index .Config.Labels "com.docker.compose.project.working_dir"}}' gak-app
docker inspect -f '{{range .Mounts}}{{println .Source .Destination}}{{end}}' gak-app gak-postgres
docker inspect -f '{{.Name}} {{.Config.Image}} {{.Image}}' gak-app gak-web
```

- [ ] `x86_64` 对应 `linux/amd64`，`aarch64` 对应 `linux/arm64`。让 CI 构建实机平台，在 NAS 手动拉取首个候选摘要，记录耗时和占用。核对 Bash、curl、jq、flock、Docker 权限，以及可容纳候选和上一版的磁盘空间。
- [ ] 固定原部署目录、原项目名、生产 `.env`、`./data/app` 和 `./data/postgres` 的绝对路径。备份 Compose、受保护的环境文件和应用文件，做 PostgreSQL 逻辑备份，在独立目录和临时数据库完成一次恢复演练。保留密码备忘录使用的 AES 密钥。
- [ ] 将两个正在运行的镜像 ID 各打一个本地基线标签，记录为首次回退组合。保存原 Compose 和恢复命令，在验收窗口内禁止清理基线镜像。首次切换采用手动触发。

## 3. GitHub 创建一组可追溯的发布产物

- [ ] 在后端仓库配置 `workflow_dispatch` 和 `schedule`，建议 cron 为 `17 17 * * *`（北京时间次日 01:17）。使用同一 concurrency group 串行发布。每次先解析两个 main 的完整 SHA，再按 SHA checkout 到两个目录。两个仓库的变化均由此次检查覆盖；GitHub 调度延迟时，NAS 下次检查再部署。
- [ ] 私有前端仓库需额外的跨仓只读权限，可用仅授权前端仓库 contents:read 的 GitHub App token；checkout 关闭凭据持久化。测试 job 使用只读权限；受信任的默认分支发布 job 使用 packages:write 推送 GHCR，用 contents:write 发布后端仓库 Release。私有包在 NAS 端使用获授包读取权限的账户及 read:packages 凭据，私有 Release 另授该仓库只读访问。凭据由 Docker 登录和权限受限的本机配置提供。
- [ ] 默认以最近一次已发布清单为比较基准。两个 SHA 均相同时跳过。后端变化时先按第 6 节准备临时 PostgreSQL，再在 JDK 21 执行 `bash mvnw -B -pl gak-start -am verify`，用 `deploy/nas/Dockerfile.prebuilt` 和生成的 JAR 构建镜像。前端变化时在 Node 22.12+ 执行 `npm ci`、`npm test`、`npm run build`，用 `Dockerfile.prebuilt` 和 dist 构建。两个 build context 分别指向各自仓库根目录；使用 buildx 指定预检确认的平台并推送。
- [ ] 镜像名为 `ghcr.io/millerchu/gak-app` 和 `ghcr.io/millerchu/gak-web`，标签使用完整提交 SHA。取构建推送返回的 sha256 digest 写入清单。未变化的组件直接引用上一清单的摘要。首次发布时构建两者。CI 用临时 PostgreSQL、临时密钥和这组镜像启动独立 Compose 项目，执行第 5 节 HTTP 探活。涉及接口变更时增加对应前后端契约检查。
- [ ] 在后端仓库创建带唯一 tag（如 `nas-<run_id>-<run_attempt>`）的草稿 Release，上传 `nas-release.json`，检查资产后发布。NAS 只选该前缀的正式 Release，按发布时间选最新；遍历分页直到足以确定目标，忽略草稿和预发布。构建或验证失败只保留日志，线上继续使用上一组。清单示意如下，尖括号字段由流水线填充。

```json
{
  "schema": 1,
  "release": "nas-<run_id>-<run_attempt>",
  "backend": {"sha": "<40位提交SHA>", "image": "ghcr.io/millerchu/gak-app@sha256:<64位十六进制>"},
  "frontend": {"sha": "<40位提交SHA>", "image": "ghcr.io/millerchu/gak-web@sha256:<64位十六进制>"},
  "autoFrom": ["<可自动升级的已部署release>"]
}
```

- [ ] 首版由人工接管。后续发布默认仅放行已验证的直接前版；跳过多个版本的 NAS 需验证累计差异后补发兼容清单或人工升级。发布 job 对比上一版与目标 SHA，发现 schema.sql、迁移 SQL、初始化代码、部署配置、密钥要求或存储格式变化时，默认清空 `autoFrom`，记录人工操作。涉及数据转换的版本须审查升级和降级兼容性，文件路径过滤仅用于初筛。

## 4. NAS 更新脚本的执行顺序

Compose 的两个 image 字段分别改为以下表达式，先使用 `docker compose config --quiet` 检查本机版本支持，再分别验证旧标签模式和摘要模式。保持原来的相对挂载和服务名。

```yaml
# services.gak-app.image
image: "${GAK_APP_IMAGE:-gak-app:${IMAGE_TAG:-1.0.0}}"
# services.gak-web.image
image: "${GAK_WEB_IMAGE:-gak-web:${WEB_IMAGE_TAG:-${IMAGE_TAG:-1.0.0}}}"
```

1. **加锁并读取状态。** 在独立的持久目录保存 `current.json`、`previous.json`、`pending.json` 和按日期轮转的日志。用 flock 防止定时和手工更新并发。启动时优先处理 pending，比较运行镜像 ID 与记录的两组 ID，完成探活或恢复后再处理新版本。
2. **检查候选。** 从固定的后端仓库 Releases API 下载资产，用 jq 校验 schema、release 与 tag 相等、两项提交 SHA 格式、镜像白名单和完整 digest。将清单按数据解析，禁用 shell source/eval。当前镜像与目标一致时跳过；实际镜像与 current 记录不符时报告人工改动。若当前版本不在 autoFrom 则记录原因并提示人工处理。`check` 在此返回。
3. **先下载，再切换。** 保持原项目上下文，导出经验证的两个镜像引用。执行 `docker compose pull gak-app gak-web`，拉取失败保留运行中的容器。确认本地可用的上一组镜像后，原子写入 pending，包含上次成功版本和候选。每一步记录版本、时间和退出状态。
4. **重建有变化的服务。** 后端变化时先执行 `docker compose up -d --no-deps gak-app`，从后端本机映射端口等待 API 就绪，再处理前端。前端变化时执行 `docker compose up -d --no-deps gak-web`。仅后端变化时执行 `docker compose exec -T gak-web nginx -s reload`，让现有 Nginx 重新解析后端容器地址。PostgreSQL 和可选 Redis 保持原实例。
5. **验证并落盘。** 通过前端入口执行第 5 节检查。通过后使用临时文件加同盘 rename 更新 previous、current，最后移除 pending；中途重启可据 pending 重放。失败时保存容器日志与候选版本，只对确认向后兼容的版本按上一组引用重建并重新探活。回退失败保留 pending、停用后续自动切换并告警。记录失败版本，同一候选须人工解除或被新候选替换后再尝试。

## 5. 健康检查、回退与启用定时

仓库默认 Web 端口为 18080，最近一次生产上线使用 18088。运行探活前从本次部署的 Web 容器端口映射取得 WEB_PORT；CI 取临时项目的映射端口。下面两个断言覆盖首页和经 Nginx 转发的真实公开 API。脚本启用 pipefail，单次请求最多 5 秒，总等待上限建议 120 秒。CI 和 NAS 运行同一组断言。

```bash
set -o pipefail
base="http://127.0.0.1:${WEB_PORT:?需填入实际映射端口}"
curl -fsS --max-time 5 "$base/index.html" | grep 'id="app"' >/dev/null
curl -fsS --max-time 5 "$base/api/auth/password-public-key" |
  jq -e '.code == "0" and (.data.publicKey | type == "string" and length > 0)' >/dev/null
```

后端直连预检对 `http://127.0.0.1:${APP_PORT:-18081}/auth/password-public-key` 使用同一 JSON 断言。该接口验证 Java 和代理链路；上线窗口另做登录、读取一条已有业务记录和附件预览，覆盖数据库与挂载。涉及表结构变化时，先在生产备份副本验证迁移；回退数据库须人工确认停写窗口和备份后新增数据的处理方式。

| 演练 | 通过条件 |
| --- | --- |
| 首次接管、同一版本运行两次 | 端口和数据目录与原部署相符；第二次无容器重建 |
| 仅前端变化、仅后端变化 | 对应组件升级，另一组件镜像 ID 不变；经 Nginx 的 API 正常 |
| 候选镜像不存在、测试失败 | 下载或发布在切换前终止；旧版继续服务 |
| 候选启动失败、切换中断电 | 兼容版本恢复到上一组，或下次启动从 pending 恢复；失败可查到版本和日志 |
| 不兼容迁移、错过多个版本 | 自动任务报告需人工处理；旧版数据可读 |
| 手工 rollback 后再次触发 | 恢复已知良好组合并探活；被撤回的版本不会在次日再次部署 |

演练通过后，在 UGOS 实机可持久保存的计划任务入口，以具备所需权限的账户登记 `update-from-release.sh apply` 的绝对路径。使用 Asia/Shanghai 时 cron 为 `30 3 * * *`；调度器若使用 UTC 则为 `30 19 * * *`。如果固件没有脚本任务入口，可在支持 systemd 且自定义单元能持久化的主机安装 oneshot service 和带 `Persistent=true` 的 timer。记录实机选择、任务日志位置和失败通知接收人，重启 NAS 后验证任务仍登记并实际执行一次。停用时先关闭定时任务；如需恢复版本，再手动运行 rollback 并检查业务数据。

**完成条件**：保留一轮实际定时运行记录、一轮失败回退记录和一次 NAS 重启后执行记录，均能追溯到两个 Git 提交及运行镜像。首次上线前保留原部署方式作为恢复入口。

## 6. 2026-12-01 环境复核与改造部署计划

### 6.1 首次接管的生产基线

证据来自工作区本机归档 `.local/nas-20261201-merge.lJigjh/`。其中 `bundle/rollout.sh` 记录操作及断言，`rollout.log` 末尾记录验收通过，`running-revisions` 记录两个运行版本。12 月 1 日 09:39（北京时间）已通过已核验指纹的 SSH 连接 greennas。下表的运行版本、端口、项目目录和双标签已与实机核对，备份和构建过程取自上线归档。

| 项目 | 最近一次上线记录 | 对改造的影响 |
| --- | --- | --- |
| 应用基线 | 本地标签 `20261201-6dd027c-379e44f`，后端 `6dd027c40c75aed7638f810ddc4a2505cd67cf0a`，前端 `379e44fbaa7afb3d13e93091049386064fcd72cc` | 这是 NAS 本地构建的镜像。即使首个 GHCR 发布使用相同源码，也要按新镜像组合验收，并留存原镜像 ID。 |
| 目录和入口 | 上线脚本在 `/volume1/Projects/GAK-App` 使用 `.env`、`docker-compose.yml`。Web 为 `18088`，应用为 `127.0.0.1:18081`，数据库为 `127.0.0.1:25432` | 用实机 Compose labels 确认项目名、工作目录和配置文件，核对实际挂载。NAS 探活走回环地址，并为 curl 设置 `--noproxy '*'`。 |
| 版本和数据库 | 发布脚本分别校验并写入 `IMAGE_TAG`、`WEB_IMAGE_TAG`，要求 `SPRING_SQL_INIT_MODE=never`。PostgreSQL 16 Alpine 在应用替换前后保持同一容器及启动时间 | 取线上 Compose 做定向修改；保留两套标签、SQL 模式及 AES 密钥。任何依赖新表、新列或初始化数据的升级，先交付和演练显式 SQL。 |
| 旧版恢复材料 | 包位于部署目录下的 `releases/<tag>`，本次备份位于 `backup/20261201-6dd027c-379e44f/`，含旧环境文件和经 `pg_restore -l` 检查的逻辑备份 | 这份备份对应 12 月 1 日切换之前。首次接管另取当时一致的数据库及附件备份，实际恢复到隔离环境并抽查附件关联。 |
| 构建与测试 | 旧包在 NAS 以已有本地镜像为基础覆盖 JAR、dist 和 nginx.conf。仓库的两个 Dockerfile.prebuilt 使用独立基础镜像。归档中后端首次因数据库连接失败，带临时库重跑记录为 BUILD SUCCESS | CI 将数据库服务提前到 Maven 阶段，再独立测试最终镜像。生产基础镜像切换纳入首发验证。实施前两个本地 main 均无发布工作流。 |

**实机核验结果（北京时间 09:39）**

| 核验项 | 实测结果 | 部署决定 |
| --- | --- | --- |
| 平台与容量 | x86_64，两个运行镜像均为 linux/amd64，revision 均与上表一致。Docker Engine 29.6.2，Compose v5.1.3。Docker 数据目录与部署目录同在 /volume1，当时可用 4.4 T | 首版 CI 构建 `linux/amd64`。切换当天再核对可用空间，保留上一版镜像。 |
| Compose 接管范围 | 项目名 `gak-app`，工作目录和配置文件分别为 `/volume1/Projects/GAK-App` 和该目录内的 `docker-compose.yml`。应用和 PostgreSQL 分别绑定该目录内的 `data/app` 和 `data/postgres`。运行服务为 gak-app、gak-web、postgres，数据库 healthy | 固定 `-p gak-app` 及原路径，只重建有变化的应用服务。保留实机 Web 标签的回退顺序。 |
| 现网探活 | 从 NAS 回环地址验证：首页含 `id="app"`，经 18088 代理和直连 18081 的公钥接口均返回成功码及非空公钥，匿名访问 profile 返回 HTTP 401 和业务码 401 | 这组断言可作为首次接管的切换前后对照。 |
| 定时账户 | `millerchu` 可直接运行 Docker。清空继承环境、仅保留 HOME、USER 和 PATH=/usr/bin:/bin 后仍可用 Compose 列出三个运行服务。bash、curl、jq、flock、crontab 均可用。系统时区 +0800，cron 为 active、enabled；该账户 crontab 中匹配更新脚本的任务为 0 条 | 优先由该账户以绝对路径运行每日 03:30 任务。接管前检查 UGOS 或系统级任务是否重复；登记后用真实调度验证凭据读取和重启持久性。 |
| 出站及授权 | NAS 请求 GitHub API 根地址得到 200，GHCR v2 入口得到 401 鉴权响应。匿名查询后端 latest Release 得到 404，查询应用镜像 latest 得到 401 | 两个入口可达。待候选发布后，用定时账户的正式凭据从指定 tag 下载清单、核验资产，并由 Docker 按清单拉取两个摘要。首次拉取和回退演练通过后再启用定时。 |

### 6.2 实施顺序与放行条件

1. **取得生产配置快照。** 在 NAS 上按第 2 节记录运行镜像 ID、revision 标签、项目名和数据挂载。比对线上与仓库 Compose，只保存脱敏差异。记录 `docker port gak-web 80`、`docker port gak-app 8080`、Docker 数据目录及其可用空间。在实际定时账户下检查 `bash`、`curl`、`jq`、`flock`，用只读凭据下载候选 Release 资产，并在候选可用后通过 Docker 守护进程拉取两个指定摘要。任一步失败先保留现有上传发布方式，待缺项解决后再接管。
2. **在后端仓库建立发布工作流。** 新建第 1 节的 `nas-release.yml`，先用手动触发验证两个仓库的读取和测试。为 Maven job 配置 `postgres:16-alpine` service，等待 `pg_isready` 成功，把临时库地址、用户名、密码通过 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` 注入测试，允许初始化空库。保留 Surefire 的执行及跳过数；涉及有条件启用的数据库测试时按对应测试要求配置独立测试库。两端镜像均写入 `org.opencontainers.image.revision`，对照清单校验。CI 组合探活使用独立 runner 和临时目录，避免 Compose 中固定的容器名及相对数据路径与生产冲突。
3. **验证兼容配置与持久化。** 对第 4 节表达式运行三组 `docker compose config --images`：仅有 IMAGE_TAG 时两端同版，两种标签不同时各取其值，同时指定两个摘要时各取指定摘要。更新器把成功组合的两个完整引用原子写入部署目录的独立镜像环境文件；统一运维入口显式依次加载生产 `.env` 和镜像文件。接管后修改 `up.sh` 以及仍可启动生产服务的旧部署入口，让其读取同一组合或在自动接管期间退出。用全新 shell 重新解析配置并与运行镜像比对，防止维护或重启时切回旧标签。
4. **演练锁、异常恢复和首次切换。** 新脚本与人工发布串行。12 月 1 日的脚本以 `mkdir .gak-release-lock` 加锁，与 flock 的锁机制不同；启用前停用该旧脚本，或让两个入口使用同一机制。先在隔离环境演练第 5 节全部场景。生产首次开启维护窗口，完成备份、恢复抽查，再对本地基线登记镜像 ID，以人工接管方式应用指定首版。若探活失败，用保存的本地镜像引用和原配置恢复服务；涉及数据变更时遵循该版本的人工恢复方案。
5. **按现有线上标准验收后启用每日任务。** 除第 5 节断言外，执行 `docker exec gak-web nginx -t`，确认 `/health` 返回当前 SPA 首页、该首页引用的 JS/CSS 可读取、缺失的 `/assets/__deployment_check_missing__.js` 返回 404，匿名访问 `/api/auth/profile` 返回 HTTP 401 和业务码 `"401"`。记录切换前后 PostgreSQL 容器 ID、StartedAt 和 healthy 状态。再次执行 apply 应无重建；随后在定时账户运行 check，确认日志可追溯后登记 03:30 任务。将首次定时执行、失败回退和重启验证结果补入部署手册，作为移交记录。

## 7. 2026-12-01 执行记录

| 项目 | 结果 |
| --- | --- |
| 发布与更新入口 | 已实现后端仓库的 NAS release 工作流、按摘要选镜像的 Compose 配置、NAS 更新及探活脚本。接管后 up.sh 读取持久化镜像引用，旧版部署入口与更新器互斥。配置、首次接管和恢复操作见部署手册第十三节。 |
| 本地发布前验证 | 对后端 `6dd027c`、前端 `467b07f` 的独立源码副本执行 CI 对应命令。Java 21 加临时 PostgreSQL 的 Maven verify 成功，525 项中 472 项执行、53 项跳过。前端 179 项 Node 测试通过，Vitest 617 项通过、1 项跳过，Vite 构建成功。 |
| NAS 隔离演练 | 使用独立项目名、临时卷、回环随机端口、独立数据库和密钥，在真实 Docker/Compose 上验证首次接管、重复 apply、仅前端或仅后端更新、Nginx 转发、探活失败回退、阻止重试、人工放行、手工回退、pending 恢复、非法镜像清单和不兼容前版。测试使用本地试验镜像和模拟 Release 数据，生产容器未参与切换。 |
| 恢复检查 | 在无网络的临时 PostgreSQL 16 容器内实际恢复早先归档的 `backup/20261201-6dd027c-379e44f/postgres.dump`，得到 62 张 public 表，业务表可查询。当前应用文件单独打包并逐项比对通过。正式切换前仍需对同一维护窗口的数据和附件取一致备份。 |
| 首次上线待办 | 授权将工作流发布到后端 main，完成首轮真实 Actions、Release 资产读取及 GHCR 摘要拉取；复核候选和备份后人工 adopt。通过真实定时和 NAS 重启验证后记录上线完成。 |
