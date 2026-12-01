# 表单设计器模块对齐 dtps —— 迁移记录

> 目标：将 dtps 表单设计器模块的**菜单配置、动态路由设计、前后端实现**完整迁移到当前项目。
> 用户决策：**完全照搬 dtps**（含权限模型）+ **先菜单/路由，再分批补代码**。

---

## 一、dtps 基线（来源：dtps 数据库 dtps.system_menu + dtps-ui + dfcv-dtps-form-biz）

### 1.1 菜单配置（真实数据，id 12732~12738）

| id | name | permission | type | sort | parent | path | icon | component | component_name |
|---|---|---|---|---|---|---|---|---|---|
| 12732 | 表单设计器 | (空) | 1 目录 | 3 | 0 | /form-designer | ep:document | NULL | NULL |
| 12733 | 模板列表 | (空) | 2 菜单 | 10 | 12732 | index | ep:edit-pen | form-designer/index | FormDesignerTemplateList |
| 12738 | 表单数据新增 | form:data:create | 3 按钮 | 101 | 12733 | | | | |
| 12734 | 场景业务字典 | (空) | 2 菜单 | 11 | 12732 | dict | fa:align-justify | form-designer/dict/index | FormDesignerDict |
| 12735 | 新增字典 | form:dict:create | 3 按钮 | 110 | 12734 | | | | |
| 12736 | 删除字典 | form:dict:delete | 3 按钮 | 111 | 12734 | | | | |
| 12737 | 编辑字典 | form:dict:update | 3 按钮 | 112 | 12734 | | | | |

- 可见子菜单只有 2 个：模板列表、场景业务字典。
- 主菜单权限标识为空；按钮权限仅 5 个（form:data:create / form:dict:create/delete/update）。
- 授权角色：dtps 的「场景库管理员」(role_id=163, code=cjk_admin)。

### 1.2 权限模型
- dtps 后端 form 模块**不使用** `@PreAuthorize`（唯一一处被注释）。
- 模板级权限走业务矩阵：`form_template_permission` 表 + `resolveActionFlags()` / `appendViewPermissionFilter()`。
- 前端 `v-hasPermi` 仍用上述 5 个标识控制按钮显示。

### 1.3 动态路由设计
- 后端菜单经 `get-permission-info` 返回 → `utils/routerHelper.ts#generateRoute()` 转路由。
- `component_name` 决定 `route.name`（用于 keep-alive include 与 `v-hasPermi`）。
- `component` 经 `import.meta.glob('../views/**/*.{vue,tsx}')` 匹配异步组件。
- 组件 `defineOptions.name` 必须与 `component_name` 一致：`FormDesignerTemplateList` / `FormDesignerDict`。
- 静态路由 `router/modules/form-designer.ts` 定义隐藏的次级路由（design/version/compare/data/form/fill）。

---

## 二、本轮已完成（第 1 批：菜单 + 路由 + 权限模型）

### 2.1 数据库菜单 100% 对齐
- 新脚本：`backend/sql/mysql/form_menu_align_dtps.sql`（幂等，先删后插）。
- 重写：`backend/sql/mysql/form_menu.sql`（Docker initdb 首次建库用）。
- 当前项目保留 90000 段 ID（内部一致性），展示属性完全照搬 dtps：

| 当前 id | name | permission | sort | parent | path | icon | component_name |
|---|---|---|---|---|---|---|---|
| 90000 | 表单设计器 | (空) | 3 | 0 | /form-designer | ep:document | NULL |
| 90001 | 模板列表 | (空) | 10 | 90000 | index | ep:edit-pen | FormDesignerTemplateList |
| 90011 | 表单数据新增 | form:data:create | 101 | 90001 | | | |
| 90003 | 场景业务字典 | (空) | 11 | 90000 | dict | fa:align-justify | FormDesignerDict |
| 90031 | 新增字典 | form:dict:create | 110 | 90003 | | | |
| 90032 | 删除字典 | form:dict:delete | 111 | 90003 | | | |
| 90033 | 编辑字典 | form:dict:update | 112 | 90003 | | | |

- 已执行的库：`ruoyi-vue-pro-jdk8`（Docker MySQL 3308）。
- 旧的「表单数据/业务填写/模板增删改/数据增删改/字典查询」菜单已逻辑删除。

