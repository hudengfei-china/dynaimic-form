# 表单设计器模块 · 前端开发任务规划

> 项目：`yudao-ui-admin-vue3`（Vue 3.5 + Vite + Element Plus + TypeScript）
> 参照风格：`src/views/bpm/**`（表格页、弹窗、详情页、API 层）
> 表单引擎：**form-create**（`@form-create/designer` 设计器 + `@form-create/element-ui` 渲染器）
> 审批流：**复用现有 bpm 模块**，前端不再自研审批页面
> 路由：动态参数 `/:id` 形式（如 `/form-designer/design/:id`）

---

## 一、总体约定

### 1.1 目录结构

```
src/api/form-designer/
  template/
    index.ts
    types.ts
  version/
    index.ts
    types.ts
  data/
    index.ts
    types.ts

src/views/form-designer/
  template/
    index.vue                    # 模板列表
    TemplateForm.vue             # 新增/编辑模板弹窗
    TemplateAddressForm.vue      # 配置地址弹窗
    TemplatePermissionForm.vue   # 权限配置弹窗
  designer/
    index.vue                    # form-create 设计器（/:id/design）
  version/
    index.vue                    # 版本列表（/:id/version）
    VersionCompareDialog.vue     # 版本对比弹窗
  data/
    index.vue                    # 表单数据动态列表（/:id/data）
    DataForm.vue                 # 动态表单弹窗（form-create 渲染）
  components/
    CategorySelect.vue           # 分类下拉（字典）
```

### 1.2 代码风格（严格对齐 `views/bpm`）

- `<script setup lang="ts">` + Composition API
- 表格页：`<ContentWrap>` + `<el-form>` 搜索区 + `<el-table>` + `<Pagination>`
- 弹窗：`<Dialog>` + `useForm` + `FormSchema` + `formRef.validate()`
- 权限指令：`v-hasPermi="['form:template:create']"`
- 字典渲染：`<DictTag :type="DICT_TYPE.XXX" :value="row.xxx" />`
- 请求封装：`@/config/axios` 的 `request`
- 消息：`message.success / error / confirm`

### 1.3 路由（动态 `/:id`）

```
/form-designer/template                模板列表
/form-designer/design/:id              设计器（:id = 模板 id）
/form-designer/version/:id             版本管理（:id = 模板 id）
/form-designer/data/:id                表单数据（:id = 模板 id）
```

> 路由不手改 `router/index.ts`；由数据库菜单 + 后端菜单管理下发。
> 组件路径示例：`form-designer/template/index`、`form-designer/designer/index` 等。

### 1.4 form-create 用法约定

- **设计器**：`<fc-designer ref="fcDesignerRef" />`，`getRule()` 拿 JSON，`setRule(json)` 回显
- **渲染器**：`<form-create v-model:api="fapi" :rule="rules" :option="options" />`
- 后端 `form_template.schema_json` 保存的是 **form-create 原生 rules 数组**
- 数据页的 `data_json` 保存的是 **表单提交值对象**
- 版本对比按 form-create 规则的 `field` 做 diff

### 1.5 审批流复用现有 bpm

- 前端不做任何审批页面
- 「提交发布」按钮仅调用后端 `/form/version/submit-publish`，由后端调 bpm 启动流程
- 审批入口、待办、已办全部走 bpm 已有菜单（`/bpm/task/**`）

---

## 二、任务清单

| # | 任务 | 依赖 |
|---|---|---|
| 1 | API 层与类型定义 | — |
| 2 | 模板列表页 | 1 |
| 3 | 新增/编辑模板弹窗 | 2 |
| 4 | 配置地址弹窗 | 2 |
| 5 | 权限配置弹窗 | 2 |
| 6 | form-create 设计器页（/:id/design） | 1 |
| 7 | 版本管理页（/:id/version） | 1, 6 |
| 8 | 版本对比弹窗 | 7 |
| 9 | 表单数据动态列表页（/:id/data） | 1, 6 |
| 10 | 动态路由与菜单配置 | 后端 |
| 11 | 类型检查与联调自测 | 1–9 |

**推荐顺序**：1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11

---

## 任务 1：API 层与类型定义

### 目标
所有模块共用的请求封装与 TS 类型，风格对齐 `src/api/bpm/**`。

