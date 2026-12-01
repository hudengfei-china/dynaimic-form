# 表单设计器模块 · 后端开发任务规划

> ⚠️ **历史规划稿（2026-09）**：本文记录的是迁移前的规划基线（JDK 17 / Spring Boot 3.x、
> 流程 Key `form-template-publish`、3 张表设计），**与当前代码状态不一致**，仅供设计思路参考。
> 当前权威状态以 `docs/00-轻定制动态表单任务规划.md`、`docs/01-源码基线与差异清单.md`、
> `docs/02-后端迁移记录.md` 及 `docs/10-基于dtps的后续优化路线图.md` 为准。
> 当前实际：JDK 25 / Spring Boot 4.1.0；5 张表（form_template / version / permission / data / data_version）；
> 流程 Key 取自模板 `process_definition_key`，缺省 `cjk_dtbd`；form 模块已在根 pom 启用。

> 项目：`ruoyi-vue-pro`（master-jdk17 分支，Spring Boot 3.x + JDK 17）
> 参照风格：`yudao-module-bpm`（分层、命名、VO 划分、Service 组织）
> 新增模块：`yudao-module-form`（包根 `cn.iocoder.yudao.module.form`）
> 审批流：**复用 bpm 模块**，本模块不实现审批流转，仅调用 bpm 启动流程

---

## 一、总体约定

### 1.1 分层结构（对齐 yudao-module-bpm）

```
yudao-module-form/
  pom.xml
  src/main/java/cn/iocoder/yudao/module/form/
    api/                           # 对外暴露的跨模块 API（本模块暂无）
    controller/
      admin/
        template/                  # 模板相关
          FormTemplateController.java
          vo/
            FormTemplatePageReqVO.java
            FormTemplateRespVO.java
            FormTemplateSaveReqVO.java
            FormTemplateCopyReqVO.java
            FormTemplateAddressReqVO.java
            FormTemplateSchemaReqVO.java
            FormTemplatePermsReqVO.java
        version/                   # 版本相关
          FormTemplateVersionController.java
          vo/
            FormTemplateVersionPageReqVO.java
            FormTemplateVersionRespVO.java
            FormTemplateVersionCreateReqVO.java
            FormTemplateVersionCompareRespVO.java
        data/                      # 动态数据
          FormDataController.java
          vo/
            FormDataPageReqVO.java
            FormDataRespVO.java
            FormDataSaveReqVO.java
    service/
      template/
        FormTemplateService.java
        FormTemplateServiceImpl.java
      version/
        FormTemplateVersionService.java
        FormTemplateVersionServiceImpl.java
      data/
        FormDataService.java
        FormDataServiceImpl.java
    dal/
      dataobject/
        template/FormTemplateDO.java
        version/FormTemplateVersionDO.java
        data/FormDataDO.java
      mysql/
        template/FormTemplateMapper.java
        version/FormTemplateVersionMapper.java
        data/FormDataMapper.java
    enums/
      ErrorCodeConstants.java
      DictTypeConstants.java
      FormTemplateStatusEnum.java
      FormVersionStatusEnum.java
    framework/                     # 本模块内部扩展（暂无）
```

### 1.2 命名与 HTTP 约定（严格对齐 bpm）

- `XxxController`、`XxxService` / `XxxServiceImpl`
- `XxxDO extends BaseDO`；`XxxMapper extends BaseMapperX<XxxDO>`
- VO：`XxxPageReqVO extends PageParam`、`XxxRespVO`、`XxxSaveReqVO`
- URL：`POST /create`、`PUT /update`、`DELETE /delete`、`DELETE /delete-list`
  `GET /get`、`GET /page`、`GET /list-all-simple`、`GET /export-excel`
- 返回 `CommonResult<T>` / `CommonResult<PageResult<T>>`，成功码 `0`
- 权限：`@PreAuthorize("@ss.hasPermission('form:xxx:yyy')")`
- 异常：`ServiceExceptionUtil.exception(ErrorCodeConstants.XXX)`
- 转换：`BeanUtils.toBean(...)`
- 错误码：本模块统一在 `1_030_xxx_xxx` 区间（请先确认未占用）

### 1.3 与 bpm 的关系

