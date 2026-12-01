<template>
  <Dialog v-model="visible" :title="`数据版本管理 - ${dataId || ''}`" width="900px">
    <div class="mb-15px flex items-center gap-10px">
      <el-button type="primary" :disabled="selected.length < 2 || selected.length > 8" @click="handleCompare">
        <Icon icon="ep:filter" /> 版本对比（已选 {{ selected.length }}）
      </el-button>
      <span class="text-gray-400">勾选 2-8 个版本进行对比</span>
    </div>

    <el-table v-loading="loading" :data="versionList" border @selection-change="onSelectionChange">
      <el-table-column type="selection" width="50" />
      <el-table-column label="版本号" prop="verNo" width="90" />
      <el-table-column label="操作类型" width="110">
        <template #default="{ row }">
          <el-tag :type="changeTypeTag(row.changeType)">{{ row.changeType || '—' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审批状态" width="110">
        <template #default="{ row }">
          <el-tag :type="approveTag(row.approveStatus)">{{ approvalLabel(row.approveStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作人" prop="createBy" width="120" />
      <el-table-column label="操作时间" prop="createTime" width="180" :formatter="dateFormatter" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <div class="whitespace-nowrap">
            <el-button link type="primary" @click="openDetail(row)">查看</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
  </Dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Dialog } from '@/components/Dialog'
import { Icon } from '@/components/Icon'
import { dateFormatter } from '@/utils/formatTime'
import { getDataVersionList } from '@/api/form/data'
import type { FormDataVersion } from '@/api/form/data'

const props = defineProps<{
  formTemplateId: string
  /** 模板上线版本 schema（版本快照渲染由详情路由页负责，此处仅保留兼容传参） */
  schema?: { conf: string; fields: string[] }
}>()

const router = useRouter()

const emit = defineEmits<{ diff: [payload: { ids: string[]; dataId: string }] }>()

const visible = defineModel<boolean>({ default: false })
const loading = ref(false)
const versionList = ref<FormDataVersion[]>([])
const selected = ref<FormDataVersion[]>([])
const dataId = ref<string>('')

const changeTypeTag = (t?: string): 'success' | 'warning' | 'info' =>
  t === '新增' ? 'success' : t === '修改' || t === '变更' ? 'warning' : 'info'

const approveTag = (s?: string): 'success' | 'info' | 'warning' | 'danger' =>
  s === 'APPROVED' ? 'success' : s === 'REJECTED' ? 'danger' : s === 'APPROVING' ? 'warning' : 'info'
const approvalLabel = (s?: string) =>
  ({ SAVED: '草稿', APPROVING: '审批中', APPROVED: '已生效', REJECTED: '已驳回' }[s || ''] || s || '—')

const open = async (row: { id?: string }) => {
  dataId.value = row.id ?? ''
  visible.value = true
  loading.value = true
  try {
    const res = await getDataVersionList(props.formTemplateId, row.id ?? '')
    versionList.value = res ?? []
  } finally {
    loading.value = false
  }
}

const onSelectionChange = (val: FormDataVersion[]) => {
  selected.value = val
}

const handleCompare = () => {
  if (selected.value.length < 2 || selected.value.length > 8) return
  emit('diff', { ids: selected.value.map((v) => v.id!), dataId: dataId.value })
}

const openDetail = (row: FormDataVersion) => {
  // 路由化回放：关闭弹窗，跳转到数据详情路由并携带版本参数，
  // 由详情路由页按 versionId 命中版本快照、只读渲染（链接可分享、可刷新）
  visible.value = false
  router.push({
    name: 'FormDataDetail',
    params: { id: props.formTemplateId, dataId: dataId.value },
    query: { versionId: row.id, versionNo: row.verNo }
  })
}

defineExpose({ open })
</script>
