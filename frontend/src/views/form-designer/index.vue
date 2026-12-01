<template>
  <!-- 业务说明（按要求前端不显示，注释保留）：
  <el-alert title="模板删除功能未开放" type="warning" :closable="false" show-icon class="mb-15px">
    后端 <code>/form/template/delete</code>、<code>/form/template/deleteBatch</code> 接口已注释。
    模板一旦被业务引用不可删除；如需停用请在「编辑」中把状态改为「已下线」，
    或通过「版本管理」新建版本替代。
  </el-alert>
  -->

  <!-- 搜索 -->
  <ContentWrap>
    <el-form
      class="-mb-15px"
      :model="queryParams"
      ref="queryFormRef"
      :inline="true"
      label-width="80px"
    >
      <el-form-item :label="t('form.designer.templateName')" prop="templateName">
        <el-input
          v-model="queryParams.templateName"
          :placeholder="t('common.inputText') + t('form.designer.templateName')"
          clearable
          @keyup.enter="handleQuery"
          class="!w-240px"
        />
      </el-form-item>
      <el-form-item :label="t('form.designer.templateCode')" prop="templateCode">
        <el-input
          v-model="queryParams.templateCode"
          :placeholder="t('common.inputText') + t('form.designer.templateCode')"
          clearable
          @keyup.enter="handleQuery"
          class="!w-240px"
        />
      </el-form-item>
      <el-form-item :label="t('form.designer.templateStatus')" prop="status">
        <el-select
          v-model="queryParams.status"
          :placeholder="t('common.selectText') + t('form.designer.templateStatus')"
          clearable
          class="!w-240px"
        >
          <el-option
            v-for="item in STATUS_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('form.designer.subjectType')" prop="subjectType">
        <el-select
          v-model="queryParams.subjectType"
          :placeholder="t('common.selectText') + t('form.designer.subjectType')"
          clearable
          class="!w-240px"
        >
          <el-option :label="t('form.designer.sceneSubject')" value="scene" />
          <el-option :label="t('form.designer.commonSubject')" value="common" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery"><Icon icon="ep:search" />{{ t('form.designer.search') }}</el-button>
        <el-button @click="resetQuery"><Icon icon="ep:refresh" />{{ t('form.designer.reset') }}</el-button>
        <el-button type="primary" plain @click="openForm('create')">
          <Icon icon="ep:plus" /> {{ t('form.designer.createTemplate') }}
        </el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <!-- 列表 -->
  <ContentWrap>
    <el-table v-loading="loading" :data="list">
      <el-table-column :label="t('form.designer.operation')" align="center" fixed="left" width="350">
        <template #default="scope">
          <div class="flex items-center justify-center flex-nowrap whitespace-nowrap">
            <!-- 权限位由后端 FormTemplatePermissionHelper 计算：模板未配置授权时全部为 true -->
            <el-button
              v-if="scope.row.canEdit !== false"
              type="primary"
              link
              @click="openForm('update', scope.row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="scope.row.canEdit !== false"
              type="primary"
              link
              @click="handleDesign(scope.row)"
            >
              设计表单
            </el-button>
<!--            <el-button-->
<!--              v-if="scope.row.canEdit !== false"-->
<!--              type="primary"-->
<!--              link-->
<!--              @click="handleAddress(scope.row)"-->
<!--            >-->
<!--              配置地址-->
<!--            </el-button>-->
            <el-button
              v-if="scope.row.canView !== false"
              type="primary"
              link
              @click="handleFormData(scope.row)"
            >
              表单数据
            </el-button>
            <el-button
              v-if="scope.row.canEdit !== false"
              type="primary"
              link
              @click="handleVersion(scope.row)"
            >
              版本管理
            </el-button>
            <el-button
              v-if="scope.row.canEdit !== false"
              type="primary"
              link
              :loading="copyingId === scope.row.id"
              @click="handleCopy(scope.row)"
            >
              复制表单
            </el-button>
          </div>
        </template>
      </el-table-column>
      <el-table-column
        :label="t('form.designer.templateCode')"
        align="center"
        prop="templateCode"
        width="200"
        :show-overflow-tooltip="true"
      />
      <el-table-column
        :label="t('form.designer.templateName')"
        align="center"
        prop="templateName"
        min-width="160"
        :show-overflow-tooltip="true"
      />
      <el-table-column :label="t('form.designer.subjectType')" align="center" width="130">
        <template #default="scope">
          <el-tag v-if="scope.row.subjectType === 'scene'" type="warning" size="small">
            场景库课题
          </el-tag>
          <el-tag v-else type="info" size="small">通用</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('form.designer.onlineVersion')" align="center" prop="currentVersion" width="100">
        <template #default="scope">
          <el-tag v-if="scope.row.currentVersion" type="success" size="small">
            {{ scope.row.currentVersion }}
          </el-tag>
          <span v-else class="text-gray-400">未上线</span>
        </template>
      </el-table-column>
      <el-table-column label="版本数" align="center" prop="versionCount" width="90" />
      <el-table-column label="字段数" align="center" prop="fieldCount" width="90" />
