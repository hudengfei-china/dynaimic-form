<template>
  <ContentWrap>
    <!-- 业务说明（按要求前端不显示，注释保留）：
    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="mb-15px"
      title="表单数据说明"
    >
      <template #default>
        路由统一为 <code>/form-data/{模板ID}</code>，由模板列表「表单数据」按钮进入；
        模板配置的 listRoute 字段仅作业务可读路径，实际 URL 由前端路由统一处理。
        <br />
        删除需走数据变更审批流程，本期前端不开放；如需删除请联系管理员。
      </template>
    </el-alert>
    -->

    <!-- 顶部操作栏 -->
    <div class="mb-15px flex flex-wrap items-center gap-12px">
      <el-button @click="goBack">返回模板列表</el-button>
      <span class="text-16px font-bold">{{ template?.templateName || '加载中…' }}</span>
      <el-tag v-if="template?.templateCode" type="info" size="small">{{ template.templateCode }}</el-tag>
      <el-tag v-if="template?.currentVersion" type="success" size="small">{{ template.currentVersion }}</el-tag>
      <span v-else class="text-gray-400">未上线</span>
      <div class="flex-1" />
      <!-- 模板未上线前不显示新增 / 数据对比 / 导出（后端也会拒绝未上线模板的数据操作） -->
      <template v-if="isOnline">
        <el-button v-hasPermi="['form:data:create']" type="primary" @click="goCreate">新增</el-button>
        <el-button @click="openCompare">数据对比</el-button>
        <el-button disabled title="待后端补齐">导出</el-button>
      </template>
    </div>

    <!-- 错误提示（无权限 / 未上线） -->
    <el-alert v-if="error" :title="error" type="warning" :closable="false" show-icon class="mb-15px" />

    <!-- 搜索栏（按 searchFields 动态渲染 + 关键字 / 审批状态） -->
    <el-form :model="queryParams" inline label-width="70px" class="-mb-15px">
      <el-form-item :label="t('form.data.keyword')">
        <el-input v-model="queryParams.keyword" placeholder="数据内容模糊匹配" clearable class="!w-200px" />
      </el-form-item>
      <el-form-item :label="t('form.data.approvalStatus')">
        <el-select v-model="queryParams.approvalStatus" placeholder="全部" clearable class="!w-160px">
          <el-option v-for="opt in APPROVAL_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </el-form-item>
      <el-form-item v-for="f in searchFields" :key="f.prop" :label="f.label">
        <el-input
          v-if="f.type === 'input'"
          v-model="dynamicQuery[f.prop]"
          :placeholder="`请输入${f.label}`"
          clearable
          class="!w-200px"
        />
        <el-select
          v-else-if="f.type === 'select'"
          v-model="dynamicQuery[f.prop]"
          :placeholder="`请选择${f.label}`"
          clearable
          class="!w-200px"
        >
          <el-option v-for="o in f.options || []" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>
        <el-date-picker
          v-else-if="f.type === 'date' || f.type === 'datetime'"
          v-model="dynamicQuery[f.prop]"
          :type="f.type === 'datetime' ? 'datetime' : 'date'"
          :placeholder="`请选择${f.label}`"
          value-format="YYYY-MM-DD HH:mm:ss"
          class="!w-220px"
        />
        <el-input-number
          v-else-if="f.type === 'number'"
          v-model="dynamicQuery[f.prop]"
          :placeholder="`请输入${f.label}`"
          class="!w-200px"
        />
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery">搜索</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading || schemaLoading" :data="list" border>
      <!-- 审批状态（固定列） -->
      <el-table-column :label="t('form.data.approvalStatus')" width="110" fixed="left">
        <template #default="{ row }">
          <el-tag :type="APPROVAL_MAP[row.approvalStatus]?.type || 'info'">
            {{ APPROVAL_MAP[row.approvalStatus]?.label || row.approvalStatus || '—' }}
          </el-tag>
        </template>
      </el-table-column>

      <!-- 前置信息分组列（仅场景库课题模板；metaFields 已由后端拼在 columns 最前） -->
      <el-table-column v-if="metaFields.length" label="前置信息" align="center">
        <el-table-column
          v-for="col in metaFields"
          :key="col.field"
          :label="col.label"
          :prop="col.field"
          min-width="120"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <span>{{ row.data?.[col.field] ?? '—' }}</span>
          </template>
        </el-table-column>
      </el-table-column>

      <!-- 动态列（按 listColumns）：不换行，超宽省略并悬浮展示 -->
      <el-table-column
        v-for="col in listColumns"
        :key="col.prop"
        :label="col.label"
        :prop="col.prop"
        min-width="140"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          <!-- 字典 / 选项类字段：后端 labels 已翻译为中文（多值「、」连接），优先展示 -->
          <span v-if="hasLabel(row, col.prop)">{{ row.labels?.[col.prop] }}</span>
          <template v-else-if="col.type === 'switch'">
            <el-tag :type="row.data?.[col.prop] ? 'success' : 'info'">
              {{ row.data?.[col.prop] ? '是' : '否' }}
            </el-tag>
          </template>
          <template v-else-if="col.type === 'select'">
            <!-- 后端 labels 缺失时用内联选项翻译，避免再依赖全局字典 -->
            <span>{{ optionLabel(col, row.data?.[col.prop]) }}</span>
          </template>
          <template v-else-if="col.type === 'date' || col.type === 'datetime'">
            {{ row.data?.[col.prop] ? dateFormatter({} as any, {} as any, row.data[col.prop]) : '—' }}
          </template>
          <span v-else>{{ row.data?.[col.prop] ?? '—' }}</span>
        </template>
      </el-table-column>

      <!-- 固定列：负责人 / 创建日期 -->
      <el-table-column label="负责人" prop="createBy" width="120" show-overflow-tooltip />
      <el-table-column label="创建日期" prop="createTime" width="180" :formatter="dateFormatter" />

      <!-- 操作列（固定右）：提交审批移至编辑页底部 -->
      <el-table-column :label="t('form.designer.operation')" width="260" fixed="right">
        <template #default="{ row }">
          <div class="whitespace-nowrap">
            <el-button
              v-if="row.approvalStatus === 'SAVED' || row.approvalStatus === 'REJECTED'"
              link
              type="primary"
              @click="goEdit(row)"
            >
              编辑
            </el-button>
            <el-button link type="primary" @click="goView(row)">详情</el-button>
            <el-button
              v-if="row.approvalStatus === 'APPROVED'"
              link
              type="primary"
              @click="goChange(row)"
            >
              变更
            </el-button>
            <el-button link type="primary" @click="openVersion(row)">版本</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      :total="total"
      v-model:page="queryParams.pageNo"
      v-model:limit="queryParams.pageSize"
      @pagination="fetchList"
    />
  </ContentWrap>

  <!-- 数据版本列表弹窗 -->
  <DataVersionList ref="versionRef" :form-template-id="formTemplateId" :schema="schema" @diff="onVersionDiff" />

  <!-- 数据版本对比弹窗 -->
  <DataVersionCompare ref="compareRef" :form-template-id="formTemplateId" />

  <!-- 数据行对比弹窗（勾选 2-8 条数据行） -->
  <DataCompare
    ref="dataCompareRef"
    :form-template-id="formTemplateId"
    :rows="list"
    :list-columns="listColumns"
  />
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ContentWrap } from '@/components/ContentWrap'
import { dateFormatter } from '@/utils/formatTime'
import { useFormSchema } from '../hooks/useFormSchema'
import type { ListColumn } from '../hooks/useFormSchema'
import { getDataPage } from '@/api/form/data'
import type { FormDataPageRow, SchemaField } from '@/api/form/data'
import DataVersionList from './components/DataVersionList.vue'
import DataVersionCompare from './components/DataVersionCompare.vue'
import DataCompare from './components/DataCompare.vue'
import { cacheFillRow } from './fillCache'

