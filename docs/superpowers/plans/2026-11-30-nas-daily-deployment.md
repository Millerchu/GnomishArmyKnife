# GAK 绿联 NAS 每日自动部署实施方案

**目标**：GitHub Actions 测试并构建两个 main 的指定提交；UGOS 上的 Docker Compose 每天在北京时间 03:30 检查已发布版本，有变化才更新对应应用。电脑可以关机，NAS 只需出站访问 GitHub 和 GHCR。

**状态**：待实施。下文的时间、文件名和保留策略是建议值。首次切换前由维护者在实机记录部署目录、架构和当前版本。

## 1. 交付范围

| 位置 | 实施时的改动 |
| --- | --- |
| 后端 `.github/workflows/nas-release.yml`（新增） | 定时解析两个仓库的 main，锁定 SHA，运行测试、构建镜像、验证组合并发布清单 |
| 后端 `deploy/nas/docker-compose.yml` | 允许用 `GAK_APP_IMAGE`、`GAK_WEB_IMAGE` 指定完整镜像引用；保留旧脚本的 `IMAGE_TAG` 默认行为 |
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
- [ ] 默认以最近一次已发布清单为比较基准。两个 SHA 均相同时跳过。后端变化时在 JDK 21 执行 `bash mvnw -B -pl gak-start -am verify`，用 `deploy/nas/Dockerfile.prebuilt` 和生成的 JAR 构建镜像。前端变化时在 Node 22.12+ 执行 `npm ci`、`npm test`、`npm run build`，用 `Dockerfile.prebuilt` 和 dist 构建。两个 build context 分别指向各自仓库根目录；使用 buildx 指定预检确认的平台并推送。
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
image: "${GAK_WEB_IMAGE:-gak-web:${IMAGE_TAG:-1.0.0}}"
```

1. **加锁并读取状态。** 在独立的持久目录保存 `current.json`、`previous.json`、`pending.json` 和按日期轮转的日志。用 flock 防止定时和手工更新并发。启动时优先处理 pending，比较运行镜像 ID 与记录的两组 ID，完成探活或恢复后再处理新版本。
2. **检查候选。** 从固定的后端仓库 Releases API 下载资产，用 jq 校验 schema、release 与 tag 相等、两项提交 SHA 格式、镜像白名单和完整 digest。将清单按数据解析，禁用 shell source/eval。当前镜像与目标一致时跳过；实际镜像与 current 记录不符时报告人工改动。若当前版本不在 autoFrom 则记录原因并提示人工处理。`check` 在此返回。
3. **先下载，再切换。** 保持原项目上下文，导出经验证的两个镜像引用。执行 `docker compose pull gak-app gak-web`，拉取失败保留运行中的容器。确认本地可用的上一组镜像后，原子写入 pending，包含上次成功版本和候选。每一步记录版本、时间和退出状态。
4. **重建有变化的服务。** 后端变化时先执行 `docker compose up -d --no-deps gak-app`，从后端本机映射端口等待 API 就绪，再处理前端。前端变化时执行 `docker compose up -d --no-deps gak-web`。仅后端变化时执行 `docker compose exec -T gak-web nginx -s reload`，让现有 Nginx 重新解析后端容器地址。PostgreSQL 和可选 Redis 保持原实例。
5. **验证并落盘。** 通过前端入口执行第 5 节检查。通过后使用临时文件加同盘 rename 更新 previous、current，最后移除 pending；中途重启可据 pending 重放。失败时保存容器日志与候选版本，只对确认向后兼容的版本按上一组引用重建并重新探活。回退失败保留 pending、停用后续自动切换并告警。记录失败版本，同一候选须人工解除或被新候选替换后再尝试。

## 5. 健康检查、回退与启用定时

默认 Web 端口为 18080，实际取生产配置。下面两个断言覆盖首页和经 Nginx 转发的真实公开 API。脚本启用 pipefail，单次请求最多 5 秒，总等待上限建议 120 秒。CI 和 NAS 运行同一组断言。

```bash
set -o pipefail
base="http://127.0.0.1:${WEB_PORT:-18080}"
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