### 2.2 后端移除 @PreAuthorize（对齐 dtps 权限模型）
- 4 个 Controller 共移除 47 个方法级 `@PreAuthorize` + 4 个 import：
  - `controller/admin/data/FormDataController.java`
  - `controller/admin/dict/FormDictController.java`
  - `controller/admin/template/FormTemplateController.java`
  - `controller/admin/version/FormTemplateVersionController.java`
- 每个类注释补充权限设计说明。
- 验证：`-pl yudao-module-form -am -DskipTests compile` 通过（JDK25/Maven 3.9.16）。

### 2.3 验证结果
- `get-permission-info` 返回树形结构正确：`表单设计器 → 模板列表 / 场景业务字典`，component_name 正确。
- 后端 API 健康（200）。
- 后端编译通过。

### 2.4 未改动（已与 dtps 一致）
- 组件 `defineOptions.name`（`FormDesignerTemplateList`/`FormDesignerDict`）两边一致。
- `router/modules/form-designer.ts` 的 path/name 结构两边一致（当前用 i18n 标题，是改进，保留）。
- `store/modules/permission.ts`、`utils/routerHelper.ts`、`src/permission.ts`：两边字节级一致。

---

## 三、第 2 批已完成（P0 功能 + 前端打桩全部接通）

### 3.1 数据行对比（2-8 行，多数表决标红）

| 项 | 内容 |
|---|---|
| 接口 | `GET /form/data/{formTemplateId}/compare?ids=1,2,3` |
| Service | `FormDataServiceImpl#compareDataRows` |
| VO | `FormDataCompareVO`（`datas` / `rows` / `diffFlags` / `totalFields` / `diffFields`） |
| 算法 | 逐字段统计取值出现次数，取「出现最多的值」为基准；与基准不同即 `diffFlags=true`；各行全不相同时全部标红（无基准）。`changed` 按**原始存储值**比较，避免文案回退造成假差异 |
| 范围 | 前置信息 `_meta*` + 上线版本 Schema 全部数据字段 + 历史行仍保留但设计器已删除的键 |
| 前端 | `compareFormData` 改为真实调用；`DataCompare.vue` 已可直接消费 |

### 3.2 行级版本对比（字段矩阵）

| 项 | 内容 |
|---|---|
| 接口 | `GET /form/data/{formTemplateId}/version/diff?dataId=&ids=` |
| Service | `FormDataServiceImpl#diffDataVersions` |
| VO | `FormDataDiffVO`（`versions[].data/labels` + `rows[]`） |
| 校验 | 必须 2-8 个版本、不得重复、每个版本必须属于该 `dataId` |
| 文案 | 优先用快照冻结的 `labels_json`；存量快照无该列时按当前 Schema 现算 |

### 3.3 模板版本对比（describe 描述法）

| 项 | 内容 |
|---|---|
| 接口 | `GET /form/template/version/diff?versionIdA=&versionIdB=` |
| Service | `FormTemplateServiceImpl#diffVersions` |
| VO | `VersionDiffVO`（fieldKey / fieldLabel / diffType / beforeDesc / afterDesc） |
| 判定 | 两侧都用同一个 `describe()` 渲染「字段可读描述」，描述相同即视为未变（不重写 equals，新增属性也不会漏比） |
| 差异类型 | 新增 / 删除 / 修改 / 未变（中文，前端已按此上色与统计） |

### 3.4 字典编码自动生成（拼音首字母）

- 新增 `framework/util/PinyinCodeUtil`，底层用 `pinyin4j`（已加入 `yudao-module-form/pom.xml`，版本由 `yudao-dependencies` 管理）。
- `FormDictServiceImpl#addDict`：编码留空 → `PinyinCodeUtil.firstLetters(name)`，如「用户性别 → yhxb」「场景库-工况 → cjkgk」；结果为空回退 `dict_<uuid8>`；重名追加 `_2/_3`。
- 编码格式校验：`^[A-Za-z][A-Za-z0-9_]*$`。
- 单测：`PinyinCodeUtilTest`（4 例）通过。

### 3.5 字典 / 字典项引用查询与保护

| 接口 | 行为 |
|---|---|
| `GET /form/dict/usage?dictCode=` | 扫描模板草稿 + 所有版本快照（conf/fields 双查），返回 `location`（草稿 / 版本 Vx.y）与 `fieldKeys` |
| `GET /form/dict/item/usage?dictId=&itemValue=` | 同上，但要求字段 `dictCode` 命中且选项/默认值含该数据值 |
| 删除字典 | 被任何模板/版本引用 → 拒绝（`FORM_DICT_IN_USE`） |
| 删除字典项 | 被设计器按「字典+值」引用 → 拒绝（`FORM_DICT_ITEM_IN_USE`） |

