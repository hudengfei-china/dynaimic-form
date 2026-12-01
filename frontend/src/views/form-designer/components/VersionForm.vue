<template>
  <Dialog v-model="dialogVisible" title="新建版本">
    <el-form
      ref="formRef"
      v-loading="formLoading"
      :model="formData"
      :rules="formRules"
      label-width="90px"
    >
      <el-form-item label="模板编码" prop="templateCode">
        <el-input v-model="formData.templateCode" disabled />
      </el-form-item>
      <el-form-item label="版本说明" prop="changeLog">
        <el-input
          v-model="formData.changeLog"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="请输入版本变更说明"
        />
      </el-form-item>
      <div class="text-gray-400 text-12px">
        版本号由系统基于已上线次数自动生成（如 V1.0 / V2.0），无需填写；
        新版本基于当前设计器<b>草稿</b>快照生成，草稿需至少包含一个字段。
      </div>
    </el-form>
    <template #footer>
      <el-button :loading="formLoading" type="primary" @click="submitForm">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { createTemplateVersion } from '@/api/form'
import type { FormTemplate } from '@/api/form'

defineOptions({ name: 'FormDesignerVersionForm' })

const message = useMessage()

const dialogVisible = ref(false)
const formLoading = ref(false)
const formRef = ref()
const formData = ref<{
  templateId?: string
  templateCode?: string
  changeLog?: string
}>({
  templateId: undefined,
  templateCode: '',
  changeLog: ''
})

const formRules = {
  changeLog: [{ required: true, message: '请输入版本说明', trigger: 'blur' }]
}

/** 打开弹窗：接收模板记录（取 id + templateCode） */
const open = (row: FormTemplate) => {
  dialogVisible.value = true
  formData.value = {
    templateId: row.id,
    templateCode: row.templateCode,
    changeLog: ''
  }
}

const emit = defineEmits(['success'])

/** 保存：调 /version/create（版本号由后端自动生成） */
const submitForm = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  formLoading.value = true
  try {
    await createTemplateVersion({
      templateId: formData.value.templateId,
      changeLog: formData.value.changeLog
    })
    message.success('版本已生成')
    dialogVisible.value = false
    emit('success')
  } finally {
    formLoading.value = false
  }
}

defineExpose({ open })
</script>
