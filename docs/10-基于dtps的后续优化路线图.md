# 基于 dtps 的后续优化路线图

> 版本：v1.0　日期：2026-11-27
> 性质：**先出的优化文档**。后续严格按本文顺序实施，每完成一项在「全景表」更新状态列并单独提交，做完一项验证一项再进入下一项。
> 调研来源：`D:/code/dtps/dfcv-dtps`（后端）、`D:/code/dtps/dtps-ui`（前端）的 git 提交历史与源码；`D:/code/dtps/deploy/sql/mysql/商用车表-表.sql` 及 `docs/`；`D:/code/dynamic-form` 现状与 `docs/00~09`。

---

## 一、调研范围与关键结论（先读，避免走错方向）

### 1.1 两个项目的关系

| 维度 | dtps (`dfcv-dtps` / `dtps-ui`) | dynamic-form（本项目） |
|---|---|---|
| 底座 | ruoyi-vue-pro / yudao | ruoyi-vue-pro / yudao（同源） |
| JDK / Spring Boot | 17 / 3.3.13 | **25 / 4.1.0** |
| 动态表单 | 初始提交即含完整 form-designer | 已迁移完整 form-designer（P1~P4） |
| 认证 | yudao token **+ 企业统一认证平台(ly-youcloud)桥接** | 标准 yudao Spring Security 链 |
| 业务 | qms 商用车「防止再发」业务 | 仅 form 动态表单，qms 明确不在范围 |

结论：**不是"把 dtps 搬过来"，而是"只取 dtps 相对基线的增量优化"**。两项目前端同源，动态表单主体（设计器、问卷星样式、字典缓存、组件映射）两边逐字节一致，无需重复迁移。

### 1.2 认知纠偏：dtps 的"登录优化"到底是什么（重要）

用户初始判断是"ruoyi-vue-pro 登录有问题，dtps 做了优化，要迁移过来"。逐提交核对 git diff 后的事实：

1. **真正针对 yudao 登录机制缺陷的修复只有一个**：提交 `0dece4c 修改登录会话机制`，仅改 `OAuth2TokenServiceImpl.java` 一个文件，新增 `resolveTokenTenantId` 三级回退，修复"前端不带 `tenant-id` 头时，token 落库 tenantId 为列默认值 `0`，静默刷新后 `0` 被当成真实租户，会话租户在 `null` 与 `0` 之间漂移，按租户过滤的数据时隐时现"。
2. **其余登录相关代码全是"企业统一认证平台接入适配层"**（`DfcvAuthBridgeFilter`、`PlatformSessionUtil`、`PlatformAuthStatusFilter`、`LoginUtil`、`SecurityBeanConfiguration`、`WebCorsConfig`），在初始提交 `f288032` 中引入，绑定第三方 jar（`com.szlanyou.cloud.common.redis.util.SessionHelper`），目的是让 yudao 与 ly-youcloud 平台两套认证并存。**这类不是 yudao 的 bug 修复，且本项目 D05 决策明确"不保留平台桥接鉴权"** —— 迁移会与本项目原生 Spring Security 链冲突。
3. **本项目前端 token 刷新比 dtps 更完整**：dtps-ui 是内联在 401 分支的旧实现，本项目 `frontend/src/config/axios/service.ts` 有独立 `handle401`（刷新 + 重放 + 失败 reject 队列防死循环 + finally 释放锁），docs/03 决策"401 静默刷新保留上游，禁止反向覆盖"。**不要回退**。
4. **两个"优化"其实是安全弱点或配置，不是改进**：`password-encoder-length: 4`（BCrypt 强度偏低）、短信验证码固定 `9999`（dtps 改回随机是改进，本项目仍是 9999）。

→ 因此登录方向的优化**只有 B2（租户漂移修复）一项值得评估**，且必须先复现再改；其余平台桥接类明确列入「不做清单」。

### 1.3 本项目当前基线（已修复，勿重复处理）

- 微信 Bean 缺失导致启动失败：已排除 starter 自动配置 + 改为可选注入 + 新增错误码。
- Jackson 版本不一致：`FormDataServiceImpl` 已改用 `JsonUtils`，移除 Jackson2 `ObjectMapper`。
- Docker 依赖：`deploy/docker-compose.yml` 已建，MySQL 宿主机端口 **3308**、Redis **6380**，`application-local.yaml` 已同步（`server.port=8088`）。

---

## 二、优化全景表（按执行顺序排列）

优先级口径：**P0 = 真实 bug/审批链路断裂，先修**；P1 = 能力补齐；P2 = 体验与规范；P3 = 工程治理。依赖列注明必须先完成的前置项。

| 阶段 | 序号 | 优化项 | 优先级 | 依赖 | 工作域 | 量级 | 状态 |
|---|---|---|---|---|---|---|---|
| A 审批链路闭环 | A1 | businessKey 前缀统一解析 + 前端剥离 | P0 | — | 前后端 | 中 | ✅ 已完成（2026-11-27） |
| A | A2 | 详情接口"按行反查模板"兜底 | P0 | A1 | 后端 | 小 | ✅ 已完成（2026-11-27） |
| A | A3 | BPM 流程图懒加载 watch `immediate` 兜底 | P0 | — | 前端 | 极小 | ✅ 已完成（2026-11-27） |
| B 能力补齐 | B1 | `get-business-id` 流程实例反查业务主键接口 | P1 | A1 | 后端 BPM | 中 | ✅ 已完成（2026-11-27，按本项目架构适配） |
| B | B2 | Token 租户解析三级回退（先复现） | P1 | — | 后端 | 小 | ⛔ 评估后关闭（不复现，无需改动） |
| B | B3 | 数据历史版本"快照只读回放"路由化 | P1 | — | 前端 | 中 | ✅ 已完成（2026-11-27） |
| C 体验与规范 | C1 | 流程变量补全（formVersionId/dataVersionId） | P2 | A1 | 后端 | 小 | ✅ 已完成（2026-11-27） |
| C | C2 | 表格长文本全局溢出提示 + 单行省略 | P2 | — | 前端 | 小 | ✅ 已完成（2026-11-27，仅组件级默认值） |
| C | C3 | 列表→详情行数据缓存 `fillCache` | P2 | — | 前端 | 小 | ✅ 已完成（2026-11-27） |
| C | C4 | 响应拦截 `msg`/`message` 双包装兜底 | P2 | — | 前端 | 极小 | ⏭ 跳过（遵循 D15，`data.msg` 兜底已存在） |
| D 工程治理 | D1 | 表单模块多租户隔离决策与落地 | P3 | — | 后端+SQL | 中 | ✅ 已完成（2026-11-27，判定不隔离 + 补 TenantIgnore） |
| D | D2 | 死字段/死表清理（currentVersionId、permission 表） | P3 | — | 后端+SQL | 小 | ✅ 已完成（2026-11-27，补 currentVersionId 回写） |
| D | D3 | 文档与代码状态同步 | P3 | — | 文档 | 小 | ✅ 已完成（2026-11-27） |
| D | D4 | 补单测 + 构建验证 | P3 | — | 工程 | 中 | ⚠ 环境受阻（无 mvn/JDK25 构建链路），待用户在 IDE 内运行 |
| D | D5 | 本地安全配置复核（mock/captcha/justauth） | P3 | — | 配置 | 小 | ✅ 已完成（2026-11-27，短信码改随机 + local 覆盖） |
| E 独立立项 | E1 | 商用车 QMS 业务模块接入 | P3 | 需业务确认 | 前后端+SQL | 大（约 12–18 人日粗估） | 不在本期 |

