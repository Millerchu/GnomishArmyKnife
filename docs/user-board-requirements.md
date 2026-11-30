# 用户看板需求记录（后端）

## 用途与当前状态

本文件记录系统“用户看板”中各应用的需求和 Bug，供 AI 编程前理解目标、定位代码和核对验收条件；范围不限于看板功能本身。

- 建立日期：2026-10-31。
- 2026-11-11 已同步 NAS 看板的 42 条需求和 Bug，以及全部 151 条进度记录。
- 本次同步只读取 NAS 数据。文档中的开发备注由仓库维护。
- 看板原始内容、人工补充的开发分析、实际验证结果分开记录。文档中的开发备注不自动修改看板状态。

## AI 编程时的阅读方式

1. 先读本仓库 `AGENTS.md`，再按用户指定的需求 ID 或标题定位条目；文档不代表授权自动执行全部需求。
2. 核对条目的来源时间、看板状态、原始描述及验收条件。信息缺失或与当前用户指令不一致时，先记录待确认点，不自行补成已确认需求。
3. 根据所属应用定位业务代码；除非条目明确涉及看板本身，不要默认修改看板模块。
4. 跨端需求用同一看板 ID 关联两份文档。核对两端共有的原始描述和契约，各端实现分析分别维护；发现差异时保留来源并确认，不静默覆盖。
5. 实施后记录修改范围、执行的验证和未解决问题。代码完成、测试通过、用户验收与看板“已完成”分别注明，不能相互替代。

## 本次来源与完整性