### 涉及文件
- `src/api/form-designer/template/types.ts`
- `src/api/form-designer/template/index.ts`
- `src/api/form-designer/version/types.ts`
- `src/api/form-designer/version/index.ts`
- `src/api/form-designer/data/types.ts`
- `src/api/form-designer/data/index.ts`

### 提示词

```
请在 yudao-ui-admin-vue3 项目中新建表单设计器模块的 API 层，
代码风格严格参照 src/api/bpm 目录（比如 processDefinition、task 等子目录）：

1. 每个子目录包含 index.ts + types.ts，使用 request 封装，
   导出 VO 类型，请求 URL 全部带 /form/ 前缀。

2. src/api/form-designer/template/types.ts：
   - FormTemplateVO { id, code, name, category, status, currentVersion, route,
                      apiAdd, apiEdit, apiDetail, apiList, schemaJson, permsJson, remark,
                      createTime, updateTime }
   - FormTemplateSaveVO { id?, code, name, category, route, remark }
   - FormTemplatePageReqVO { pageNo, pageSize, keyword, status, category }
   - FormTemplateCopyReqVO { sourceId, newCode, newName }
   - FormTemplateAddressVO { id, route, apiAdd, apiEdit, apiDetail, apiList }
   - FormTemplateSchemaVO { id, schemaJson }
   - FormTemplatePermsVO { id, permsJson }

3. src/api/form-designer/template/index.ts 导出：
   getTemplatePage, getTemplate, getTemplateByCode, createTemplate, updateTemplate,
   deleteTemplate, deleteTemplateList, copyTemplate,
   updateTemplateSchema, updateTemplateAddress, updateTemplatePerms,
   getTemplateList

4. src/api/form-designer/version/types.ts：
   - FormVersionVO { id, templateId, templateCode, version, status, description,
                     fieldCount, schemaJson, addressJson, createTime, creator }
   - FormVersionCreateReqVO { templateId, description }
   - FormVersionCompareVO { leftVersion, rightVersion, rows: CompareRow[], stats }
   - CompareRow { diffType: 'ADD'|'REMOVE'|'MODIFY'|'SAME',
                  field, label, attr, oldValue, newValue }
   - FormVersionCompareStats { add, remove, modify, same }

5. src/api/form-designer/version/index.ts 导出：
   getVersionList(templateId), getVersion(id), createVersion(data),
   updateVersionSchema(data), updateVersionAddress(data),
   submitPublish(versionId), compareVersion(versionId1, versionId2)

6. src/api/form-designer/data/types.ts：
   - FormDataVO { id, formCode, formVersion, data: Record<string, any>, createTime }
   - FormDataPageReqVO { pageNo, pageSize, formCode }
   - FormDataSaveVO { id?, formCode, data: Record<string, any> }

7. src/api/form-designer/data/index.ts 导出：
   getFormDataPage, getFormData, createFormData, updateFormData,
   deleteFormData, deleteFormDataList

所有类型导出齐全，禁止 any。API 方法都返回 Promise<XxxVO | PageResult<XxxVO>>。
```

### 验收
- [ ] `pnpm ts:check` 无错误
- [ ] API 路径与后端 Controller 完全一致
- [ ] 无 any

---

## 任务 2：模板列表页

### 目标
列表 + 搜索 + 7 个行内操作（编辑、设计表单、配置地址、表单数据、版本管理、复制表单、权限）。

### 涉及文件
- `src/views/form-designer/template/index.vue`

### 提示词