<!--      <el-table-column-->
<!--        label="前端列表路由"-->
<!--        align="center"-->
<!--        prop="listRoute"-->
<!--        min-width="160"-->
<!--        :show-overflow-tooltip="true"-->
<!--      >-->
<!--        <template #default="scope">-->
<!--          <span v-if="scope.row.listRoute">{{ scope.row.listRoute }}</span>-->
<!--          <span v-else class="text-gray-400">未配置</span>-->
<!--        </template>-->
<!--      </el-table-column>-->
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template #default="scope">
          <el-tag :type="STATUS_TAG_TYPE[scope.row.status]" size="small">
            {{ STATUS_LABEL[scope.row.status] || scope.row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="更新时间"
        align="center"
        prop="updateTime"
        width="180"
        :formatter="dateFormatter"
      />
    </el-table>
    <Pagination
      :total="total"
      v-model:page="queryParams.pageNo"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </ContentWrap>

  <!-- 新增 / 编辑模板弹窗 -->
  <TemplateForm ref="templateFormRef" @success="getList" />

  <!-- 配置地址弹窗 -->
  <AddressForm ref="addressFormRef" @success="getList" />
</template>

<script setup lang="ts">
import { copyTemplate, getTemplatePage } from '@/api/form'
import type { FormTemplateStatus, FormTemplateVO } from '@/api/form'
import { useRouter } from 'vue-router'
import { onActivated } from 'vue'
import { dateFormatter } from '@/utils/formatTime'
import TemplateForm from './components/TemplateForm.vue'
import AddressForm from './components/AddressForm.vue'

defineOptions({ name: 'FormDesignerTemplateList' })

const { t } = useI18n()

/** 模板状态文案 / 颜色映射（状态是字符串枚举，不走系统字典） */
const STATUS_LABEL: Record<string, string> = {
  DRAFT: '草稿',
  PUBLISHED: '已上线',
  OFFLINE: '已下线'
}
const STATUS_TAG_TYPE: Record<string, 'success' | 'info' | 'danger'> = {
  DRAFT: 'info',
  PUBLISHED: 'success',
  OFFLINE: 'danger'
}
const STATUS_OPTIONS = [
  { label: '草稿', value: 'DRAFT' },
  { label: '已上线', value: 'PUBLISHED' },
  { label: '已下线', value: 'OFFLINE' }
]

const message = useMessage()
const router = useRouter()

const loading = ref(true) // 列表的加载中
const total = ref(0) // 列表的总条数
const list = ref<FormTemplateVO[]>([]) // 列表的数据
const queryParams = reactive({
  pageNo: 1,
  // 列表初始状态每页 10 条（后端 FormTemplateQuery.pageSize 默认值也是 10）
  pageSize: 10,
  templateName: undefined as string | undefined,
  templateCode: undefined as string | undefined,
  status: undefined as FormTemplateStatus | undefined,
  subjectType: undefined as string | undefined
})
const queryFormRef = ref() // 搜索的表单

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const res = await getTemplatePage(queryParams)
    list.value = res.records ?? []
    total.value = res.total ?? 0
  } finally {
    loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

/** 新增 / 编辑 */
const templateFormRef = ref()
const openForm = (type: 'create' | 'update', row?: FormTemplateVO) => {
  templateFormRef.value?.open(type, row?.id)
}

/** 设计表单：跳转设计器全屏页（路由参数是模板 id，见差异 17） */
const handleDesign = (row: FormTemplateVO) => {
  router.push(`/form-designer/design/${row.id}`)
}

/** 配置地址：打开 AddressForm 弹窗 */
const addressFormRef = ref()
const handleAddress = (row: FormTemplateVO) => {
  addressFormRef.value?.open(row)
}

/** 表单数据：统一动态路由，动态参数就是模板 id（后端 FormDataController 路径变量 formTemplateId）；
 *  不再携带模板编码（见完成情况差异：表单数据路径 formCode → formTemplateId）。 */
const handleFormData = (row: FormTemplateVO) => {
  router.push(`/form-data/${row.id}`)
}

/** 版本管理（路由参数是模板 id，见差异 17） */
const handleVersion = (row: FormTemplateVO) => {
  router.push(`/form-designer/version/${row.id}`)
}

/** 复制表单：复制后进入设计器，带出上线版本（或最新版本）画布（需求 4） */
const copyingId = ref<string>()
const handleCopy = async (row: FormTemplateVO) => {
  copyingId.value = row.id
  try {
    const res = await copyTemplate(row.id!)
    message.success('复制成功')
    const newId = res?.id
    if (newId) {
      router.push(`/form-designer/design/${newId}`)
    } else {
      getList()
    }
  } finally {
    copyingId.value = undefined
  }
}

/** 初始化 */
onMounted(() => {
  getList()
})

/** 从版本管理 / 配置地址 / 编辑返回或 tab 切回时刷新，避免展示旧数据（如版本发布后 currentVersion 变化） */
let activatedOnce = false
onActivated(() => {
  if (activatedOnce) getList()
  activatedOnce = true
})
</script>