defineOptions({ name: 'FormDataList' })

const { t } = useI18n()

const route = useRoute()
const router = useRouter()

const formTemplateId = computed(() => String(route.params.id || ''))

const { template, schema, listColumns, searchFields, loading: schemaLoading, error } =
  useFormSchema(formTemplateId)

/** 模板是否已上线：未上线不显示 新增 / 数据对比 / 导出 */
const isOnline = computed(() => !!template.value?.currentVersion)

/** 审批状态文案 / 颜色 */
const APPROVAL_MAP: Record<string, { label: string; type: 'success' | 'info' | 'warning' | 'danger' }> = {
  SAVED: { label: '已保存', type: 'info' },
  APPROVING: { label: '审批中', type: 'warning' },
  APPROVED: { label: '审批通过', type: 'success' },
  REJECTED: { label: '审批驳回', type: 'danger' }
}
const APPROVAL_OPTIONS = [
  { label: '已保存', value: 'SAVED' },
  { label: '审批中', value: 'APPROVING' },
  { label: '审批通过', value: 'APPROVED' },
  { label: '审批驳回', value: 'REJECTED' }
]

const loading = ref(false)
const list = ref<FormDataPageRow[]>([])
const total = ref(0)
/** 前置信息字段定义（场景库课题 5 项；通用为空），用于列表分组列 */
const metaFields = ref<SchemaField[]>([])
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  keyword: '',
  approvalStatus: '' as string
})
/** 动态搜索字段的值（后端 FormDataQuery 暂不支持自定义字段过滤，见差异） */
const dynamicQuery = reactive<Record<string, any>>({})