### 3.6 模板 schema 保存校验

- `updateTemplateSchema` 落库前调用 `validateSchema()`：
  - `conf` 必须是合法 JSON（为空视为未设计，允许）；
  - 每个 field 必须是合法 JSON 且能取到字段标识；
  - 字段标识不得重复、不得占用 `_meta` 保留前缀。
- 保存后照旧把 schema 冻结到草稿版本（`updateVersionSchemaOfDraft`）。

### 3.7 场景库 5 项前置信息（`_meta*`）

- `FormConstants` 补齐 `SUBJECT_TYPE_*`、`META_*`、`SCENE_META_LABELS`（场景名称/场景编码/品系/能源路线/细分场景）。
- `FormDataValidator#normalize(..., existing, requireMeta)`：
  - 白名单 = 设计器字段 + 本课题类型前置键；
  - 新增必填、≤50 字；编辑/变更沿用已存值，避免整体替换把前置信息抹掉；
  - 输出顺序把前置信息排在最前。
- `addData` 传 `requireMeta=true`，`updateData/changeData` 传 `existing` + `false`。

### 3.8 字典文案快照 labelsJson

- `insertSnapshot` 不再写死 `"{}"`，改为按字段定义现算「值 → 文案」并随快照冻结（多值用「、」连接；字典查询失败只告警不阻断）。
- 对比接口优先读取冻结的 `labelsJson`，字典后续改名不影响历史对比。

### 3.9 状态 / 删除约束

- `deleteData` / `deleteDataBatch`：审批中（APPROVING）禁止删除。
- `publish`：已是 PUBLISHED 的版本禁止重复发布（审批回调走 APPROVING 分支，不受影响）。

### 3.10 updateTemplate null 覆盖 bug

- 原 `BeanUtils.copyProperties(updateReqVO, formTemplate)` 会用 null 覆盖未提交字段。
- 改为 `applyNonNull()` 逐字段判空写入，局部更新不再清空 conf / fields / permsJson。

### 3.11 地址连通测试

- 新增 `framework/util/UrlProbeUtil`（JDK HttpClient，HEAD→GET 兜底，3s 超时，仅允许 http/https）。
- 接口 `GET /form/template/connectTest?url=`；前端 `connectTest` 改为真实调用。

### 3.12 权限矩阵读取

- `GET /form/template/permission/list?id=` 把 `form_template.perms_json` 解析为 `FormTemplatePermission[]`。
- 前端 `getTemplatePermissionList` 接真实接口；保存仍走 `update-perms`。

### 3.13 前端打桩清理结果

| 打桩函数 | 现状 |
|---|---|
| `connectTest` | ✅ 真实接口 |
| `getTemplateVersionDiff` | ✅ 真实接口 |
| `getTemplatePermissionList` | ✅ 真实接口 |
| `compareFormData` | ✅ 真实接口（返回 datas/rows/diffFlags） |
| `getFormDictItemUsage` | ✅ 真实接口 |
| `getDataVersionDiff` | ✅ 优先用后端 rows，缺失时按快照兜底 |
| `FormDataCompareMeta/Row` 类型未导出 | ✅ 已从 types 重新导出，`vue-tsc` 不再报错 |

### 3.14 验证结果

- 后端：`mvn -pl yudao-module-form -am -DskipTests compile` **COMPILE OK**（JDK 25）。
- 单测：`PinyinCodeUtilTest`(4) + `FormDataValidatorTest`(6) 共 **10 个全部通过**。
- 前端：`vue-tsc --noEmit` 中与 form 模块相关的错误已清零；剩余 20 条为既有问题（`version/index.vue` 的 `dateFormatter` 参数、`data/index.vue` 的 TableColumnCtx、Home 页未使用变量等），与本次改动无关。

---

## 四、第 3 批已完成（权限矩阵落表 + 数据/详情下推 + 编码/版本规则）

> 这一批的目标是**补齐第 1 批「移除 @PreAuthorize」留下的权限真空**，并把「前端二次拼装」的
> 数据列 / 文案 / 权限位全部改为后端下发，使模块与 dtps 的实现逐条对齐。

### 4.1 权限矩阵落到独立表（核心）

