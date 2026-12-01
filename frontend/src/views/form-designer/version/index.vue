<template>
  <ContentWrap>
    <!-- 业务说明（按要求前端不显示，注释保留）：
    <el-alert type="info" :closable="false" show-icon class="mb-15px">
      版本管理：每条版本是设计器配置（conf + fields）的冻结快照；点「发布」后运行态立即生效，
      旧上线版本自动降级为历史版本。
    </el-alert>
    -->

    <!-- 顶部操作栏 -->
    <div class="flex items-center justify-between mb-15px flex-wrap gap-10px">
      <div class="flex items-center gap-10px overflow-hidden">
        <el-button @click="goBack">
          <Icon icon="ep:back" /> 返回
        </el-button>
        <span class="text-16px font-bold truncate">{{ template?.templateName || '版本管理' }}</span>
        <el-tag v-if="template?.templateCode" size="small" type="info">{{ template.templateCode }}</el-tag>
        <el-tag v-if="template?.currentVersion" size="small" type="success">{{ template.currentVersion }}</el-tag>
        <el-tag v-else size="small" type="info">未上线</el-tag>
      </div>
      <div class="flex items-center gap-8px flex-shrink-0">
        <el-button v-hasPermi="['form:template:update']" @click="handleCreate">
          <Icon icon="ep:plus" /> 新建版本
        </el-button>
        <el-button type="primary" :disabled="publishDisabled" :loading="publishing" @click="handlePublish">
          <Icon icon="ep:upload" /> 发布
        </el-button>
        <el-button type="primary" plain :disabled="compareDisabled" @click="handleCompare">
          <Icon icon="ep:refresh" /> 版本对比
        </el-button>
      </div>
    </div>

    <!-- 版本列表 -->
    <el-table
      v-loading="loading"
      :data="versionList"
      @selection-change="handleSelectionChange"
      border
      size="small"
    >
      <el-table-column type="selection" width="45" />
      <el-table-column label="版本号" prop="versionNo" width="100" />
      <el-table-column label="状态" width="100">
        <template #default="scope">
          <el-tag :type="VER_STATUS_TAG[scope.row.status]?.type || 'info'" size="small">
            {{ VER_STATUS_TAG[scope.row.status]?.label || scope.row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="上线标记" width="90" align="center">
        <template #default="scope">
          <el-tag v-if="scope.row.status === 'PUBLISHED'" type="success" size="small">已上线</el-tag>
          <span v-else class="text-gray-400">-</span>
        </template>
      </el-table-column>
      <el-table-column label="版本说明" prop="changeLog" min-width="160" show-overflow-tooltip />
      <el-table-column label="字段数" width="80" align="center">
        <template #default="scope">{{ countFields(scope.row.fields) }}</template>
      </el-table-column>
      <el-table-column label="创建人" prop="createBy" width="120" show-overflow-tooltip />
      <el-table-column label="创建时间" prop="createTime" width="160">
        <template #default="scope">{{ dateFormatter({} as any, {} as any, scope.row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="scope">
          <div class="whitespace-nowrap">
            <el-button type="primary" link @click="openView(scope.row)">查看</el-button>
            <el-button type="primary" link @click="handleEdit(scope.row)">表单设计</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 查看版本详情 -->
    <Dialog v-model="viewVisible" title="版本详情" width="560">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="版本号">{{ viewRow?.versionNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="VER_STATUS_TAG[viewRow?.status ?? '']?.type || 'info'" size="small">
            {{ VER_STATUS_TAG[viewRow?.status ?? '']?.label || viewRow?.status }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="版本说明">{{ viewRow?.changeLog || '-' }}</el-descriptions-item>
        <el-descriptions-item label="字段数">
          {{ viewRow ? countFields(viewRow.fields) : 0 }}
        </el-descriptions-item>
        <el-descriptions-item label="发布时间">
          {{ viewRow?.publishTime ? dateFormatter({} as any, {} as any, viewRow.publishTime) : '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="发布人">{{ viewRow?.publishBy || '-' }}</el-descriptions-item>
      </el-descriptions>
    </Dialog>

    <!-- 新建版本弹窗 -->
    <VersionForm ref="versionFormRef" @success="loadData" />
  </ContentWrap>
</template>

<script setup lang="ts">
import { computed, onActivated, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { dateFormatter } from '@/utils/formatTime'
import { getTemplate, getTemplateVersionList, publishTemplateVersion } from '@/api/form'
import type { FormTemplate, FormTemplateVersion } from '@/api/form'
import VersionForm from '@/views/form-designer/components/VersionForm.vue'

defineOptions({ name: 'FormDesignerVersion' })

const message = useMessage()

const route = useRoute()
const router = useRouter()
/** 路由参数是模板 id（差异 17：版本接口按 templateId 取数；规划原写 templateCode 已适配） */
const id = route.params.id as string

const template = ref<FormTemplate>()
const versionList = ref<FormTemplateVersion[]>([])
const loading = ref(false)
/** 发布中（按钮 loading） */
const publishing = ref(false)
const selected = ref<FormTemplateVersion[]>([])
const viewVisible = ref(false)
const viewRow = ref<FormTemplateVersion>()

/** 版本状态映射（真实枚举：DRAFT / PUBLISHED / HISTORY，APPROVING / REJECTED 为免审批前遗留值） */
const VER_STATUS_TAG: Record<
  string,
  { label: string; type: 'success' | 'info' | 'warning' | 'danger' | '' }
> = {
  DRAFT: { label: '草稿', type: 'info' },
  PUBLISHED: { label: '已上线', type: 'success' },
  HISTORY: { label: '历史', type: '' },
  APPROVING: { label: '审批中', type: 'warning' },
  REJECTED: { label: '已驳回', type: 'danger' }
}

/** 统计业务字段数（不含 divider / desc 布局控件），口径与列表页 fieldCount 一致 */
const countFields = (fields?: string[]): number => {
  if (!fields?.length) return 0
  let count = 0
  fields.forEach((item) => {
    try {
      const rule = JSON.parse(item)
      if (rule.type !== 'divider' && rule.type !== 'desc') count++
    } catch {
      count++
    }
  })
  return count
}

const publishDisabled = computed(
  () => selected.value.length !== 1 || selected.value[0]?.status === 'PUBLISHED'
)
const compareDisabled = computed(() => selected.value.length !== 2)

const loadData = async () => {
  loading.value = true
  try {
    const [tplRes, verRes] = await Promise.all([getTemplate(id), getTemplateVersionList(id)])
    template.value = tplRes
    versionList.value = verRes || []
  } finally {
    loading.value = false
  }
}

const handleSelectionChange = (rows: FormTemplateVersion[]) => {
  selected.value = rows
}

const goBack = () => {
  router.push('/form-designer/index')
}

/** 新建版本：打开 VersionForm 弹窗（基于当前草稿生成新版本） */
const versionFormRef = ref()
const handleCreate = () => {
  if (!template.value) return
  versionFormRef.value?.open(template.value)
}

/** 发布：选中 1 条且非已上线（免审批，直接调 publishTemplateVersion，见规划 §1.14） */
const handlePublish = async () => {
  const row = selected.value[0]
  if (!row) return
  publishing.value = true
  try {
    await publishTemplateVersion(row.id as string)
    message.success('发布成功')
    await loadData()
  } catch {
    // 错误已由响应拦截器提示
  } finally {
    publishing.value = false
  }
}

/** 顶部版本对比：选中 2 条（带 tid 便于对比页返回） */
const handleCompare = () => {
  const [a, b] = selected.value
  router.push(`/form-designer/compare/${template.value?.templateCode}/${a.id}/${b.id}?tid=${id}`)
}

const openView = (row: FormTemplateVersion) => {
  viewRow.value = row
  viewVisible.value = true
}

/** 表单设计：进入设计器编辑此条版本号数据的画布（替代「编辑」/「对比」，需求 1/3，mode=edit 携带版本 id） */
const handleEdit = (row: FormTemplateVersion) => {
  router.push(`/form-designer/design/${id}?mode=edit&versionId=${row.id}`)
}

onMounted(loadData)

/** 从设计器（表单设计）/ 版本对比返回、或 tab 切回时刷新版本列表，避免展示旧数据 */
let activatedOnce = false
onActivated(() => {
  if (activatedOnce) loadData()
  activatedOnce = true
})
</script>
