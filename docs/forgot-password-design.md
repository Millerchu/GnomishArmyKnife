# 忘记密码与可扩展安全找回渠道设计方案（首期：个人邮箱 SMTP + 站内重置申请兜底）

- **文档状态**：前后端实现及 NAS 配置已加入工作区，真实邮箱和 NAS 联调待执行。部署参见 [NAS 配置说明](../deploy/nas/README.md#安全邮箱与密码找回)。
- **编制日期**：2026-12-21
- **涉及仓库**：后端 `repos/backend`（主模块 `gak-user`，协作契约 `gak-framework` / `gak-message` / `gak-start`）、前端 `repos/frontend`（`Login.vue`、个人资料弹窗、`src/api/auth.js`）

---

## 一、设计目标与已确认决策

针对 GAK（侏儒军刀）部署在绿联家庭/小团队 NAS（无企业营业执照、无固定公网 IPv4、无 ICP 备案域名）的实际运行环境，构建一套**零外部固定成本、免公网回调、安全防刷且未来可平滑接入短信/微信**的「忘记密码」体系。

### 已冻结核心产品与架构决策

1. **架构方向**：「可扩展多渠道验证底座（`VerificationChannelSender` SPI）+ 首期落地 **个人邮箱 SMTP 通道**」。
   - 系统仅需在 NAS `.env` 配置 1 个发件邮箱（推荐 QQ 邮箱或 163 邮箱 + 16 位 SMTP 授权码），通过 `SSL 465` 出站发送 6 位数字验证码；
   - 绑定 `@qq.com` 的用户配合微信官方内置「QQ 邮箱提醒」功能，无需安装额外 App 即可在普通微信聊天列表秒级弹窗查看验证码，且长期有效不休眠。
2. **未绑定邮箱兜底策略**：
   - 当目标账号尚未完成邮箱验证绑定（或系统未启用 SMTP、或用户原邮箱停用主动切换求助）时，支持在登录页通过图形验证码校验后**向管理员发送站内密码重置申请消息**；
   - 复用现有 `gak-framework` 的 `MessagePublisher`（由 `gak-message` 实现持久化与 SSE 实时推送），向启用态管理员投递 `SECURITY` 分类、`IMPORTANT` 优先级通知，管理员在后台执行现有「重置密码（勾选下次登录强制改密）」完成闭环。
3. **`admin` 管理员账号策略**：
   - **允许默认 `admin` 及所有 `ADMIN` 角色账号通过已验证的绑定邮箱自助找回密码**；
   - 若系统中唯一启用态管理员未绑定验证邮箱且遗忘密码，站内申请无其他管理员可接收，系统明确提示通过 NAS 运维应急方式恢复。
4. **关联加密数据安全性确认**：
   - 经核对 `gak-password-memo` 模块的 `PasswordMemoCryptoService`，密码备忘录密文由服务端环境变量 `GAK_PASSWORD_MEMO_AES_KEY`（AES-GCM + `ownerUserId:memoId` AAD）加密，**不依赖用户登录密码派生密钥**；因此重置登录密码不会破坏用户历史密码备忘录数据。
5. **主界面「快速新增（Quick Create）」同步评估**：
   - 忘记密码与个人安全渠道绑定属于认证及账户安全设置，不涉及工作台业务记录快捷创建；前端 `src/constants/quickCreateRegistry.js` 与 `src/components/QuickCreateDialog.vue` **不适用，无需新增快捷入口**。

---

## 二、模块边界与后端类设计

### 1. 模块归属与依赖关系

全部找回与渠道绑定逻辑收敛在 `gak-modules/gak-user`，不新增 Maven 子模块，避免跨模块循环依赖：

- `gak-user` 已依赖 `gak-framework`，可直接注入 `MessagePublisher`、`AttemptLimiter`、`PublicEndpoint`、`BusinessException`（`gak-message` 在运行时提供 `MessagePublisher` Bean，`gak-user` 无需在编译期依赖 `gak-message`）。
- `gak-user/pom.xml` 新增官方邮件依赖（版本由根 `pom.xml` 中 `spring-boot-dependencies:3.4.1` 统一托管）：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

### 2. 类清单（严格遵守禁止业务内部类规范）

遵循后端 `AGENTS.md` 规范，所有枚举、实体、DTO、VO、命令对象均创建独立 Java 类，不使用内部类：

| 分层 / 包路径 | 类名 | 类型 | 职责说明 |
| :--- | :--- | :--- | :--- |
| `com.gak.user.enums` | `RecoveryChannelType` | `enum` | 找回渠道枚举：首期 `EMAIL`，预留 `SMS`、`WECHAT_WXPUSHER`、`WECHAT_MP` |
| `com.gak.user.enums` | `PasswordChallengeScene` | `enum` | 挑战场景：`BIND_VERIFY`（渠道绑定核验）、`PASSWORD_RESET`（自助重置）、`ADMIN_ASSIST`（向管理员申请重置） |
| `com.gak.user.enums` | `PasswordChallengeStatus` | `enum` | 挑战状态：`PENDING`、`USED`、`EXHAUSTED`、`NOTIFIED`、`SEND_FAILED` |
| `com.gak.user.enums` | `PasswordResetNextStep` | `enum` | 发起找回后的前端下一步引导：`VERIFY_CODE`（输入验证码改密）、`ADMIN_ASSIST_AVAILABLE`（未绑邮箱可转站内申请）、`ADMIN_NOTIFIED`（已通知管理员） |
| `com.gak.user.domain.user` | `UserRecoveryBinding` | `class` | 映射 `gak_user_recovery_binding` 表 |
| `com.gak.user.domain.user` | `PasswordResetChallenge` | `class` | 映射 `gak_password_reset_challenge` 表 |
| `com.gak.user.mapper.user` | `UserRecoveryBindingMapper` | `interface` | 渠道绑定持久化 Mapper |
| `com.gak.user.mapper.user` | `PasswordResetChallengeMapper` | `interface` | 挑战记录与发送频控统计 Mapper |
| `com.gak.user.channel` | `VerificationChannelSender` | `interface` | 外部验证码发送通道 SPI 接口 |
| `com.gak.user.channel` | `SendVerificationCodeCommand` | `record` | SPI 发送指令（目标标识、用户名、6 位验证码、场景、有效分钟数） |
| `com.gak.user.channel` | `EmailSmtpVerificationSender` | `class` | 首期落地实现：基于 `JavaMailSender` 的个人邮箱 SMTP 发送器 |
| `com.gak.user.config` | `AuthRecoveryProperties` | `class` | `@ConfigurationProperties(prefix = "gak.auth.recovery")` 频控、有效期与邮件开关配置类 |
| `com.gak.user.support` | `ClientIpResolver` | `class` | 受信任内网反代（`gak-web` → `gak-app`）真实客户端 IP 提取工具 |
| `com.gak.user.dto.user` | `SendRecoveryBindingCodeRequest` | `class` | 登录态发送渠道绑定验证码请求 DTO |
| `com.gak.user.dto.user` | `VerifyRecoveryBindingRequest` | `class` | 登录态核验绑定验证码请求 DTO |
| `com.gak.user.dto.user` | `SendPasswordResetCodeRequest` | `class` | 匿名发起密码重置验证码请求 DTO |
| `com.gak.user.dto.user` | `ConfirmPasswordResetRequest` | `class` | 匿名校验动态码并提交 RSA 加密新密码请求 DTO |
| `com.gak.user.dto.user` | `AdminAssistPasswordResetRequest` | `class` | 匿名向管理员发送站内重置申请请求 DTO |
| `com.gak.user.vo.user` | `RecoveryBindingItemVO` | `class` | 单个渠道绑定状态与脱敏展示 VO |
| `com.gak.user.vo.user` | `PasswordResetCapabilitiesVO` | `class` | 登录页查询系统当前已启用的找回渠道与管理员协助能力 VO |
| `com.gak.user.vo.user` | `PasswordResetSendResultVO` | `class` | 发起找回响应 VO（`nextStep`、脱敏目标、冷却秒数、提示文案） |
| `com.gak.user.service.user` | `PasswordRecoveryService` | `class` | 渠道绑定核验、找回挑战状态机、频控熔断、站内申请与会话清理编排 |
| `com.gak.user.controller.user` | `PasswordRecoveryController` | `class` | `/auth/recovery-bindings/*` 与 `/auth/password-reset/*` 接口入口 |

### 3. 多渠道 SPI 接口定义

```java
package com.gak.user.channel;

import com.gak.user.enums.RecoveryChannelType;

/**
 * 身份核验动态码外发通道 SPI。
 * 新增短信或微信通道时，仅需实现本接口并注册为 Spring Bean，挑战状态机与数据库无需改动。
 */
public interface VerificationChannelSender {

    /**
     * 当前实现负责的渠道类型。
     */
    RecoveryChannelType channelType();

    /**
     * 当前环境是否已完成配置并启用该通道。
     */
    boolean isEnabled();

    /**
     * 执行验证码外发；发送失败抛出 BusinessException("RECOVERY_CHANNEL_SEND_FAILED", ...)。
     */
    void sendVerificationCode(SendVerificationCodeCommand command);
}
```

---

## 三、核心业务流程设计

### 1. 全链路时序图

```mermaid
sequenceDiagram
    autonumber
    actor U as 用户 (含普通用户与 admin)
    participant FE as 前端 (Login.vue / 个人中心)
    participant BE as 后端 (PasswordRecoveryService)
    participant DB as PostgreSQL
    participant SMTP as 个人邮箱 SMTP (465 SSL)
    participant MSG as MessagePublisher (gak-message)
    actor ADM as 在线管理员

    Note over U,SMTP: 阶段一：已登录态绑定并验证安全邮箱
    U->>FE: 个人中心输入邮箱，点击「获取绑定验证码」
    FE->>BE: POST /auth/recovery-bindings/send-code (Bearer Token)
    BE->>DB: 校验该邮箱未被其他账号 verified=true 占用 + 校验60s冷却与日限额
    BE->>DB: 写入 gak_password_reset_challenge (scene=BIND_VERIFY, 存SHA-256摘要)
    BE->>SMTP: 发送 6 位绑定验证码邮件
    U->>FE: 输入收到的 6 位验证码并提交
    FE->>BE: POST /auth/recovery-bindings/verify
    BE->>DB: 校验摘要通过，UPSERT gak_user_recovery_binding (verified=true) 并同步 gak_user.email

    Note over U,ADM: 阶段二：未登录态忘记密码（分支 A：已验证邮箱自助找回）
    U->>FE: 登录页点击「忘记密码」，输入 username + 4位图形验证码
    FE->>BE: POST /auth/password-reset/send-code (@PublicEndpoint)
    BE->>BE: 解析真实IP限流 + 校验并销毁一次性图形验证码
    BE->>DB: 查询有效用户及 verified=true 的 EMAIL 绑定
    alt 用户有效 + 已绑定验证邮箱 + SMTP已启用
        BE->>DB: 校验冷却期(60s)/单号日限额(5)/全站日熔断(30)，写入 challenge (TTL=5min)
        BE->>SMTP: 发送重置验证码邮件（标题前置6位验证码，触发微信QQ邮箱提醒弹窗）
        BE-->>FE: nextStep=VERIFY_CODE, maskedTarget="z***@qq.com"
        U->>FE: 输入 6 位邮件验证码 + 新密码（RSA-2048 公钥加密）
        FE->>BE: POST /auth/password-reset/confirm (@PublicEndpoint)
        BE->>DB: FOR UPDATE 锁定最新 PENDING challenge，核验失败次数(<5)与摘要
        BE->>DB: 更新 gak_user.password_hash, force_change_password=false, challenge=USED
        BE->>MSG: 向该用户记录一条 SECURITY 站内改密审计消息
        BE->>BE: afterCommit 调用 tokenService.revokeByUserId 吊销该用户所有旧 Token
        BE-->>FE: 重置成功，切回登录卡片并回填用户名
    else 用户有效 但 未绑定验证邮箱（或系统未启用 SMTP）
        BE-->>FE: nextStep=ADMIN_ASSIST_AVAILABLE（引导一键向管理员发送站内申请，避免盲等邮件）
    end

    Note over U,ADM: 阶段三：未绑定邮箱 / 邮箱停用（分支 B：向管理员发送站内重置申请）
    U->>FE: 填写选填备注说明（如联系方式）+ 图形验证码，提交管理员重置申请
    FE->>BE: POST /auth/password-reset/admin-assist (@PublicEndpoint)
    BE->>BE: 校验真实IP限流 + 校验并销毁一次性图形验证码
    BE->>DB: 校验同一用户 30 分钟冷却窗口，查询可用接收管理员 (role_code=ADMIN, enabled=true, id!=applicantId)
    BE->>DB: 写入 challenge (scene=ADMIN_ASSIST, status=NOTIFIED)
    BE->>MSG: publish(SECURITY, IMPORTANT, "用户密码重置申请")
    MSG-->>ADM: SSE 实时推送未读安全消息提醒
    BE-->>FE: nextStep=ADMIN_NOTIFIED ("已向系统管理员发送站内重置申请")
    ADM->>BE: 在 /system/users 点击现有「重置密码」(勾选 forceChange=true) 并线下告知临时密码
```

### 2. 关键业务与边界规则

1. **个人资料修改邮箱与找回核验的一致性约束**：
   - 现有 `PUT /auth/profile`（`SystemUserService.updateMyProfile`）允许用户编辑 `email`。
   - 为杜绝“先验证 A 邮箱，再通过 `PUT /auth/profile` 直接改成未验证的 B 邮箱即可拿 B 邮箱找回”的越权漏洞：**找回密码只读取 `gak_user_recovery_binding` 中 `verified = TRUE` 的记录**；若用户在 `PUT /auth/profile` 中将 `gak_user.email` 修改为与已绑定邮箱不同的值（或清空），同步将该用户 `EMAIL` 绑定记录的 `verified` 置为 `FALSE`，前端在个人中心清晰展示 `已验证` / `未验证（验证后可用于找回密码）` 状态徽标。
2. **`admin` 账号自助找回与单管理员死锁兜底**：
   - **已绑定验证邮箱的 `admin`**：与普通用户完全一致，直接通过邮箱收 6 位验证码自助重置密码，不受角色拦截。
   - **未绑定验证邮箱的 `admin` 发起站内重置申请时**：
     - 查询接收人条件为 `role_code = 'ADMIN' AND status = 'ENABLED' AND enabled = TRUE AND id <> applicantUserId`。
     - 若存在**其他**启用态管理员，站内申请正常发给其他管理员处理；
     - 若当前 `admin` 是全系统**唯一**启用态管理员（排除自身后接收人列表为空），不调用 `MessagePublisher`（避免触发空收件人异常或发进自己无法登录的收件箱），记录服务端 `WARN` 日志，并返回业务码 `ADMIN_SELF_ASSIST_UNAVAILABLE`：“当前管理员账号尚未绑定已验证邮箱，且系统中无其他管理员可处理申请，请通过 NAS 服务器运维方式重置密码并在登录后绑定安全邮箱”。
3. **与 `gak-message` 幂等键契约的精确对齐**：
   - `MessageService.publish` 对相同 `(source, idempotencyKey)` 但不同正文摘要会抛出 `409 CONFLICT`。
   - 因此每次通过 30 分钟冷却检查的新站内申请，先生成独立的 `challengeId`（雪花 ID），再以 `source = "AUTH_PASSWORD_RESET"`、`idempotencyKey = "ADMIN_ASSIST:" + challengeId` 调用 `MessagePublisher`。这样既保证单次事务重试幂等，又不会在不同时间的合法二次申请间产生 `409` 冲突。
4. **防伪造账号刷爆管理员收件箱与防枚举权衡**：
   - 在 `POST /auth/password-reset/admin-assist` 中，若提交的 `username` 不存在或账号已禁用（`enabled = false` / `status = 'DISABLED'`），**绝不写入挑战表、绝不向管理员发送站内消息**，统一执行固定耗时的混淆校验后返回 `nextStep = ADMIN_NOTIFIED` 的相同成功外观文案（或局域网受控提示），既不给攻击者枚举有效用户名的神谕，也保护管理员收件箱不被随机字典垃圾消息淹没。

---

## 四、数据库表结构与迁移设计

遵循仓库 SQL 规范：表名与字段名统一小写下划线；全新库写入 `gak-start/src/main/resources/schema.sql`（幂等可重复执行），已有库同步提供 `docs/sql/YYYYMMDD-password-reset-recovery.sql` 与对应 `*-privileges.sql`。

### 1. 用户安全找回渠道绑定表 `gak_user_recovery_binding`

```sql
CREATE TABLE IF NOT EXISTS gak_user_recovery_binding (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES gak_user (id) ON DELETE CASCADE,
    channel_type VARCHAR(32) NOT NULL,
    target_identifier VARCHAR(128) NOT NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- 同一用户每种渠道维护一条当前绑定记录
CREATE UNIQUE INDEX IF NOT EXISTS uk_gak_recovery_binding_user_channel
    ON gak_user_recovery_binding (user_id, channel_type);

-- 同一渠道下，已验证的目标标识（如小写归一化后的邮箱、手机号）全局唯一，防止同号多绑歧义，同时兼容历史未验证数据
CREATE UNIQUE INDEX IF NOT EXISTS uk_gak_recovery_binding_verified_target
    ON gak_user_recovery_binding (channel_type, LOWER(target_identifier))
    WHERE verified = TRUE;
```

**字段约束说明**：
- `target_identifier`：当 `channel_type = 'EMAIL'` 时，写入前统一 `trim().toLowerCase(Locale.ROOT)` 归一化。
- `ON DELETE CASCADE`：管理员在用户管理删除账号时自动清理绑定记录，不留孤儿数据。

### 2. 密码找回与验证码挑战表 `gak_password_reset_challenge`

```sql
CREATE TABLE IF NOT EXISTS gak_password_reset_challenge (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES gak_user (id) ON DELETE CASCADE,
    scene VARCHAR(32) NOT NULL,
    channel_type VARCHAR(32),
    target_identifier VARCHAR(128),
    code_hash VARCHAR(128),
    verify_fail_count INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    request_ip VARCHAR(64),
    contact_note VARCHAR(120),
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CHECK ((scene = 'ADMIN_ASSIST') = (channel_type IS NULL))
);

-- 支撑按用户+场景查询最新挑战及统计单账号冷却期/当日发信次数
CREATE INDEX IF NOT EXISTS idx_gak_pwd_challenge_user_scene_created
    ON gak_password_reset_challenge (user_id, scene, created_at DESC);

-- 支撑按真实客户端 IP 统计小时/日请求频次
CREATE INDEX IF NOT EXISTS idx_gak_pwd_challenge_ip_created
    ON gak_password_reset_challenge (request_ip, created_at DESC);

-- 支撑统计全站当日外发邮件/短信总量，触发全局日熔断保护
CREATE INDEX IF NOT EXISTS idx_gak_pwd_challenge_channel_created
    ON gak_password_reset_challenge (channel_type, created_at DESC);
```

**安全存储说明**：
- `code_hash`：当 `scene` 为 `BIND_VERIFY` 或 `PASSWORD_RESET` 时，存储 `SHA-256(id + ":" + plainSixDigitCode)` 的十六进制摘要，**数据库与日志中均不落盘明文验证码**；当 `scene = 'ADMIN_ASSIST'` 时可为 `NULL`。
- 历史清理策略：挑战记录体量极小，可在发码事务内顺带按概率或每日首次调用清理 `created_at < now() - 30 days` 的过期记录，无需引入重型定时任务框架。

---

## 五、HTTP 接口契约设计

所有接口遵循现有 `ApiResponse<T>` 契约（成功 `code = "0"`，`Long` ID 全局序列化为字符串；外部浏览器带 `/api` 前缀，由 Vite / Nginx 代理剥离后进入 `/auth/*`）。

### 1. 公开找回接口（`@PublicEndpoint`，无需 Bearer Token）

#### （1）查询系统找回能力 `GET /auth/password-reset/capabilities`
供登录页初始化时了解当前环境开启了哪些自助渠道及是否支持站内管理员协助：

```json
{
  "code": "0",
  "message": "success",
  "data": {
    "enabledChannels": ["EMAIL"],
    "adminAssistEnabled": true,
    "codeLength": 6,
    "resendCooldownSeconds": 60
  }
}
```
> 若 NAS 未配置 `GAK_MAIL_ENABLED=true`，则 `enabledChannels` 返回 `[]`，登录页点击「忘记密码」时直接展示「向管理员发送站内重置申请」表单，无需用户白点一次发邮件。

#### （2）发起找回并发送验证码 `POST /auth/password-reset/send-code`
- **入参（`SendPasswordResetCodeRequest`）**：
  - `username`：`@NotBlank @Size(max = 64)`，目标登录用户名（支持 `admin`）
  - `channelType`：可选，默认 `"EMAIL"`
  - `captcha`：`@NotBlank @Size(min = 4, max = 8)`，一次性图形验证码（调用现有 `GET /auth/captcha` 获取）
- **出参（`PasswordResetSendResultVO`）**：
  - 已绑定验证邮箱且发送成功：
    ```json
    {
      "code": "0",
      "message": "success",
      "data": {
        "nextStep": "VERIFY_CODE",
        "channelType": "EMAIL",
        "maskedTarget": "m***r@qq.com",
        "cooldownSeconds": 60,
        "expiresInSeconds": 300,
        "tip": "验证码已发送至绑定邮箱（若使用 QQ 邮箱可在微信「QQ邮箱提醒」直接查看）"
      }
    }
    ```
  - 账号存在且启用，但尚未绑定验证邮箱（或当前无已启用外部通道）：
    ```json
    {
      "code": "0",
      "message": "success",
      "data": {
        "nextStep": "ADMIN_ASSIST_AVAILABLE",
        "channelType": null,
        "maskedTarget": null,
        "cooldownSeconds": 0,
        "expiresInSeconds": 0,
        "tip": "该账号尚未绑定已验证的安全邮箱，可向系统管理员发送站内重置申请"
      }
    }
    ```
  > 注：图形验证码为一次性消耗，若前端从 `ADMIN_ASSIST_AVAILABLE` 继续提交站内申请，前端自动刷新一张新图形验证码供确认提交，或在同一会话内签发短期一次性 `assistTicket`（推荐前端自动调一次 `refreshCaptcha()`，与现有登录失败自动刷码逻辑完全复用，后端零额外 Session 状态）。

#### （3）校验验证码并重置密码 `POST /auth/password-reset/confirm`
- **入参（`ConfirmPasswordResetRequest`）**：
  - `username`：`@NotBlank @Size(max = 64)`
  - `channelType`：可选，默认 `"EMAIL"`
  - `verificationCode`：`@NotBlank @Pattern(regexp = "^\\d{6}$", message = "验证码必须为 6 位数字")`
  - `encryptedNewPassword`：`@NotBlank @Size(max = 512)`（使用 `GET /auth/password-public-key` RSA-2048 公钥加密后的新密码，解密后校验长度 `>= 6`）
- **成功响应**：`{"code":"0","message":"success","data":null}`

#### （4）向管理员发送站内重置申请 `POST /auth/password-reset/admin-assist`
- **入参（`AdminAssistPasswordResetRequest`）**：
  - `username`：`@NotBlank @Size(max = 64)`
  - `captcha`：`@NotBlank @Size(min = 4, max = 8)`
  - `contactNote`：`@Size(max = 120)`，可选备注（例如：“我是小李，邮箱还没绑，重置后麻烦微信发我一下”）
- **站内消息投递内容规范**：
  - `source`：`"AUTH_PASSWORD_RESET"`
  - `idempotencyKey`：`"ADMIN_ASSIST:" + challengeId`
  - `senderId`：`applicantUser.getId()`
  - `audience`：`MessageAudience.USERS`（收件人为所有启用态 `ADMIN` 用户，排除申请人自身）
  - `category`：`MessageCategory.SECURITY`
  - `priority`：`MessagePriority.IMPORTANT`
  - `target`：`MessageTarget.HOME`
  - `title`：`"密码重置申请：" + applicantUser.getDisplayName() + " (@" + applicantUser.getUsername() + ")"`
  - `body`：包含申请账号、显示名、申请时间、请求来源 IP、用户填写的 `contactNote`（去控制字符纯文本），以及操作指引：“请核实本人身份后，前往【用户管理】为该账号执行【重置密码】并勾选【下次登录强制修改密码】。”
- **成功响应**：
  ```json
  {
    "code": "0",
    "message": "success",
    "data": {
      "nextStep": "ADMIN_NOTIFIED",
      "tip": "已向系统管理员发送站内密码重置申请，请联系管理员获取临时密码后登录修改"
    }
  }
  ```

### 2. 登录态渠道绑定接口（需有效 Bearer Token，普通用户与管理员均可用）

| 方法与路径 | 入参 DTO / 说明 | 出参 / 行为 |
| :--- | :--- | :--- |
| `GET /auth/recovery-bindings` | 无 | 返回 `List<RecoveryBindingItemVO>`：各渠道 `channelType`、`channelEnabled`、`bound`、`verified`、`maskedTarget`、`verifiedAt` |
| `POST /auth/recovery-bindings/send-code` | `channelType`（默认 `EMAIL`）、`targetIdentifier`（`@Email @NotBlank @Size(max = 100)`） | 校验邮箱未被其他用户验证占用 → 校验 60s 冷却 → 向该目标邮箱发 6 位绑定验证码 |
| `POST /auth/recovery-bindings/verify` | `channelType`、`targetIdentifier`、`verificationCode`（6 位数字） | 校验通过后写入 `gak_user_recovery_binding (verified = true)`，并同步更新当前用户 `gak_user.email` |

### 3. 核心业务错误码约定

| HTTP 状态码 | 业务 `code` | `message` 示例 | 触发场景 |
| :---: | :--- | :--- | :--- |
| `400` | `CAPTCHA_INVALID` | 验证码错误或已过期 | 图形验证码不匹配或超过 180 秒 |
| `400` | `RECOVERY_CHANNEL_DISABLED` | 当前未启用该找回方式，请向管理员申请重置 | 已登录用户请求使用尚未启用的渠道绑定或核验 |
| `400` | `RECOVERY_TARGET_ALREADY_BOUND` | 该邮箱已被其他账号绑定验证 | 个人中心绑定已被他人 `verified=true` 占用的邮箱 |
| `400` | `RECOVERY_COOLDOWN_ACTIVE` | 发送过于频繁，请 60 秒后再试 | 同一账号 60 秒内重复请求发码，或 30 分钟内重复发管理员申请 |
| `400` | `RECOVERY_QUOTA_EXCEEDED` | 今日验证码发送次数已达上限，请明日再试或联系管理员 | 触发单账号日限额（5 次）或全站日熔断（30 次） |
| `400` | `RECOVERY_CODE_INVALID` | 动态验证码错误或已过期 | 验证码错误、已超 5 分钟、或连续输错 5 次已作废 |
| `400` | `PASSWORD_DECRYPT_FAILED` | 密码解密失败 | RSA 密文非法或后端重启更换了内存密钥对（前端自动重拉公钥重试） |
| `400` | `PASSWORD_TOO_SHORT` | 密码长度不能少于 6 位 | 解密后新密码少于 6 位 |
| `400` | `ADMIN_SELF_ASSIST_UNAVAILABLE` | 当前管理员账号尚未绑定已验证邮箱，且无其他管理员可处理申请 | 唯一管理员且未绑邮箱时发起站内申请 |
| `400` | `RECOVERY_CHANNEL_SEND_FAILED` | 验证码邮件发送失败，请稍后重试或向管理员申请重置 | SMTP 授权码失效或外网连接超时 |
| `429` | `429` | 操作过于频繁，请稍后重试 | 触发 `AttemptLimiter` IP 级或账号级滑动窗口限流 |

---

## 六、个人邮箱 SMTP 配置、模板与 NAS 部署设计

### 1. 后端配置项（`application.properties` 安全默认值）

默认关闭外部发信（`gak.auth.recovery.mail-enabled=false`），确保本地开发与 CI 单元测试无需真实 SMTP 凭据即可正常启动：

```properties
# 忘记密码与安全渠道开关、频控参数
gak.auth.recovery.mail-enabled=${GAK_MAIL_ENABLED:false}
gak.auth.recovery.mail-from-name=${GAK_MAIL_FROM_NAME:侏儒军刀}
gak.auth.recovery.code-ttl-minutes=${GAK_RECOVERY_CODE_TTL_MINUTES:5}
gak.auth.recovery.max-verify-attempts=${GAK_RECOVERY_MAX_VERIFY_ATTEMPTS:5}
gak.auth.recovery.send-cooldown-seconds=${GAK_RECOVERY_SEND_COOLDOWN_SECONDS:60}
gak.auth.recovery.admin-assist-cooldown-minutes=${GAK_RECOVERY_ADMIN_ASSIST_COOLDOWN_MINUTES:30}
gak.auth.recovery.daily-user-limit=${GAK_RECOVERY_DAILY_USER_LIMIT:5}
gak.auth.recovery.daily-ip-limit=${GAK_RECOVERY_DAILY_IP_LIMIT:20}
gak.auth.recovery.daily-global-limit=${GAK_RECOVERY_DAILY_GLOBAL_LIMIT:30}

# Spring Mail (SSL 465，显式限制超时避免网络抖动阻塞请求线程)
spring.mail.host=${SPRING_MAIL_HOST:smtp.qq.com}
spring.mail.port=${SPRING_MAIL_PORT:465}
spring.mail.username=${SPRING_MAIL_USERNAME:}
spring.mail.password=${SPRING_MAIL_PASSWORD:}
spring.mail.default-encoding=UTF-8
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.ssl.enable=${SPRING_MAIL_SSL_ENABLE:true}
spring.mail.properties.mail.smtp.connectiontimeout=5000
spring.mail.properties.mail.smtp.timeout=8000
spring.mail.properties.mail.smtp.writetimeout=8000
```

### 2. 绿联 NAS `docker-compose.yml` 与 `.env` 增量项

在 `deploy/nas/docker-compose.yml` 的 `gak-app.environment` 中透传以下可选环境变量（默认缺省兼容旧 `.env`，升级容器不破坏既有部署）：

```yaml
      - GAK_MAIL_ENABLED=${GAK_MAIL_ENABLED:-false}
      - GAK_MAIL_FROM_NAME=${GAK_MAIL_FROM_NAME:-侏儒军刀}
      - SPRING_MAIL_HOST=${SPRING_MAIL_HOST:-smtp.qq.com}
      - SPRING_MAIL_PORT=${SPRING_MAIL_PORT:-465}
      - SPRING_MAIL_USERNAME=${SPRING_MAIL_USERNAME:-}
      - SPRING_MAIL_PASSWORD=${SPRING_MAIL_PASSWORD:-}
      - SPRING_MAIL_SSL_ENABLE=${SPRING_MAIL_SSL_ENABLE:-true}
```

### 3. 邮件内容与微信「QQ 邮箱提醒」友好模板

- **防 `501` 退信硬约束**：`MimeMessage.setFrom(new InternetAddress(springMailUsername, fromName, "UTF-8"))` 的发件地址必须与 `SPRING_MAIL_USERNAME` 完全一致，不可拼写其他发件地址。
- **标题前置验证码设计**（让微信聊天列表弹窗无需点开即可读码）：
  - 重置密码标题：`【侏儒军刀】验证码 482910（重置登录密码，5分钟内有效）`
  - 绑定邮箱标题：`【侏儒军刀】验证码 739104（绑定安全邮箱，5分钟内有效）`
- **正文要素**（降低垃圾邮件误判率）：
  - 包含目标用户名（如 `账号：miller`）、操作类型、6 位高亮验证码、有效期（5 分钟）、请求发起时间（`yyyy-MM-dd HH:mm:ss`）以及安全提示（“如非本人操作请忽略本邮件，你的账号密码不会被更改”）。

---

## 七、安全防刷与反向代理真实 IP 设计

### 1. Docker / Nginx 反代真实客户端 IP 提取（`ClientIpResolver`）

当前前端容器 `gak-web` 的 `nginx.conf` 已设置 `X-Real-IP` 与 `X-Forwarded-For`，但后端 `request.getRemoteAddr()` 拿到的是 `gak-web` 容器内网地址。若不修正，所有用户的发信限流会共享同一个容器 IP。

- **安全解析策略**（防伪造 Header 绕过限流）：
  1. 检查 `request.getRemoteAddr()`：仅当直连来源属于本机回环（`127.0.0.1` / `::1`）或 RFC1918 局域网/Docker 桥接私网网段（`10.0.0.0/8`、`172.16.0.0/12`、`192.168.0.0/16`）时，才读取代理头；若未来后端直接暴露公网，忽略客户端自造的 `X-Forwarded-For`；
  2. 优先取 `X-Real-IP`（单值校验合法 IP 格式，最多 64 字符），其次校验 `X-Forwarded-For` 的最右项。默认 Nginx 把其直连地址追加在末尾，避免采用请求方预填的条目；
  3. 同步可供 `AuthController` 登录与获取验证码限流复用，消除反代下误伤全局的隐患。

### 2. 五层防盗刷与防暴力枚举护栏

| 防护层级 | 阈值设定（可配置） | 作用 |
| :--- | :--- | :--- |
| **第 1 层：前置一次性图形验证码** | 每次 `send-code` / `admin-assist` 必验并销毁 | 拦截自动化无头脚本批量请求 |
| **第 2 层：发送冷却窗口** | 邮件验证码 `60 秒/次`；管理员站内申请 `30 分钟/次` | 防止用户连点或单账号高频骚扰 |
| **第 3 层：单账号日配额** | 单账号自然日最多发 `5 封` 重置邮件 | 防止针对特定账号的邮箱轰炸 |
| **第 4 层：单真实 IP 配额** | 内存 `AttemptLimiter(10/10min)` + 库表自然日 `20 次/IP` | 拦截单源多账号遍历试探 |
| **第 5 层：全站日熔断** | 全站自然日最多外发 `30 封` 验证码邮件 | 保护个人 QQ / 163 发件邮箱绝不触碰运营商日发信风控红线 |

- **6 位验证码防撞库**：`POST /auth/password-reset/confirm` 使用 `SELECT ... FOR UPDATE` 锁定当前 `PENDING` 挑战行；每次摘要比对失败将 `verify_fail_count + 1` 并落库（独立事务或非回滚更新，确保抛错时失败计数不回滚！），累计满 **5 次**立即将状态置为 `EXHAUSTED`，必须重新通过图形验证码获取新码。

---

## 八、前端交互与跨端配合要点

1. **登录页 `repos/frontend/src/views/Login.vue` 原卡片多态切换**：
   - 保持现有毛玻璃卡片（`.glass-box`）与 `<Transition name="form-swap" mode="out-in">` 动效体系，在登录密码框下方/登录按钮上方增加「忘记密码？」文字按钮；无需新增公开路由，不破坏 `routeAccess.js` 现有路由守卫。
   - 卡片状态分为：
     - `login`：常规登录；
     - `force-change`：现有管理员重置后的首次登录强制改密；
     - `forgot-initiate`：输入用户名 + 图形验证码（若 `capabilities` 返回 `enabledChannels` 为空，按钮文案直接显示「向管理员申请重置」并展示选填备注框）；
     - `forgot-verify`：展示脱敏邮箱提示（附“微信开启 QQ 邮箱提醒可直接收码”轻量提示）、60 秒重发倒计时、6 位验证码输入框、新密码与确认新密码输入框，以及底部「邮箱无法接收？向管理员申请重置」切换入口；
     - `forgot-admin-assist`：展示选填备注输入框 + 图形验证码，提交后展示成功回执与「返回登录」按钮。
2. **个人资料安全绑定入口**：
   - 在个人资料设置中展示安全找回邮箱绑定状态（`未绑定` / `未验证` / `已验证 m***@qq.com`），提供「发送验证码 → 输入 6 位码完成验证」内联操作；同时提示绑定 QQ 邮箱并开启微信「QQ 邮箱提醒」即可在微信实时接收找回验证码。

---

## 九、建议实施切片与验证计划（供后续编码阶段执行）

正式进入开发时，建议按以下 3 个小切片推进并逐层验证：

1. **切片 1（后端底座与邮件通道）**：
   - 完成 DDL（`schema.sql` + `docs/sql/` 增量脚本）、实体/Mapper、`VerificationChannelSender` SPI、`EmailSmtpVerificationSender`、`ClientIpResolver` 及 `PasswordRecoveryService`；
   - **关键细节验证**：单测使用 Mock `JavaMailSender` 与内存/测试库验证：① `verify_fail_count` 在验证码错误时不随异常回滚、满 5 次作废；② `admin` 已验证邮箱可正常重置并吊销旧 Token；③ 未验证邮箱自动分流；④ `PUT /auth/profile` 变更邮箱后旧验证态自动失效；⑤ 站内申请正确调用 `MessagePublisher` 且唯一管理员无收件人时优雅提示。
2. **切片 2（前端登录页找回与个人中心邮箱核验）**：
   - 完成 `src/api/auth.js` 接口封装、`Login.vue` 找回与站内申请视图、个人资料邮箱绑定验证交互；
   - 补充 `loginMobile.component.spec.js` 等 Vitest 组件测试，验证桌面端/移动端布局、倒计时、错误提示及未启用 SMTP 时的降级交互；执行 `npm run test` 与 `npm run build`。
3. **切片 3（NAS 部署配置与真机联调）**：
   - 更新 `deploy/nas/docker-compose.yml`、`.env.example` 与 `deploy/nas/README.md` 邮箱授权码配置说明；
   - 在配置真实 QQ 邮箱 SMTP 授权码后，实测“绑定 QQ 邮箱 → 微信『QQ 邮箱提醒』弹窗收码 → 重置密码 → 旧会话自动下线 → 新密码登录”以及“未绑邮箱账号发起站内申请 → 管理员实时收到 SSE 通知”全链路闭环。

### 本地找回集成测试

`PasswordRecoveryPostgresTest` 使用模拟邮件发送器和真实 PostgreSQL。启动监听在 `127.0.0.1:55497` 的独立测试 PostgreSQL，创建空库 `gak_recovery_test`，设置 `GAK_RECOVERY_TEST_URL=jdbc:postgresql://127.0.0.1:55497/gak_recovery_test` 后运行 `mvnw -pl gak-modules/gak-user -am test`。测试角色默认为 `gak_recovery_test`，也可用 `GAK_RECOVERY_TEST_USER` 指定无密码的本地测试角色。用例会创建并在结束时移除随机测试 schema。