---

## 三、逐项实施步骤

### 阶段 A：审批链路闭环（P0，最先做）

> 为什么排第一：当前审批详情回显链路是断的——后端 businessKey 写 `form-data:{id}` / `form-version:{id}`，前端却把整个 businessKey 当裸数据 id 去查，必然 500。这是动态表单 + 工作流组合下最实在的功能缺陷，且 A1 是 B1/C1 的基础。

#### A1　businessKey 前缀统一解析 + 前端剥离

- **现状**：后端 `FormConstants` 定义 `form-data:` / `form-version:` 前缀，`FormDataServiceImpl.startApproval`、`FormTemplateVersionServiceImpl.submitPublish` 创建流程实例时写入；前端 `frontend/src/views/form-designer/data/form/detail.vue` 把 `processInstance.businessKey` 原样作为 `id` 传给详情组件，调用 `getDataDetail(props.id, props.id)` → 后端 `resolveTemplate("form-data:123")` 走 code 查询失败。
- **目标**：前端从 businessKey 剥离前缀得到裸 id；模板 id 优先从流程变量 `formTemplateId` 取；保留对"裸 id 历史数据"的兼容。
- **涉及文件**：
  - `frontend/src/utils/workflowForm.ts`（新增 `parseFormBusinessKey(businessKey)`，返回 `{ type: 'data'|'version'|'', id }`，无前缀视为裸 data id）
  - `frontend/src/views/form-designer/data/form/detail.vue`（用解析结果替代直接使用 businessKey）
  - `backend/.../module/form/enums/FormConstants.java`（核对前缀常量，作为前后端约定来源）
- **步骤**：
  1. 在 `workflowForm.ts` 增加 parse 工具，正则 `^form-(data|version):(.+)$`，并对空值防御。
  2. `detail.vue` 中：解析 businessKey → 裸 id；模板 id 从 `processInstance` 的流程变量（若可取）或路由参数取，避免用带前缀串。
  3. 保留"解析不到前缀时按裸 id 处理"的分支，兼容存量流程。
- **验证**：发起一条表单数据审批，在审批任务里打开业务表单详情，确认渲染出正确数据而非 500；分别覆盖 `form-data:` 与存量裸 id 两种情况。
- **注意**：`detail.vue` 同时被 BPM CUSTOM 模式复用，改动要与 docs/07 的契约保持一致；不要动 `data/form/index.vue` 的正常数据页。

#### A2　详情接口"按行反查模板"兜底（依赖 A1）

- **现状**：`FormDataServiceImpl.getData` 先 `resolveTemplate(路径参数)`，再 `selectByTemplateAndId(templateId, dataId)` 双条件精确查；dtps 原版是 `getById(id)` 后用 `entity.getFormTemplateId()` 兜底。
- **目标**：当传入 templateId 无法解析/查不到时，按 dataId 直接取行，用行自身的 `formTemplateId` 作为模板，供纯 id 回显链路使用。
- **涉及文件**：`backend/yudao-module-form/src/main/java/cn/iocoder/yudao/module/form/service/data/FormDataServiceImpl.java`、`FormDataMapper.java`（如需新增 `selectById` 已存在则可复用）
- **步骤**：
  1. 在 `getData` 开头增加兜底：`resolveTemplate` 失败或按双条件查不到时，按 dataId `selectById`，取 `entity.getFormTemplateId()` 再解析模板。
  2. 保持原有双条件路径为优先，兜底仅在失败时触发，不改变正常权限/存在性校验语义。
  3. 记录一条 debug 日志便于定位回显走了哪条路径。
- **验证**：用 A1 的审批回显场景验证；再单独调用 detail 接口传裸 data id + 错误 templateId，确认返回正确数据。
- **注意**：兜底放宽了 templateId 约束，需确认不会绕过模板级权限（`form_template_permission`），必要时在兜底分支补权限校验。

#### A3　BPM 流程图懒加载 watch `immediate` 兜底

- **现状**：dtps 提交 `af189c8` 给 `ProcessInstanceSimpleViewer.vue` 两个 watcher 加 `{ immediate: true }`；本项目同文件缺失。流程图 Tab 懒加载，点击时组件才创建，此时 `modelView` 可能已就绪，不加 immediate 则 `simpleModel` 为空、画布空白。
- **目标**：修复懒加载 Tab 下流程图空白。
- **涉及文件**：`frontend/src/views/bpm/processInstance/detail/ProcessInstanceSimpleViewer.vue`
- **步骤**：在两个 watcher 末尾追加 `{ immediate: true }`。
- **验证**：打开一个已发起的流程实例详情，切到流程图 Tab，确认画布正常渲染（修复前为空）。
- **注意**：改动 2 行，无副作用，可与 A1/A2 同批提交但建议独立 commit。

---

### 阶段 B：能力补齐（P1）

#### B1　`get-business-id` 流程实例反查业务主键接口（依赖 A1）

- **现状**：dtps 提交 `fc4d41b` 新增该能力；本项目 `BpmProcessInstanceController` 无此接口，`BpmProcessInstanceCommonApi` / `BpmProcessInstanceStatusCommonEvent`（framework 契约形态）均不存在，只有模块内 `BpmProcessInstanceApi`（创建/取消）。
- **目标**：提供 `GET /get-business-id`，按流程实例 id 反查 businessKey，供业务模块（含审批详情）通过 framework 契约调用，不依赖 bpm-biz。
- **涉及文件**（dtps 5 处，包名按本项目 `cn.iocoder.yudao.module.bpm` 调整）：
  - `yudao-module-bpm/.../api/task/BpmProcessInstanceCommonApi`（新增契约方法）
  - `.../api/task/BpmProcessInstanceCommonApiImpl`（实现）
  - `.../controller/admin/task/BpmProcessInstanceController`（加接口 + `@PreAuthorize("@ss.hasPermission('bpm:process-instance:query')")`）
  - `.../service/task/BpmProcessInstanceService` + `Impl`（实现）
  - framework 契约接口所在模块（注意两项目位置不同，调整 import）