/**
 * 字典 / 选项类字段的中文文案：后端 page 接口在 Row.labels 返回
 * {字段key: 翻译后的文案}（多值按「、」连接），有值时优先展示。
 */
const hasLabel = (row: FormDataPageRow, prop: string): boolean => {
  const label = row.labels?.[prop]
  return label !== undefined && label !== null && label !== ''
}

/** 内联选项的值 → 文案（后端未下发 labels 时的兜底） */
const optionLabel = (col: ListColumn, value: any): string => {
  if (value === undefined || value === null || value === '') return '—'
  const hit = col.options?.find((o) => String(o.value) === String(value))
  return hit?.label ?? String(value)
}

/** 分页查询数据 */
const fetchList = async () => {
  if (!formTemplateId.value) return
  loading.value = true
  try {
    const res = await getDataPage(formTemplateId.value, {
      pageNo: queryParams.pageNo,
      pageSize: queryParams.pageSize,
      keyword: queryParams.keyword || undefined,
      approvalStatus: queryParams.approvalStatus || undefined
    })
    list.value = res.rows ?? []
    total.value = res.total ?? 0
    metaFields.value = res.metaFields ?? []
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNo = 1
  fetchList()
}
const resetQuery = () => {
  queryParams.keyword = ''
  queryParams.approvalStatus = ''
  Object.keys(dynamicQuery).forEach((k) => (dynamicQuery[k] = undefined))
  handleQuery()
}

const goBack = () => {
  router.push('/form-designer/index')
}

/** 弹窗引用 */
const versionRef = ref<InstanceType<typeof DataVersionList>>()
const compareRef = ref<InstanceType<typeof DataVersionCompare>>()
/** 表单数据新增 / 编辑 / 详情 / 变更 → 跳转独立路由页面 */
const goCreate = () => router.push(`/form-data/${formTemplateId.value}/create`)
// 跳转前缓存行数据，详情路由页命中即可省掉一次详情请求（直接访问 URL 时自动回退）
const goEdit = (row: FormDataPageRow) => {
  cacheFillRow(row)
  router.push(`/form-data/${formTemplateId.value}/edit/${row.id}`)
}
const goView = (row: FormDataPageRow) => {
  cacheFillRow(row)
  router.push(`/form-data/${formTemplateId.value}/detail/${row.id}`)
}
const goChange = (row: FormDataPageRow) => {
  cacheFillRow(row)
  router.push(`/form-data/${formTemplateId.value}/change/${row.id}`)
}
const openVersion = (row: FormDataPageRow) => versionRef.value?.open(row)

const onVersionDiff = (payload: { ids: string[]; dataId: string }) => {
  compareRef.value?.open(payload)
}

/** 数据行对比 */
const dataCompareRef = ref<InstanceType<typeof DataCompare>>()
const openCompare = () => dataCompareRef.value?.open()

// 首屏拉数据（动态列来自 hook 异步加载的 schema，列表数据本身不依赖 schema）
fetchList()
</script>
