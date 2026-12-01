<template>
  <Dialog v-model="dialogVisible" :title="dialogTitle">
    <el-form
      ref="formRef"
      v-loading="formLoading"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-form-item label="字典名称" prop="dictName">
        <el-input
          v-model="formData.dictName"
          maxlength="50"
          placeholder="请输入字典名称"
          show-word-limit
        />
      </el-form-item>
      <el-form-item label="字典编码" prop="dictCode">
        <!-- 新增时编码由后端按名称拼音首字母生成（如 用户性别 → yhxb）；编码保存后不可修改 -->
        <el-input v-model="formData.dictCode" disabled placeholder="由系统自动生成，保存后不可修改" />
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input v-model="formData.description" placeholder="请输入描述" type="textarea" />
      </el-form-item>
      <el-form-item v-if="formType === 'update'" label="状态" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio :value="0">启用</el-radio>
          <el-radio :value="1">停用</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :loading="formLoading" type="primary" @click="submitForm">确定</el-button>
      <el-button @click="dialogVisible = false">取消</el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { reactive, ref } from 'vue'
import { createFormDict, updateFormDict } from '@/api/form/dict'
import type { FormDict } from '@/api/form/dict'

defineOptions({ name: 'FormDesignerDictForm' })

const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗是否展示
const dialogTitle = ref('') // 弹窗标题
const formLoading = ref(false) // 表单加载中
const formType = ref('') // 表单类型：create / update
// 字典状态：0 启用 / 1 停用
const formData = ref<FormDict>({
  id: undefined,
  dictName: '',
  dictCode: '',
  description: '',
  status: 0
})
const formRules = reactive({
  // 字典编码由后端生成（留空即可），前端不再校验
  dictName: [{ required: true, message: '字典名称不能为空', trigger: 'blur' }],
  status: [{ required: true, message: '状态不能为空', trigger: 'change' }]
})
const formRef = ref() // 表单 Ref

/** 打开弹窗 */
const open = (type: string, row?: FormDict) => {
  dialogVisible.value = true
  dialogTitle.value = type === 'create' ? '新增字典' : '编辑字典'
  formType.value = type
  // 先重置上一次的校验/值，再赋新值：避免编辑时原值被 resetFields 清空
  formRef.value?.resetFields()
  formData.value = row
    ? { ...row }
    : { id: undefined, dictName: '', dictCode: '', description: '', status: 0 }
}
defineExpose({ open }) // 提供 open 方法

/** 提交表单 */
const emit = defineEmits(['success'])
const submitForm = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate()
  if (!valid) return
  formLoading.value = true
  try {
    if (formType.value === 'create') {
      await createFormDict(formData.value)
      message.success('新增成功')
    } else {
      await updateFormDict(formData.value)
      message.success('修改成功')
    }
    dialogVisible.value = false
    emit('success')
  } finally {
    formLoading.value = false
  }
}
</script>