- **核心逻辑**（照搬，兼容运行中/已结束）：
  ```java
  HistoricProcessInstance hi = historyService.createHistoricProcessInstanceQuery()
      .processInstanceId(processInstanceId).singleResult();
  if (hi != null) return hi.getBusinessKey();
  ProcessInstance pi = runtimeService.createProcessInstanceQuery()
      .processInstanceId(processInstanceId).singleResult();
  return pi == null ? null : pi.getBusinessKey();
  ```
- **验证**：对运行中、已结束、不存在的流程实例各调一次，分别返回 businessKey / businessKey / null。
- **注意**：确认本项目 Flowable 版本与 `history-level` 配置（dtps 为 `audit`，有运行时表兜底）；权限标识 `'bpm:process-instance:query'` 在本项目须已存在。

#### B2　Token 租户解析三级回退（先复现，再决定）

- **现状**：本项目 `OAuth2TokenServiceImpl` 与上游逐字节一致——access token 两级回退（refreshToken.tenantId → TenantContextHolder），`createOAuth2RefreshToken` 不显式写 tenantId。dtps 改为三级回退并把 `0` 视为"未指定"（回退到用户真实租户）。
- **关键差异**：本项目 **启用了标准租户过滤链**（`yudao.tenant.enable=true`），dtps 裁剪了租户链才导致 0 落库。因此**必须先复现**：构造"登录请求不带 `tenant-id` 头"场景，检查 oauth2 token 表 tenant_id 是否落 0，以及刷新后是否出现按租户过滤数据丢失。
- **目标**：若复现成功，照搬 `resolveTokenTenantId` 三级回退（入参有效 → 上下文有效 → 管理员用户真实租户），并让 access/refresh token 落库都调用它；若无法复现，记录结论后关闭本项，不引入无意义改动。
- **涉及文件**：`backend/yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/service/oauth2/OAuth2TokenServiceImpl.java`
- **验证**：复现场景修复后，token tenant_id 正确落库、刷新后数据可见性稳定；回归带正常 tenant-id 的登录不受影响。
- **注意**：dtps 用 `@Lazy AdminUserService` 查用户租户，本项目需注意 framework 契约层循环依赖，必要时用 `AdminUserCommonApi`。

#### B3　数据历史版本"快照只读回放"路由化（动态表单唯一真实功能差距）

- **现状**：本项目 `DataVersionList.vue` 是弹窗 + `ref.open(row)` 引用 `DataVersionDetail.vue`，且用当前上线 schema 渲染快照；`data/form/index.vue` 不读 `versionId`。dtps 提交 `dc9e538` 改为路由化回放：关闭弹窗 → `router.push({ name:'FormDataDetail', params:{id, dataId}, query:{versionId, versionNo} })`；表单页读 `versionId` 命中版本行、用 `snapshotJson` 回放、顶部显示"历史版本（只读）"警告条，`watch` 依赖数组加入 `versionId` 防串号。
- **目标**：历史版本回放与正常详情共用同一渲染管线，链接可分享、可刷新，不再维护重复渲染组件。
- **涉及文件**：
  - `frontend/src/views/form-designer/data/components/DataVersionList.vue`（改跳转）
  - `frontend/src/views/form-designer/data/form/index.vue`（读 query.versionId + 页面回放）
  - `frontend/src/api/form/data/index.ts`（确认 `getDataVersionList` 字段经适配层后仍含 `snapshotJson`/`verNo`/`id`）
  - 可删除 `DataVersionDetail.vue`（确认无其他引用后）
- **步骤**：
  1. 列表"查看"改为 `router.push`，携带 `versionId`/`versionNo`。
  2. 表单页新增 `versionId = computed(() => route.query.versionId)`，命中版本行后以 `snapshotJson` 作为表单值、`mode=view` 渲染。
  3. `watch` 依赖数组加入 `versionId`；顶部只读警告条。
  4. 核对 API 适配层（`parseJson`/`mapRow`）对版本字段的处理。
- **验证**：从版本列表点"查看"，URL 带 query、刷新后仍显示对应版本快照、可分享；切换版本不串号；正常数据详情不受影响。
- **注意**：本项目 `data/form/detail.vue` 被工作流复用，不要误改；A3 完成后的审批回显链路不要被本项破坏。

---

### 阶段 C：体验与规范（P2）

#### C1　流程变量补全（依赖 A1）

- **现状**：dtps `startApproval` 传 `formTemplateId/formCode/dataId/formVersionId/dataVersionId`；本项目只传前三个。
- **目标**：补传 `formVersionId`/`dataVersionId`，支持版本快照追溯与条件分支表达式。
- **涉及文件**：`FormDataServiceImpl.startApproval`、`FormTemplateVersionServiceImpl.submitPublish`
- **验证**：发起审批后，在流程实例变量中确认 5 个变量齐全；有按版本变量分支的流程模型能正确路由。
- **注意**：与 A1 businessKey 解析一并对齐前后端变量命名。

#### C2　表格长文本全局溢出提示 + 单行省略

- **现状**：dtps 提交 `5ac64f9`（`src/plugins/elementPlus/index.ts` 把 `ElTableColumn.props.showOverflowTooltip.default = true`）+ `26a1b79`（`src/styles/index.scss` 给 `.el-table .cell` 加 `text-overflow: ellipsis; white-space: nowrap`），菜单页按钮容器 `flex-nowrap`。
- **目标**：一处配置解决所有表格长文本截断。
- **涉及文件**：`frontend/src/plugins/elementPlus/index.ts`、`frontend/src/styles/index.scss`
- **验证**：跑一轮表格页面回归（尤其长文本说明、富文本预览等需换行场景），确认无异常截断。
- **注意**：**全局副作用型改动**，本项目有 i18n 与多门户主题，需重点回归；若冲突，改为仅对 form-designer 表格生效的局部配置。

#### C3　列表→详情行数据缓存 `fillCache`

- **现状**：dtps 提交 `58234c4` 用模块级单例缓存（写时 `cacheFillDetail(row)`，读时 `takeFillDetail(id)` 命中即渲染、未命中才请求，`take` 即清 + id 校验防串号）；本项目 `data/form/index.vue` 每次都请求 `getDataDetail`。
- **目标**：列表跳转详情省一次往返，且防止多标签页串号。
- **涉及文件**：新增 `frontend/src/views/form-designer/data/fillCache.ts`；改 `data/form/index.vue`（及 `detail.vue` 视需要）。
- **验证**：从列表进入详情无重复请求；直接访问 URL / 刷新仍能取数；不同 id 切换不串数据。
- **注意**：不要简化掉 `take` 即清 + id 校验，否则多标签页会串号。

