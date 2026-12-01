# 表单设计器模块后端开发任务完成清单

> 状态更新：2026-11-27。以当前代码为准（JDK 25 / Spring Boot 4.1.0，form 模块已在根 pom 启用）。
> 权威进度见 `docs/10-基于dtps的后续优化路线图.md` §六实施记录。

## 任务概览

| # | 任务 | 状态 | 依赖 | 说明 |
|---|------|------|------|------|
| 1 | 模块骨架搭建 | ✅ 完成 | — | `yudao-module-form` 已在根 pom 启用 |
| 2 | 数据库 SQL 脚本 | ✅ 完成 | 1 | `backend/sql/mysql/form_designer.sql`（5 张表）；`form_menu.sql` |
| 3 | 表单模板 CRUD | ✅ 完成 | 1, 2 | `FormTemplateController/Service`（含 schema/地址/权限更新、复制） |
| 4 | 模板版本管理 | ✅ 完成 | 3 | `FormTemplateVersionController/Service`（草稿→审批→发布/历史状态机） |
| 5 | 接入 bpm 发布审批 | ✅ 完成 | 4, bpm 模块 | `submitPublish` + `FormApprovalListener` 按 businessKey 回调 |
| 6 | 动态表单数据 CRUD | ✅ 完成 | 3 | `FormDataController/Service`（增删改查/暂存/提交/变更/行级版本） |
| 7 | 菜单与权限 SQL | ✅ 完成 | 1 | `form_menu.sql` |
| 8 | 单元测试 | ⏳ 待完成 | 3–6 | `yudao-module-form/src/test` 尚未建立（对应路线图 D4） |

## 后续优化

基于 dtps 对照的优化按 `docs/10-基于dtps的后续优化路线图.md` 执行，阶段 A/B/C 已完成（2026-11-27），阶段 D 进行中。
