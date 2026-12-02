<template>
  <div class="home-page">
    <el-row :gutter="12">
      <!-- 左侧：业务人员快捷填写（已发布且有当前版本的模板，按课题类型分组） -->
      <el-col :xl="16" :lg="16" :md="24" :sm="24" :xs="24" class="mb-12px">
        <el-card shadow="never" class="h-full">
          <template #header>
            <div class="card-header">
              <span class="card-title">填写业务表单</span>
              <el-link type="primary" :underline="false" @click="router.push('/form-fill/index')">
                查看全部
              </el-link>
            </div>
          </template>
          <div v-for="group in fillTemplateGroups" :key="group.type" class="mb-16px">
            <div class="mb-8px flex items-center">
              <span class="text-14px font-bold text-gray-700">{{ group.label }}</span>
              <span class="ml-8px text-12px text-gray-400">（{{ group.list.length }}）</span>
            </div>
            <el-row :gutter="12">
              <el-col
                v-for="template in group.list"
                :key="template.id"
                :xl="8"
                :lg="8"
                :md="12"
                :sm="12"
                :xs="24"
                class="mb-12px"
              >
                <el-card
                  shadow="hover"
                  class="h-full cursor-pointer"
                  :body-style="{ padding: '12px' }"
                  @click="handleFill(template)"
                >
                  <div class="flex items-center">
                    <div class="fill-icon">
                      <span class="text-12px text-white">
                        {{ subString(template.templateName || '', 0, 2) }}
                      </span>
                    </div>
                    <div class="ml-10px min-w-0 flex-1">
                      <div class="truncate text-14px" :title="template.templateName">
                        {{ template.templateName }}
                      </div>
                      <div class="mt-4px truncate text-12px text-gray-400">
                        {{ template.templateCode }} · {{ template.currentVersion }}
                      </div>
                    </div>
                  </div>
                </el-card>
              </el-col>
            </el-row>
          </div>
          <el-empty
            v-if="!fillTemplateGroups.length"
            :image-size="60"
            description="暂无已上线的表单模板"
          >
            <template #default>
              <el-link
                type="primary"
                :underline="false"
                @click="router.push('/form-designer/index')"
              >
                去模板列表发布一个
              </el-link>
            </template>
          </el-empty>
        </el-card>
      </el-col>

      <!-- 右侧：我的待办（BPM 审批待办，点击直达流程详情办理） -->
      <el-col :xl="8" :lg="8" :md="24" :sm="24" :xs="24" class="mb-12px">
        <el-card shadow="never" class="h-full">
          <template #header>
            <div class="card-header">
              <span class="card-title">
                我的待办
                <el-tag
                  v-if="todoTotal"
                  type="danger"
                  effect="dark"
                  size="small"
                  round
                  class="ml-6px align-middle"
                >
                  {{ todoTotal > 99 ? '99+' : todoTotal }}
                </el-tag>
              </span>
              <el-link type="primary" :underline="false" @click="goTodoPage">查看全部</el-link>
            </div>
          </template>
          <el-skeleton :loading="todoLoading" animated :rows="5">
            <template #default>
              <div v-if="todoList.length" class="todo-list">
                <div
                  v-for="item in todoList"
                  :key="item.id"
                  class="todo-item"
                  @click="handleTodoClick(item)"
                >
                  <div class="todo-badge">
                    <Icon icon="ep:bell" :size="15" />
                  </div>
                  <div class="min-w-0 flex-1">
                    <div class="flex items-center gap-6px">
                      <span class="todo-title" :title="item.processInstance?.name">
                        {{ item.processInstance?.name || '流程审批' }}
                      </span>
                      <el-tag v-if="item.name" size="small" effect="plain" round class="shrink-0">
                        {{ item.name }}
                      </el-tag>
                    </div>
                    <div class="todo-meta">
                      <span class="truncate">
                        {{ item.processInstance?.startUser?.nickname || '未知用户' }} 发起
                      </span>
                      <span class="shrink-0">{{ formatPast(item.createTime) }}</span>
                    </div>
                  </div>
                  <span class="todo-action">
                    办理
                    <Icon icon="ep:arrow-right" :size="12" />
                  </span>
                </div>
              </div>
              <el-empty v-else :image-size="60" description="暂无待办任务，休息一下吧" />
            </template>
          </el-skeleton>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script lang="ts" setup>
import { getTemplatePage } from '@/api/form'
import type { FormTemplateVO } from '@/api/form'
import * as TaskApi from '@/api/bpm/task'
import { subString } from '@/utils'
import { formatPast } from '@/utils/formatTime'
import { useRouter } from 'vue-router'

defineOptions({ name: 'Index' })

const router = useRouter()