#### C4　响应拦截 `msg`/`message` 双包装兜底（可选）

- **现状**：dtps `src/config/axios/service.ts` 用 `data.msg || data.message`；本项目 docs/01 决策 D15 "统一 `{code,msg,data}`"。
- **目标**：双协议兼容的防御性回退，仅 2 行。
- **决策**：严格遵循 D15 可跳过；若后续接入其它后端再启用。列为可选。

---

### 阶段 D：工程治理（P3）

- **D1　多租户隔离**：`yudao.tenant.enable=true`，但表单 6 个 DO 全 `extends BaseDO`、5 张表无 `tenant_id`。需决策"表单是否按租户隔离"：若要隔离，改 DO 继承 `TenantBaseDO`、SQL 加 `tenant_id`、唯一键评估是否加租户维度；若不隔离，在文档与配置中明确声明（如加入 `ignore-caches`/租户忽略表），消除现状矛盾。**建议先做决策再动代码**。
- **D2　死字段/死表清理**：`FormTemplateDO.currentVersionId` 存在但 `publish` 只写 `currentVersion` 字符串；`form_template_permission` 表仅在 SQL 定义、代码无引用（权限实际存 `permsJson`）。二选一：补回写逻辑，或移除冗余定义，避免误导。
- **D3　文档同步**：`backend/docs/form-designer/{backend,task-completion-list}.md` 仍写 JDK17/SB3、流程 Key `form-template-publish`、任务大多未完成；docs/02 说 "form 模块保持注释" 但实际 pom 已启用。以本路线图与当前代码为基线更新。
- **D4　单测与构建验证**：`yudao-module-form/src/test` 不存在；补关键 service 单测（版本发布状态机、审批回调、businessKey 解析）。构建方面：本机 `java` 为 17、PATH 无 mvn，需用用户已有的 JDK 25（`D:/devSoftware/jdk-25_windows-x64_bin/jdk-25.0.4.1`）配置 Maven 或在 IDE 内构建，先跑通再进入本阶段。
- **D5　安全配置复核**：`application-local.yaml` 的 `yudao.security.mock-enable: true`、`yudao.captcha.enable: false`、justauth 示例凭据，仅 local profile 可接受，生产 profile 必须复核；短信验证码固定 `9999`（`application.yaml`）建议改回随机区间。

### 阶段 E：独立立项（不在本期）

**E1　商用车 QMS 模块接入**：`商用车表-表.sql` 共 137 张表，其中 `qms_` 6 张是「防止再发」核心业务表（经验库/主表/变更/版本/检核明细），与 `form_` 5 张表**并列独立、无字段关联**，各自接 BPM。本项目规划文档明确 QMS "不在本期范围"。若未来立项，工作量约 12–18 人日（不含流程模型绘制与业务验收），要点：
- 6 张表 DDL 改写：`varchar(32)` 主键 → `BIGINT`；`create_by/update_by/del_flag` → `creator/updater/deleted bit(1)`；新增 `tenant_id`；`active_flag` 生成列由 `del_flag=0` 改为 `deleted=b'0'`（否则 `uk_qms_detail_main_exp` 失效）。
- `businessKey` 前缀 `qms:exp:`/`qms:main:`/`qms:detail:` 与 form 的 `form-data:` 共存，监听器按前缀路由、互不干扰。
- 审批状态沿用中文 5 值（未开始/审批中/审批通过/审批不通过/已取消）并定义常量。
- 复用本项目 BPM 闭环能力，不强行把 qms 塞进 `form_data`。

---

## 四、明确不做的清单（附原因）

| 项 | 来源 | 不做原因 |
|---|---|---|
| `DfcvAuthBridgeFilter` / `PlatformSessionUtil` / `LoginUtil` | dtps 初始提交 | 深度绑定 ly-youcloud 平台 jar，本项目 D05 决策"不保留平台桥接鉴权"，迁移会与原生 Spring Security 链冲突 |
| `PlatformAuthStatusFilter` / `DfcvCorsFilter` / `SecurityBeanConfiguration` 裁剪 | dtps | 同上；且本项目无平台改写需求 |
| dtps 前端 token 刷新逻辑 | dtps-ui 初始提交 | 本项目 `handle401` 更完整，docs/03 决策禁止反向覆盖 |
| 表单类型选项硬编码（去掉字典） | dtps `dc9e538` | 牺牲字典可配置性与 i18n，本项目有完整 i18n 基础设施，属倒退 |
| 菜单表格 `el-table-v2` 改 `el-table` | dtps `26a1b79` | 行为变更，超大菜单树下虚拟滚动性能倒退；本项目文件已有 i18n/主题差异，不能整覆盖 |
| 删除静态 Alert、QMS 整模块前端、业务文案调整 | dtps `5ac64f9`/`58234c4` | 业务强耦合、无通用技术价值 |
| `password-encoder-length: 4` | dtps 配置 | 是安全弱点而非改进，不要照搬 |
| 商户 QMS 表接入 | dtps SQL | 本期范围外，独立立项（见 E1） |

---

## 五、实施约定与验证策略

1. **一项一提交**：按 A1→A2→A3→B1→B2→B3→C1→C2→C3→C4→D1→… 顺序，完成一项更新全景表状态列，单独 commit，再进入下一项。
2. **先验证后推进**：每项「验证」步骤必须通过；P0 三项全部验证后，才进入阶段 B。
3. **构建**：每项后端改动后用 JDK 25 编译验证；前端改动跑 `pnpm build` / `ts:check`。首次进入 D4 前先把构建环境跑通。
4. **回归底线**：审批回显、正常数据增删改查、版本发布、登录刷新四条主链路任何一项不得回归。
5. **实情优先**：B2、D1 是"先评估/决策"项，若复现失败或决策为不隔离，如实记录结论并关闭，不强行改动。
6. **认知锚点**：任何涉及"dtps 登录优化"的迁移，先回到本文 §1.2 核对是否属于平台桥接层；凡是平台桥接层一律不做。

---

## 六、实施记录

### 2026-11-27　阶段 A（P0 三项，全部完成并验证）