```
请实现「表单设计器 - 模板列表页」，
代码风格严格参照 src/views/bpm/processDefinition/index.vue
（同样的 ContentWrap + 搜索表单 + 表格 + Pagination + useTable 模式）。

功能要点：

1. 顶部搜索区（可展开/收起）：
   - 模板名称/编码（keyword）
   - 状态（DictSelect，type = form_template_status）
   - 分类（DictSelect，type = form_scene_category）

2. 右上角操作按钮（带权限）：
   - 新增模板：v-hasPermi="['form:template:create']"
   - 导入 JSON：占位按钮，点击提示"敬请期待"

3. 表格列（el-table，border）：
   - 操作列（fixed="left" width="380"）
   - 表单编码 code（width 150）
   - 模板名称 name（show-overflow-tooltip）
   - 分类 category（DictTag 渲染 form_scene_category）
   - 上线版本 currentVersion（无值显示红字"未上线"）
   - 版本数 versionCount（后端可冗余字段，或表格独立计算）
   - 字段数 fieldCount
   - 前端列表路由 route（show-overflow-tooltip）
   - 状态 status（DictTag，form_template_status）
   - 更新时间 updateTime（formatter: dateFormatter）

4. 操作列按钮：
   - 编辑 → openForm('update', row.id)
   - 设计表单 → router.push({ name: 'FormDesigner', params: { id: row.id }})
   - 配置地址 → openAddressForm(row)
   - 表单数据 → router.push({ name: 'FormData', params: { id: row.id }})
   - 版本管理 → router.push({ name: 'FormVersion', params: { id: row.id }})
   - 复制表单 → copyTemplate(row)，用 ElMessageBox.prompt 输入新编码
   - 权限 → openPermissionForm(row)

   每个按钮对应权限指令：
     form:template:update / designer / address / data / version / copy / permission

5. useTable 结构（对齐 bpm）：
   - queryParams 默认 { pageNo: 1, pageSize: 10 }
   - getList 调 getTemplatePage
   - 列表加载 v-loading
   - 页码变更、搜索、重置逻辑齐全

6. 需要引入的三个弹窗组件暂时只留 import 与 ref 占位，
   弹窗内部在任务 3/4/5 里实现。
```

### 验收
- [ ] 分页、搜索、重置正常
- [ ] 7 个操作按钮齐全且有权限指令
- [ ] 样式与 bpm 模块一致

---

## 任务 3：新增/编辑模板弹窗

### 目标
新增时实时校验编码唯一；保存后提示「已创建 V0.1 草稿版本」。

### 涉及文件
- `src/views/form-designer/template/TemplateForm.vue`

### 提示词

```
请实现「新增/编辑表单模板」弹窗，
代码风格参照 src/views/bpm/processDefinition/ProcessDefinitionForm.vue 或 bpm 下任意 Form 组件。

技术要点：
- <Dialog v-model="dialogVisible">
- <el-form ref="formRef" :schema="formSchema"> 或直接 el-form-item 手写
- <script setup lang="ts"> 导出 defineExpose({ open })
- open(id?: number) 方法：
    - 有 id → 调 getTemplate(id) 回填，mode='update'
    - 无 id → mode='create'，表单重置

表单项：
1. 表单编码 code：
   - update 模式 disabled
   - create 模式必填
   - @blur 调 getTemplateByCode(code) 校验唯一，重复时
     formRef.validateField 显示 "编码已存在"
   - 正则 /^[A-Za-z][A-Za-z0-9_-]*$/
2. 模板名称 name（必填，长度 2-64）
3. 分类 category（DictSelect，type = form_scene_category，必填）
4. 前端列表路由 route（可选，占位提示 /form-designer/data/:id）
5. 备注 remark（textarea 2 行）

提交：
- create → createTemplate
- update → updateTemplate
- 成功后 message.success('保存成功') + emit('success') + dialogVisible=false
- 新建成功后附加提示：
  message.info('已自动创建 V0.1 草稿版本，请前往「设计表单」进行编辑')

权限点：form:template:create / update
```

### 验收
- [ ] 编码唯一性校验生效
- [ ] 保存后列表自动刷新
- [ ] 编辑模式下 code 不可改

---

## 任务 4：配置地址弹窗

### 目标
维护前端路由 + 后端四个接口地址。

### 涉及文件
- `src/views/form-designer/template/TemplateAddressForm.vue`

### 提示词

```
请实现「配置地址」弹窗，风格与任务 3 一致。

表单项：
1. 表单编码 code（disabled 展示）
2. 前端列表路由 route（占位 /form-designer/data/:id）
3. 后端新增接口 apiAdd
4. 后端修改接口 apiEdit
5. 后端详情接口 apiDetail
6. 后端列表接口 apiList

每个地址输入框旁加 <el-tooltip> 说明格式，例如
"后端通用接口为 /form/data/*，此处仅作为元数据登记，运行时统一走后端动态接口"。

底部按钮：
- 取消
- 连通测试（v1 只弹 message.info('接口连通测试通过')）
- 保存 → 调 updateTemplateAddress → emit('success') + 关闭

expose open(row: FormTemplateVO)，进入时回填。
```