// ========== 我的待办 ==========

interface TodoTaskVO {
  id: string
  name: string
  createTime: string
  processInstance?: {
    id: string
    name?: string
    startUser?: { nickname?: string }
  }
}

const todoList = ref<TodoTaskVO[]>([])
const todoTotal = ref(0)
const todoLoading = ref(true)

/** 首页只展示最近 6 条待办，完整列表走「待办任务」页 */
const getTodoList = async () => {
  todoLoading.value = true
  try {
    const data = await TaskApi.getTaskTodoPage({ pageNo: 1, pageSize: 6 })
    todoList.value = data?.list ?? []
    todoTotal.value = data?.total ?? 0
  } catch {
    // 待办属于首页增强信息，接口异常时静默降级为不展示
    todoList.value = []
    todoTotal.value = 0
  } finally {
    todoLoading.value = false
  }
}

/** 点击待办：跳转流程详情，带 taskId 即可直接办理 */
const handleTodoClick = (item: TodoTaskVO) => {
  if (!item.processInstance?.id) {
    return
  }
  router.push({
    name: 'BpmProcessInstanceDetail',
    query: { id: item.processInstance.id, taskId: item.id }
  })
}

/** 待办任务页路径由后端菜单动态注册，这里按路由表反查，避免写死路径失效 */
const goTodoPage = () => {
  const target = router.getRoutes().find((route) => route.path.includes('/task/todo'))
  router.push(target?.path || '/bpm/task/todo')
}

// ========== 填写业务表单 ==========

const fillTemplates = ref<FormTemplateVO[]>([])

/**
 * 只取已上线（PUBLISHED）的模板，且必须有当前版本号。
 * 后端 /form/template/page 已按模板级权限矩阵过滤可见性，这里无需再判权限。
 */
const getFillTemplates = async () => {
  try {
    const res = await getTemplatePage({ status: 'PUBLISHED', pageNo: 1, pageSize: 8 })
    fillTemplates.value = (res?.records ?? [])
      .filter((t) => !!t.currentVersion)
      // 无新增权限的模板点进去也会被后端拒绝，首页直接不展示
      .filter((t) => t.canAdd !== false)
  } catch {
    // 首页属于展示增强，接口异常时静默降级为不展示，不影响其他区块
    fillTemplates.value = []
  }
}

/** 按课题类型分组：场景库课题 / 通用课题（与填写页、数据页口径一致） */
const fillTemplateGroups = computed(() => {
  const scene = fillTemplates.value.filter((t) => t.subjectType === 'scene')
  const common = fillTemplates.value.filter((t) => t.subjectType !== 'scene')
  const groups: { type: string; label: string; list: FormTemplateVO[] }[] = []
  if (scene.length) groups.push({ type: 'scene', label: '场景库课题', list: scene })
  if (common.length) groups.push({ type: 'common', label: '通用课题', list: common })
  return groups
})

/** 点击模板卡片 = 表单数据页「新增」 */
const handleFill = (template: FormTemplateVO) => {
  router.push(`/form-data/${template.id}/create`)
}

onMounted(() => {
  getTodoList()
  getFillTemplates()
})
</script>

<style lang="scss" scoped>
.home-page {
  /* 卡片头：标题 + 右侧「查看全部」，两块卡片保持同一视觉语言 */
  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .card-title {
    font-size: 16px;
    font-weight: 700;
    line-height: 1.4;
    color: var(--el-text-color-primary);
  }
}

/* ========== 我的待办 ========== */
.todo-list {
  max-height: 360px;
  overflow-y: auto;
}

.todo-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 8px;
  cursor: pointer;
  border-radius: 6px;
  transition: background-color 0.2s;

  & + .todo-item {
    border-top: 1px solid var(--el-border-color-lighter);
  }

  &:hover {
    background-color: var(--el-fill-color-light);

    .todo-action {
      color: var(--el-color-primary);
      opacity: 1;
    }
  }
}

/* 待办左侧图标块 */
.todo-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  color: var(--el-color-primary);
  background-color: var(--el-color-primary-light-9);
  border-radius: 50%;
}

.todo-title {
  overflow: hidden;
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.todo-meta {
  display: flex;
  gap: 6px;
  margin-top: 4px;
  overflow: hidden;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
}

.todo-action {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  gap: 2px;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  opacity: 0;
  transition: all 0.2s;
}

/* 触屏 / 无 hover 场景常显「办理」，避免不可点击的错觉 */
@media (hover: none) {
  .todo-action {
    opacity: 1;
  }
}

/* 模板卡片左侧色块：取模板名前两个字，与「填写业务表单」页保持同一视觉语言 */
.fill-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  background-color: #3e7bff;
  border-radius: 6px;
}
</style>
