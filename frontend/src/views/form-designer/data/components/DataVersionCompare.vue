<template>
  <Dialog v-model="visible" title="数据版本对比" width="1100px">
    <!-- 差异类型筛选：点击标签按类型查看 -->
    <el-tabs v-model="activeType" class="mb-15px">
      <el-tab-pane label="全部" name="ALL" />
      <el-tab-pane :label="`修改 (${diffStats.changed})`" name="修改" />
      <el-tab-pane :label="`未变 (${diffStats.same})`" name="未变" />
    </el-tabs>

    <el-table v-loading="loading" :data="filteredRows" border :row-class-name="rowClass" size="small">
      <el-table-column label="差异类型" width="90" fixed>
        <template #default="{ row }">
          <el-tag :type="row.changed ? 'warning' : 'info'">{{ row.changed ? '修改' : '未变' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="字段标识" prop="key" width="150" fixed />
      <el-table-column label="字段名称" prop="label" width="150" fixed />
      <!-- 每个对比版本一列：values 与 versions 顺序一一对应，后端已直接返回翻译后的展示文案 -->
      <el-table-column
        v-for="(ver, idx) in versions"
        :key="ver?.id || idx"
        min-width="200"
        show-overflow-tooltip
      >
        <template #header>
          <div class="font-bold">V{{ ver?.verNo }}</div>
          <div class="text-gray-400 text-12px leading-tight">
            {{ ver?.changeType }} · {{ ver?.createBy }}<br />{{ formatDate(ver?.createTime) }}
          </div>
        </template>
        <template #default="{ row }">{{ row.values?.[idx] || '—' }}</template>
      </el-table-column>
    </el-table>
  </Dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { Dialog } from '@/components/Dialog'
import { getDataVersionDiff } from '@/api/form/data'
import { formatDate } from '@/utils/formatTime'

const props = defineProps<{ formTemplateId: string }>()

const visible = defineModel<boolean>({ default: false })
const loading = ref(false)
const diffRows = ref<any[]>([])
const versions = ref<any[]>([])
const diffStats = reactive({ changed: 0, same: 0 })

/** 差异类型筛选（点击标签查看某一类：全部 / 修改 / 未变） */
const activeType = ref<'ALL' | '修改' | '未变'>('ALL')

const open = async (payload: { ids: string[]; dataId: string }) => {
  visible.value = true
  loading.value = true
  try {
    // 后端已在 values 中直接返回翻译后的展示文案（字典值 → label），前端无需再翻译；
    // versions 提供参与对比的版本元信息（顺序即矩阵列顺序）。
    const res = await getDataVersionDiff(props.formTemplateId, payload.dataId, payload.ids)
    versions.value = res?.versions ?? []
    diffRows.value = res?.rows ?? []
    diffStats.changed = diffRows.value.filter((r) => r.changed).length
    diffStats.same = diffRows.value.length - diffStats.changed
  } finally {
    loading.value = false
  }
}

const filteredRows = computed(() =>
  activeType.value === 'ALL'
    ? diffRows.value
    : diffRows.value.filter((r) => (activeType.value === '修改') === !!r.changed)
)

const rowClass = ({ row }: { row: any }) => (row.changed ? 'warning-row' : '')

defineExpose({ open })
</script>