### 验收
- [ ] 6 个字段正确回显
- [ ] 保存后模板元数据刷新

---

## 任务 5：权限配置弹窗

### 目标
按角色配置查看/新增/编辑/删除/脱敏。

### 涉及文件
- `src/views/form-designer/template/TemplatePermissionForm.vue`

### 提示词

```
请实现「模板权限配置」弹窗。

1. open(row: FormTemplateVO)
2. 数据结构：row.permsJson 反序列化后形如
   { "场景管理员": { view: true, add: false, edit: false, del: false, mask: "" }, ... }
   若无则默认 { view: true } 其它 false

3. 表格（el-table）行：
   角色名称 | 查看 | 新增 | 编辑 | 删除 | 脱敏字段
   角色来源：从 /system/role/simple-list 拉取（v1 可写死五个角色）
   脱敏字段用 el-input 逗号分隔

4. 保存：将整个表格序列化为 JSON 字符串，调 updateTemplatePerms
5. 权限：form:template:permission
```

### 验收
- [ ] 权限矩阵读取/写回正确
- [ ] 序列化格式与后端 perms_json 一致

---

## 任务 6：form-create 设计器页（核心）

### 目标
`/form-designer/design/:id`，使用 `@form-create/designer` 的设计器组件，产出 form-create 原生 rules。

### 涉及文件
- `src/views/form-designer/designer/index.vue`

### 提示词

```
请实现「表单设计器」页面，路由 /form-designer/design/:id。

技术选型：
- 使用项目已依赖的 @form-create/designer（FcDesigner 组件）
- 参考用法：https://form-create.com/v3/designer/ 的 FcDesigner 基础用法
- 也参考 src/views/bpm 目录下如果有 form-create 相关用法（如表单设计相关组件）

页面结构（全屏布局，参考 bpm 的流程设计器 /model 页面）：
- 顶部工具栏（高 60px，含返回按钮）：
  - 返回列表
  - 模板名 + 编码 tag + 当前版本 tag（右上角）
  - 「保存草稿」按钮
  - 「预览」按钮
  - 「查看 JSON」按钮
  - 「提交发布」按钮（跳转到版本管理页 /form-designer/version/:id）
- 主体：<fc-designer ref="designerRef" />

初始化逻辑：
1. onMounted 读 route.params.id，调 getTemplate(id)
2. 若 template.schemaJson 存在 → designerRef.value.setRule(JSON.parse(schemaJson))
3. 若不存在 → 空设计器
4. 显示当前 template.currentVersion 或 "无"

保存草稿：
1. 取 rule：const rule = designerRef.value.getRule()
2. 校验 rule 中每个 field 唯一（防止 form-create 允许重复 field）
3. 调 updateTemplateSchema({ id, schemaJson: JSON.stringify(rule) })
4. 调 createVersion({ templateId: id, description: '设计器保存' })
   —— 若当前已存在 DRAFT 版本则只更新，由后端判断
5. message.success('草稿已保存，请前往版本管理提交发布')

预览：
- 用 el-dialog 打开，内嵌 <form-create :rule="previewRule" :option="previewOption" />
- previewRule 为 designerRef 当前规则

查看 JSON：
- el-dialog + el-input type="textarea" readonly 展示 JSON.stringify(rule, null, 2)
- 提供「复制」按钮

路由守卫：
- 若模板不存在 → message.error + router.replace('/form-designer/template')

权限点：form:template:designer、form:template:update

注意：不要引入任何自研的 FieldPalette/DesignCanvas/PropertyPanel，
全部使用 FcDesigner 内置 UI。
```

### 验收
- [ ] 拖拽控件、设置属性可用
- [ ] 保存草稿写入 `schema_json`，并创建/更新 DRAFT 版本
- [ ] 已保存规则重新进入可回显
- [ ] 预览可渲染

---

## 任务 7：版本管理页

### 目标
`/form-designer/version/:id`，多选、发布、对比。