| 项 | 内容 |
|---|---|
| 表 | `form_template_permission`（模板 × 角色 × 4 个动作位） |
| DO | `FormTemplatePermissionDO`（`canView/canAdd/canEdit/canDelete` 用 `Boolean` 承载 `BIT(1)`） |
| Mapper | `FormTemplatePermissionMapper`（按模板 / 批量按模板 / 覆盖删除） |
| 判定 | `FormTemplatePermissionHelper#resolve` 对齐 dtps `resolveActionFlags`：**无授权记录 → 全部放开**；有记录 → 当前用户角色取并集；`super_admin` 恒放行 |
| 列表过滤 | `applyViewFilter` 把「查看权限」下推到 SQL（`not exists … or exists (can_view=1 and role_code in (…))`），保证 `total` 与分页准确 |
| 接口 | `GET /form/template/permission/list`（兼容 `id` / `templateId` 两种参数）；`POST /form/template/permission/save`（覆盖式，对齐 dtps）；老的 `PUT /update-perms` 保留并同步写表 |
| 兼容 | 存量只写了 `form_template.perms_json` 的模板，读取时按 JSON 兜底参与判定；下次保存自动落到新表 |
| 级联 | 删除模板 / 批量删除时同步清理版本与权限，避免「幽灵版本数 / 幽灵权限」 |

**为什么必须补这一层**：dtps 的后端不用 `@PreAuthorize`，靠业务矩阵做数据边界。第 1 批只去掉了注解，
等于任何登录用户都能读写全部模板。现在模板列表、数据分页、新增 / 编辑 / 变更 / 提交 / 删除全部按权限位校验。

### 4.2 数据分页 / 详情改为后端下推

| 项 | 内容 |
|---|---|
| 分页接口 | `GET /form/data/{id}/page` → `FormDataPageVO`（`columns` / `metaFields` / `rows` / `total` / `pageNo` / `pageSize`） |
| 详情接口 | `GET /form/data/{id}/detail` → `FormDataDetailVO`（`columns` = 全部数据字段、`data`、`labels` 快照） |
| 列定义 | 按**上线版本**解析（`current_version_id` 优先，回退 `status=PUBLISHED`），不再用草稿；未上线回退草稿仅预览 |
| 前置信息 | `metaFields` 单独下发并拼在 `columns` 最前（场景库课题 5 项，`props.group=场景信息`） |
| 文案 | 优先用该行当前版本快照冻结的 `labels_json`，缺失按列定义现算；字典映射整页共享缓存（避免 N+1） |
| 负责人 | `createBy` 整页一次批量翻姓名（`AdminUserApi#getUserList`），取不到保留用户 id |
| 兼容 | 新增 `GET /form/data/{id}/get` 返回实体，供老调用链路使用 |

前端 `api/form/data/index.ts` 改为**优先消费后端 columns/rows/labels/metaFields**，仅在缺失时回退自建列；
`data/index.vue` 的字典列改用内联选项翻译（后端已给 `labels`，不再依赖全局 `DictTag`）。

### 4.3 模板编码规则对齐 dtps

- 规则改为 `^[A-Za-z0-9_]{1,30}$`（原来允许 `-`、`.` 且不限长度）。
- **复制表单**：`code` / `name` 可留空 —— 编码按 `原编码_copy`、`_copy2`… 派生（非法字符先归一化为 `_` 并按 30 位截断），
  名称按 `原名（副本）` 生成。这修掉了「前端只传 id → 后端 `validateCodeFormat(null)` 直接报错」的既有缺陷。
- 复制时**不复制**权限矩阵与历史版本，schema 取「上线版本 → 最新版本 → 模板草稿」。

### 4.4 版本号规则对齐 dtps

- 创建即固定：首个版本 `V1.0`，之后 `V1.1`、`V1.2`…（按已有版本里最大的 `major.minor` 递增）。
- **发布不再改写版本号**（只回写 `form_template.current_version*`）。
- 存量 `V0.x` 版本不回改，仍可正常参与推导。

### 4.5 dtps 风格 schema 路径别名

| dtps 路径 | 当前实现 |
|---|---|
| `GET /form/template/get/schema` | 新增，返回 `{ id, name, conf, fields }` |
| `POST /form/template/save/schema` | 新增，转调 `updateTemplateSchema` |
| `GET /form/version/get/schema` | 新增，按 `versionId` 返回版本画布 |
| `POST /form/version/save/schema` | 新增，原地更新 `conf/fields/field_count`，不新增版本、不改状态；已发布版本拒绝 |

