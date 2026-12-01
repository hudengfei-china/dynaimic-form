<template>
  <Dialog v-model="visible" title="数据版本详情" width="800px">
    <el-descriptions :column="2" border class="mb-15px">
      <el-descriptions-item label="版本号">{{ versionInfo?.verNo ?? '—' }}</el-descriptions-item>
      <el-descriptions-item label="操作类型">
        <el-tag :type="versionInfo?.changeType === '新增' ? 'success' : 'warning'">
          {{ versionInfo?.changeType || '—' }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="操作人">{{ versionInfo?.createBy || '—' }}</el-descriptions-item>
      <el-descriptions-item label="操作时间">
        {{ versionInfo?.createTime ? dateFormatter({} as any, {} as any, versionInfo.createTime) : '—' }}
      </el-descriptions-item>
      <el-descriptions-item label="审批状态" :span="2">
        <el-tag :type="approveTag(versionInfo?.approveStatus)">{{ approvalLabel(versionInfo?.approveStatus) }}</el-tag>
        <span v-if="versionInfo?.approvalRemark" class="ml-10px text-gray-500">{{ versionInfo.approvalRemark }}</span>
      </el-descriptions-item>
    </el-descriptions>

    <form-create
      v-if="visible && form.rule.length"
      :rule="form.rule"
      :option="form.option"
      v-model="form.value"
      @created="onCreated"
    >
      <!-- 标题插槽：多选题（配置了最少/最多选择项数）在标题后追加计数标记 -->
      <template #title="scope">
        <FormTitleCell :scope="scope" />
      </template>
    </form-create>
  </Dialog>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Dialog } from '@/components/Dialog'
import { dateFormatter } from '@/utils/formatTime'
import { setConfAndFields2 } from '@/utils/formCreate'
import FormTitleCell from '@/components/FormCreate/src/components/FormTitleCell.vue'
import type { FormDataVersion } from '@/api/form/data'

const props = defineProps<{
  formTemplateId: string
  /** 模板上线版本 schema（渲染快照需要表单结构） */
  schema?: { conf: string; fields: string[] }
}>()

const visible = defineModel<boolean>({ default: false })
const versionInfo = ref<FormDataVersion>()
const form = reactive<{ rule: any[]; option: any; value: any }>({ rule: [], option: {}, value: {} })

const approveTag = (s?: string): 'success' | 'info' | 'warning' | 'danger' =>
  s === 'APPROVED' ? 'success' : s === 'REJECTED' ? 'danger' : s === 'APPROVING' ? 'warning' : 'info'
const approvalLabel = (s?: string) =>
  ({ SAVED: '草稿', APPROVING: '审批中', APPROVED: '已生效', REJECTED: '已驳回' }[s || ''] || s || '—')

const onCreated = (api: any) => {
  // 只读渲染
  api.disabled(true)
}

const open = async (row: FormDataVersion) => {
  versionInfo.value = row
  visible.value = true
  form.rule = []
  form.option = {}
  form.value = {}
  if (!props.schema?.conf || !props.schema?.fields) {
    return
  }
  let snapshot: Record<string, any> = {}
  try {
    snapshot = row.snapshotJson ? JSON.parse(row.snapshotJson) : {}
  } catch {
    snapshot = {}
  }
  await setConfAndFields2(form, props.schema.conf, props.schema.fields, snapshot, {
    withIndex: true,
    enhance: true
  })
}

defineExpose({ open })
</script>