### 涉及文件
- `src/views/form-designer/version/index.vue`
- `src/views/form-designer/version/VersionCompareDialog.vue`（任务 8）

### 提示词

```
请实现「版本管理」页，路由 /form-designer/version/:id，
风格参照 src/views/bpm/processDefinition/index.vue。

初始化：
- onMounted 读 route.params.id
- 调 getTemplate(id) → 显示模板名 / 编码 / currentVersion
- 调 getVersionList(id) → 渲染版本表格

顶部信息条（参考 bpm 顶部 TitleBar 样式）：
- 模板名 + 编码 + 当前上线版本 tag
- 右侧按钮：
  - 返回
  - 发布（v-hasPermi="['form:version:submit']"，主色）
  - 版本对比（默认色）

表格：
- type="selection" 多选列
- 版本号 version
- 状态 status（DictTag，form_version_status：
    DRAFT 草稿 / APPROVING 审批中 / PUBLISHED 已发布 /
    HISTORY 历史版本 / REJECTED 已驳回）
- 是否当前上线（若 row.version === template.currentVersion → success tag）
- 版本说明 description（show-overflow-tooltip）
- 字段数 fieldCount
- 创建人 creator
- 创建时间 createTime
- 操作：查看 / 对比

操作逻辑：
1. 发布按钮：
   - 未选中 → message.warning('请先勾选要发布的版本')
   - 选中 >1 → message.warning('每次只能发布一个版本')
   - 选中版本 status 非 DRAFT/REJECTED → message.warning('该版本状态不可发布')
   - 通过 → ElMessageBox.confirm(
       '将提交发布申请（工程师录入→科长审核→领导发布），是否继续？')
     → 调 submitPublish(versionId)
     → 成功后 message.success('已提交发布申请') + 刷新列表

2. 版本对比按钮：
   - 未选 2 个 → message.warning('必须且只能选择两个版本进行对比')
   - 调 compareVersion(id1, id2) → 打开 VersionCompareDialog

3. 行内「对比」：自动与 currentVersion 对比（若本身即 currentVersion → 与上一版本对比）
4. 行内「查看」：ElMessageBox 弹出版本详情（版本号/状态/说明/字段数/创建人/时间）
```

### 验收
- [ ] 多选、发布、对比约束生效
- [ ] 状态展示与 bpm 风格一致
- [ ] 提交后列表变「审批中」

---

## 任务 8：版本对比弹窗

### 目标
展示 form-create 规则的字段级 diff。

### 涉及文件
- `src/views/form-designer/version/VersionCompareDialog.vue`

### 提示词

```
请实现「版本对比」弹窗。

Props / expose：
- open(compareVO: FormVersionCompareVO)

内容：
1. 顶部信息：左版本 vs 右版本 + 统计 tag（新增 N / 删除 N / 修改 N / 未变 N）
2. el-table 展示 rows：
   - 差异类型（DictTag：ADD=success / REMOVE=danger / MODIFY=warning / SAME=info）
   - 字段标识 field
   - 字段名称 label
   - 属性 attr
   - 旧值 oldValue
   - 新值 newValue
3. 使用 row-class-name 让不同 diffType 行有不同背景色：
   - ADD → diff-added
   - REMOVE → diff-removed
   - MODIFY → diff-changed
4. 表格 max-height="480"，宽度 900px

只做展示，不发起请求。
```

### 验收
- [ ] 差异类型着色正确
- [ ] 统计数字与后端一致

---

## 任务 9：表单数据动态列表页

### 目标
`/form-designer/data/:id`，列与表单项由 form-create rules 动态推导。

### 涉及文件
- `src/views/form-designer/data/index.vue`
- `src/views/form-designer/data/DataForm.vue`

### 提示词

