<template>
  <Dialog v-model="dialogVisible" :title="dialogTitle">
    <el-form
      ref="formRef"
      v-loading="formLoading"
      :model="formData"
      :rules="formRules"
      label-width="90px"
    >
      <el-form-item label="模板名称" prop="templateName">
        <el-input
          v-model="formData.templateName"
          placeholder="请输入模板名称"
          maxlength="50"
          show-word-limit
        />
      </el-form-item>
      <el-form-item label="模板编码" prop="templateCode">
        <!-- 编码由后端生成（cjkmb_yyyyMMddHHmmss），前端只读；编辑时同样不可修改 -->
        <el-input
          v-model="formData.templateCode"
          disabled
          placeholder="由系统自动生成，保存后不可修改"
          maxlength="30"
        />
      </el-form-item>
      <el-form-item label="课题类型" prop="subjectType">
        <!-- 课题类型决定表单数据新增前是否弹定制前置弹框（如场景库课题的场景信息） -->
        <el-select v-model="formData.subjectType" placeholder="请选择课题类型" style="width: 100%">
          <el-option
            v-for="item in SUBJECT_TYPE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item v-if="formType === 'update'" label="模板状态" prop="status">
        <!-- 编辑时状态禁止修改：状态变更走列表的上下线/版本发布流程 -->
        <el-radio-group v-model="formData.status" disabled>
          <el-radio v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value">
            {{ item.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input
          v-model="formData.description"
          type="textarea"
          placeholder="请输入模板说明"
          maxlength="200"
          show-word-limit
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :loading="formLoading" type="primary" @click="submitForm">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { createTemplate, getTemplate, updateTemplate } from '@/api/form'
import type { FormTemplate } from '@/api/form'

defineOptions({ name: 'FormDesignerTemplateForm' })

const message = useMessage() // 消息弹窗

/** 模板状态选项（字符串枚举，不走系统字典） */
const STATUS_OPTIONS = [
  { label: '草稿', value: 'DRAFT' },
  { label: '已上线', value: 'PUBLISHED' },
  { label: '已下线', value: 'OFFLINE' }
]

/** 课题类型选项（与后端 FormConstants 一致） */
const SUBJECT_TYPE_OPTIONS = [
  { label: '场景库课题（新增数据前采集场景信息）', value: 'scene' },
  { label: '通用（无前置弹框）', value: 'common' }
]

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref<FormTemplate>({
  id: undefined,
  templateName: '',
  templateCode: '',
  subjectType: 'common',
  status: 'DRAFT',
  description: ''
})
const formRules = reactive({
  // 模板编码由后端生成（留空即可），前端不再校验
  templateName: [{ required: true, message: '模板名称不能为空', trigger: 'blur' }],
  subjectType: [{ required: true, message: '课题类型不能为空', trigger: 'change' }]
})
const formRef = ref() // 表单 Ref

/** 打开弹窗 */
const open = async (type: string, id?: string) => {
  dialogVisible.value = true
  dialogTitle.value = type === 'create' ? '新增模板' : '编辑模板'
  formType.value = type
  resetForm()
  // 修改时，设置数据
  if (id) {
    formLoading.value = true
    try {
      const res = await getTemplate(id)
      const tpl = res ?? {}
      formData.value = { ...tpl, status: tpl.status ?? 'DRAFT', subjectType: tpl.subjectType ?? 'common' }
    } finally {
      formLoading.value = false
    }
  }
}
defineExpose({ open }) // 提供 open 方法，用于打开弹窗

/** 提交表单 */
const emit = defineEmits(['success']) // 定义 success 事件，用于操作成功后的回调
const submitForm = async () => {
  // 校验表单
  if (!formRef) return
  const valid = await formRef.value.validate()
  if (!valid) return
  // 提交请求
  formLoading.value = true
  try {
    const data = formData.value
    if (formType.value === 'create') {
      const res = await createTemplate({ ...data })
      message.success('新增成功')
      // listRoute 基于后端生成的模板 id（差异 14）；id 此时才确定，故创建后回写一次
      const newId = res?.id
      if (newId) {
        try {
          await updateTemplate({ ...res, listRoute: `/form-data/${newId}` })
        } catch {
          // listRoute 仅配置地址弹框展示用，回写失败不影响主流程
        }
      }
    } else {
      await updateTemplate(data)
      message.success('修改成功')
    }
    dialogVisible.value = false
    // 发送操作成功的事件
    emit('success')
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    templateName: '',
    templateCode: '',
    subjectType: 'common',
    status: 'DRAFT',
    description: ''
  }
  formRef.value?.resetFields()
}
</script>