同时修掉一个既有缺陷：老的 `PUT /form/version/update-schema` 只写了已废弃的 `schema_json` 列，
**没有更新 `conf` / `fields`**，导致「版本管理 → 表单设计 → 保存」保存不生效。现在统一走 `saveVersionSchema`。

### 4.6 保存草稿：方法 / 语义对齐（2026-12-01 修复）

**问题**：设计器点「保存草稿」报 405 —— `{"code":405,"msg":"请求方法不正确:Request method 'POST' is not supported"}`。

**原因**：前端 `saveTemplateSchema` 用了 `request.post`，后端是 `@PutMapping("/update-schema")`。

**修复**：

1. 前端改回 `request.put`（与后端 yudao 惯例一致）。
2. 后端 `update-schema` 同时接受 `PUT` / `POST`（`@RequestMapping(method = {PUT, POST})`），避免调用方按 REST 习惯写 POST 时再撞 405。
3. **顺带补齐 dtps 的保存语义**：原来保存只「原地更新」最新 DRAFT 版本，与 dtps 及 2026-10-19 的约定（点一次保存就冻结一个新版本快照）不一致。
   现在 `updateTemplateSchema` = 更新模板草稿 `conf/fields/schemaJson` + `createVersion(templateId, "保存草稿")`：
   - 版本号 `V1.0 → V1.1 → …` 递增，状态 `DRAFT`，描述「保存草稿」；
   - **空画布不建版本**（空版本一旦被发布，运行态会拿到 0 字段表单），与 dtps `saveDraftSchema` 的防线一致；
   - 发布仍只切状态、不改号。
4. `POST /form/template/save/schema` 转调同一方法，自动继承上述语义。

**验证（8099 端口实跑）**：同一模板连续保存两次 → 版本列表由 `V0.1` 变为 `V0.1 / V0.2 / V0.3`，描述均为「保存草稿」；`POST` 与 `PUT` 均返回 `code:0`；`GET /form/template/get/schema` 能读回刚保存的 `fields`。测试产生的版本与草稿改动已清理还原。

### 4.7 验证结果

- 后端：`mvn -pl yudao-module-form -am -DskipTests compile` **BUILD SUCCESS**（JDK 25 / Maven 3.9.7）。
- 单测：10 个全部通过（`PinyinCodeUtilTest` 4 + `FormDataValidatorTest` 6）。
- 权限过滤 SQL 已在 MySQL 8 上验证语法与结果（无授权记录 → 可见）。
- 前端：`vue-tsc --noEmit` 中 **form 模块相关错误清零**（本轮顺带修掉 11 个既有类型错误）；
  剩余 4 条在 `views/Home/Index.vue` 与 `components/FormCreate`，与本模块无关。

---

## 4.8 首页快捷填写入口（2026-12-01）

dtps 前端首页有一张「填写业务表单」卡片，本次一并搬到 `src/views/Home/Index.vue`。

**取数**：`getTemplatePage({ status: 'ONLINE', pageNo: 1, pageSize: 8 })`，二次过滤 `currentVersion` 非空、`canAdd !== false`。
> 后端 `/form/template/page` 已按模板级权限矩阵过滤可见性，首页不需要再判权限；
> `canAdd=false` 的模板点进去也会被后端拒绝，所以首页直接不展示。

**分组**：按 `subjectType` 分「场景库课题 / 通用课题」，与 `/form-fill`、`/form-data/:id` 的判定口径一致（`subjectType === 'scene'`）。

**跳转**：卡片点击 → `/form-data/{模板 id}/create`，与「填写业务表单」页完全同一落点（场景库课题会先弹 5 项前置信息）。

**空态**：无已上线模板时卡片仍展示（保证入口可发现），显示「暂无已上线的表单模板」+ 直达模板列表的链接。

**验证**：临时把测试模板置为 `ONLINE` + `current_version=V1.0`，请求
`GET /form/template/page?status=ONLINE&pageNo=1&pageSize=8` 返回
`{currentVersion:"V1.0", subjectType:"common", canView/canAdd/canEdit/canDelete:true}`，
首页渲染为「通用课题（1）」；验证后已还原为 `DRAFT` + `current_version=NULL`。

> 与 dtps 的差异：dtps 读 `res.records`（MyBatis-Plus 原生分页）且未判 `canAdd`；
> 本项目 `getTemplatePage` 返回 `IPage`（内部已把后端的 `list` 归一成 `records`），并额外按权限位过滤。

---

## 五、与 dtps 仍存在的差异（有意保留）

