<template>
  <ContentWrap>
    <!-- 业务说明（按要求前端不显示，注释保留）：
    <el-alert type="info" :closable="false" show-icon class="mb-15px">
      版本对比：按字段 key 维度比较两个版本，新增 / 删除 / 修改 / 未变四类一目了然。
    </el-alert>
    -->

    <!-- 顶部操作栏 -->
    <div class="flex items-center justify-between mb-15px flex-wrap gap-10px">
      <div class="flex items-center gap-10px overflow-hidden">
        <el-button @click="goBack">
          <Icon icon="ep:back" /> 返回版本管理
        </el-button>
        <span class="text-16px font-bold truncate">{{ templateCode }}</span>
        <span class="text-gray-500">（{{ leftId }} → {{ rightId }}）</span>
      </div>
    </div>

    <!-- 差异类型筛选：点击标签按类型查看某一种差异 -->
    <el-tabs v-model="activeType" class="mb-15px version-diff-tabs">
      <el-tab-pane label="全部" name="ALL" />
      <el-tab-pane :label="`新增 (${stats.add})`" name="新增" />
      <el-tab-pane :label="`删除 (${stats.del})`" name="删除" />
      <el-tab-pane :label="`修改 (${stats.mod})`" name="修改" />
      <el-tab-pane :label="`未变 (${stats.same})`" name="未变" />
    </el-tabs>

    <!-- 差异表 -->
    <el-table
      v-loading="loading"
      :data="filteredRows"
      :row-class-name="rowClassName"
      border
      size="small"
    >
      <el-table-column label="差异类型" width="100">
        <template #default="scope">
          <el-tag :type="DIFF_TAG[scope.row.diffType]?.type || 'info'" size="small">
            {{ scope.row.diffType }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="字段标识" prop="fieldKey" width="180" />
      <el-table-column label="字段名称" prop="fieldLabel" width="160" />
      <el-table-column label="旧版本" prop="beforeDesc" min-width="200" show-overflow-tooltip />
      <el-table-column label="新版本" prop="afterDesc" min-width="200" show-overflow-tooltip />
    </el-table>
  </ContentWrap>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTemplateVersionDiff } from '@/api/form'
import type { VersionDiffVO } from '@/api/form'

defineOptions({ name: 'FormDesignerVersionCompare' })

const route = useRoute()
const router = useRouter()
const templateCode = computed(() => route.params.templateCode as string)
const leftId = computed(() => route.params.left as string)
const rightId = computed(() => route.params.right as string)

const diffRows = ref<VersionDiffVO[]>([])
const loading = ref(false)

/** 差异类型筛选（点击标签查看某一类） */
const activeType = ref<'ALL' | '新增' | '删除' | '修改' | '未变'>('ALL')
const filteredRows = computed(() =>
  activeType.value === 'ALL'
    ? diffRows.value
    : diffRows.value.filter((r) => r.diffType === activeType.value)
)

/** diffType 是后端返回的中文（新增 / 删除 / 修改 / 未变） */
const DIFF_TAG: Record<string, { type: 'success' | 'danger' | 'warning' | 'info' }> = {
  新增: { type: 'success' },
  删除: { type: 'danger' },
  修改: { type: 'warning' },
  未变: { type: 'info' }
}

/** 左侧为旧版本（versionIdA）、右侧为新版本（versionIdB），统计四类差异 */
const stats = computed(() => {
  const s = { add: 0, del: 0, mod: 0, same: 0 }
  diffRows.value.forEach((r) => {
    if (r.diffType === '新增') s.add++
    else if (r.diffType === '删除') s.del++
    else if (r.diffType === '修改') s.mod++
    else if (r.diffType === '未变') s.same++
  })
  return s
})

const rowClassName = ({ row }: { row: VersionDiffVO }): string => {
  if (row.diffType === '新增') return 'row-add'
  if (row.diffType === '删除') return 'row-del'
  if (row.diffType === '修改') return 'row-mod'
  return ''
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getTemplateVersionDiff(leftId.value, rightId.value)
    diffRows.value = res || []
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  const tid = route.query.tid as string
  router.push(tid ? `/form-designer/version/${tid}` : '/form-designer/index')
}

watch(() => route.fullPath, loadData)
onMounted(loadData)
</script>

<style scoped>
:deep(.row-add) {
  background-color: var(--el-color-success-light-9);
}
:deep(.row-del) {
  background-color: var(--el-color-danger-light-9);
}
:deep(.row-mod) {
  background-color: var(--el-color-warning-light-9);
}
.version-diff-tabs :deep(.el-tabs__header) {
  margin-bottom: 0;
}
</style>
