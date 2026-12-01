<template>
  <ContentWrap>
    <!-- 搜索工作栏 -->
    <el-form
      ref="queryFormRef"
      :inline="true"
      :model="queryParams"
      class="-mb-15px"
      label-width="80px"
    >
      <el-form-item :label="t('form.dict.dictName')" prop="dictName">
        <el-input
          v-model="queryParams.dictName"
          class="!w-240px"
          clearable
          placeholder="请输入字典名称"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('form.dict.dictCode')" prop="dictCode">
        <el-input
          v-model="queryParams.dictCode"
          class="!w-240px"
          clearable
          placeholder="请输入字典编码"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery">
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
          @click="openForm('create')"
        >
          <Icon class="mr-5px" icon="ep:plus" />
          新增字典
        </el-button>
        <el-button
          v-hasPermi="['form:dict:delete']"
          :disabled="checkedIds.length === 0"
          :loading="batchDeleting"
          plain
          type="danger"
          @click="handleDeleteBatch"
        >
          <Icon class="mr-5px" icon="ep:delete" />
          批量删除
        </el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="46" />
      <el-table-column align="center" :label="t('form.dict.dictName')" prop="dictName" show-overflow-tooltip />
      <el-table-column align="center" :label="t('form.dict.dictCode')" prop="dictCode" show-overflow-tooltip />
      <el-table-column align="center" label="描述" prop="description" show-overflow-tooltip />
      <el-table-column align="center" label="状态" prop="status">
        <template #default="scope">
          <el-tag :type="FORM_DICT_STATUS_TYPE[scope.row.status] || 'info'">
            {{ FORM_DICT_STATUS_TAG[scope.row.status] || scope.row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <!-- 操作列固定宽度 + 固定右侧：4 个按钮避免被 .cell 的 overflow:hidden 裁掉 -->
      <el-table-column align="center" label="操作" width="300" fixed="right">
        <template #default="scope">
          <div class="whitespace-nowrap">
            <el-button
              v-hasPermi="['form:dict:update']"
              link
              type="primary"
              @click="openForm('update', scope.row)"
            >
              编辑
            </el-button>
            <el-button link type="primary" @click="openDrawer(scope.row)">字典配置</el-button>
            <el-button link type="primary" @click="openUsage(scope.row)">引用情况</el-button>
            <el-button
              v-hasPermi="['form:dict:delete']"
              :loading="deletingId === scope.row.id"
              link
              type="danger"
              @click="handleDelete(scope.row)"
            >
              删除
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      v-model:limit="queryParams.pageSize"
      v-model:page="queryParams.pageNo"
      :total="total"
      @pagination="fetchList"
    />
  </ContentWrap>

  <!-- 字典配置抽屉（含字典项） -->
  <el-drawer v-model="drawerVisible" :title="drawerTitle" direction="rtl" size="880px">
    <DictItemList ref="dictItemRef" :dict="selectedDict!" />
  </el-drawer>

  <!-- 编辑字典弹窗 -->
  <DictForm ref="dictFormRef" @success="fetchList" />
  <!-- 引用情况弹窗 -->
  <DictUsageDialog ref="dictUsageRef" />
</template>

<script lang="ts" setup>
// 注意：字典 status 取 0=启用 / 1=停用；字典项 status 取 1=启用 / 0=不启用（两者语义相反）。
// 本模块独立维护，状态显示用本地 FORM_DICT_STATUS_* 映射，不依赖系统字典的 COMMON_STATUS。
import { nextTick, onMounted, reactive, ref } from 'vue'
import {
  deleteFormDict,
  deleteFormDictBatch,
  getFormDictPage
} from '@/api/form/dict'
import type { FormDictVO } from '@/api/form/dict'
import DictForm from './components/DictForm.vue'
import DictItemList from './components/DictItemList.vue'
import DictUsageDialog from './components/DictUsageDialog.vue'

defineOptions({ name: 'FormDesignerDict' })

const { t } = useI18n()

const message = useMessage() // 消息弹窗（yudao 全局）

const loading = ref(true) // 列表加载中
const total = ref(0) // 总页数
const list = ref<FormDictVO[]>([]) // 表格数据
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  dictName: '',
  dictCode: ''
})
const queryFormRef = ref() // 搜索表单

// 字典状态：0 启用 / 1 停用（与系统字典 COMMON_STATUS 相反，故本地映射隔离）
const FORM_DICT_STATUS_TAG = { 0: '启用', 1: '停用' }
const FORM_DICT_STATUS_TYPE = { 0: 'success', 1: 'info' }

/** 查询字典列表 */
const fetchList = async () => {
  loading.value = true
  try {
    const res = await getFormDictPage(queryParams)
    list.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

/** 搜索 */
const handleQuery = () => {
  queryParams.pageNo = 1
  fetchList()
}

/** 重置 */
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

// 编辑字典弹窗
const dictFormRef = ref()
const openForm = (type: string, row?: FormDictVO) => {
  dictFormRef.value?.open(type, row)
}

// 字典配置抽屉
const drawerVisible = ref(false)
const drawerTitle = ref('')
const selectedDict = ref<FormDictVO>()
const dictItemRef = ref()
const openDrawer = (row: FormDictVO) => {
  selectedDict.value = row
  drawerVisible.value = true
  drawerTitle.value = `${row.dictName}（${row.dictCode}）字典项`
  nextTick(() => dictItemRef.value?.open())
}

// 引用情况弹窗（后端 /usage 入参 dictCode）
const dictUsageRef = ref()
const openUsage = (row: FormDictVO) => {
  dictUsageRef.value?.open(row.dictCode)
}

/** 删除中（行级）/ 批量删除中（按钮 loading） */
const deletingId = ref<string>()
const batchDeleting = ref(false)

/** 删除字典 */
const handleDelete = async (row: FormDictVO) => {
  try {
    await message.delConfirm(`确认删除字典 ${row.dictName}？字典项将一并删除`)
    deletingId.value = row.id
    await deleteFormDict(row.id!)
    message.success('删除成功')
    await fetchList()
  } catch {
  } finally {
    deletingId.value = undefined
  }
}

/** 批量删除字典 */
const checkedIds = ref<string[]>([])
const handleSelectionChange = (rows: FormDictVO[]) => {
  checkedIds.value = rows.map((r) => r.id!)
}
const handleDeleteBatch = async () => {
  try {
    await message.delConfirm(`确认删除选中的 ${checkedIds.value.length} 个字典？`)
    batchDeleting.value = true
    await deleteFormDictBatch(checkedIds.value)
    message.success('删除成功')
    checkedIds.value = []
    await fetchList()
  } catch {
  } finally {
    batchDeleting.value = false
  }
}

// 支持从表单设计器「字典选择器 → 编辑字典」带参进入（?dictCode=xxx），只展示该字典
const route = useRoute()
const initQueryFromRoute = () => {
  const dictCode = route.query.dictCode
  if (typeof dictCode === 'string' && dictCode) {
    queryParams.dictCode = dictCode
  }
}

onMounted(() => {
  initQueryFromRoute()
  fetchList()
})
</script>