- 采集时间为 2026-11-11T22:14:20.911552+08:00（Asia/Shanghai，UTC+08:00）。在同一只读数据库事务中读取全部条目和关联进度，无应用或状态筛选。 [NAS 用户看板](http://greennas:18088/home)
- 核对了 42 个条目 ID 和 151 个进度 ID，均无重复。条目字段和完整进度按看板详情字段归档，含状态、备注、操作人和时间。条目和进度的原始时间保留数据库时间值。
- 2026-11-04 通过看板列表和详情接口取得 39 条条目和 127 条进度。本次保留全部旧条目和历史进度，新增 3 条条目及 24 条进度，12 条原有条目转为已完成。
- 已核对 NAS 当前发布版本，验证范围见文末「NAS 发布验证」。建议验收项仍待逐条确认。

## 整体分析

| 状态 | 数量 | 处理建议 |
| --- | --- | --- |
| 已完成 | 34 | 保留历史需求与进度，作为回归线索；不重复排入开发，不等同本次验收通过 |
| 进行中 | 3 | 优先核对已有代码、线上行为和剩余缺口，避免重复开发 |
| 已规划 | 4 | 先明确验收口径及跨端依赖，再实施 |
| 不采纳 | 1 | 仅保留记录，未经重新确认不实施 |
| 待评估 | 0 | 本次快照无该状态条目 |

共 40 条 REQUIREMENT、2 条 BUG。HIGH 6 条、MEDIUM 34 条、LOW 2 条。优先级与状态均保留线上原值。

- 工作日志日级基本信息、同项目追加、按条目统计人天、请假和周报等条目已更新为已完成。出差在途统计修复已发布，线上看板仍为已规划。
- 油耗自动记账已更新为已完成。健康就诊金额仍在进行中，关联账单的新增、编辑、删除和重复提交有待联调。
- 密码空格问题的后端创建 DTO 存在 `@NotBlank` 限制；这是排查线索，尚未确认线上根因。行笺滚动修复已发布，线上看板已更新为已完成，仍待实际手机复验。
- WoW 每周低保“删除上一周”与“记录历史低保”有字面冲突，建议先确认当前周重置与历史快照的边界。
- 三条原分类 APP_CALCULATOR 的反馈实际涉及需求看板或数据迁移；原始分类不改写，开发入口按标题语义注明。
- “新应用”类中的成长记录、行程、消息已有源码模块；封装 APP 并在局域网同步则属于独立的跨端方案，不能当作仅增加一个菜单入口。

## 需求索引

按看板更新时间倒序列出全部条目，同一时间按 ID 倒序。详情保留线上原始数据和仓库维护的开发记录。

| 看板 ID | 标题 | 所属应用 | 类型 | 优先级 | 看板状态 | 来源更新时间 | 详情 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `2120082222350950402` | 增加一个个人工作台的主页 | 应用管理 / `APP_APP_MANAGEMENT` | REQUIREMENT | MEDIUM | 进行中 | 2026-11-11T09:27:17.940614 | [查看](#req-2120082222350950402) |
| `2088160212313956354` | 增加个人信用额度统计 | 个人账单 / `APP_PERSONAL_BILLS` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-08T23:07:14.548872 | [查看](#req-2088160212313956354) |
| `2085020508866162689` | 个人预算要细化 | 个人账单 / `APP_PERSONAL_BILLS` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-08T23:07:13.069861 | [查看](#req-2085020508866162689) |
| `2117989940005003266` | 增加`系统日志`应用 | 新应用 / `APP_NEW_APPLICATION` | REQUIREMENT | MEDIUM | 进行中 | 2026-11-07T16:37:37.959833 | [查看](#req-2117989940005003266) |
| `2117995191863013377` | 出差在途不记录工作总人天 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已规划 | 2026-11-06T20:35:26.533826 | [查看](#req-2117995191863013377) |
| `2115342230935191554` | 每日日志中有些字段可以变为基本信息，不需要每条都填写 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T22:16:28.737668 | [查看](#req-2115342230935191554) |
| `2115342806129459202` | 每日日志同项目可以增加多条，自动合并 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T22:16:21.722148 | [查看](#req-2115342806129459202) |
| `2117073331435950082` | 人天统计按照工作内容来统计 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T22:16:12.264903 | [查看](#req-2117073331435950082) |
| `2117784350219128834` | 手机端访问无法下滑 | 行笺 / `APP_TRAVEL_RECORD` | BUG | MEDIUM | 已完成 | 2026-11-04T20:16:32.539168 | [查看](#req-2117784350219128834) |
| `2102658692172705794` | 周报统计中增加每项任务的是否完成状态 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T16:14:37.729101 | [查看](#req-2102658692172705794) |
| `2102666685211701249` | 工作类型为请假时无需填写具体工作内容 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T16:14:34.97118 | [查看](#req-2102666685211701249) |
| `2102656765187813377` | 新增日志时默认带出前一天的一些数据 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T16:14:31.756948 | [查看](#req-2102656765187813377) |
| `2085183868457463809` | 个人行程记录 | 新应用 / `APP_NEW_APPLICATION` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T16:14:29.198507 | [查看](#req-2085183868457463809) |
| `2086850768553705473` | 增加能费计算 | 油耗统计 / `APP_FUEL_STATS` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T16:14:27.512137 | [查看](#req-2086850768553705473) |
| `2082648798065807362` | 自动记账 | 油耗统计 / `APP_FUEL_STATS` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T16:14:25.620803 | [查看](#req-2082648798065807362) |
| `2082125630207709186` | 增加成长记录应用 | 新应用 / `APP_NEW_APPLICATION` | REQUIREMENT | MEDIUM | 已完成 | 2026-11-04T09:02:29.927198 | [查看](#req-2082125630207709186) |
| `2115822982340689922` | 无法保存密码为空格的数据 | 密码备忘录 / `APP_PASSWORD_MEMO` | BUG | MEDIUM | 已规划 | 2026-11-04T09:02:07.21978 | [查看](#req-2115822982340689922) |
| `2102667994228813825` | 每日卡片将周六日特殊标记出来 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-10-27T22:43:14.025039 | [查看](#req-2102667994228813825) |
| `2085763844628758529` | 增加看病金额纪录 | 健康 / `APP_HEALTH_RECORD` | REQUIREMENT | MEDIUM | 进行中 | 2026-10-04T23:55:05.902807 | [查看](#req-2085763844628758529) |
| `2083732196450922497` | 将当前系统封装成APP | 新应用 / `APP_NEW_APPLICATION` | REQUIREMENT | LOW | 已规划 | 2026-10-04T23:14:01.091372 | [查看](#req-2083732196450922497) |
| `2084458213766037505` | 增加最新资讯 | WoW角色统计 / `APP_WOW_CHARACTER` | REQUIREMENT | MEDIUM | 已完成 | 2026-10-04T13:50:04.739648 | [查看](#req-2084458213766037505) |
| `2100878548641787905` | 未完成的工作内容增加完成按钮 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-09-23T15:10:39.971184 | [查看](#req-2100878548641787905) |
| `2098006733055393794` | 消费类型增加养娃分类 | 个人账单 / `APP_PERSONAL_BILLS` | REQUIREMENT | MEDIUM | 已完成 | 2026-09-16T00:10:37.141031 | [查看](#req-2098006733055393794) |
| `2085752034875158530` | 本周统计中人天去除请假 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-09-16T00:10:25.265024 | [查看](#req-2085752034875158530) |
| `2096177538321227777` | 增加消息通知功能 | 新应用 / `APP_NEW_APPLICATION` | REQUIREMENT | MEDIUM | 已完成 | 2026-09-14T23:24:12.543236 | [查看](#req-2096177538321227777) |
| `2087212249114730497` | 增加赛季说明并关联相应数据 | WoW角色统计 / `APP_WOW_CHARACTER` | REQUIREMENT | HIGH | 已完成 | 2026-08-13T01:30:58.069448 | [查看](#req-2087212249114730497) |
| `2087212102922264578` | 记录历史低保 | WoW角色统计 / `APP_WOW_CHARACTER` | REQUIREMENT | HIGH | 已完成 | 2026-08-13T01:30:50.178115 | [查看](#req-2087212102922264578) |
| `2085031128120963073` | 需求看板增加问题记录 | 计算器 / `APP_CALCULATOR` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-12T00:00:09.181613 | [查看](#req-2085031128120963073) |
| `2085031337852940289` | 需求看板所属应用增加系统应用/需求看版本身 | 计算器 / `APP_CALCULATOR` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-12T00:00:00.461109 | [查看](#req-2085031337852940289) |
| `2083032384406638593` | 每周低保自动更新 | WoW角色统计 / `APP_WOW_CHARACTER` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-11T00:11:52.712155 | [查看](#req-2083032384406638593) |
| `2085178806888837121` | 禅道号绑定在具体工作内容上 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-08T00:22:01.01734 | [查看](#req-2085178806888837121) |
| `2082126026334556161` | 增加宏管理 | WoW角色统计 / `APP_WOW_CHARACTER` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-05T23:44:16.289076 | [查看](#req-2082126026334556161) |
| `2082128011146317825` | 增加听音识曲 | 随身乐器 / `APP_INSTRUMENT_PRACTICE` | REQUIREMENT | LOW | 不采纳 | 2026-08-05T23:10:14.066039 | [查看](#req-2082128011146317825) |
| `2083893208999292930` | 每种乐器增加背景 | 随身乐器 / `APP_INSTRUMENT_PRACTICE` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-05T23:05:40.961594 | [查看](#req-2083893208999292930) |
| `2083474929407258625` | 录音片段增加到30 | 随身乐器 / `APP_INSTRUMENT_PRACTICE` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-02T21:35:32.299418 | [查看](#req-2083474929407258625) |
| `2083001325350637569` | 搜索栏引用应用下拉看不全 | 数据字典 / `APP_DATA_DICTIONARY` | REQUIREMENT | HIGH | 已完成 | 2026-08-02T21:35:22.466327 | [查看](#req-2083001325350637569) |
| `2083206669905514497` | 数据迁移应用bug | 计算器 / `APP_CALCULATOR` | REQUIREMENT | HIGH | 已完成 | 2026-08-02T21:14:19.073992 | [查看](#req-2083206669905514497) |
| `2082127036641726465` | 增加琵琶 | 随身乐器 / `APP_INSTRUMENT_PRACTICE` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-02T20:31:09.923268 | [查看](#req-2082127036641726465) |
| `2083109879696936961` | 周报统计各个项目增加总人天和禅道号 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | MEDIUM | 已完成 | 2026-08-02T20:27:20.079999 | [查看](#req-2083109879696936961) |
| `2082126782060056578` | 增加混音功能 | 随身乐器 / `APP_INSTRUMENT_PRACTICE` | REQUIREMENT | MEDIUM | 已规划 | 2026-08-01T00:21:11.927935 | [查看](#req-2082126782060056578) |
| `2082125286803263490` | 复制功能 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | HIGH | 已完成 | 2026-08-01T00:19:01.560374 | [查看](#req-2082125286803263490) |
| `2082125404176666626` | 工作内容增加是否完成状态 | 工作日志 / `APP_WORK_LOG` | REQUIREMENT | HIGH | 已完成 | 2026-08-01T00:18:43.016358 | [查看](#req-2082125404176666626) |

## 需求详情

<a id="req-2120082222350950402"></a>

### 增加一个个人工作台的主页（2120082222350950402）

- 看板状态：进行中（`IN_PROGRESS`）；优先级：`MEDIUM`；数据版本：`3`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2120082222350950402",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_APP_MANAGEMENT",
  "appName": "应用管理",
  "type": "REQUIREMENT",
  "title": "增加一个个人工作台的主页",
  "description": "增加一个个人工作台的主页作为新的主页，记录当前用户想要看到的信息看板",
  "priority": "MEDIUM",
  "status": "IN_PROGRESS",
  "version": "3",
  "createdAt": "2026-11-10T17:12:45.684985",
  "updatedAt": "2026-11-11T09:27:17.940614",
  "progressLogs": [
    {
      "id": "2120082222455808001",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-10T17:12:45.684985"
    },
    {
      "id": "2120327460046856194",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-11T09:27:14.910245"
    },
    {
      "id": "2120327472755597314",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-11T09:27:17.940614"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 工作台复用现有业务接口，布局和应用坞偏好经 `GET/PUT /workbench/preferences` 按用户存储。写入用版本校验，版本冲突返回 HTTP 409。实现见 [gak-workbench](../gak-modules/gak-workbench) 和 [工作台偏好接口契约](workbench-preferences-contract.md)。
- NAS 已完成工作台偏好表迁移并部署 `d8b3813`。经前端代理访问偏好接口，未登录时返回 HTTP 401。
- [ ] 待验收：真实账号读写偏好、刷新恢复和跨设备冲突选择，验证不同用户的数据隔离。

<a id="req-2088160212313956354"></a>

### 增加个人信用额度统计（2088160212313956354）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2088160212313956354",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_PERSONAL_BILLS",
  "appName": "个人账单",
  "type": "REQUIREMENT",
  "title": "增加个人信用额度统计",
  "description": "信用卡额度统计",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-08-14T15:06:05.409141",
  "updatedAt": "2026-11-08T23:07:14.548872",
  "progressLogs": [
    {
      "id": "2088160212326539265",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-14T15:06:05.409141"
    },
    {
      "id": "2088279839887056898",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-14T23:01:26.848383"
    },
    {
      "id": "2099520687854813186",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-14T23:28:33.847188"
    },
    {
      "id": "2119446654692712449",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-08T23:07:14.548872"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：已有 PersonalCreditService，核对信用账户总额度、已用和可用金额及用户归属。
- 代码定位：[gak-personal-bills](../gak-modules/gak-personal-bills)；现有接口入口 `/personal-bills`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：提供信用卡额度录入、编辑、明细和总览，使用金额格式。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2088160212313956354`；长期同步方式待定。
- 待确认：已用额度手填还是从账单推导？是否支持共享授信额度与不同币种？
- [ ] 建议验收：多张卡汇总准确，额度修改后即时一致，其他用户不可访问。
- 进度同步（2026-11-11）。线上看板已标记已完成，建议验收项仍待复核。

<a id="req-2085020508866162689"></a>

### 个人预算要细化（2085020508866162689）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2085020508866162689",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_PERSONAL_BILLS",
  "appName": "个人账单",
  "type": "REQUIREMENT",
  "title": "个人预算要细化",
  "description": "现在每个种类只能建一个",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-08-05T23:10:01.776024",
  "updatedAt": "2026-11-08T23:07:13.069861",
  "progressLogs": [
    {
      "id": "2085020508874551297",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:10:01.776024"
    },
    {
      "id": "2085376239321231362",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-06T22:43:34.526686"
    },
    {
      "id": "2099520820449345538",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-14T23:29:05.459192"
    },
    {
      "id": "2119446648493531138",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-08T23:07:13.069861"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对预算唯一键和周期/类别维度，先确认细化模型再调整约束和余额计算。
- 代码定位：[gak-personal-bills](../gak-modules/gak-personal-bills)；现有接口入口 `/personal-bills`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：允许按确认的细分维度建立多个预算，避免覆盖同类既有预算。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2085020508866162689`；长期同步方式待定。
- 待确认：细化维度是月份、子类、人员还是用途？现有预算如何迁移？
- [ ] 建议验收：同类多条预算可区分，编辑和支出归属正确且总额无重复。
- 进度同步（2026-11-11）。线上看板已标记已完成，建议验收项仍待复核。

<a id="req-2117989940005003266"></a>

### 增加`系统日志`应用（2117989940005003266）

- 看板状态：进行中（`IN_PROGRESS`）；优先级：`MEDIUM`；数据版本：`3`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2117989940005003266",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_NEW_APPLICATION",
  "appName": "新应用",
  "type": "REQUIREMENT",
  "title": "增加`系统日志`应用",
  "description": "用于记录后端的异常日志，方便排查问题。",
  "priority": "MEDIUM",
  "status": "IN_PROGRESS",
  "version": "3",
  "createdAt": "2026-11-04T22:38:46.700968",
  "updatedAt": "2026-11-07T16:37:37.959833",
  "progressLogs": [
    {
      "id": "2117989940013391874",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:38:46.700968"
    },
    {
      "id": "2117989958011150338",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:38:50.99626"
    },
    {
      "id": "2118986218344112129",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-07T16:37:37.959833"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 已实现后端异常采集、脱敏、Trace ID 和日志列表／详情接口 `/system/logs`，查询校验管理员身份和应用权限。实现见 [gak-system-log](../gak-modules/gak-system-log) 和 [前端接口契约](frontend/system-log-backend-contract.md)。
- NAS 已部署 `d8b3813`，已核对异常日志表、索引和应用登记。定时清理默认关闭，NAS 本次未启用。
- [ ] 待验收：管理员在 NAS 查询实际异常并按 Trace ID 定位，核对无权限访问及脱敏结果。

<a id="req-2117995191863013377"></a>

### 出差在途不记录工作总人天（2117995191863013377）

- 看板状态：已规划（`PLANNED`）；优先级：`MEDIUM`；数据版本：`2`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2117995191863013377",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "出差在途不记录工作总人天",
  "description": null,
  "priority": "MEDIUM",
  "status": "PLANNED",
  "version": "2",
  "createdAt": "2026-11-04T22:59:38.840141",
  "updatedAt": "2026-11-06T20:35:26.533826",
  "progressLogs": [
    {
      "id": "2117995191888179201",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:59:38.840141"
    },
    {
      "id": "2118683677230297090",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-06T20:35:26.533826"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：统计调整由前端实现。
- 前端读取工作日志已有的地点和人天字段做汇总。出差在途仍保存填报人天，继续使用既有接口和每日人天校验。相关后端模块为 [gak-worklog](../gak-modules/gak-worklog)。
- 已随 NAS 发布，线上看板状态仍为已规划。
- [ ] 待验收：核对同周普通工作、出差在途和请假的填报值及展示汇总。

<a id="req-2115342230935191554"></a>

### 每日日志中有些字段可以变为基本信息，不需要每条都填写（2115342230935191554）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`5`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2115342230935191554",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "每日日志中有些字段可以变为基本信息，不需要每条都填写",
  "description": "每日日志中有些字段可以变为基本信息，不需要每条都填写，如日期、地点、下班时间等",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "5",
  "createdAt": "2026-10-28T15:17:43.666721",
  "updatedAt": "2026-11-04T22:16:28.737668",
  "progressLogs": [
    {
      "id": "2115342230998106113",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-28T15:17:43.666721"
    },
    {
      "id": "2117784457421344769",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T09:02:15.837523"
    },
    {
      "id": "2117982066081615874",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:07:29.413853"
    },
    {
      "id": "2117984328177246210",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:16:28.737668"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：评估日期、地点、下班时间从明细提升至日级记录的模型与旧数据兼容，避免按明细重复存储。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：把日级基本信息与工作明细表单分区，新增明细继承同日信息。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2115342230935191554`；长期同步方式待定。
- 待确认：同日存在不同地点或下班时间时如何覆盖、是否允许例外？
- [ ] 建议验收：同一天多条工作共用基本信息，修改后列表及周报一致。
- 实施与验证记录（2026-11-04，本地实现）：日期作为当天入口，新增同日项目时沿用当天地点、下班时间及周末加班时长；修改地点和下班信息在后端事务内同步当天普通日志，请假保留居家归属。首页快速新增同步当天默认信息。 验证范围见文末“工作日志联合处理验证”。已部署 NAS，线上看板已更新为已完成。真实业务数据操作待验收。

<a id="req-2115342806129459202"></a>

### 每日日志同项目可以增加多条，自动合并（2115342806129459202）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2115342806129459202",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "每日日志同项目可以增加多条，自动合并",
  "description": "每日日志同项目可以增加多条，自动合并，主要方便记录每项工作的人天",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-10-28T15:20:00.807583",
  "updatedAt": "2026-11-04T22:16:21.722148",
  "progressLogs": [
    {
      "id": "2115342806133653505",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-28T15:20:00.807583"
    },
    {
      "id": "2117784447296294914",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T09:02:13.423468"
    },
    {
      "id": "2117982160923217921",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:07:52.025447"
    },
    {
      "id": "2117984298754203649",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:16:21.722148"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：保留工作明细及人天，明确同项目多条合并是展示聚合还是持久化合并，避免丢失工作内容。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：支持同项目连续录入多项工作，按确认的口径合并展示并保留逐项编辑。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2115342806129459202`；长期同步方式待定。
- 待确认：合并键是否包含日期、工作类型和完成状态？与日级信息需求联合设计。
- [ ] 建议验收：同项目录入两项后均可查到，合计人天正确且编辑其中一项不覆盖另一项。
- 实施与验证记录（2026-11-04，本地实现）：移除新增时的重复项目拦截；后端持有用户事务锁后将同日同项目内容追加到原日志，保留旧条目 ID、完成状态及禅道号，并合计人天、合并备注。合并限制 100 条/4000 字，每日总额仍不超过 1 人天。编辑迁移到已有项目仍提示冲突，避免误覆盖目标日志。 验证范围见文末“工作日志联合处理验证”。已部署 NAS，线上看板已更新为已完成。真实业务数据操作待验收。

<a id="req-2117073331435950082"></a>

### 人天统计按照工作内容来统计（2117073331435950082）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2117073331435950082",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "人天统计按照工作内容来统计",
  "description": "人天统计按照工作内容来统计，不要按照项目来统计",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-11-02T09:56:30.189745",
  "updatedAt": "2026-11-04T22:16:12.264903",
  "progressLogs": [
    {
      "id": "2117073331616305154",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-02T09:56:30.189745"
    },
    {
      "id": "2117784410730352641",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T09:02:04.70501"
    },
    {
      "id": "2117982200693608449",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:08:01.507075"
    },
    {
      "id": "2117984259109642242",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T22:16:12.264903"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：将人天统计定位到具体工作内容，并与项目汇总、请假口径保持一致；核对现有 weekly-brief 聚合。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：让人天在工作明细层编辑和展示，项目汇总由明细计算。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2117073331435950082`；长期同步方式待定。
- 待确认：人天允许精度、一天上限以及跨日任务如何分摊？
- [ ] 建议验收：同项目两项工作可有不同人天，日报和周报合计一致。
- 实施与验证记录（2026-11-04，本地实现）：工作内容条目新增 personDay 入参、实体、响应与 schema 字段，日志总额以条目合计为准；主页面及首页快速新增按条目填写。请假不计工作统计，同日共用加班时长仅统计一次。历史条目分配保留 NULL；编辑时提示将剩余原总额暂列在首条未分配内容，供用户调整，不批量重分配历史数据。 验证范围见文末“工作日志联合处理验证”。已部署 NAS，线上看板已更新为已完成。真实业务数据操作待验收。

<a id="req-2117784350219128834"></a>

### 手机端访问无法下滑（2117784350219128834）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2117784350219128834",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_TRAVEL_RECORD",
  "appName": "行笺",
  "type": "BUG",
  "title": "手机端访问无法下滑",
  "description": null,
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-11-04T09:01:50.280258",
  "updatedAt": "2026-11-04T20:16:32.539168",
  "progressLogs": [
    {
      "id": "2117784350223323138",
      "status": "PENDING_REVIEW",
      "remark": "提交Bug",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T09:01:50.280258"
    },
    {
      "id": "2117784394104131586",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T09:02:00.715428"
    },
    {
      "id": "2117954131111006210",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T20:16:29.19793"
    },
    {
      "id": "2117954145124175873",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T20:16:32.539168"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：当前不涉及（条件见下）。
- 后端切入点：暂不涉及后端修改；若触底分页或接口失败引起误判，再检查 /travel-records 查询。
- 代码定位：[gak-travel-record](../gak-modules/gak-travel-record)；现有接口入口 `/travel-records`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：优先复现触屏滚动，检查页面/弹窗 overflow、固定高度、触摸事件和滚动锁释放。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2117784350219128834`；长期同步方式待定。
- 待确认：需要补充机型、浏览器、具体页面/弹窗与复现步骤。
- [ ] 建议验收：移动端长列表和详情都能滑到底部，关闭弹窗后页面仍能滚动。
- 实施与验证记录（2026-11-04）：本地前端已修复。`App.vue` 的外壳固定一屏并隐藏溢出，而 `TravelRecords.vue` 缺少独立滚动区域，导致长内容与分页区被裁掉；现为行笺设置 `height: 100%`、`overflow-y: auto` 和 iOS 惯性滚动属性。后端与接口契约无需变更。
- 本地浏览器回归：使用真实 App 外壳和 TravelRecords 组件，API 以 25 条测试行程替代真实数据；修复前在 390×844 视口下页面高度 3676px、overflow=visible，分页区位于视口外。修复后页面高度 844px、overflow=auto，长列表可滚动至分页区。验证上一页/下一页、末页禁用、详情长内容滚动、关闭详情后继续滚动，以及 1280×900 桌面分页均通过。未用真实手机 Safari 验收。
- 自动验证：`npm run build` 通过；`npm test` 中 Node 单测 114/114 通过，组件测试 213 通过、1 跳过、2 失败。失败项均在随身乐器组件中，断言仍要求 10 条录音而实现上限为 30；撤回本次 CSS 改动后单独运行该乐器测试，确认相同两项仍失败。行笺既有组件测试未失败。
- 快速新增同步：不适用，本次仅修复页面滚动，不改变表单、业务规则或 API。
- 发布与验收（2026-11-04）：已部署 NAS 的 `gak-web` 前端容器；`/home`、`/travel-record`、登录公钥接口均返回 HTTP 200，线上行笺 CSS 与本地构建一致并包含滚动修复。前端旧镜像保留为 `gak-web:before-scroll-fix-20261104`。此次发布未回写看板。2026-11-11 已同步线上已完成状态，实际手机验收待用户确认。

<a id="req-2102658692172705794"></a>

### 周报统计中增加每项任务的是否完成状态（2102658692172705794）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2102658692172705794",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "周报统计中增加每项任务的是否完成状态",
  "description": "不一定用文字显示，可用图标等显示",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-09-23T15:17:52.380527",
  "updatedAt": "2026-11-04T16:14:37.729101",
  "progressLogs": [
    {
      "id": "2102658692176900098",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-23T15:17:52.380527"
    },
    {
      "id": "2104513881772359681",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-28T18:09:44.047024"
    },
    {
      "id": "2106407109786304513",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-03T23:32:44.779975"
    },
    {
      "id": "2117893265598533633",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T16:14:37.729101"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：周报返回每项工作完成状态，避免只在项目级产生一个状态掩盖明细差异。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：在周报任务行用图标或文字表达完成状态，并保留可访问名称。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2102658692172705794`；长期同步方式待定。
- 待确认：导出和复制周报是否也需显示状态？
- [ ] 建议验收：同项目已完成和未完成任务在周报中能清晰区分。
- 实施与验证记录（2026-11-04，本地实现）：核对并回归既有周报逐项完成状态图标与辅助标签；同内容按本周最后一次记录状态展示，新增逐项累计人天展示。保留历史未分配人天的日志总额，不虚构历史条目分配。 验证范围见文末“工作日志联合处理验证”。已部署 NAS，线上看板已更新为已完成。真实业务数据操作待验收。

<a id="req-2102666685211701249"></a>

### 工作类型为请假时无需填写具体工作内容（2102666685211701249）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2102666685211701249",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "工作类型为请假时无需填写具体工作内容",
  "description": null,
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-09-23T15:49:38.069316",
  "updatedAt": "2026-11-04T16:14:34.97118",
  "progressLogs": [
    {
      "id": "2102666685220089857",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-23T15:49:38.069316"
    },
    {
      "id": "2104513807935832065",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-28T18:09:26.442949"
    },
    {
      "id": "2106407144292843521",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-03T23:32:53.006875"
    },
    {
      "id": "2117893254034837505",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T16:14:34.97118"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：校验规则按请假类型放行工作内容，并防止空明细干扰工时与周报统计。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：选择请假后取消工作内容必填，切回普通工作恢复校验。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2102666685211701249`；长期同步方式待定。
- 待确认：请假类型编码、时长/人天必填规则及与周报请假汇总关系需确认。
- [ ] 建议验收：仅填请假必要字段可保存，普通工作缺内容仍有提示。
- 实施与验证记录（2026-11-04，本地实现）：核对并回归主页面和后端既有空内容请假支持；首页快速新增补齐无需内容的校验与 LEAVE/居家归属。请假人天仍独立填写并占用每日额度，但排除在工作人天统计及周报内容之外。 验证范围见文末“工作日志联合处理验证”。已部署 NAS，线上看板已更新为已完成。真实业务数据操作待验收。

<a id="req-2102656765187813377"></a>

### 新增日志时默认带出前一天的一些数据（2102656765187813377）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2102656765187813377",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "新增日志时默认带出前一天的一些数据",
  "description": "新增日志时默认带出前一天的一些数据，如项目、类型等",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-09-23T15:10:12.946959",
  "updatedAt": "2026-11-04T16:14:31.756948",
  "progressLogs": [
    {
      "id": "2102656765196201985",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-23T15:10:12.946959"
    },
    {
      "id": "2102656809349640194",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-23T15:10:23.467948"
    },
    {
      "id": "2106407205420630018",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-03T23:33:07.581005"
    },
    {
      "id": "2117893240550150146",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T16:14:31.756948"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：检查现有日志查询是否足以提供上一日默认值，复用读取接口并保留用户归属。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：初始化新日志时预填上一日项目、类型；保留用户修改且不在异步返回时覆盖输入。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2102656765187813377`；长期同步方式待定。
- 待确认：前一天指自然日前一天还是最近有日志的一天？多个项目如何选择？
- [ ] 建议验收：有昨日记录能带出指定字段，无昨日数据可正常新增，编辑旧日志不被预填覆盖。
- 实施与验证记录（2026-11-04，本地实现）：核对并保留主页面自然日前一天的项目、地点、类型默认值与初始化防覆盖逻辑；首页快速新增补齐相同默认值。当天已有普通日志时，地点、下班时间优先沿用当天信息，不复制前一天的工作内容、完成状态和人天。 验证范围见文末“工作日志联合处理验证”。已部署 NAS，线上看板已更新为已完成。真实业务数据操作待验收。

<a id="req-2085183868457463809"></a>

### 个人行程记录（2085183868457463809）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`6`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2085183868457463809",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_NEW_APPLICATION",
  "appName": "新应用",
  "type": "REQUIREMENT",
  "title": "个人行程记录",
  "description": "如火车票记录12306只能保留半年的\n还有航旅纵横等飞行信息",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "6",
  "createdAt": "2026-08-06T09:59:09.740216",
  "updatedAt": "2026-11-04T16:14:29.198507",
  "progressLogs": [
    {
      "id": "2085183868461658114",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-06T09:59:09.740216"
    },
    {
      "id": "2086839464825413633",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-10T23:37:54.670958"
    },
    {
      "id": "2106562583689134082",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-04T09:50:32.64602"
    },
    {
      "id": "2117893229821120514",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T16:14:29.198507"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：已有行程模块，核对交通方式、日期、票据和持久化；第三方自动导入需独立确认。
- 代码定位：[gak-travel-record](../gak-modules/gak-travel-record)；现有接口入口 `/travel-records`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：提供火车和航班行程录入、查询及票据信息查看。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2085183868457463809`；长期同步方式待定。
- 待确认：仅手工留档还是需导入12306/航旅纵横？原文未授权读取第三方账号。
- [ ] 建议验收：历史行程保存后跨次登录可查询，火车和航班字段正确。
- 进度同步（2026-11-11）。线上看板已标记已完成，建议验收项仍待复核。

<a id="req-2086850768553705473"></a>

### 增加能费计算（2086850768553705473）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`6`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2086850768553705473",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_FUEL_STATS",
  "appName": "油耗统计",
  "type": "REQUIREMENT",
  "title": "增加能费计算",
  "description": "每公里油费=这段行程的油费/行驶里程\n另外 油耗、能费等单位小一点显示",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "6",
  "createdAt": "2026-08-11T00:22:49.69137",
  "updatedAt": "2026-11-04T16:14:27.512137",
  "progressLogs": [
    {
      "id": "2086850768562094081",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-11T00:22:49.69137"
    },
    {
      "id": "2086851249309024258",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-11T00:24:44.311682"
    },
    {
      "id": "2106763832279662593",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-04T23:10:14.04928"
    },
    {
      "id": "2117893222745329665",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T16:14:27.512137"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对每公里成本统计的金额/里程区间与 BigDecimal 精度，里程为零或缺失时不可除零。
- 代码定位：[gak-fuel-stats](../gak-modules/gak-fuel-stats)；现有接口入口 `/fuel-records`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：展示每公里能费并缩小油耗、能费单位字号，兼顾移动端可读性。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2086850768553705473`；长期同步方式待定。
- 待确认：区间是两次加油间隔还是整段行程？跨记录统计用累计加权还是单条平均？
- [ ] 建议验收：已知金额和里程得到正确每公里费用，零里程有明确空值提示。
- 进度同步（2026-11-11）。线上看板已标记已完成，建议验收项仍待复核。

<a id="req-2082648798065807362"></a>

### 自动记账（2082648798065807362）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082648798065807362",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_FUEL_STATS",
  "appName": "油耗统计",
  "type": "REQUIREMENT",
  "title": "自动记账",
  "description": "记录油耗时能自动记录到个人账单里",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-30T10:05:41.855971",
  "updatedAt": "2026-11-04T16:14:25.620803",
  "progressLogs": [
    {
      "id": "2082648798082584578",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-30T10:05:41.855971"
    },
    {
      "id": "2083226224550182914",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:20:11.059358"
    },
    {
      "id": "2106764664479907842",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-04T23:13:32.461918"
    },
    {
      "id": "2117893214818095105",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T16:14:25.620803"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：已有 FuelBillSyncService，核对油耗记录与个人账单的稳定关联、更新/删除同步和重复提交处理。
- 代码定位：[gak-fuel-stats](../gak-modules/gak-fuel-stats)；现有接口入口 `/fuel-records`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：加油记录保存后显示关联账单状态，避免用户重复录入。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082648798065807362`；长期同步方式待定。
- 待确认：加油金额、账单日期、分类和支付方式如何映射？
- [ ] 建议验收：加油记录新增/修改/删除与账单一致，重复提交不会多记一笔。
- 进度同步（2026-11-11）。线上看板已标记已完成，建议验收项仍待复核。

<a id="req-2082125630207709186"></a>

### 增加成长记录应用（2082125630207709186）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`6`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082125630207709186",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_NEW_APPLICATION",
  "appName": "新应用",
  "type": "REQUIREMENT",
  "title": "增加成长记录应用",
  "description": null,
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "6",
  "createdAt": "2026-07-28T23:26:48.921535",
  "updatedAt": "2026-11-04T09:02:29.927198",
  "progressLogs": [
    {
      "id": "2082125630211903490",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-28T23:26:48.921535"
    },
    {
      "id": "2083226172977020929",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:19:58.76421"
    },
    {
      "id": "2117784516519088129",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T09:02:29.927198"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对宝宝档案、测量、疫苗和里程碑的数据归属与查询；已有模块不代表完整满足原需求。
- 代码定位：[gak-growth-record](../gak-modules/gak-growth-record)；现有接口入口 `/growth-records`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：核对成长记录入口及各分栏录入、查询和空状态。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082125630207709186`；长期同步方式待定。
- 待确认：标题未说明成长记录范围，需确认当前功能是否足够。
- [ ] 建议验收：宝宝档案及已确认的成长数据能保存并在刷新后恢复。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2115822982340689922"></a>

### 无法保存密码为空格的数据（2115822982340689922）

- 看板状态：已规划（`PLANNED`）；优先级：`MEDIUM`；数据版本：`2`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2115822982340689922",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_PASSWORD_MEMO",
  "appName": "密码备忘录",
  "type": "BUG",
  "title": "无法保存密码为空格的数据",
  "description": null,
  "priority": "MEDIUM",
  "status": "PLANNED",
  "version": "2",
  "createdAt": "2026-10-29T23:08:03.737741",
  "updatedAt": "2026-11-04T09:02:07.21978",
  "progressLogs": [
    {
      "id": "2115822982353272834",
      "status": "PENDING_REVIEW",
      "remark": "提交Bug",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-29T23:08:03.737741"
    },
    {
      "id": "2117784421279027202",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-11-04T09:02:07.21978"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：新增备忘录、更新当前密码及手工新增历史密码时，允许显式传空字符串。加密前保留原始字符。密码字段缺失、为 null 或超过 128 字符仍会校验失败。
- 代码定位：[gak-password-memo](../gak-modules/gak-password-memo)；现有接口入口 `/password-memos`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：检查密码输入、加密前处理及提交是否 trim；原样保留用户密码字符。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2115822982340689922`；长期同步方式待定。
- 密码可为空字符串、纯空格或带首尾空格。验证使用合成样本。
- [ ] 待 NAS 验收：新增和更新空密码，核对空格密码经二次验证后的复制结果。
- 实施与验证记录（2026-11-11）。密码备忘录模块 16 项测试通过。使用隔离 PostgreSQL 验证新增、更新、历史归档及二次验证读取，空字符串、纯空格和首尾空格可原样往返。历史密码编辑留空仍只修改使用周期。线上看板状态仍为已规划。

<a id="req-2102667994228813825"></a>

### 每日卡片将周六日特殊标记出来（2102667994228813825）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2102667994228813825",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "每日卡片将周六日特殊标记出来",
  "description": "周视图月视图都需要",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-09-23T15:54:50.163243",
  "updatedAt": "2026-10-27T22:43:14.025039",
  "progressLogs": [
    {
      "id": "2102667994233008129",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-23T15:54:50.163243"
    },
    {
      "id": "2104513773144080386",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-28T18:09:18.115398"
    },
    {
      "id": "2106407176677064705",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-03T23:33:00.728319"
    },
    {
      "id": "2115091958430318593",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-27T22:43:14.025039"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：当前不涉及（条件见下）。
- 后端切入点：暂不涉及；优先复用日期字段，由前端计算星期，特殊工作日规则另行确认。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：周视图和月视图均标记周六、周日，保证颜色外还有可识别提示。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2102667994228813825`；长期同步方式待定。
- 待确认：仅公历周末还是要考虑调休、节假日？
- [ ] 建议验收：周/月切换、跨月及周日边界均正确显示周末。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2085763844628758529"></a>

### 增加看病金额纪录（2085763844628758529）

- 看板状态：进行中（`IN_PROGRESS`）；优先级：`MEDIUM`；数据版本：`3`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2085763844628758529",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_HEALTH_RECORD",
  "appName": "健康",
  "type": "REQUIREMENT",
  "title": "增加看病金额纪录",
  "description": "自动同步账单",
  "priority": "MEDIUM",
  "status": "IN_PROGRESS",
  "version": "3",
  "createdAt": "2026-08-08T00:23:46.831189",
  "updatedAt": "2026-10-04T23:55:05.902807",
  "progressLogs": [
    {
      "id": "2085763844637147138",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-08T00:23:46.831189"
    },
    {
      "id": "2085763876715184130",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-08T00:23:54.483179"
    },
    {
      "id": "2106775122729467905",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-04T23:55:05.902807"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：已有 HealthVisitBillSyncService，核对看病金额与账单的关联、事务、更新/删除同步和幂等性。
- 代码定位：[gak-health-record](../gak-modules/gak-health-record)；现有接口入口 `/health-records`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：就诊记录录入金额并展示关联账单，避免重复人工记账。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2085763844628758529`；长期同步方式待定。
- 待确认：退款、零金额、支付方式和账单分类采用什么规则？
- [ ] 建议验收：新增、修改、删除就诊金额时关联账单按规则更新且无重复，用户数据隔离。
- 实施与验证记录：线上标记进行中；本地已有相关入口，实际完成程度及剩余工作待联调。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2083732196450922497"></a>

### 将当前系统封装成APP（2083732196450922497）

- 看板状态：已规划（`PLANNED`）；优先级：`LOW`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2083732196450922497",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_NEW_APPLICATION",
  "appName": "新应用",
  "type": "REQUIREMENT",
  "title": "将当前系统封装成APP",
  "description": "每次连接局域网可以同步数据，支持iOS和安卓",
  "priority": "LOW",
  "status": "PLANNED",
  "version": "4",
  "createdAt": "2026-08-02T09:50:44.16438",
  "updatedAt": "2026-10-04T23:14:01.091372",
  "progressLogs": [
    {
      "id": "2083732196463505410",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T09:50:44.16438"
    },
    {
      "id": "2083893323654787073",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T20:30:59.880605"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：跨模块评估离线数据版本、增量同步、删除标记及冲突处理，现有在线 API 不等于离线同步协议。
- 代码定位：[gak-travel-record](../gak-modules/gak-travel-record)；现有接口入口 `/travel-records`（需结合 Controller 核对本条所需的具体方法与字段）。
- 范围说明：此项涉及全系统，行程模块仅作数据同步示例入口；当前没有据此确定移动端技术栈或全系统离线协议。
- 跨端配合：先确定 iOS/安卓容器或跨平台方案、离线缓存和连接局域网后的同步入口。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2083732196450922497`；长期同步方式待定。
- 待确认：需要覆盖哪些应用？双向还是单向同步、后台同步条件及多设备冲突规则未明确。
- [ ] 建议验收：两端设备离线编辑后恢复局域网能按确认规则同步，冲突可解释且数据不丢失。
- 实施与验证记录：线上标记已规划；上述分析是候选实现方向，尚未开始本次开发。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2084458213766037505"></a>

### 增加最新资讯（2084458213766037505）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`5`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2084458213766037505",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WOW_CHARACTER",
  "appName": "WoW角色统计",
  "type": "REQUIREMENT",
  "title": "增加最新资讯",
  "description": "记录当前版本所有职业专精攻略，如天赋、属性、BIS等",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "5",
  "createdAt": "2026-08-04T09:55:40.123685",
  "updatedAt": "2026-10-04T13:50:04.739648",
  "progressLogs": [
    {
      "id": "2084458213778620417",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-04T09:55:40.123685"
    },
    {
      "id": "2084651286475276289",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-04T22:42:52.299518"
    },
    {
      "id": "2087566801201553410",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T23:48:05.178047"
    },
    {
      "id": "2106622864616292354",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-10-04T13:50:04.739648"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对职业专精攻略模型、赛季/版本关联及天赋、属性、BIS 结构。
- 代码定位：[gak-wow-character](../gak-modules/gak-wow-character)；现有接口入口 `/wow-characters`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：按当前版本、职业与专精切换攻略并显示版本信息。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2084458213766037505`；长期同步方式待定。
- 待确认：内容来源、更新责任和授权范围未说明，不自动抓取外部攻略。
- [ ] 建议验收：不同职业专精内容互不混淆，旧版本内容不会冒充当前攻略。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2100878548641787905"></a>

### 未完成的工作内容增加完成按钮（2100878548641787905）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`3`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2100878548641787905",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "未完成的工作内容增加完成按钮",
  "description": "新增日志时，可将待选的未完成的工作手动完成。",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "3",
  "createdAt": "2026-09-18T17:24:13.084642",
  "updatedAt": "2026-09-23T15:10:39.971184",
  "progressLogs": [
    {
      "id": "2100878548717285377",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-18T17:24:13.084642"
    },
    {
      "id": "2101227894465900545",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-19T16:32:23.611996"
    },
    {
      "id": "2102656878522101761",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-23T15:10:39.971184"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对未完成内容的完成操作是否更新原工作项，检查归属及状态幂等。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：在新增日志的未完成工作候选中提供完成按钮，操作后更新候选。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2100878548641787905`；长期同步方式待定。
- 待确认：完成动作是否同时生成当日日志，是否允许撤销？
- [ ] 建议验收：手动完成一项后不再作为未完成候选，其他任务不受影响。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2098006733055393794"></a>

### 消费类型增加养娃分类（2098006733055393794）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2098006733055393794",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_PERSONAL_BILLS",
  "appName": "个人账单",
  "type": "REQUIREMENT",
  "title": "消费类型增加养娃分类",
  "description": "另外 支付方式等字段要重新梳理优化下",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-09-10T19:12:38.892367",
  "updatedAt": "2026-09-16T00:10:37.141031",
  "progressLogs": [
    {
      "id": "2098006733063782402",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-10T19:12:38.892367"
    },
    {
      "id": "2099178181697462274",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-14T00:47:33.986149"
    },
    {
      "id": "2099178667490140162",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-14T00:49:29.838848"
    },
    {
      "id": "2099893659182784514",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-16T00:10:37.141031"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对养娃分类与支付方式的字典配置及旧账单兼容，避免硬编码分类 ID。
- 代码定位：[gak-personal-bills](../gak-modules/gak-personal-bills)；现有接口入口 `/personal-bills`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：账单表单和筛选展示养娃分类，统一支付方式选项。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2098006733055393794`；长期同步方式待定。
- 待确认：支付方式重新梳理的目标清单和历史映射未提供。
- [ ] 建议验收：新增养娃账单后按类别查询和汇总正确，旧账单仍显示原支付方式。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2085752034875158530"></a>

### 本周统计中人天去除请假（2085752034875158530）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`5`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2085752034875158530",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "本周统计中人天去除请假",
  "description": "1.本周统计中人天去除请假或区分显示\n2.新增请假项目，周报自动统计请假时间。",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "5",
  "createdAt": "2026-08-07T23:36:51.17096",
  "updatedAt": "2026-09-16T00:10:25.265024",
  "progressLogs": [
    {
      "id": "2085752034887741442",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-07T23:36:51.17096"
    },
    {
      "id": "2086839417413001217",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-10T23:37:43.338305"
    },
    {
      "id": "2088279791660949506",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-14T23:01:15.340285"
    },
    {
      "id": "2099893609379618817",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-16T00:10:25.265024"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：分开计算工作人天与请假人天，核对周报汇总及请假项目识别。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：本周统计明确区分工作与请假，周报显示请假时间。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2085752034875158530`；长期同步方式待定。
- 待确认：原文允许去除或区分，最终展示方案、小时到人天的换算需确认。
- [ ] 建议验收：含工作和请假的样本周统计不重复累计，请假时长可核对。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2096177538321227777"></a>

### 增加消息通知功能（2096177538321227777）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2096177538321227777",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_NEW_APPLICATION",
  "appName": "新应用",
  "type": "REQUIREMENT",
  "title": "增加消息通知功能",
  "description": "可结合待办列表等应用",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-09-05T18:04:04.884511",
  "updatedAt": "2026-09-14T23:24:12.543236",
  "progressLogs": [
    {
      "id": "2096177538329616386",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-05T18:04:04.884511"
    },
    {
      "id": "2096258397744631810",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-05T23:25:23.261686"
    },
    {
      "id": "2096263062411907073",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-05T23:43:55.398961"
    },
    {
      "id": "2099519591920926721",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-09-14T23:24:12.543236"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：已有消息模块，核对通知发送、收件人、未读及业务事件集成；不将已有消息中心视作已接入待办。
- 代码定位：[gak-message](../gak-modules/gak-message)；现有接口入口 `/messages`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：检查消息中心、未读提示和跳转相关应用。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2096177538321227777`；长期同步方式待定。
- 待确认：优先接入哪些待办事件和触发时机，是否包含到期提醒？
- [ ] 建议验收：目标用户收到通知并可标记已读，其他用户不可读取，跳转正确。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2087212249114730497"></a>

### 增加赛季说明并关联相应数据（2087212249114730497）

- 看板状态：已完成（`COMPLETED`）；优先级：`HIGH`；数据版本：`5`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2087212249114730497",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WOW_CHARACTER",
  "appName": "WoW角色统计",
  "type": "REQUIREMENT",
  "title": "增加赛季说明并关联相应数据",
  "description": null,
  "priority": "HIGH",
  "status": "COMPLETED",
  "version": "5",
  "createdAt": "2026-08-12T00:19:13.375151",
  "updatedAt": "2026-08-13T01:30:58.069448",
  "progressLogs": [
    {
      "id": "2087212249127313410",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T00:19:13.375151"
    },
    {
      "id": "2087212308694818817",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T00:19:27.57704"
    },
    {
      "id": "2087566265735733249",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T23:45:57.502063"
    },
    {
      "id": "2087592692185657346",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-13T01:30:58.069448"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对赛季说明与角色、装备、周常等相关数据的赛季隔离与关联。
- 代码定位：[gak-wow-character](../gak-modules/gak-wow-character)；现有接口入口 `/wow-characters`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：展示赛季说明并让相应数据随赛季切换。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2087212249114730497`；长期同步方式待定。
- 待确认：哪些数据必须关联赛季，赛季边界和维护方式未列明。
- [ ] 建议验收：切换赛季后说明和相关数据一致，历史赛季仍可查看。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2087212102922264578"></a>

### 记录历史低保（2087212102922264578）

- 看板状态：已完成（`COMPLETED`）；优先级：`HIGH`；数据版本：`5`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2087212102922264578",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WOW_CHARACTER",
  "appName": "WoW角色统计",
  "type": "REQUIREMENT",
  "title": "记录历史低保",
  "description": null,
  "priority": "HIGH",
  "status": "COMPLETED",
  "version": "5",
  "createdAt": "2026-08-12T00:18:38.517899",
  "updatedAt": "2026-08-13T01:30:50.178115",
  "progressLogs": [
    {
      "id": "2087212102930653186",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T00:18:38.517899"
    },
    {
      "id": "2087212277728272386",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T00:19:20.185053"
    },
    {
      "id": "2087566381490135042",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T23:46:25.110878"
    },
    {
      "id": "2087592659172290561",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-13T01:30:50.178115"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对每周低保快照与赛季历史存储，避免每周刷新删除历史。
- 代码定位：[gak-wow-character](../gak-modules/gak-wow-character)；现有接口入口 `/wow-characters`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：提供历史周选择和低保明细展示。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2087212102922264578`；长期同步方式待定。
- 待确认：历史保留期限、周标识和展示字段需确认。
- [ ] 建议验收：新周更新后旧周低保仍可查，跨赛季不串数据。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2085031128120963073"></a>

### 需求看板增加问题记录（2085031128120963073）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2085031128120963073",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_CALCULATOR",
  "appName": "计算器",
  "type": "REQUIREMENT",
  "title": "需求看板增加问题记录",
  "description": "用户反馈Bug",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-08-05T23:52:13.604557",
  "updatedAt": "2026-08-12T00:00:09.181613",
  "progressLogs": [
    {
      "id": "2085031128129351681",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:52:13.604557"
    },
    {
      "id": "2085752180144877569",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-07T23:37:25.805172"
    },
    {
      "id": "2086848573263380482",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-11T00:14:06.291235"
    },
    {
      "id": "2087207450036600833",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T00:00:09.181613"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：保留原 appCode=APP_CALCULATOR；实际定位看板 RequirementType.BUG 和创建/筛选契约。
- 代码定位：[gak-requirement-board](../gak-modules/gak-requirement-board)；现有接口入口 `/requirement-items`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：实际定位 RequirementBoard，检查需求/Bug 类型选择、筛选和详情。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2085031128120963073`；长期同步方式待定。
- 待确认：需要哪些 Bug 专有字段？目前原文仅说明用户反馈 Bug。
- [ ] 建议验收：Bug 可提交并按类型筛选，历史需求类型不被错误改变。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2085031337852940289"></a>

### 需求看板所属应用增加系统应用/需求看版本身（2085031337852940289）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2085031337852940289",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_CALCULATOR",
  "appName": "计算器",
  "type": "REQUIREMENT",
  "title": "需求看板所属应用增加系统应用/需求看版本身",
  "description": null,
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-08-05T23:53:03.610683",
  "updatedAt": "2026-08-12T00:00:00.461109",
  "progressLogs": [
    {
      "id": "2085031337861328898",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:53:03.610683"
    },
    {
      "id": "2085376208103026689",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-06T22:43:27.084118"
    },
    {
      "id": "2086848640896532482",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-11T00:14:22.416919"
    },
    {
      "id": "2087207413508407298",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-12T00:00:00.461109"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：保留原计算器分类；核对 listApps 合并的系统应用与看板自身编码。
- 代码定位：[gak-requirement-board](../gak-modules/gak-requirement-board)；现有接口入口 `/requirement-items`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：看板所属应用选择覆盖系统应用和看板本身，列表/编辑选项一致。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2085031337852940289`；长期同步方式待定。
- 待确认：系统应用的完整清单与是否纠正三条历史分类需确认。
- [ ] 建议验收：可用正确的系统应用编码提交并回显，旧分类历史记录仍可读取。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2083032384406638593"></a>

### 每周低保自动更新（2083032384406638593）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2083032384406638593",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WOW_CHARACTER",
  "appName": "WoW角色统计",
  "type": "REQUIREMENT",
  "title": "每周低保自动更新",
  "description": "删除上一周低保情况，新建本周低保数据",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-31T11:29:55.969192",
  "updatedAt": "2026-08-11T00:11:52.712155",
  "progressLogs": [
    {
      "id": "2083032384419221505",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-31T11:29:55.969192"
    },
    {
      "id": "2083226109877911554",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:19:43.718595"
    },
    {
      "id": "2086839565580984322",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-10T23:38:18.694321"
    },
    {
      "id": "2086848013034389505",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-11T00:11:52.712155"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：周切换需幂等、事务化并保留已要求的历史快照，不能简单删除所有旧周数据。
- 代码定位：[gak-wow-character](../gak-modules/gak-wow-character)；现有接口入口 `/wow-characters`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：周切换后刷新当前低保，同时允许查看历史。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2083032384406638593`；长期同步方式待定。
- 待确认：与“记录历史低保”存在字面冲突，需确认删除指清空当前周视图还是物理删除；重置星期/时区待定。
- [ ] 建议验收：重复触发同一周不重复建数据，新周数据独立且旧周可查。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2085178806888837121"></a>

### 禅道号绑定在具体工作内容上（2085178806888837121）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2085178806888837121",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "禅道号绑定在具体工作内容上",
  "description": null,
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-08-06T09:39:02.968278",
  "updatedAt": "2026-08-08T00:22:01.01734",
  "progressLogs": [
    {
      "id": "2085178806893031425",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-06T09:39:02.968278"
    },
    {
      "id": "2085376150817222657",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-06T22:43:13.425192"
    },
    {
      "id": "2085377307300081665",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-06T22:47:49.153711"
    },
    {
      "id": "2085763400846229505",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-08T00:22:01.01734"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：禅道号应关联具体工作项，核对旧项目级数据迁移及周报聚合。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：工作内容行编辑禅道号，详情和周报按明细显示。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2085178806888837121`；长期同步方式待定。
- 待确认：一项工作能否绑定多个号，历史号如何分配？
- [ ] 建议验收：同项目两项工作绑定不同禅道号，保存及周报显示均正确。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2082126026334556161"></a>

### 增加宏管理（2082126026334556161）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082126026334556161",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WOW_CHARACTER",
  "appName": "WoW角色统计",
  "type": "REQUIREMENT",
  "title": "增加宏管理",
  "description": "增加角色专用宏和通用宏的管理",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-28T23:28:23.365557",
  "updatedAt": "2026-08-05T23:44:16.289076",
  "progressLogs": [
    {
      "id": "2082126026338750466",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-28T23:28:23.365557"
    },
    {
      "id": "2083226371170467841",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:20:46.016803"
    },
    {
      "id": "2085020696250888194",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:10:46.451758"
    },
    {
      "id": "2085029126179663873",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:44:16.289076"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对通用宏与角色专用宏的范围、归属及内容存储，禁止执行宏文本。
- 代码定位：[gak-wow-character](../gak-modules/gak-wow-character)；现有接口入口 `/wow-characters`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：提供宏编辑、复制与角色/通用分类入口。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082126026334556161`；长期同步方式待定。
- 待确认：宏长度、版本、共享范围与导入导出要求待确认。
- [ ] 建议验收：角色宏和通用宏可区分且刷新后持久化，复制内容保留换行。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2082128011146317825"></a>

### 增加听音识曲（2082128011146317825）

- 看板状态：不采纳（`DECLINED`）；优先级：`LOW`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082128011146317825",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_INSTRUMENT_PRACTICE",
  "appName": "随身乐器",
  "type": "REQUIREMENT",
  "title": "增加听音识曲",
  "description": "增加听音识曲功能，并保存为录音",
  "priority": "LOW",
  "status": "DECLINED",
  "version": "4",
  "createdAt": "2026-07-28T23:36:16.58249",
  "updatedAt": "2026-08-05T23:10:14.066039",
  "progressLogs": [
    {
      "id": "2082128011154706433",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-28T23:36:16.58249"
    },
    {
      "id": "2083226449146773505",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:21:04.607787"
    },
    {
      "id": "2085020560414158849",
      "status": "DECLINED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:10:14.066039"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：仅保留，当前不实施。
- 后端切入点：当前不采纳，不新增识曲服务；仅保留录音存储入口供未来重新评估。
- 代码定位：[gak-instrument-practice](../gak-modules/gak-instrument-practice)；现有接口入口 `/instrument-practice/takes`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：当前不采纳，不新增识曲交互；未来需区分麦克风录音和曲目识别。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082128011146317825`；长期同步方式待定。
- 待确认：不采纳进度备注为空，原因与重新评估条件未知。
- [ ] 建议验收：若未来重新采纳，识别结果与录音关联并正确处理未识别结果；本次不执行。
- 实施与验证记录：线上标记不采纳；本次保留历史，不安排实现。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2083893208999292930"></a>

### 每种乐器增加背景（2083893208999292930）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2083893208999292930",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_INSTRUMENT_PRACTICE",
  "appName": "随身乐器",
  "type": "REQUIREMENT",
  "title": "每种乐器增加背景",
  "description": "使用image2生成",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-08-02T20:30:32.543405",
  "updatedAt": "2026-08-05T23:05:40.961594",
  "progressLogs": [
    {
      "id": "2083893209011875842",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T20:30:32.543405"
    },
    {
      "id": "2083893275307044866",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T20:30:48.3539"
    },
    {
      "id": "2085018466182201345",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:01:54.762545"
    },
    {
      "id": "2085019414966513666",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-05T23:05:40.961594"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：当前不涉及（条件见下）。
- 后端切入点：暂不涉及，背景资源优先由前端静态资源管理；如需动态配置再明确接口。
- 代码定位：[gak-instrument-practice](../gak-modules/gak-instrument-practice)；现有接口入口 `/instrument-practice/takes`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：按乐器绑定背景图，核对尺寸、加载和文字/琴键对比度。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2083893208999292930`；长期同步方式待定。
- 待确认：原文 image2 是生成工具要求，具体画面、比例和素材权利待确认。
- [ ] 建议验收：不同乐器背景正确，切换无错图，图片未加载仍可演奏。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2083474929407258625"></a>

### 录音片段增加到30（2083474929407258625）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2083474929407258625",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_INSTRUMENT_PRACTICE",
  "appName": "随身乐器",
  "type": "REQUIREMENT",
  "title": "录音片段增加到30",
  "description": null,
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-08-01T16:48:26.91665",
  "updatedAt": "2026-08-02T21:35:32.299418",
  "progressLogs": [
    {
      "id": "2083474929419841537",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T16:48:26.91665"
    },
    {
      "id": "2083892816508907522",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T20:28:58.966425"
    },
    {
      "id": "2083908455523647490",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T21:31:07.587993"
    },
    {
      "id": "2083909565760110594",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T21:35:32.299418"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：检查录音片段数量限制是否涉及服务端校验、排序与存储清理。
- 代码定位：[gak-instrument-practice](../gak-modules/gak-instrument-practice)；现有接口入口 `/instrument-practice/takes`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：核对录音列表容量和达到上限后的提示，不自动删除未确认片段。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2083474929407258625`；长期同步方式待定。
- 待确认：30 指条数还是秒数？按用户、乐器或会话计数？
- [ ] 建议验收：第30个片段可保留并跨次加载，超限行为符合确认规则。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2083001325350637569"></a>

### 搜索栏引用应用下拉看不全（2083001325350637569）

- 看板状态：已完成（`COMPLETED`）；优先级：`HIGH`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2083001325350637569",
  "creatorUserId": "900000000000000001",
  "creatorName": "系统管理员",
  "appCode": "APP_DATA_DICTIONARY",
  "appName": "数据字典",
  "type": "REQUIREMENT",
  "title": "搜索栏引用应用下拉看不全",
  "description": null,
  "priority": "HIGH",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-31T09:26:30.909442",
  "updatedAt": "2026-08-02T21:35:22.466327",
  "progressLogs": [
    {
      "id": "2083001325359026177",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "900000000000000001",
      "operatorName": "系统管理员",
      "createdAt": "2026-07-31T09:26:30.909442"
    },
    {
      "id": "2083226328665391106",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:20:35.883262"
    },
    {
      "id": "2083908899742384130",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T21:32:53.508761"
    },
    {
      "id": "2083909524517519361",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T21:35:22.466327"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：当前不涉及（条件见下）。
- 后端切入点：暂不涉及；若接口缺项再核对引用应用选项返回完整性与权限。
- 代码定位：[gak-data-dictionary](../gak-modules/gak-data-dictionary)；现有接口入口 `/system/dictionaries`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：检查搜索区下拉高度、滚动、截断与弹层遮挡，长名称保持可识别。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2083001325350637569`；长期同步方式待定。
- 待确认：需要复现具体视口与选项，区分显示截断与接口缺项。
- [ ] 建议验收：桌面和移动端能选择全部合法引用应用，选中后筛选正确。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2083206669905514497"></a>

### 数据迁移应用bug（2083206669905514497）

- 看板状态：已完成（`COMPLETED`）；优先级：`HIGH`；数据版本：`3`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2083206669905514497",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_CALCULATOR",
  "appName": "计算器",
  "type": "REQUIREMENT",
  "title": "数据迁移应用bug",
  "description": "导出数据失败",
  "priority": "HIGH",
  "status": "COMPLETED",
  "version": "3",
  "createdAt": "2026-07-31T23:02:28.870205",
  "updatedAt": "2026-08-02T21:14:19.073992",
  "progressLogs": [
    {
      "id": "2083206669909708801",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-31T23:02:28.870205"
    },
    {
      "id": "2083226033151508481",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:19:25.425734"
    },
    {
      "id": "2083904225513410561",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T21:14:19.073992"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：保留原计算器分类，实际追踪数据迁移任务、归档生成与下载链路，不读取无关业务数据。
- 代码定位：[gak-data-migration](../gak-modules/gak-data-migration)；现有接口入口 `/system/data-migrations`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：实际定位 DataMigration 的导出任务状态、错误反馈和文件下载。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2083206669905514497`；长期同步方式待定。
- 待确认：缺少失败资源类型、错误提示、版本和复现步骤，不能仅凭标题确认根因。
- [ ] 建议验收：有权限的数据可成功导出并下载，失败有原因且不会留下伪成功任务。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2082127036641726465"></a>

### 增加琵琶（2082127036641726465）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082127036641726465",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_INSTRUMENT_PRACTICE",
  "appName": "随身乐器",
  "type": "REQUIREMENT",
  "title": "增加琵琶",
  "description": "增加琵琶的支持",
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-28T23:32:24.242552",
  "updatedAt": "2026-08-02T20:31:09.923268",
  "progressLogs": [
    {
      "id": "2082127036650115074",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-28T23:32:24.242552"
    },
    {
      "id": "2083226411989434369",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:20:55.748587"
    },
    {
      "id": "2083233259803082753",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:48:08.395212"
    },
    {
      "id": "2083893365778182146",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T20:31:09.923268"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：当前不涉及（条件见下）。
- 后端切入点：暂不涉及新服务；如需保存琵琶录音，复用现有乐器片段接口并核对乐器标识。
- 代码定位：[gak-instrument-practice](../gak-modules/gak-instrument-practice)；现有接口入口 `/instrument-practice/takes`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：检查琵琶入口、音源、演奏表面及录音关联。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082127036641726465`；长期同步方式待定。
- 待确认：音域、奏法与音源真实性要求未提供。
- [ ] 建议验收：可选琵琶且交互发声正常，已支持的录音流程能保存并播放。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2083109879696936961"></a>

### 周报统计各个项目增加总人天和禅道号（2083109879696936961）

- 看板状态：已完成（`COMPLETED`）；优先级：`MEDIUM`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2083109879696936961",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "周报统计各个项目增加总人天和禅道号",
  "description": null,
  "priority": "MEDIUM",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-31T16:37:52.286171",
  "updatedAt": "2026-08-02T20:27:20.079999",
  "progressLogs": [
    {
      "id": "2083109879701131265",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-31T16:37:52.286171"
    },
    {
      "id": "2083226293122859010",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:20:27.409161"
    },
    {
      "id": "2083734034252328961",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T09:58:02.317726"
    },
    {
      "id": "2083892401771933697",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-02T20:27:20.079999"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：周报按项目汇总明细人天，同时保留各项禅道号，并与新的人天统计口径协调。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：周报显示项目总人天与禅道号，长内容可读且复制不遗漏。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2083109879696936961`；长期同步方式待定。
- 待确认：禅道号去重排序规则、请假是否计入总额待确认。
- [ ] 建议验收：同项目多项工作正确合计人天，禅道号按确认规则完整输出。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2082126782060056578"></a>

### 增加混音功能（2082126782060056578）

- 看板状态：已规划（`PLANNED`）；优先级：`MEDIUM`；数据版本：`2`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082126782060056578",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_INSTRUMENT_PRACTICE",
  "appName": "随身乐器",
  "type": "REQUIREMENT",
  "title": "增加混音功能",
  "description": "可讲多种乐器的录音进行专业的混音",
  "priority": "MEDIUM",
  "status": "PLANNED",
  "version": "2",
  "createdAt": "2026-07-28T23:31:23.545545",
  "updatedAt": "2026-08-01T00:21:11.927935",
  "progressLogs": [
    {
      "id": "2082126782068445186",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-28T23:31:23.545545"
    },
    {
      "id": "2083226479849078786",
      "status": "PLANNED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:21:11.927935"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：若需持久化混音工程或成品，明确轨道/片段关联和存储；本地混音可先复用录音查询接口。
- 代码定位：[gak-instrument-practice](../gak-modules/gak-instrument-practice)；现有接口入口 `/instrument-practice/takes`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：评估 Web Audio 多轨对齐、音量、裁剪与合成导出，明确专业混音的实际范围。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082126782060056578`；长期同步方式待定。
- 待确认：专业混音是否含效果器、轨道自动化和工程保存？音频格式/时长/设备上限待定。
- [ ] 建议验收：至少两种乐器录音可对齐混合，回放和导出内容一致且原录音保留。
- 实施与验证记录：线上标记已规划；上述分析是候选实现方向，尚未开始本次开发。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2082125286803263490"></a>

### 复制功能（2082125286803263490）

- 看板状态：已完成（`COMPLETED`）；优先级：`HIGH`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082125286803263490",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "复制功能",
  "description": "可以复制未完成的工作内容",
  "priority": "HIGH",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-28T23:25:27.046416",
  "updatedAt": "2026-08-01T00:19:01.560374",
  "progressLogs": [
    {
      "id": "2082125286811652098",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-28T23:25:27.046416"
    },
    {
      "id": "2082865000404054018",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-31T00:24:48.512086"
    },
    {
      "id": "2083225933050249217",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:19:01.560374"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：复用未完成项查询，明确复制是新建明细而非移动原记录，避免共享可变状态。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：选择未完成工作后带入新日志，允许调整内容再保存。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082125286803263490`；长期同步方式待定。
- 待确认：复制后源任务是否同步完成/关联，复制哪些字段？
- [ ] 建议验收：复制后原记录保留，修改新条目不影响源条目，已完成项不进入未完成候选。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

<a id="req-2082125404176666626"></a>

### 工作内容增加是否完成状态（2082125404176666626）

- 看板状态：已完成（`COMPLETED`）；优先级：`HIGH`；数据版本：`4`。
<details>
<summary>来源原始数据（含完整进度记录）</summary>

```json
{
  "id": "2082125404176666626",
  "creatorUserId": "2025813017066385409",
  "creatorName": "朱昊",
  "appCode": "APP_WORK_LOG",
  "appName": "工作日志",
  "type": "REQUIREMENT",
  "title": "工作内容增加是否完成状态",
  "description": null,
  "priority": "HIGH",
  "status": "COMPLETED",
  "version": "4",
  "createdAt": "2026-07-28T23:25:55.031837",
  "updatedAt": "2026-08-01T00:18:43.016358",
  "progressLogs": [
    {
      "id": "2082125404180860929",
      "status": "PENDING_REVIEW",
      "remark": "提交需求",
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-28T23:25:55.031837"
    },
    {
      "id": "2082863627549634562",
      "status": "IN_PROGRESS",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-07-31T00:19:21.187213"
    },
    {
      "id": "2083225855292047361",
      "status": "COMPLETED",
      "remark": null,
      "operatorUserId": "2025813017066385409",
      "operatorName": "朱昊",
      "createdAt": "2026-08-01T00:18:43.016358"
    }
  ]
}
```

</details>

#### 开发分析与建议验收

- 本端涉及情况：涉及。
- 后端切入点：核对工作项完成状态的持久化和默认值，统一未完成查询、复制及周报语义。
- 代码定位：[gak-worklog](../gak-modules/gak-worklog)；现有接口入口 `/work-logs`（需结合 Controller 核对本条所需的具体方法与字段）。
- 跨端配合：工作内容行可设置完成状态，列表与详情一致展示。
- 配套记录：另一仓库 `docs/user-board-requirements.md` 中相同 ID `2082125404176666626`；长期同步方式待定。
- 待确认：工作项与跨日任务是否是同一实体，撤销完成规则待确认。
- [ ] 建议验收：新增/编辑完成状态后刷新不丢失，未完成列表与状态一致。
- 实施与验证记录：线上标记已完成；本次只归档需求，未重新验收，不宣称本地代码已完整覆盖。本次仅更新文档，未修改业务代码、未执行这些验收用例、未回写看板状态。

## 后端定位与补充重点

需求所属业务模块由条目的 `appCode` 和实际代码确定。后端分析重点记录接口契约、业务规则、权限与归属、事务、数据结构和兼容性；涉及数据库时注明 schema / 升级 SQL 及验证方式。

看板数据本身的源码入口：

- [Controller](../gak-modules/gak-requirement-board/src/main/java/com/gak/requirementboard/controller/RequirementBoardController.java)：接口前缀 `/requirement-items`。
- [Service](../gak-modules/gak-requirement-board/src/main/java/com/gak/requirementboard/service/RequirementBoardService.java)：查询、编辑权限、进度记录与版本冲突处理。
- [DTO](../gak-modules/gak-requirement-board/src/main/java/com/gak/requirementboard/dto)、[VO](../gak-modules/gak-requirement-board/src/main/java/com/gak/requirementboard/vo)、[枚举](../gak-modules/gak-requirement-board/src/main/java/com/gak/requirementboard/enums)：字段和取值以当前源码为准。
- [schema.sql](../gak-start/src/main/resources/schema.sql)：`gak_requirement`、`gak_requirement_progress_log`。
- [服务测试](../gak-modules/gak-requirement-board/src/test/java/com/gak/requirementboard/service/RequirementBoardServiceTest.java)：看板业务规则的既有测试入口。

现有列表 `GET /requirement-items` 为分页数据，详情 `GET /requirement-items/{id}` 包含进度记录；浏览器请求另带 `/api` 代理前缀。本次已使用列表及详情接口做一次性读取；长期同步机制尚未确定。

## 工作日志联合处理验证（2026-11-04）

- 覆盖看板 ID：2115342230935191554、2115342806129459202、2117073331435950082、2102656765187813377、2102666685211701249、2102658692172705794。
- 后端：`mvn -pl gak-modules/gak-worklog -am test -Dtest=WorkLogServiceTest -Dsurefire.failIfNoSpecifiedTests=false` 通过，37 项测试；覆盖同项目追加保留旧 ID/状态、条目投入汇总、非法/缺失投入、每日总额和当天基本信息同步等。属于服务单测及相关模块编译，尚未做真实数据库和 HTTP 联调。
- 前端：Node 单测 116/116 通过；工作日志页面及快速新增针对性组件测试 34/34 通过；全量组件 215 通过、1 跳过、2 失败。两项失败均为未改动的随身乐器测试，仍按 10 段上限断言，而当前实现支持 30 段。`npm run build` 通过。
- 浏览器：实际 App 外壳和 WorkLog 页面，接口使用测试适配器，不写真实日志。1440×1000 桌面和 390×844 手机宽度下，两条内容 0.3/0.2 汇总为 0.5；表单无横向溢出，手机可滚动到两条人天输入。截图位于工作区 `.local/worklog-qa/`。未使用真实手机 Safari。
- 快速新增：已检查 Home.vue 的入口和权限过滤，无需改动入口；QuickCreateDialog.vue 与 quickCreateRegistry.js 已同步条目投入、请假空内容、前一天及当天默认值，相关测试通过。
- 上线依赖：后端 `schema.sql` 为条目表幂等新增可空 `person_day` 列，应先部署后端，再部署前端。历史数据不回填。2026-11-04 已部署 NAS：后端和前端镜像标签均为 worklog-20261104；首页、登录公钥接口返回 HTTP 200，数据库 person_day 列存在。3 条原已规划事项已更新为完成，另 3 条此前已完成。部署前数据库备份位于 NAS backup/before-worklog-20261104.sql.gz。未执行真实业务数据写入验收。

## NAS 发布验证（2026-11-11）

- 前端 `136b9c3`、后端 `d8b3813` 已部署，镜像标签为 `20261111-d8b3813-136b9c3`。已核对入口、工作台前端资源、登录公钥和公开知识接口。
- 部署前备份了 PostgreSQL，已执行系统异常日志与工作台偏好表的增量迁移。前后端已重启，数据库持续运行。工作台偏好接口已验证未登录时返回 HTTP 401，登录后读写尚待验收。
- 后端 Maven 打包通过，跳过单测。前端生产构建和 168 项 Node 单测通过，组件测试 472 项通过、1 项跳过、2 项失败。两项失败均为随身乐器录音上限测试，旧版 `85940dc` 也可复现，测试仍按 10 段断言，当前实现上限为 30 段。