- 本模块**不实现**审批流转（没有 Approval 表、没有 Record 表）
- 模板版本提交发布时，调用 bpm 的 `BpmProcessInstanceApi#createProcessInstance`
- 流程定义 key 约定：`form-template-publish`
- bpm 相关回调（审批通过/驳回）通过监听 bpm 事件或 bpm 回调钩子处理：
    - 审批通过 → 本模块 `FormTemplateVersionService#publish(versionId)`
    - 审批驳回 → 本模块 `FormTemplateVersionService#reject(versionId)`
- 具体通过 bpm 的 `BpmProcessInstanceStatusEvent` 或业务方自行注册监听器实现
  （参考 bpm 模块下已有的其它业务接入方式）

### 1.4 form-create 相关约定

- `form_template.schema_json` 保存的是 **form-create 原生 rules 数组的 JSON 字符串**
- 后端只做「格式必须是 JSON 数组」的弱校验，不做字段级强校验
- 动态数据 `form_data.data_json` 保存的是 **表单提交值对象** 的 JSON 字符串

---

## 二、数据库表设计

在 `sql/mysql/` 下新增 `form-designer.sql`：

```sql
-- 表单模板
CREATE TABLE `form_template` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL COMMENT '表单编码，全局唯一',
  `name` VARCHAR(128) NOT NULL COMMENT '模板名称',
  `category` VARCHAR(64) DEFAULT NULL COMMENT '分类（字典 form_scene_category）',
  `status` VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/OFFLINE',
  `current_version` VARCHAR(16) DEFAULT NULL COMMENT '当前上线版本号',
  `route` VARCHAR(255) DEFAULT NULL COMMENT '前端列表路由',
  `api_add` VARCHAR(255) DEFAULT NULL,
  `api_edit` VARCHAR(255) DEFAULT NULL,
  `api_detail` VARCHAR(255) DEFAULT NULL,
  `api_list` VARCHAR(255) DEFAULT NULL,
  `schema_json` JSON DEFAULT NULL COMMENT 'form-create rules',
  `perms_json` JSON DEFAULT NULL COMMENT '角色权限矩阵',
  `process_definition_key` VARCHAR(64) DEFAULT NULL COMMENT 'bpm 流程定义 key',
  `remark` VARCHAR(500) DEFAULT NULL,
  `creator` VARCHAR(64) DEFAULT '',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` VARCHAR(64) DEFAULT '',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` BIT NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='表单模板';

-- 模板版本
CREATE TABLE `form_template_version` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `template_id` BIGINT NOT NULL,
  `template_code` VARCHAR(64) NOT NULL,
  `version` VARCHAR(16) NOT NULL,
  `status` VARCHAR(16) NOT NULL COMMENT 'DRAFT/APPROVING/PUBLISHED/HISTORY/REJECTED',
  `description` VARCHAR(500) DEFAULT NULL,
  `field_count` INT DEFAULT 0,
  `schema_json` JSON DEFAULT NULL COMMENT '本版本 form-create rules 快照',
  `address_json` JSON DEFAULT NULL COMMENT '本版本的路由/接口快照',
  `process_instance_id` VARCHAR(64) DEFAULT NULL COMMENT 'bpm 流程实例ID',
  `creator` VARCHAR(64) DEFAULT '',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` VARCHAR(64) DEFAULT '',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` BIT NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tpl_ver` (`template_id`, `version`, `deleted`),
  KEY `idx_code` (`template_code`),
  KEY `idx_process_instance` (`process_instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='表单模板版本';

-- 动态表单数据（JSON 存储）
CREATE TABLE `form_data` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `form_code` VARCHAR(64) NOT NULL,
  `form_version` VARCHAR(16) NOT NULL,
  `data_json` JSON NOT NULL,
  `creator` VARCHAR(64) DEFAULT '',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updater` VARCHAR(64) DEFAULT '',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` BIT NOT NULL DEFAULT b'0',
  PRIMARY KEY (`id`),
  KEY `idx_code_version` (`form_code`, `form_version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='表单动态数据';
```

> 注：本模块**不建**审批表，全部交给 bpm 模块的 `act_*` 表。

---

## 三、任务清单

| # | 任务 | 依赖 |
|---|---|---|
| 1 | 模块骨架搭建 | — |
| 2 | 数据库 SQL 脚本 | 1 |
| 3 | 表单模板 CRUD | 1, 2 |
| 4 | 模板版本管理 | 3 |
| 5 | 接入 bpm 发布审批 | 4, bpm 模块 |
| 6 | 动态表单数据 CRUD | 3 |
| 7 | 菜单与权限 SQL | 1 |
| 8 | 单元测试 | 3–6 |

**推荐顺序**：1 → 2 → 3 → 4 → 6 → 5 → 7 → 8

---

## 任务 1：模块骨架搭建

### 目标
新建 `yudao-module-form`，Spring Boot 可扫描到。

### 涉及文件
- `yudao-module-form/pom.xml`
- 根 `pom.xml`（解开 `<module>`）
- `yudao-server/pom.xml`（解开 `<dependency>`）
- `.../enums/ErrorCodeConstants.java`
- `.../enums/DictTypeConstants.java`
- `.../enums/FormTemplateStatusEnum.java`
- `.../enums/FormVersionStatusEnum.java`

### 提示词

```
请在 ruoyi-vue-pro 项目（master-jdk17 分支）中新建业务模块 yudao-module-form，
用于承载「表单设计器」功能。

参考现有模块 yudao-module-bpm 的 pom.xml 与目录结构（不要复制业务代码），
完成如下步骤：

1. yudao-module-form/pom.xml：
   - groupId cn.iocoder.yudao，artifactId yudao-module-form
   - 依赖：yudao-common、yudao-spring-boot-starter-web、
           yudao-spring-boot-starter-security、
           yudao-spring-boot-starter-mybatis、
           yudao-module-bpm（调用 bpm 的 Api 启动流程）
   - 参照 yudao-module-bpm 的 pom 版本与 parent 声明方式

2. 根 pom.xml 的 <modules> 解开 yudao-module-form 注释。

3. yudao-server/pom.xml 解开 yudao-module-form 依赖注释。

4. 包根 cn.iocoder.yudao.module.form，新建枚举：
   - ErrorCodeConstants（区间 1_030_xxx_xxx）：
     FORM_TEMPLATE_CODE_DUPLICATE、FORM_TEMPLATE_NOT_EXISTS、
     FORM_VERSION_NOT_EXISTS、FORM_VERSION_CANNOT_EDIT、
     FORM_DATA_NOT_EXISTS
   - DictTypeConstants：
     FORM_TEMPLATE_STATUS、FORM_VERSION_STATUS、FORM_SCENE_CATEGORY
   - FormTemplateStatusEnum：DRAFT("草稿")、PUBLISHED("已上线")、OFFLINE("已下线")
   - FormVersionStatusEnum：DRAFT、APPROVING、PUBLISHED、HISTORY、REJECTED

   枚举参考 bpm 模块中的写法（@Getter + @AllArgsConstructor + isXxx 判断）。

5. 完成后运行：
   mvn -pl yudao-module-form -am clean compile -Dmaven.test.skip=true
   通过编译。

不生成任何业务类，只做骨架与枚举。
```

### 验收
- [ ] 编译通过
- [ ] bpm 依赖可解析

---

## 任务 2：数据库 SQL 脚本

### 涉及文件
- `sql/mysql/form-designer.sql`

### 提示词

```
请在 ruoyi-vue-pro 项目根目录 sql/mysql/ 下新建 form-designer.sql，
包含 3 张表 DDL（见我给的表结构），风格与 sql/mysql 下已有文件一致：

1. form_template：含 code 唯一、current_version、route、api_*、
   schema_json、perms_json、process_definition_key
2. form_template_version：含 template_id + version 联合唯一、
   status、schema_json、address_json、process_instance_id
3. form_data：JSON 存储的动态数据，按 form_code + form_version 建索引

要求：
- InnoDB + utf8mb4
- 审计列命名与其它表保持一致：
  creator、create_time、updater、update_time、deleted
- 文件末尾追加初始化示例：一条 FT-SCENE-LIB 模板 + 对应 V1.0 版本
- 不新增审批表（审批全部交给 bpm 的 act_* 表）

不要修改其它已有 sql 文件。
```

### 验收
- [ ] DDL 语法正确
- [ ] 初始化数据可插入

---

## 任务 3：表单模板 CRUD

### 涉及文件
- `dal/dataobject/template/FormTemplateDO.java`
- `dal/mysql/template/FormTemplateMapper.java`
- `service/template/FormTemplateService.java`
- `service/template/FormTemplateServiceImpl.java`
- `controller/admin/template/FormTemplateController.java`
- `controller/admin/template/vo/*.java`（6 个 VO）

### 提示词

```
请在 yudao-module-form 中实现「表单模板」CRUD，
风格严格参照 yudao-module-bpm 的 BpmProcessDefinitionController / Service / Mapper：

1. DO：FormTemplateDO extends BaseDO，@TableName("form_template")，
   字段：id, code, name, category, status, currentVersion, route, apiAdd,
         apiEdit, apiDetail, apiList, schemaJson(String), permsJson(String),
         processDefinitionKey, remark

2. Mapper：FormTemplateMapper extends BaseMapperX<FormTemplateDO>
   - selectByCode(String code)
   - selectPage(PageParam, FormTemplatePageReqVO)：
       code 用 likeIfPresent、name 用 likeIfPresent、
       status 用 eqIfPresent、category 用 eqIfPresent

3. Service 接口 FormTemplateService：
   - Long createTemplate(FormTemplateSaveReqVO)
   - void updateTemplate(FormTemplateSaveReqVO)
   - void deleteTemplate(Long id)
   - void deleteTemplateList(List<Long> ids)
   - FormTemplateDO getTemplate(Long id)
   - FormTemplateDO getTemplateByCode(String code)
   - PageResult<FormTemplateDO> getTemplatePage(FormTemplatePageReqVO)
   - List<FormTemplateDO> getTemplateList()
   - Long copyTemplate(FormTemplateCopyReqVO)
   - void updateTemplateSchema(FormTemplateSchemaReqVO)
   - void updateTemplateAddress(FormTemplateAddressReqVO)
   - void updateTemplatePerms(FormTemplatePermsReqVO)

4. ServiceImpl：
   - createTemplate：code 唯一校验 → FORM_TEMPLATE_CODE_DUPLICATE；
     code 正则 ^[A-Za-z][A-Za-z0-9_-]*$；同时调用
     FormTemplateVersionService.createVersion(id, "初始版本")
   - updateTemplate：不允许修改 code
   - copyTemplate：生成新 code 与 name，从源模板复制 schemaJson，同时创建 V0.1
   - updateTemplateSchema：写 form_template.schema_json；同时调用
     FormTemplateVersionService.updateVersionSchemaOfDraft(id, schemaJson)
   - updateTemplateAddress：写 form_template.route / api_*；同时刷草稿版本 address_json
   - 所有写方法 @Transactional(rollbackFor = Exception.class)

5. Controller：FormTemplateController，@RequestMapping("/form/template")
   - POST /create（@PreAuthorize form:template:create）
   - PUT /update（form:template:update）
   - DELETE /delete?id=（form:template:delete）
   - DELETE /delete-list?ids=
   - GET /get?id=（form:template:query）
   - GET /get-by-code?code=（form:template:query）
   - GET /page（form:template:query）
   - GET /list-all-simple（form:template:query）
   - POST /copy（form:template:copy）
   - PUT /update-schema（form:template:update）
   - PUT /update-address（form:template:address）
   - PUT /update-perms（form:template:permission）

   返回 CommonResult.success(...) / CommonResult.success(PageResult)

6. VO 划分参考 bpm 的 vo 目录风格：
   - FormTemplateSaveReqVO（id 为空=新增）
   - FormTemplatePageReqVO extends PageParam
   - FormTemplateRespVO
   - FormTemplateCopyReqVO
   - FormTemplateAddressReqVO
   - FormTemplateSchemaReqVO
   - FormTemplatePermsReqVO

完成后 mvn -pl yudao-module-form -am test-compile -Dmaven.test.skip=true 通过。
```

### 验收
- [ ] 6 个接口可调通
- [ ] 编码唯一校验生效
- [ ] 复制模板并生成新编码

---

## 任务 4：模板版本管理

### 涉及文件
- `dal/dataobject/version/FormTemplateVersionDO.java`
- `dal/mysql/version/FormTemplateVersionMapper.java`
- `service/version/FormTemplateVersionService.java`
- `service/version/FormTemplateVersionServiceImpl.java`
- `controller/admin/version/FormTemplateVersionController.java`
- `controller/admin/version/vo/*.java`

### 提示词

```
请在 yudao-module-form 中实现「版本管理」，风格参照 bpm 模块。

1. DO：FormTemplateVersionDO extends BaseDO，@TableName("form_template_version")
   字段：id、templateId、templateCode、version、status、description、
        fieldCount、schemaJson(String)、addressJson(String)、processInstanceId

2. Mapper：FormTemplateVersionMapper extends BaseMapperX
   - selectListByTemplateId(Long templateId)
   - selectByTemplateIdAndVersion(Long templateId, String version)
   - selectByProcessInstanceId(String processInstanceId)

3. Service 接口 FormTemplateVersionService：
   - Long createVersion(Long templateId, String description)
   - void updateVersionSchemaOfDraft(Long templateId, String schemaJson)
   - void updateVersionSchema(Long versionId, String schemaJson)
   - void updateVersionAddress(Long versionId, String addressJson)
   - List<FormTemplateVersionDO> getVersionList(Long templateId)
   - FormTemplateVersionDO getVersion(Long versionId)
   - FormTemplateVersionCompareRespVO compare(Long versionId1, Long versionId2)
   - void submitPublish(Long versionId)   // 委托给任务 5 的发布服务
   - void publish(Long versionId)         // 审批通过后回写
   - void reject(Long versionId)          // 审批驳回后回写
   - void markHistory(Long templateId)    // 上线后旧版本转 HISTORY

4. ServiceImpl 关键逻辑：
   - createVersion：
       若无 currentVersion → 版本号 V0.1
       若有 → 在最大版本号上 +1（V0.1 → V0.2）
       status = DRAFT
       field_count = 从 schemaJson 解析得到（form-create rules 数组长度）
   - updateVersionSchemaOfDraft：找到当前 template 下最新 DRAFT 版本更新；
     若不存在则新建
   - publish：
       a. 目标版本 status = PUBLISHED
       b. 同 template 下其它 PUBLISHED 全部改为 HISTORY
       c. 回写 form_template.current_version = version，
          form_template.status = PUBLISHED
   - reject：目标版本 status = REJECTED
   - compare：
       入参两个 versionId，加载两份 schemaJson（form-create rules 数组）
       以 rule.field 为主键做 diff，输出：
       {
         leftVersion, rightVersion,
         rows: [ { diffType: ADD/REMOVE/MODIFY/SAME,
                   field, label, attr, oldValue, newValue } ],
         stats: { add, remove, modify, same }
       }
       attr 至少比对：title、type、required、span/col、options.length、
                     props.defaultValue
       MODIFY 时每条 attr 差异生成一行
   - 只有 DRAFT / REJECTED 可编辑；APPROVING / PUBLISHED / HISTORY
     抛 FORM_VERSION_CANNOT_EDIT

5. Controller：FormTemplateVersionController，@RequestMapping("/form/version")
   - GET /list?templateId=（form:version:query）
   - GET /get?id=（form:version:query）
   - POST /create（form:version:create）
   - PUT /update-schema（form:version:update）
   - PUT /update-address（form:version:update）
   - PUT /submit-publish?versionId=（form:version:submit）
   - GET /compare?versionId1=&versionId2=（form:version:query）

完成后 mvn -pl yudao-module-form -am test-compile -Dmaven.test.skip=true 通过。
```

### 验收
- [ ] 版本号自动递增
- [ ] publish 时旧版本转 HISTORY
- [ ] compare 统计正确

---

## 任务 5：接入 bpm 发布审批

### 目标
版本提交发布时调 bpm 模块创建流程实例；bpm 审批结束后回调本模块。

### 涉及文件
- `service/version/FormTemplateVersionServiceImpl.java`（补充实现）
- `service/version/FormTemplatePublishService.java`（可选拆分）
- `framework/bpm/FormBpmProcessListener.java`（监听 bpm 事件）

### 提示词

```
请在 yudao-module-form 中实现「版本发布审批」，把审批流转交给 bpm 模块，
本模块不再自研审批状态机。参考 bpm 模块中其它业务接入的写法
（例如 yudao-module-bpm 里若有业务方启动流程的示例代码，请参照）。

流程定义 key 约定：form-template-publish

1. FormTemplateVersionServiceImpl.submitPublish(Long versionId)：
   a. 校验版本状态为 DRAFT 或 REJECTED，否则
      ServiceExceptionUtil.exception(FORM_VERSION_CANNOT_EDIT)
   b. 调 BpmProcessInstanceApi#createProcessInstance：
        - processDefinitionKey = "form-template-publish"
        - businessKey = versionId
        - variables 至少包含：
            templateCode、templateName、version、description、applicantId
   c. 将 version.status 改为 APPROVING
   d. 记录返回的 processInstanceId 到 version.process_instance_id
   e. 返回版本 id

2. 监听 bpm 流程结束事件（参考 bpm 已有的事件机制）：
   新建 framework/bpm/FormBpmProcessListener.java，实现 bpm 提供的监听接口
   （例如 BpmProcessInstanceStatusListener 或 bpm 已有 SPI），
   当 businessKey 属于 form_template_version 时：
   - 流程通过 → 调 FormTemplateVersionService.publish(versionId)
   - 流程驳回 → 调 FormTemplateVersionService.reject(versionId)

   如果 bpm 模块没有现成的 Listener 接口，请改为：
   a. 在 BpmProcessInstanceApi 中新增一个 getStatus(processInstanceId) 查询接口
   b. 由本模块提供一个定时任务（Job），每 30s 扫描 status = APPROVING 的版本，
      查询 bpm 流程状态并回写；此方案作为兜底。

   请先阅读 yudao-module-bpm 的 api 目录与 event 目录，按现有机制最合适的方式实现，
   并在代码注释里写明选择该方式的原因。

3. publish/reject 只回写版本状态与 form_template.current_version，不做别的。

4. 通过 yudao-server 启动能扫描到本模块的 Listener（确保包路径在
   cn.iocoder.yudao.module.form 下）。

完成后 mvn -pl yudao-module-form -am test-compile -Dmaven.test.skip=true 通过。
```

### 验收
- [ ] 提交发布后 bpm 待办出现
- [ ] 审批通过后模板 current_version 更新
- [ ] 审批驳回后版本状态变 REJECTED

---

## 任务 6：动态表单数据 CRUD

### 涉及文件
- `dal/dataobject/data/FormDataDO.java`
- `dal/mysql/data/FormDataMapper.java`
- `service/data/FormDataService.java`
- `service/data/FormDataServiceImpl.java`
- `controller/admin/data/FormDataController.java`
- `controller/admin/data/vo/*.java`

### 提示词

```
请在 yudao-module-form 中实现「动态表单数据」CRUD，风格参照 bpm 模块。

1. DO：FormDataDO extends BaseDO，@TableName("form_data")
   字段：id、formCode、formVersion、dataJson(String)

2. Mapper：FormDataMapper extends BaseMapperX
   - selectPageByCode(PageParam, String formCode)

3. Service 接口 FormDataService：
   - Long createFormData(FormDataSaveReqVO)
   - void updateFormData(FormDataSaveReqVO)
   - void deleteFormData(Long id)
   - void deleteFormDataList(List<Long> ids)
   - FormDataDO getFormData(Long id)
   - PageResult<FormDataDO> getFormDataPage(FormDataPageReqVO)

4. ServiceImpl：
   - create：formCode 必须存在（调 FormTemplateService.getTemplateByCode），
             否则抛 FORM_TEMPLATE_NOT_EXISTS
   - data 用 Jackson ObjectMapper 序列化为 JSON 字符串；
     使用项目已有的 JsonUtils（若存在）
   - form_version = template.currentVersion
   - update 不换 formCode / formVersion
   - getFormDataPage 用 LambdaQueryWrapperX 按 formCode 过滤

5. Controller：FormDataController，@RequestMapping("/form/data")
   - POST /create（form:data:create）
   - PUT /update（form:data:update）
   - DELETE /delete?id=（form:data:delete）
   - DELETE /delete-list?ids=（form:data:delete）
   - GET /get?id=（form:data:query）
   - GET /page?formCode=&pageNo=&pageSize=（form:data:query）

   返回 CommonResult<T>。

6. VO：
   - FormDataSaveReqVO { id?, formCode, data: Map<String,Object> }
   - FormDataRespVO { id, formCode, formVersion, data: Map<String,Object>, createTime }
   - FormDataPageReqVO extends PageParam { formCode }

完成后 mvn -pl yudao-module-form -am test-compile -Dmaven.test.skip=true 通过。
```

### 验收
- [ ] formCode 不存在抛错
- [ ] JSON 序列化往返正确

---

## 任务 7：菜单与权限 SQL

### 涉及文件
- `sql/mysql/form-designer-menu.sql`

### 提示词

```
请在 sql/mysql/form-designer-menu.sql 中编写菜单初始化 SQL。
参照 sql/mysql 下已有的 bpm 菜单 SQL 的写法（system_menu 表）。

菜单结构：
- 一级目录：表单设计器（parent_id=0，path=/form-designer，icon=ep:edit-pen）
  - 模板列表（path=template，component=form-designer/template/index，
    权限 form:template:query）
  - 数据字典（复用 system 的字典菜单或另建，权限 form:dict:query）
- 路由带动态 id 的页面：
  - 设计器（path=design/:id，component=form-designer/designer/index，
    meta.hidden=true，权限 form:template:designer）
  - 版本管理（path=version/:id，component=form-designer/version/index，
    meta.hidden=true，权限 form:version:query）
  - 表单数据（path=data/:id，component=form-designer/data/index，
    meta.hidden=true，权限 form:data:query）

权限点（按钮级，type=3）：
  form:template:query / create / update / delete / copy / designer / address / data / version / permission
  form:version:query / create / update / submit
  form:data:query / create / update / delete

要求：
- 字段与现有 system_menu 完全一致
- parent_id 用子查询形式（参照 bpm 菜单 SQL）
- hidden 页面用 meta 字段控制（若 system_menu 有对应字段；否则用 visible=0）

不要修改其它已有 sql 文件。
```

### 验收
- [ ] 菜单可显示
- [ ] 权限点与后端 @PreAuthorize 一致
- [ ] 带 `:id` 的动态路由前端能匹配到组件

---

## 任务 8：单元测试

### 涉及文件
- `src/test/java/cn/iocoder/yudao/module/form/service/template/FormTemplateServiceImplTest.java`
- `src/test/java/cn/iocoder/yudao/module/form/service/version/FormTemplateVersionServiceImplTest.java`
- `src/test/java/cn/iocoder/yudao/module/form/service/data/FormDataServiceImplTest.java`

### 提示词

```
请为 yudao-module-form 补充单元测试，
测试基类与断言方式参照 yudao-module-bpm 下已有单测。

使用 BaseDbUnitTest（H2 内存库）+ @Import + @Resource，断言用 AssertUtils。

场景：

【FormTemplateServiceImplTest】
1. createTemplate 成功
2. createTemplate 编码重复 → FORM_TEMPLATE_CODE_DUPLICATE
3. updateTemplate 不允许改 code
4. deleteTemplate 逻辑删除
5. copyTemplate 后编码唯一

【FormTemplateVersionServiceImplTest】
1. createVersion 版本号递增
2. publish 后原 PUBLISHED → HISTORY
3. publish 后 form_template.current_version 更新
4. updateVersionSchema 对 APPROVING 版本 → FORM_VERSION_CANNOT_EDIT
5. compare 统计正确

【FormDataServiceImplTest】
1. create 时 formCode 不存在 → FORM_TEMPLATE_NOT_EXISTS
2. create + getFormDataPage 分页正确
3. update 不改 formCode
4. delete 逻辑删除

完成后运行：
mvn -pl yudao-module-form -am test
所有用例通过。
```

### 验收
- [ ] 全部单测通过
- [ ] Service 层主流程有覆盖

---

## 四、验收总则

1. `mvn -B package -Dmaven.test.skip=true` 全量构建通过
2. `mvn -pl yudao-module-form -am test` 全部单测通过
3. `/form/template/page` 可返回分页数据
4. 提交发布后 bpm 待办出现，走完审批后 `current_version` 更新
5. 权限点与前端 `v-hasPermi`、菜单 SQL 三处一致
6. 无自研审批表，审批数据全部落 bpm 的 `act_*` 表