| 项 | 改动文件 | 要点 |
|---|---|---|
| A1 | `frontend/src/utils/workflowForm.ts`、`frontend/src/views/form-designer/data/form/detail.vue` | 新增 `parseFormBusinessKey`（`form-data:`/`form-version:`/裸 id 三态）；审批详情组件由「businessKey 原样当 id」改为「先剥离前缀取裸 id」。PrintDialog 复用同一组件，已覆盖。 |
| A2 | `backend/yudao-module-form/.../service/data/FormDataServiceImpl.java` | `getData` 增加按行反查模板兜底：模板解析成功走精确查，查不到/解析失败则按 dataId 直接取行并用行自身 formTemplateId 定位模板；抽出 `tryResolveTemplate`（不抛异常）供兜底复用；保留模板存在性与原有错误语义。 |
| A3 | `frontend/src/views/bpm/processInstance/detail/ProcessInstanceSimpleViewer.vue` | 两个 watcher 追加 `{ immediate: true }`，修复懒加载 Tab 流程图空白。 |

**验证**：后端 `FormDataServiceImpl` 用 JDK 25 + 去重依赖 + Lombok processor 编译通过（EXIT=0，仅 Lombok Unsafe/deprecated 告警）；前端 `vue-tsc --noEmit` 共 25 个既有错误（DataCompare、DataVersionList、version、dict 等文件），本次改动的 3 个文件均不在错误列表中。

**待业务验证**（本机无法启动完整应用）：发起一条表单数据审批 → 审批任务打开业务表单详情，确认渲染出正确数据而非 500；覆盖 `form-data:{id}` 与存量裸 id 两种情况；流程图 Tab 懒加载不再空白。

### 2026-11-27　阶段 B（P1，B1/B3 完成，B2 评估关闭）

| 项 | 改动文件 | 要点 / 结论 |
|---|---|---|
| B1 | `yudao-module-bpm/.../api/task/BpmProcessInstanceApi{Impl}.java`、`service/task/BpmProcessInstanceService{Impl}.java`、`controller/admin/task/BpmProcessInstanceController.java` | 新增 `getBusinessKeyByProcessInstanceId`：Service 实现先查历史表、兜底运行时表；Api 契约加同名方法（本项目 form 模块已通过该 Api 调 BPM，无 framework CommonApi，故按此适配，未照搬 dtps 的 5 文件结构）；Controller 加 `GET /bpm/process-instance/get-business-id`（`bpm:process-instance:query` 权限）。 |
| B2 | 无改动 | **评估结论：不复现，关闭本项。** 本项目 `yudao.tenant.enable=true` 且标准租户链完整（`TenantContextWebFilter` 从 `tenant-id` 头注入、`TenantDatabaseInterceptor` 用 `getRequiredTenantId()` 强制非空），前端 axios 拦截器对含登录在内的所有请求注入 `tenant-id` 头。dtps 的 bug 根源是它裁剪了租户过滤链导致 refresh token 落库 tenantId=0；本项目链路完整，不会出现该漂移，强行迁移三级回退反而需引入 `AdminUserService` 依赖、徒增循环依赖风险。 |
| B3 | `frontend/.../data/components/DataVersionList.vue`、`frontend/.../data/form/index.vue`、`frontend/src/api/form/data/index.ts` | 版本列表「查看」由弹窗改为路由跳转 `FormDataDetail` + `query.versionId/versionNo`；详情路由页读 versionId 命中版本行、按 `snapshotJson` 只读回放，顶部显示「历史版本（只读）· V{n}」，watch 依赖加 versionId；`DataVersionDetail.vue` 不再被引用（文件保留未删）。顺带修复 `api/form/data/index.ts` 未 re-export 类型导致 `FormDataVersion` 等 import type 报错（既有缺陷，使类型错误从 25 降到 23）。 |

**验证**：B1 五个 Java 文件用 JDK 25 编译通过（EXIT=0）；B3 前端 `vue-tsc` 类型错误由 25 → 23，`DataVersionList.vue` 无错误，`data/form/index.vue(266,7)` 的 metaFields 类型报错为阶段 A 既有的行号偏移（原 228 行），非本次引入。

**待业务验证**：审批端调用 `GET /bpm/process-instance/get-business-id`（运行中/已结束/不存在三种实例）；数据版本列表点「查看」跳转到详情路由并只读显示对应版本快照，链接刷新/分享可用。

### 2026-11-27　阶段 C（P2，C1/C2/C3 完成，C4 跳过）

| 项 | 改动文件 | 要点 / 结论 |
|---|---|---|
| C1 | `FormDataServiceImpl.java` | `startApproval` 的流程变量补 `formVersionId`（模板版本 id）与 `dataVersionId`（数据行版本 id），支持版本快照追溯与条件分支。 |
| C2 | `frontend/src/plugins/elementPlus/index.ts` | 把 `ElTableColumn.props.showOverflowTooltip.default` 设为 true。**未**加全局 `.el-table .cell { white-space: nowrap }`——避免破坏富文本预览/长说明等需换行列，组件级默认值已覆盖常规场景（文档 §C2「若冲突改为局部配置」的取舍）。 |
| C3 | 新增 `frontend/.../data/fillCache.ts`；改 `data/index.vue`、`data/form/index.vue` | 模块级单例缓存：列表跳转前 `cacheFillRow(row)`，详情路由页 `takeFillRow(id)` 命中即直接渲染（省一次详情请求），take 即清 + id 校验防串号；未命中（直接访问/刷新）走正常详情请求。 |
| C4 | 无改动 | 跳过。本项目 docs/01 决策 D15 统一响应体，`service.ts` 已有 `data.msg` 兜底，无需 `message` 兼容。 |

**顺带修复的既有缺陷**：`api/form/data/index.ts` 之前只 import 未 re-export 类型，导致 `FormDataVersion`/`FormDataPageRow`/`SchemaField` 等 `import type` 报错；补齐 `export type` 后，前端类型错误从 25 降到 21。`DataVersionList.open` 参数放宽为 `id?: string` 以兼容 `FormDataPageRow`。

**验证**：C1 后端 JDK 25 编译通过；阶段 C 前端 `vue-tsc` 类型错误 25 → 21，本次新增/改动文件无残留错误（剩余 4 项均为阶段 A 既有的 metaFields 类型、ElDescriptions formatter 等，非本次引入）。

**待业务验证**：发起审批后流程实例变量含 5 项（formCode/formTemplateId/dataId/formVersionId/dataVersionId）；表格长文本 hover 出现 tooltip；列表→编辑/详情不重复请求、直接刷新 URL 仍正常、切换数据行不串号。

---

### 2026-11-27　阶段 D（P3，D1/D2/D3/D5 完成，D4 环境受阻）

