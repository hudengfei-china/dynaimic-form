<template>
  <Dialog v-model="dialogVisible" title="配置地址">
    <el-form ref="formRef" v-loading="formLoading" :model="formData" label-width="110px">
      <el-form-item label="模板 ID" prop="id">
        <el-input v-model="formData.id" disabled placeholder="保存后由后端生成" />
      </el-form-item>
      <el-form-item label="模板编码" prop="templateCode">
        <el-input v-model="formData.templateCode" disabled />
      </el-form-item>
      <el-form-item label="前端列表路由" prop="listRoute">
        <el-input v-model="formData.listRoute" disabled placeholder="/form-data/{模板ID}" />
        <div class="text-gray-400 text-12px mt-4px">
          由模板 id 自动生成（差异 14 决策），前端「表单数据」页据此跳转
        </div>
      </el-form-item>
      <el-form-item label="新增接口" prop="apiAdd">
        <div class="flex w-full gap-8px">
          <el-input v-model="formData.apiAdd" placeholder="/api/form/{formTemplateId}/add" class="flex-1" />
          <el-button :loading="testLoading" plain type="primary" @click="onTest(formData.apiAdd)">
            连通测试
          </el-button>
        </div>
      </el-form-item>
      <el-form-item label="修改接口" prop="apiEdit">
        <div class="flex w-full gap-8px">
          <el-input v-model="formData.apiEdit" placeholder="/api/form/{formTemplateId}/update" class="flex-1" />
          <el-button :loading="testLoading" plain type="primary" @click="onTest(formData.apiEdit)">
            连通测试
          </el-button>
        </div>
      </el-form-item>
      <el-form-item label="详情接口" prop="apiDetail">
        <div class="flex w-full gap-8px">
          <el-input v-model="formData.apiDetail" placeholder="/api/form/{formTemplateId}/detail" class="flex-1" />
          <el-button :loading="testLoading" plain type="primary" @click="onTest(formData.apiDetail)">
            连通测试
          </el-button>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :loading="formLoading" type="primary" @click="submitForm">保 存</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
import { connectTest, updateTemplate } from '@/api/form'
import type { FormTemplate } from '@/api/form'

defineOptions({ name: 'FormDesignerAddressForm' })

const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗是否展示
const formLoading = ref(false) // 保存中
const testLoading = ref(false) // 连通测试中
const formData = ref<FormTemplate>({
  id: undefined,
  templateCode: '',
  listRoute: '',
  apiAdd: '',
  apiEdit: '',
  apiDetail: ''
})

/** 打开弹窗：接收整行记录 */
const open = (row: FormTemplate) => {
  dialogVisible.value = true
  formData.value = {
    ...row,
    // 差异 14：listRoute 由模板 id 自动生成（前端动态路由 /form-data/:id 即携带模板 id），覆盖后端可能残留的旧值
    listRoute: '/form-data/' + (row.id || '')
  }
}

const emit = defineEmits(['success'])

/** 地址连通测试：调后端 /form/template/connectTest */
const onTest = async (url?: string) => {
  if (!url) {
    message.warning('请先填写地址')
    return
  }
  testLoading.value = true
  try {
    const res = await connectTest(url)
    if (res?.reachable) {
      message.success('连通成功：HTTP ' + (res.status ?? 200))
    } else {
      message.error('连通失败：' + (res?.message || '未知错误'))
    }
  } finally {
    testLoading.value = false
  }
}

/** 保存：调 edit 接口（与编辑保存共用） */
const submitForm = async () => {
  formLoading.value = true
  try {
    await updateTemplate(formData.value)
    message.success('保存成功')
    dialogVisible.value = false
    emit('success')
  } finally {
    formLoading.value = false
  }
}

defineExpose({ open })
</script>
