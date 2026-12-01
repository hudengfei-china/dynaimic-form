<template>
  <div>
    <!-- 内部搜索 -->
    <el-form
      ref="queryFormRef"
      :inline="true"
      :model="queryParams"
      class="-mb-15px"
      label-width="80px"
    >
      <el-form-item label="项文本" prop="itemText">
        <el-input
          v-model="queryParams.itemText"
          class="!w-200px"
          clearable
          placeholder="请输入项文本"
          @keyup.enter="fetchList"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select
          v-model="queryParams.status"
          class="!w-200px"
          clearable
          placeholder="请选择状态"
        >
          <el-option :value="1" label="启用" />
          <el-option :value="0" label="不启用" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button @click="fetchList">
          <Icon class="mr-5px" icon="ep:search" />
          搜索
        </el-button>
        <el-button @click="resetQuery">
          <Icon class="mr-5px" icon="ep:refresh" />
          重置
        </el-button>
        <el-button
          v-hasPermi="['form:dict:create']"
          plain
          type="primary"
          @click="dictItemFormRef?.open('create')"
        >
          <Icon class="mr-5px" icon="ep:plus" />
          新增
        </el-button>
      </el-form-item>
    </el-form>

    <el-table v-loading="loading" :data="filteredList">
      <el-table-column align="center" label="项文本" prop="itemText" show-overflow-tooltip />
      <el-table-column align="center" label="项值" prop="itemValue" show-overflow-tooltip />
      <el-table-column align="center" label="描述" prop="description" show-overflow-tooltip />
      <el-table-column align="center" label="排序" prop="sortOrder" width="80" />
      <el-table-column align="center" label="状态" prop="status">
        <template #default="scope">
          <el-tag :type="FORM_DICT_ITEM_STATUS_TYPE[scope.row.status] || 'info'">
            {{ FORM_DICT_ITEM_STATUS_TAG[scope.row.status] || scope.row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <!-- 操作列固定宽度：避免按钮被 .cell 的 overflow:hidden 裁掉 -->
      <el-table-column align="center" label="操作" width="140" fixed="right">
        <template #default="scope">
          <div class="whitespace-nowrap">
            <el-button
              v-hasPermi="['form:dict:update']"
              link
              type="primary"
              @click="dictItemFormRef?.open('update', scope.row)"
            >
              编辑
            </el-button>
            <el-button
              v-hasPermi="['form:dict:delete']"
              :loading="deletingId === scope.row.id"
              link
              type="danger"
              @click="onDelete(scope.row)"
            >
              删除
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 字典项编辑弹窗 -->
    <DictItemForm
      ref="dictItemFormRef"
      :dict-id="props.dict.id!"
      :dict-code="props.dict.dictCode!"
      @success="fetchList"
    />
  </div>
</template>

<script lang="ts" setup>
// 字典项 status: 1=启用 / 0=不启用（与字典表相反）。
// 后端 /item/list 返回 List（非分页），这里一次拉全量后前端过滤。
import { computed, onMounted, ref } from 'vue'
import {
  deleteFormDictItem,
  getFormDictItemList,
  getFormDictItemUsage,
  updateFormDictItem
} from '@/api/form/dict'
import type { FormDictItemVO, FormDictVO } from '@/api/form/dict'
import DictItemForm from './DictItemForm.vue'

const props = defineProps<{ dict: FormDictVO }>()

const message = useMessage() // 消息弹窗

const loading = ref(true)
const list = ref<FormDictItemVO[]>([]) // 全量字典项
const queryParams = reactive({
  itemText: '',
  status: undefined as number | undefined
})
const queryFormRef = ref()

// 字典项状态：1 启用 / 0 不启用（与字典表相反）
const FORM_DICT_ITEM_STATUS_TAG = { 1: '启用', 0: '不启用' }
const FORM_DICT_ITEM_STATUS_TYPE = { 1: 'success', 0: 'info' }

/** 拉取字典项（按 dictId，返回全量 List） */
const fetchList = async () => {
  loading.value = true
  try {
    const res = await getFormDictItemList(props.dict.id!)
    list.value = res || []
  } finally {
    loading.value = false
  }
}

/** 前端过滤 */
const filteredList = computed(() => {
  return list.value.filter((item) => {
    const okText =
      !queryParams.itemText || (item.itemText || '').includes(queryParams.itemText)
    const okStatus = queryParams.status === undefined || item.status === queryParams.status
    return okText && okStatus
  })
})

const resetQuery = () => {
  queryFormRef.value?.resetFields()
  fetchList()
}

/** 删除 / 引用拦截 */
const deletingId = ref<string>()
const onDelete = async (row: FormDictItemVO) => {
  try {
    // 后端 /item/usage 入参 dictId + itemValue
    const res = await getFormDictItemUsage(props.dict.id!, row.itemValue!)
    const usage = res || []
    if (usage.length) {
      message.warning('已被模板引用，已改为禁用')
      deletingId.value = row.id
      await updateFormDictItem({ ...row, status: 0 })
    } else {
      await message.delConfirm('确认删除该字典项？')
      deletingId.value = row.id
      await deleteFormDictItem(row.id!)
    }
    await fetchList()
  } catch {
  } finally {
    deletingId.value = undefined
  }
}

const dictItemFormRef = ref()
/** 父抽屉打开时调用，重新拉取 */
const open = () => {
  fetchList()
}
defineExpose({ open, fetchList })

onMounted(() => {
  fetchList()
})
</script>
