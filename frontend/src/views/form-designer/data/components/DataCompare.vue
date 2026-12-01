<template>
  <!-- 第一步：选择数据行（2-8 条） -->
  <Dialog v-model="visible" title="数据对比 · 选择数据" width="1000px">
    <div class="mb-15px text-14px text-gray-600">
      勾选 2-8 条数据行，按字段维度（含场景信息等前置信息）对比取值差异；仅查看，不修改数据。
      <span class="text-warning">仅展示「审批通过」的数据。</span>
    </div>
    <el-alert
      v-if="!approvedRows.length"
      class="mb-15px"
      type="warning"
      :closable="false"
      show-icon
      title="当前列表暂无「审批通过」的数据，暂无可对比项"
    />
    <el-table
      ref="tableRef"
      v-loading="loading"
      :data="approvedRows"
      border
      size="small"
      max-height="420"
      @select="onSelect"
      @selection-change="onSelectionChange"
    >
      <el-table-column type="selection" width="46" />
      <el-table-column type="index" label="#" width="50" />
      <el-table-column label="审批状态" width="100">
        <template #default="{ row }">
          <el-tag :type="APPROVAL_MAP[row.approvalStatus]?.type || 'info'">
            {{ APPROVAL_MAP[row.approvalStatus]?.label || row.approvalStatus || '—' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        v-for="col in listColumns"
        :key="col.prop"
        :label="col.label"
        :prop="col.prop"
        min-width="140"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          <span v-if="row.labels?.[col.prop]">{{ row.labels?.[col.prop] }}</span>
          <span v-else>{{ row.data?.[col.prop] ?? '—' }}</span>
        </template>
      </el-table-column>
    </el-table>
    <template #footer>
      <span class="mr-12px text-14px">已选 {{ selected.length }} 条（限 2-8 条）</span>
      <el-button @click="visible = false">取 消</el-button>
      <el-button type="primary" :loading="resultLoading" @click="doCompare">开始对比</el-button>
    </template>
  </Dialog>

  <!-- 第二步：对比结果矩阵 -->
  <Dialog v-model="resultVisible" title="数据对比结果" width="1100px">
    <div class="mb-15px flex flex-wrap items-center gap-12px">
      <span class="text-16px font-bold">{{ formCode || '数据对比' }}（共 {{ datas.length }} 条）</span>
      <el-tag type="warning" size="small">差异 {{ diffCount }} 处</el-tag>
      <el-tag type="info" size="small">字段 {{ compareRows.length }} 项</el-tag>
    </div>
    <!-- 差异类型筛选：与「数据版本对比」交互一致，可按 全部 / 差异 / 一致 切换查看 -->
    <el-tabs v-model="activeResultTab" class="mb-15px">
      <el-tab-pane label="全部" name="ALL" />
      <el-tab-pane :label="`差异 (${diffCount})`" name="差异" />
      <el-tab-pane :label="`一致 (${sameCount})`" name="一致" />
    </el-tabs>
    <el-table v-loading="resultLoading" :data="filteredCompareRows" border size="small">
      <el-table-column label="结果" width="80" fixed>
        <template #default="{ row }">
          <el-tag :type="row.changed ? 'warning' : 'info'">{{ row.changed ? '差异' : '一致' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="字段名称" prop="label" width="160" fixed show-overflow-tooltip />
      <el-table-column
        v-for="(d, idx) in datas"
        :key="d.id || idx"
        min-width="160"
        show-overflow-tooltip
      >
        <template #header>
          <div class="font-bold">#{{ d.index }}</div>
          <div class="text-gray-400 text-12px leading-tight">
            {{ d.title }}<br />{{
              (d.approvalStatus ? APPROVAL_MAP[d.approvalStatus]?.label : undefined) ||
              d.approvalStatus ||
              '—'
            }}
          </div>
        </template>
        <template #default="{ row }">
          <span :style="diffStyle(row.diffFlags?.[idx])">{{ row.values?.[idx] ?? '—' }}</span>
        </template>
      </el-table-column>
    </el-table>
  </Dialog>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'
import { Dialog } from '@/components/Dialog'
import { useMessage } from '@/hooks/web/useMessage'
import { compareFormData } from '@/api/form/data'
import type { FormDataCompareMeta, FormDataCompareRow, FormDataPageRow } from '@/api/form/data'
import type { ListColumn } from '../../hooks/useFormSchema'

defineOptions({ name: 'FormDataCompare' })

const props = defineProps<{
  formTemplateId: string
  /** 当前列表数据（勾选来源） */
  rows: FormDataPageRow[]
  /** 动态列表列 */
  listColumns: ListColumn[]
}>()

const message = useMessage()

/** 审批状态文案 / 颜色 */
const APPROVAL_MAP: Record<string, { label: string; type: 'success' | 'info' | 'warning' | 'danger' }> = {
  SAVED: { label: '已保存', type: 'info' },
  APPROVING: { label: '审批中', type: 'warning' },
  APPROVED: { label: '审批通过', type: 'success' },
  REJECTED: { label: '审批驳回', type: 'danger' }
}

const visible = defineModel<boolean>({ default: false })
const resultVisible = ref(false)
const loading = ref(false)
const resultLoading = ref(false)
const tableRef = ref()

const selected = ref<FormDataPageRow[]>([])
const datas = ref<FormDataCompareMeta[]>([])
const compareRows = ref<FormDataCompareRow[]>([])
const formCode = ref('')

/** 结果页差异类型筛选（全部 / 差异 / 一致） */
const activeResultTab = ref<'ALL' | '差异' | '一致'>('ALL')
/** 差异字段数 / 一致字段数（按结果行统计，保证与 tab 筛选行数一致） */
const diffCount = computed(() => compareRows.value.filter((r) => r.changed).length)
const sameCount = computed(() => compareRows.value.length - diffCount.value)
const filteredCompareRows = computed(() =>
  activeResultTab.value === 'ALL'
    ? compareRows.value
    : compareRows.value.filter((r) => (activeResultTab.value === '差异') === !!r.changed)
)

/** 可对比数据：仅「审批通过」的行（其余状态不展示、不参与对比） */
const isApproved = (row: FormDataPageRow) => row.approvalStatus === 'APPROVED'
const approvedRows = computed(() => props.rows.filter((r) => isApproved(r)))

const open = () => {
  selected.value = []
  visible.value = true
  nextTick(() => tableRef.value?.clearSelection())
}

const onSelect = (selection: FormDataPageRow[], row: FormDataPageRow) => {
  if (selection.length > 8) {
    tableRef.value?.toggleRowSelection(row, false)
    message.warning('最多只能选择 8 条数据进行对比')
  }
}
const onSelectionChange = (selection: FormDataPageRow[]) => {
  selected.value = selection
}

const doCompare = async () => {
  if (selected.value.some((r) => !isApproved(r))) {
    message.warning('仅「审批通过」的数据可参与对比')
    return
  }
  const ids = selected.value.map((r) => r.id).filter((id): id is string => !!id)
  if (ids.length < 2 || ids.length > 8) {
    message.warning('请勾选 2-8 条数据进行对比')
    return
  }
  resultLoading.value = true
  resultVisible.value = true
  try {
    const res = await compareFormData(props.formTemplateId, ids)
    datas.value = res?.datas ?? []
    compareRows.value = res?.rows ?? []
    formCode.value = res?.formCode ?? ''
    activeResultTab.value = 'ALL'
    visible.value = false
  } catch {
    resultVisible.value = false
  } finally {
    resultLoading.value = false
  }
}

/** 差异格标红（后端 diffFlags 已按多数表决给出） */
const diffStyle = (flag?: boolean) =>
  flag ? { color: '#f5222d', fontWeight: 600 } : {}

defineExpose({ open })
</script>