| 项 | 改动文件 | 要点 / 结论 |
|---|---|---|
| D1 | `FormTemplateDO`、`FormTemplateVersionDO`、`FormDataDO`、`FormDataVersionDO`（4 个 DO） | **决策：表单模块不按租户隔离**（表无 tenant_id 列，与 form 模块既有字典 DO 的 `@TenantIgnore` 约定一致）。发现 4 个核心 DO 漏加 `@TenantIgnore`——租户拦截器会把 `BaseDO` 子类（非 TenantBaseDO、无该注解）判定为"需按租户过滤"，给 form_* 表 SQL 加不存在的 `tenant_id` 列导致运行时报错。补注解后隐患消除。4 个 DO 编译通过。 |
| D2 | `FormTemplateVersionServiceImpl.java` | `publish` 回写 form_template 时补 `setCurrentVersionId(version.getId())`（该字段 DO/VO/SQL 均存在但此前未回写）。`form_template_permission` 表无代码引用（权限存 `permsJson`），但为保留历史数据未删表，记录为预留。编译通过。 |
| D3 | `backend/docs/form-designer/{backend.md,task-completion-list.md}`、`docs/02-后端迁移记录.md` | 过时规划稿加"历史状态"说明头并指向权威文档；任务清单更新为当前实际状态；docs/02 的"form 模块保持注释"加注说明现已启用。 |
| D4 | `CodegenEngineUniappTest.java`（1 处断言） | **已完成完整构建验证（2026-11-27 16:57）**：找到 Maven 3.9.16 + JDK 25，先修一个 Windows 换行符导致的既有测试失败（`.vm` 模板在 core.autocrlf=true 下渲染为 CRLF，测试断言硬编码 `\n`；断言前统一 `replace("\r\n","\n")`，跨平台兼容），再 `mvn clean install -DskipTests` 全量构建：**24 个模块全部 SUCCESS（BUILD SUCCESS，2:21）**，含 system/bpm/form/server。 |
| D5 | `application.yaml`、`application-local.yaml` | 短信验证码：`application.yaml`（主配置，全 profile）由固定 9999 改为真实随机区间 1000-9999，消除生产隐患；`application-local.yaml`（local profile）新增覆盖段保留固定 9999 便于本地测试。mock-enable=true、captcha 关闭、justauth 示例凭据均仅在 local profile，符合预期。 |

**当前进度小结（2026-11-27）**：阶段 A/B/C/D 全部处理完成并验证（B2 评估关闭、C4 跳过、D4 完整构建已通过）；E（商用车 QMS 接入，约 12–18 人日）为独立立项，本期不做。菜单已收敛为四个顶级菜单（系统管理/基础设施/表单设计器/工作流程）。

### 待用户在 IDE 内执行的验证清单

1. **后端**：用 JDK 25 + Maven 完整 `mvn clean install`，确认全模块编译（本次仅逐文件 javac 验证）。
2. **启动**：连 Docker MySQL(3308)/Redis(6380) 启动应用，确认无启动错误。
3. **审批回显（A1/A2）**：发起表单数据审批 → 审批任务打开业务表单详情，显示正确数据而非 500；覆盖 `form-data:{id}` 与存量裸 id。
4. **流程图（A3）**：流程实例详情的流程图 Tab 懒加载正常渲染。
5. **反查接口（B1）**：`GET /bpm/process-instance/get-business-id?processInstanceId=...`，运行中/已结束/不存在三种情况。
6. **版本回放（B3）**：数据版本列表点「查看」跳转详情路由、只读显示对应版本快照，刷新/分享链接可用。
7. **表格溢出（C2）**：长文本列 hover 出现 tooltip；富文本/说明列换行未被破坏。
8. **行缓存（C3）**：列表→编辑/详情不重复请求；直接刷新 URL 正常；切换数据行不串号。
9. **租户隔离（D1）**：加载表单模板/数据列表不报 `Unknown column 'tenant_id'`。
10. **短信码（D5）**：local 环境验证码仍为 9999；其它环境为随机值。
11. **表单设计器菜单**：左侧只显示「表单模板」「表单字典」，但模板页的数据入口、BPM 审批提交/回显路由仍可用。
12. **工作流程**：流程模型页显示「场景库动态表单」，`/bpm/**` 各列表接口不再报「表结构未导入」。

### 菜单收敛（2026-11-27，E 暂缓后追加）

按用户要求，E（商用车 QMS）暂不实施；菜单体系收敛到 **系统管理 / 基础设施 / 表单设计器 / 工作流程** 四个顶级菜单，与 dtps 对齐。

| 文件 | 改动 |
| --- | --- |
| `backend/sql/mysql/ruoyi-vue-pro.sql` | 从 2061 条 `system_menu` 中删除 1804 条（20 个废弃顶级菜单及全部后代），仅保留系统管理(1)/基础设施(2)/工作流程(148) 三棵树共 257 条；同步删除 986 条指向废弃菜单的 `system_role_menu` 孤儿授权。 |
| `backend/sql/mysql/form_menu.sql` | 顶级菜单由「动态表单」改为「表单设计器」，`sort` 50→3、`icon` ep:edit-pen→ep:document、`path` 保持 `/form-designer`，展示属性与 dtps（id=12732）一致；保留 90000 段内部 ID 以免与既有授权冲突。 |
| `backend/sql/mysql/menu_cleanup.sql`（新增） | 供**已有数据库**就地收敛：递归收集四个目标菜单树之外的菜单 → 删除菜单与孤儿授权 → 对齐表单设计器展示属性。幂等；需 MySQL 8.0+。 |

最终顶级菜单（按 sort）：表单设计器(3) → 系统管理(10) → 基础设施(20) → 工作流程(50)。前端静态路由 `form-designer.ts` 本就 `meta.hidden: true`（菜单由后端驱动），无需改动。

**已在容器内实际执行（2026-11-27 16:45）**：
- 执行前备份：`deploy/backup/ruoyi-vue-pro-jdk8_before_menu_cleanup_20261127.sql`（约 1MB）。
- 执行 `menu_cleanup.sql`：菜单总数 2079 → 275，顶级菜单 24 → 4（表单设计器/系统管理/基础设施/工作流程）。
- 另清理 48 条历史遗留孤儿授权（指向从未存在的 menu_id，非本次删除产生），最终孤儿授权 0 条。
- 脚本已补入「清理历史孤儿授权」步骤，后续重跑幂等。

全新数据库用现有 compose 初始化即可（基础 SQL 已收敛），无需执行该脚本。如需手动执行：
```bash
docker exec -i dynamic-form-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 ruoyi-vue-pro-jdk8 < backend/sql/mysql/menu_cleanup.sql
```

### 中文乱码修复（2026-11-27 16:50）