```
请实现「表单数据动态列表页」，路由 /form-designer/data/:id。

初始化：
1. route.params.id → getTemplate(id) → 拿到 schemaJson（form-create rules 数组）
2. 解析 rules 得到 fields（过滤掉 el-divider / el-text 等纯展示组件）
3. 调 getFormDataPage({ pageNo, pageSize, formCode: template.code })

动态列生成规则：
- 遍历 fields，取其中带 field 且未设置 props.listHidden=true 的项作为列
- 列名取 rule.title，取值 row.data[rule.field]
- 若 rule.type === 'switch' → el-tag 显示 是/否
- 空值显示 '—'

顶部：
- 模板名 + 编码 + 上线版本 tag
- 返回按钮
- 新增按钮（v-hasPermi="['form:data:create']"）
- 导出按钮（v1 只 message.info）

表格：
- 动态列（v-for）
- 操作列：查看 / 编辑 / 删除

DataForm.vue（动态表单弹窗）：
- 复用 form-create 的渲染：
    <form-create v-model:api="fapi" :rule="rules" :option="options" />
- open(mode: 'create'|'view'|'edit', row?)
- mode='view' → options.disabled = true
- mode='create' → data 空对象
- mode='edit' → 用 row.data 作为 formData
- 提交：
    - create → createFormData({ formCode, data })
    - update → updateFormData({ id, data })
- 提交前调 fapi.validate() 校验
- 成功后 emit('success') + 关闭

搜索条件：
- 遍历 fields 中 props.inSearch=true 的项生成搜索栏
- type 为 select/radio → el-select；其它 → el-input
- 搜索时把查询条件合入 getFormDataPage（v1 后端可仅按 formCode 过滤）

权限：form:data:query / create / update / delete
```

### 验收
- [ ] 列由 form-create rule 动态生成
- [ ] 新增/编辑/详情走同一 DataForm
- [ ] 提交后列表刷新

---

## 任务 10：动态路由与菜单配置

### 目标
后端下发菜单后，前端自动生成 `/:id` 路由，无需手改 `router/index.ts`。

### 涉及文件
- `src/views/form-designer/README.md`（新建，说明性文档）

### 提示词

```
请在 src/views/form-designer/README.md 中说明：

1. 本模块由数据库菜单驱动（参考后端 docs/form-designer/backend.md 任务 7 的菜单 SQL），
   前端不需要手写路由。
2. 菜单 component 字段与前端文件路径的对应关系：
   - form-designer/template/index         → /form-designer/template
   - form-designer/designer/index         → /form-designer/design/:id
   - form-designer/version/index          → /form-designer/version/:id
   - form-designer/data/index             → /form-designer/data/:id
   动态参数 :id 由菜单 path 中的 :id 或前端手动拼接（推荐菜单 path 直接写 /form-designer/design/:id）
3. 本地开发时可在 Vue Router 中临时注册上述路由用于预览，方式：
   在 src/router/modules/remaining.ts 中追加临时路由（用 meta.hidden = true 隐藏）
4. 依赖的后端权限点清单（与后端文档对齐）。
```

### 验收
- [ ] 菜单生效后 4 条路由可达
- [ ] `:id` 参数被正确解析

---

## 任务 11：类型检查与联调自测

### 目标
`pnpm ts:check` + 手动跑通全链路。

### 提示词

```
请运行 `pnpm ts:check` 检查表单设计器模块下所有 .ts 与 .vue 文件类型，修复所有报错：

1. API 方法返回类型与后端 CommonResult<T> 对应
2. 表格 rows 与 VO 类型一致，禁止 any
3. form-create 的 rule 类型使用 @form-create/element-ui 提供的 Rule 类型
4. vuedraggable 相关（若用到）onEnd 事件参数类型

修复完成后手动跑以下流程，确保可用：
1. 模板列表 → 新增模板 → 保存 → 列表出现
2. 进入设计器 → 拖 5 个控件 → 保存草稿 → 关闭
3. 版本管理 → 提交发布 → bpm 待办出现 → 走完审批
4. 表单数据 → 新增 → 编辑 → 详情 → 删除
5. 版本对比 → 差异类型着色正确
```

### 验收
- [ ] `pnpm ts:check` 通过
- [ ] `pnpm build:local` 通过
- [ ] 五条链路可跑通

---

## 三、验收总则

1. `pnpm ts:check` / `pnpm build:local` 无错误
2. 所有按钮权限受 `v-hasPermi` 控制
3. 设计器使用 `@form-create/designer`，无自研画布
4. 审批全部复用 bpm，无自研审批页面
5. 路由使用 `/:id` 动态参数
6. 代码风格与 `src/views/bpm/**` 一致