1. **接口路径风格**：主路径仍用 yudao 惯例（`/page`、`/get`、`/create`、`/update`），
   dtps 的 `/list`、`/queryById`、`/add`、`/edit` 只对 schema 相关补了别名 —— 全量改路径会牵动整个前端且无功能收益。
2. **主键类型**：当前项目用 `Long` + 雪花 ID，dtps 用 `String`；前端 API 层已做 `asId()` 归一化。
3. **逻辑删除列**：当前项目 `deleted BIT(1)`，dtps `del_flag Tinyint`；权限过滤 SQL 已按本项目列名书写。
4. **权限配置 UI**：dtps 前端也只有 API、没有配置界面（权限矩阵由接口维护），本次同样未新增弹窗。

---

## 六、如何验证


### 第 1 批（菜单 / 路由 / 权限）

1. 重新登录，左侧「表单设计器」下只显示「模板列表」「场景业务字典」。
2. 菜单管理页结构与 dtps 截图一致（名称/排序/图标/组件路径/组件名）。
3. 两个子菜单可正常进入（component_name 与 `defineOptions.name` 一致，keep-alive 生效）。
4. `get-permission-info` 返回上述树形结构。

### 第 2 批（功能）

1. **字典自动编码**：表单字典 → 新增，编码留空、名称填「用户性别」→ 保存后编码应为 `yhxb`。
2. **字典引用保护**：某字典被模板引用后删除 → 应提示「已被表单模板或版本引用」；`GET /form/dict/usage?dictCode=xxx` 返回 `location` 与 `fieldKeys`。
3. **数据行对比**：表单数据页勾选 2 条 → 对比 → 矩阵每列一条数据，差异格标红，头部显示「差异 N 处 / 字段 M 项」。
4. **行版本对比**：某行版本列表勾选 2 个版本 → 对比，能看到字段级差异与字典文案。
5. **模板版本对比**：版本管理页选两个版本对比 → 四类差异（新增/删除/修改/未变）与统计正确。
6. **场景库前置信息**：`subjectType=scene` 的模板新增数据时不传 `_metaSceneName` 等 5 项 → 应报「场景名称 为必填项」。
7. **地址连通测试**：配置地址弹窗填入 `http://localhost:8088/admin-api/system/auth/get-permission-info` → 返回「连通正常（HTTP 200）」。

> 注意：后端服务（IDEA 本地 8088）需重启后第 2 批接口才生效；菜单数据已实时生效。

### 第 3 批（权限矩阵 / 下推 / 规则）

1. **权限矩阵落表**：`SELECT * FROM form_template_permission WHERE template_id = ?`；
   调 `POST /form/template/permission/save?templateId=xxx` 传 `[{roleCode:'common',canView:1,canAdd:1,canEdit:0,canDelete:0}]`
   → 表里应出现 1 行，`GET /form/template/permission/list?templateId=xxx` 能读回。
2. **列表权限位**：用 `common` 角色登录（非超管）→ 模板列表该行只显示「表单数据」，没有编辑/设计/地址/版本/复制。
3. **数据动作拦截**：上一步给出 `canAdd=0` 时，`POST /form/data/{id}/add` 应返回「没有该表单模板的新增权限」。
4. **无授权即放开**：新建模板（未配权限）→ 任意角色都能看到并增删改（对齐 dtps 的「无记录即放开」）。
5. **列表过滤**：某模板只授权给 `common`，用其他角色登录 → 列表看不到该模板，且分页 `total` 与实际条数一致（不是先查后滤）。
6. **数据列下推**：`GET /form/data/{id}/page` 返回体应包含 `columns`（前置信息在前的 `key/label/type`）、`metaFields`、`rows[].data`、`rows[].labels`；
   前端不再请求模板 schema 也能渲染列（断网/清缓存验证：列表列头仍正确）。
7. **复制表单**：模板列表「复制表单」→ 新模板编码应为 `原编码_copy`，名称为「原名（副本）」；再复制一次为 `_copy2`。
8. **版本号**：新建模板 → 初始版本 `V1.0`；「新建版本」→ `V1.1`；发布后版本号不变（`form_template.current_version` = `V1.1`）。
9. **版本画布保存**：版本管理 → 表单设计 → 改一个字段 → 保存 → 重新进入仍是修改后的画布
   （验证 `conf/fields` 真的落库，而不只是写了已废弃的 `schema_json`）。
10. **dtps 路径别名**：`GET /form/template/get/schema?id=xxx`、`POST /form/version/save/schema?versionId=xxx` 可直接调通。