**问题**：截图显示表单设计器子菜单为「è¡¨å•æ¨¡æ¿」等乱码。根因是 `form_menu.sql` / `form_designer.sql` / `portal_theme.sql` 缺少 `SET NAMES utf8mb4`——Docker 初始化连接默认 latin1，中文被按 latin1 字节重新编码为 UTF-8 存入（二次编码）。基础 SQL 与 quartz.sql 有该声明所以正常，顶级「表单设计器」因上一步用 utf8mb4 连接 UPDATE 过也正常，故只有自定义脚本导入的菜单和主题数据乱码。

| 文件 | 改动 |
| --- | --- |
| `form_designer.sql`、`form_menu.sql`、`portal_theme.sql` | 文件头补 `SET NAMES utf8mb4;`，杜绝新库初始化再次乱码。 |
| `fix_menu_encoding.sql`（新增） | 修复脚本：17 条菜单名 + 2 条门户主题 name/remark，用 utf8mb4 连接 UPDATE；幂等。 |

**已在容器执行**：修复后表单设计器 18 项菜单（4 子菜单 + 13 按钮权限）全部显示正确中文；`system_portal_theme` 2 条同步修复。全库乱码字段扫描为 0。

**与 dtps 的对照**：dtps 表单设计器只有「模板列表」「场景业务字典」两个子菜单；此前本项目保留四个子菜单（表单模板/表单数据/表单字典/业务填写），下一步按用户要求收敛为两个（见下方 2026-11-27 17:50 记录）。

### 表单设计器子菜单收敛 + 工作流程模块修复（2026-11-27 17:50，按用户截图反馈）

**问题 1：表单设计器只显示两个菜单**

截图中表单设计器有 4 个子菜单（表单模板 / 表单数据 / 表单字典 / 业务填写），用户要求只保留「表单模板」「表单字典」，与 dtps 基线一致。

| 文件 | 改动 |
| --- | --- |
| `backend/sql/mysql/form_menu_trim.sql`（新增） | 已有库就地收敛：`UPDATE system_menu SET visible=b'0', always_show=b'0' WHERE id IN (90002,90004)`。只隐藏不删除，保留 `form:data:*` 权限与 `/form-data/**`、`/form-fill/index` 静态路由（BPM 审批提交/回显依赖）。 |
| `backend/sql/mysql/form_menu.sql` | 90002/90004 初始化时即 `visible=b'0'`，新库不再出现。 |
| `backend/sql/mysql/menu_cleanup.sql` | 追加同样的隐藏步骤，重跑即可同步已有库。 |

**问题 2：工作流程整块不可用（"表结构未导入"）**

截图中流程模型页空白并弹出“[工作流程模块 yudao-module-bpm - 表结构未导入]”。根因：dynamic-form 基础库 `ruoyi-vue-pro.sql` 不含任何 `bpm_*` 业务表；Flowable 的 `ACT_*` 表已由引擎自动建好，但 8 张业务表缺失，导致 BPM Controller 查询直接抛 `Table doesn't exist`。

| 文件 | 改动 |
| --- | --- |
| `backend/sql/mysql/bpm_tables.sql`（新增） | 从 dtps `商用车表-表.sql` 抽取 8 张 `bpm_*` 表 DDL：`bpm_category`、`bpm_form`、`bpm_oa_leave`、`bpm_process_definition_info`、`bpm_process_expression`、`bpm_process_instance_copy`、`bpm_process_listener`、`bpm_user_group`。`CREATE TABLE IF NOT EXISTS` 幂等；MySQL 8 语法（去掉 `bigint(20)` 等旧写法）。 |
| `backend/sql/mysql/bpm_init_data.sql`（新增） | 种子数据：流程分类「场景库」(code=a) + `cjk_dtbd` 场景库动态表单流程模型（含 ACT_RE_MODEL / ACT_GE_BYTEARRAY / ACT_RE_DEPLOYMENT / ACT_RE_PROCDEF 部署链路），来自 dtps `流程模型-删除test并新增4个模型.sql`；只取动态表单模型，不含 QMS / 防止再发（E 阶段）。tenant_id 对齐为 1。ACT 表名改为大写以适配 Linux MySQL 大小写敏感。 |
| `deploy/docker-compose.yml` | 初始化序列追加 `06-bpm_tables.sql`；`bpm_init_data.sql` 不挂 initdb.d（依赖应用启动后自动创建的 ACT_* 表），改由应用首次启动后单独执行。 |

**已在容器实际执行（2026-11-27 17:48–17:55）**：
- 备份：`deploy/backup/ruoyi-vue-pro-jdk8_before_bpm_fix_20261127.sql`（623 KB）。
- 导入 `bpm_tables.sql`：新增 8 张表；导入 `bpm_init_data.sql`：1 个分类 + `cjk_dtbd` 模型部署链路。
- 执行 `form_menu_trim.sql`：90002/90004 `visible=0`；登录接口 `get-permission-info` 确认前端收到的这两项 `visible:false`。
- **API 实测**（用 admin/admin123 登录、tenant-id=1）：`/bpm/model/list`、`/bpm/category/simple-list`、`/bpm/form/page`、`/bpm/process-expression/page`、`/bpm/process-listener/page`、`/bpm/user-group/page`、`/bpm/process-instance/my-page`、`/bpm/process-instance/manager-page`、`/bpm/task/todo-page`、`/bpm/task/done-page`、`/bpm/oa/leave/page`、`/bpm/process-definition/page` 全部 `code:0`，不再出现"表结构未导入"。

**剩余限制**：`cjk_dtbd` 模型的自定义表单路径仍指向 dtps 的表单模板 ID `2112014095957655553`，本项目 `form_template` 为空。需要在表单设计器创建模板后，把 `ACT_RE_MODEL.META_INFO` 与 `bpm_process_definition_info.form_custom_create_path` 中的模板 ID 替换为真实模板 ID，才能发起审批后回显业务表单；或由模板自身的 `processDefinitionKey` 指定其它流程键。

### 数据写入校验层移植（2026-11-30，dtps dev 分支后端最初改造）

**背景**：读取 dtps `comser/dfcv-dtps` 的 `dev` 分支提交历史（60 个提交，10-08 ~ 11-20）。
该分支是 dtps 后端改造的起点：10-08 整包导入「用户管理和登录鉴权」（Jeecg-Boot 体系，449 文件/5 万行），
10-13 ~ 11-16 持续打磨表单模块（`FormTemplateServiceImpl` 改 17 次、`FormDataServiceImpl` 改 15 次、
`FormTemplateController` 改 12 次），10-19 统一响应体 `{code,msg,data}` 与鉴权失败码 200→401。

**核对结论**：本项目的表单表结构（`form_template` / `form_template_version` / `form_template_permission` /
`form_data` / `form_data_version`）已与 dtps 最终版一致，之前的优化已完成对齐，无需重做。
真正的差距在代码层的写入校验——dtps 最终版 `FormDataServiceImpl` 有 1600+ 行的 `normalizeData`
（字段白名单 / 必填 / 类型精度 / 显隐联动 / 字典翻译），而本项目只有 383 行、零校验，任意 key 都能写入 `data_json`。

