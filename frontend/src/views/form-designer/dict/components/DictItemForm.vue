<template>
  <Dialog v-model="dialogVisible" :title="dialogTitle">
    <el-form
      ref="formRef"
      v-loading="formLoading"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-form-item label="项文本" prop="itemText">
        <el-input
          v-model="formData.itemText"
          maxlength="50"
          placeholder="请输入项文本"
          show-word-limit
        />
      </el-form-item>
      <el-form-item label="项值" prop="itemValue">
        <!-- 项值由后端在该字典内从 1 开始顺序累加生成，前端只读 -->
        <el-input v-model="formData.itemValue" disabled maxlength="50" placeholder="由系统自动生成" />
      </el-form-item>
      <el-form-item label="排序" prop="sortOrder">
        <!-- 不设默认值：留空由后端取「当前字典项数 + 1」追加到末尾 -->
        <el-input-number
          v-model="formData.sortOrder"
          :min="1"
          controls-position="right"
          placeholder="不填默认追加到末尾"
          style="width: 260px"
        />
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input v-model="formData.description" placeholder="请输入描述" type="textarea" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio :value="1">启用</el-radio>
          <el-radio :value="0">不启用</el-radio>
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
import { createFormDictItem, updateFormDictItem } from '@/api/form/dict'
import type { FormDictItemVO } from '@/api/form/dict'

// 字典项需携带父字典 dictId（后端 add 必填），同时保留 dictCode 供展示/扩展
const props = defineProps<{ dictId: string; dictCode: string }>()

defineOptions({ name: 'FormDesignerDictItemForm' })

const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗是否展示
const dialogTitle = ref('') // 弹窗标题
const formLoading = ref(false) // 表单加载中
const formType = ref('') // 表单类型：create / update
// 字典项状态：1 启用 / 0 不启用
const formData = ref<FormDictItemVO>({
  id: undefined,
  dictId: '',
  itemText: '',
  itemValue: '',
  sortOrder: undefined,
  description: '',
  status: 1
})
const formRules = reactive({
  // 项值、排序由后端生成/兜底，前端不校验
  itemText: [{ required: true, message: '项文本不能为空', trigger: 'blur' }],
  status: [{ required: true, message: '状态不能为空', trigger: 'change' }]
})
const formRef = ref() // 表单 Ref

/** 打开弹窗 */
const open = (type: string, row?: FormDictItemVO) => {
  dialogVisible.value = true
  dialogTitle.value = type === 'create' ? '新增字典项' : '编辑字典项'
  formType.value = type
  // 先重置上一次的校验/值，再赋新值：避免编辑时原排序被 resetFields 清空
  formRef.value?.resetFields()
  formData.value = row
    ? { ...row }
    : {
        id: undefined,
        dictId: props.dictId,
        itemText: '',
        itemValue: '',
        sortOrder: undefined,
        description: '',
        status: 1
      }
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
    // 始终携带 dictId（后端 add 必填）
    const data: FormDictItemVO = { ...formData.value, dictId: props.dictId }
    if (formType.value === 'create') {
      await createFormDictItem(data)
      message.success('新增成功')
    } else {
      await updateFormDictItem(data)
      message.success('修改成功')
    }
    dialogVisible.value = false
    emit('success')
  } finally {
    formLoading.value = false
  }
}
</script>