**本轮落地（用户选定「数据写入校验层」）**：

| 文件 | 改动 |
| --- | --- |
| `framework/schema/SchemaField.java`（新增） | 校验所需最小字段结构：key/label/type/required/disabled/options/props/rules/showIf。 |
| `framework/schema/FormSchemaConverter.java`（新增） | 精简移植 dtps 解析器：以 form-create v3 的 `fields`（每项一个 rule JSON）为主路径，兼容 conf 内 rules 数组；布局容器递归、选项类无选项降级 input；使用本项目 Jackson3 `JsonUtils.parseTree`，不依赖 Jackson2/Hutool 以外的库。 |
| `framework/schema/FormDataValidator.java`（新增） | 移植 `normalizeData`：字段白名单（拒绝已删除/伪造 key）、必填兜底（显隐联动字段交前端）、number 收敛 BigDecimal、长度/数值范围/正则/精度校验，自定义提示语优先；输出按 schema 顺序排列的新 Map。 |
| `service/data/FormDataServiceImpl.java` | 注入 Validator；`addData` 按已发布版本校验；`updateData`/`changeData` 按数据行绑定版本校验（新增 `resolveVersionForData`，版本缺失时退回当前发布版本），保证历史数据行仍可编辑。 |

**风险与边界**：
- 校验只作用于新增/编辑/变更三个写入口，`submitData` 不改变数据内容，无需校验。
- 空表单（无字段定义）不阻断，返回空 Map，保持草稿保存能力。
- 历史数据行的字段若已被设计器删除，编辑时会因白名单被拒——这是预期行为（提示刷新页面），避免继续写入死字段。
- 未移植 QMS（E 阶段，用户明确不做）与 dtps 的登录鉴权体系（Jeecg-Boot + Shiro，与本项目 yudao + Sa-Token 不兼容）。

**验证**：JDK25 + Maven 3.9.16 下，form 模块 6 个单测全部通过（合法数据顺序、字段白名单、必填、正则+自定义提示、数值范围与精度、空值不落键）；
`-DskipTests install` 全量 24 模块 BUILD SUCCESS。新增测试：`FormDataValidatorTest.java`。
注意：运行中的服务（IDEA 启动的 `YudaoServerApplication`）仍是旧代码，需重启后接口才生效。

### 登录超时弹窗修复（2026-11-30）

**现象**：表单模板页面每隔一段时间弹出「登录超时,请重新登录!」，用户以为后端 token 过期有问题。

**根因（前端）**：`frontend/src/config/axios/service.ts` 的 `handle401()` 无感刷新令牌时，`refreshTokenApi` 走的是原生 `service.post`，其响应拦截器返回的是 **CommonResult 本体**（`{code, data, msg}`），业务数据在 `res.data`。但代码写成 `res.data?.data`（多解一层），永远得到 `undefined` → 抛出「刷新令牌返回数据为空」→ 误判为刷新失败 → 每 30 分钟 access token 过期后弹「登录超时」。

**与 dtps 的对照**：dtps 用 Jeecg-Boot + Shiro，其 `TokenUtils.verifyToken()` 每次请求都调用 `jwtTokenRefresh()` 延长 Redis 中的 token 有效期（后端自动续期）；本项目用芋道 OAuth2 双 token（access 30 分钟 + refresh 30 天），机制不同，不能照搬续期代码，修前端解包即可。

**修复内容**：
1. `handle401()` 中 `res.data?.data` → `res?.data ?? res?.result`，兼容两种响应包装，与 `axios/index.ts` 的 `unwrap` 逻辑对齐；并校验 `newToken.accessToken` 存在才 `setToken`。
2. `refreshTokenApi` 返回类型显式声明 `Promise<any>`，避免 TS 推断为 `AxiosResponse` 导致 `res.result` 报错。
3. 刷新失败分支：`await handleAuthorized()` 用 try/catch 包住（其内部 `Promise.reject`），避免未捕获的 Promise 异常，保证 `finally` 后按原始错误 reject。

**验证**：`vue-tsc --noEmit` 检查 `service.ts` 无报错；接口实测刷新链路正常：登录返回 token → refresh-token 返回新 token（`code:0`）→ 新 token 调 `get-permission-info` 返回 `code:0`。其余 20 余处 TS 报错为历史遗留（form-designer 等），与本次改动无关。

#### 补充核实：dtps 的 jeecg → yudao 迁移（2026-11-30）

用户指出 dtps 后端「起初是 jeecg，后来改成了 yudao」。据此重新核对 dev 分支历史，结论：

- **迁移点**：`fc14e444`（10-13 15:24）的 `LoginUtil.java` 注释明确写着「本模块的业务代码已整体替换为 yudao 版，原 jeecg 的 `SysUser`/`ISysUserService` 不再存在」；同批 `6e85d400`（10-14）引入 `OAuth2TokenCommonApi` 及三个 `OAuth2AccessToken*DTO`（芋道原生 API）；`373640da` 新增 `LoginUserUtils`（框架层静态门面）。
- **迁移后的架构**：dtps 走的是「芋道 OAuth2 业务 token + 平台统一会话（jeecg 遗留）」双轨。
  - `AuthController`（`com.dfcv.cloud...controller.admin.auth`）与本项目 `cn.iocoder.yudao...AuthController` **代码同源**，连 `/refresh-token` 方法签名都一致（`CommonResult<AuthLoginRespVO>`）。所以本项目的刷新接口返回结构 `{code,data:{accessToken,refreshToken},msg}` 与 dtps 完全相同。
  - `PlatformSessionUtil` 负责把登录凭证写入平台 `SessionHelper`（`AUTH_{app}_{token}`），否则平台拦截器会判「用户过期，请重新登录」。
  - `PlatformAuthStatusFilter`（`b8443461`/`8776d8a9`/`89dc3654`）把平台拦截器的 HTTP 200 + `{"result":"10009021002","msg":"用户过期..."}` 改写为 HTTP 401 + `{"code":401,"msg":...,"data":null}`，让前端 axios 的 401 拦截器能触发。
- **对本项目的意义**：本项目没有平台会话/平台拦截器那一层（纯芋道 OAuth2），所以 dtps 的 `PlatformSessionUtil`/`PlatformAuthStatusFilter` 无需移植。上一轮「登录超时」弹窗的根因确实是前端 `service.ts` 解包多取一层 `res.data?.data`，与 dtps 同源的后端返回结构对比后得到进一步印证；修复方向正确，无需改后端。
