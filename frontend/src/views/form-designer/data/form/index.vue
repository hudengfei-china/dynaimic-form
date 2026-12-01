<template>
  <ContentWrap>
    <!-- 顶部操作栏 -->
    <div class="mb-15px flex flex-wrap items-center gap-12px">
      <el-button @click="goBack">
        <Icon icon="ep:back" /> 返回数据列表
      </el-button>
      <span class="text-16px font-bold">{{ title }}</span>
      <el-tag v-if="template?.templateCode" type="info" size="small">{{ template.templateCode }}</el-tag>
      <el-tag v-if="isView" type="info" size="small">只读</el-tag>
      <el-tag v-else-if="isChange" type="warning" size="small">变更送审</el-tag>
      <el-tag v-else type="success" size="small">可编辑</el-tag>
    </div>

    <el-alert v-if="error" :title="error" type="warning" :closable="false" show-icon class="mb-15px" />

    <!-- 历史版本只读回放：按 versionId 展示版本快照，而非数据行当前值 -->
    <el-alert
      v-if="isVersionReplay"
      :title="`历史版本（只读）· V${versionNo || ''}`"
      type="warning"
      :closable="false"
      show-icon
      class="mb-15px"
    />

    <!-- 前置信息（场景库课题） -->
    <div v-if="metaFields.length" class="mb-15px rounded border border-[#e4e7ed] p-12px">
      <div class="mb-8px flex items-center gap-8px">
        <span class="font-bold">前置信息</span>
        <el-button v-if="isCreate" link type="primary" size="small" @click="openPreDialog">
          编辑
        </el-button>
      </div>
      <div class="flex flex-wrap gap-x-24px gap-y-4px text-14px">
        <span v-for="f in metaFields" :key="f.field">
          {{ f.label }}：<b>{{ metaForm[f.field] || '—' }}</b>
        </span>
      </div>
    </div>

    <!-- 动态表单（按上线版本 schema 渲染；隐藏字段不渲染） -->
    <div v-loading="formLoading || schemaLoading" class="mt-15px">
      <form-create
        v-if="schema?.conf && schema?.fields"
        v-model="detailForm.value"
        :rule="detailForm.rule"
        :option="detailForm.option"
        @created="onCreated"
      >
        <!-- 标题插槽：多选题（配置了最少/最多选择项数）在标题后追加计数标记 -->
        <template #title="scope">
          <FormTitleCell :scope="scope" />
        </template>
      </form-create>
    </div>

    <!-- 底部按钮组（居中），与列表页使用一致的提交/暂存语义 -->
    <div class="mt-15px flex justify-center gap-12px border-t border-[#f0f0f0] pt-14px">
      <el-button @click="goBack">取 消</el-button>
      <template v-if="isView">
        <!-- 只读（详情）：仅返回 -->
      </template>
      <template v-else-if="isEdit">
        <el-button :loading="saving" @click="handleSave">保 存</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmitApprove">提交审批</el-button>
      </template>
      <template v-else>
        <!-- create / change：提交审批（change 无暂存语义） -->
        <el-button v-if="isCreate" :loading="formLoading" @click="handleSaveDraft">暂 存</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmitApprove">提交审批</el-button>
      </template>
    </div>

    <!-- 前置信息弹框（场景库课题新增） -->
    <el-dialog
      v-model="preDialogVisible"
      :title="'前置信息 · ' + (template?.templateName || '')"
      width="520px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="false"
    >
      <el-form label-width="100px">
        <el-form-item v-for="f in metaFields" :key="f.field" :label="f.label" required>
          <el-input
            v-model="preForm[f.field]"
            :placeholder="'请输入' + f.label + '（最多 50 字）'"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelPreDialog">取 消</el-button>
        <el-button type="primary" @click="confirmPreDialog">下一步，填写表单</el-button>
      </template>
    </el-dialog>
  </ContentWrap>
</template>

<script setup lang="ts">
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ContentWrap } from '@/components/ContentWrap'
import { Icon } from '@/components/Icon'
import { useMessage } from '@/hooks/web/useMessage'
import { setConfAndFields2, decodeFields } from '@/utils/formCreate'
import FormTitleCell from '@/components/FormCreate/src/components/FormTitleCell.vue'
import { getDataDetail, getDataVersionList, updateData, createData, submitData, changeData } from '@/api/form/data'
import { getDictItemListByCode } from '@/api/form/dict'
import { useFormSchema } from '../../hooks/useFormSchema'
import { takeFillRow } from '../fillCache'

defineOptions({ name: 'FormDataForm' })

const route = useRoute()
const router = useRouter()
const message = useMessage()

const formTemplateId = computed(() => String(route.params.id || ''))
const dataId = computed(() => (route.params.dataId ? String(route.params.dataId) : null))
/** 历史版本只读回放：query.versionId 存在时，表单值取对应版本的快照而非当前行 */
const versionId = computed(() => (route.query.versionId ? String(route.query.versionId) : ''))
const versionNo = computed(() => (route.query.versionNo ? String(route.query.versionNo) : ''))
const isVersionReplay = computed(() => !!versionId.value)

type Mode = 'create' | 'edit' | 'view' | 'change'
const mode = computed<Mode>(() => {
  switch (route.name) {
    case 'FormDataCreate':
      return 'create'
    case 'FormDataEdit':
      return 'edit'
    case 'FormDataDetail':
      return 'view'
    case 'FormDataChange':
      return 'change'
    default:
      return 'create'
  }
})
const isCreate = computed(() => mode.value === 'create')
const isView = computed(() => mode.value === 'view')
const isEdit = computed(() => mode.value === 'edit')
const isChange = computed(() => mode.value === 'change')

const title = computed(
  () =>
    ({ create: '新增数据', edit: '编辑数据', view: '数据详情', change: '变更数据' })[mode.value]
)

const { template, schema, loading: schemaLoading, error } = useFormSchema(formTemplateId)

/** 是否场景库课题：只有它才需要前置信息（通用模板不显示、不采集、不提交 _meta 键） */
const isScene = computed(() => template.value?.subjectType === 'scene')

const formLoading = ref(false)
const saving = ref(false)
const submitting = ref(false)
const fApi = ref<any>(null)
const detailForm = reactive<{ rule: any[]; option: any; value: Record<string, any> }>({
  rule: [],
  option: {},
  value: {}
})

/** 场景库课题前置信息字段（与后端 FormConstants 的固定键一致） */
const SCENE_META_FIELDS = [
  { field: '_metaSceneName', label: '场景名称' },
  { field: '_metaSceneCode', label: '场景编码' },
  { field: '_metaSeries', label: '品系' },
  { field: '_metaEnergyRoute', label: '能源路线' },
  { field: '_metaSubScene', label: '细分场景' }
]
/** 前置信息字段定义（新增用常量；编辑/详情用后端返回的 metaFields） */
const metaFields = ref<{ field: string; label: string }[]>([])
/** 前置信息取值（随数据行提交合并） */
const metaForm = reactive<Record<string, any>>({})
/** 前置信息弹框 */
const preDialogVisible = ref(false)
const preForm = reactive<Record<string, any>>({})

/** 清空并回填前置信息（通用课题不采集，保持空对象，避免提交多余 _meta 键） */
const resetMetaForm = (vals?: Record<string, any>) => {
  Object.keys(metaForm).forEach((k) => delete metaForm[k])
  if (!isScene.value) return
  SCENE_META_FIELDS.forEach((f) => {
    metaForm[f.field] = vals?.[f.field] ?? ''
  })
}

const onCreated = (api: any) => {
  fApi.value = api
  applyFieldPermission()
  // 字段联动：监听 change，处理依赖字段（基础实现，见完成情况差异）
  api.on('change', (field: string) => onFieldChange(field))
}

/** 字段联动：依赖字段变化时，重新拉取下游 dict 字段的选项 */
const onFieldChange = async (field: string) => {
  if (!schema.value?.fields) return
  const fields = decodeFields(schema.value.fields) as any[]
  for (const fld of fields) {
    if (fld.props?.dependsOn === field && fld.dictCode) {
      const res = await getDictItemListByCode(fld.dictCode)
      const opts = (res ?? []).map((i) => ({ label: i.itemText, value: i.itemValue }))
      fApi.value?.updateRule(fld.field, { options: opts })
    }
  }
}

/** 字段权限：view 全禁用；create/change 仅 readonly 字段禁用 */
const applyFieldPermission = () => {
  const f = fApi.value
  if (!f || !schema.value?.fields) return
  if (mode.value === 'view' || isVersionReplay.value) {
    f.disabled(true)
    return
  }
  const fields = decodeFields(schema.value.fields) as any[]
  fields.forEach((fld) => {
    if (fld.readonly || fld.props?.readonly) {
      f.disabled(fld.field, true)
    }
  })
}

/** 解析版本快照 JSON（兼容对象/字符串两种形态） */
const parseSnapshot = (snapshot: any): Record<string, any> => {
  if (!snapshot) return {}
  if (typeof snapshot === 'object') return snapshot
  try {
    const parsed = JSON.parse(snapshot)
    return parsed && typeof parsed === 'object' ? parsed : {}
  } catch {
    return {}
  }
}

/** 加载表单（schema 就绪后调用） */
const loadForm = async () => {
  if (!schema.value?.conf || !schema.value?.fields) return
  formLoading.value = true
  detailForm.rule = []
  detailForm.option = {}
  detailForm.value = {}
  fApi.value = null
  try {
    let value: Record<string, any> = {}
    if (isVersionReplay.value && dataId.value) {
      // 历史版本回放：按 versionId 命中版本行，用快照值渲染（复用同一套渲染管线）
      const versions = await getDataVersionList(formTemplateId.value, dataId.value)
      const target = versions.find((v) => v.id === versionId.value)
      if (!target) {
        error.value = '未找到该历史版本，可能已被清理'
        value = {}
      } else {
        value = parseSnapshot(target.snapshotJson)
      }
      metaFields.value = []
      resetMetaForm()
    } else if (dataId.value) {
      // 命中列表→详情缓存则直接渲染，省一次详情请求；未命中（直接访问/刷新）才请求后端
      const cached = takeFillRow(dataId.value)
      if (cached) {
        value = cached.data ?? {}
        metaFields.value = isScene.value ? SCENE_META_FIELDS : []
        resetMetaForm(isScene.value ? value : undefined)
      } else {
        const res = await getDataDetail(formTemplateId.value, dataId.value)
        value = res?.data ?? {}
        // 前置信息：仅场景库课题渲染；通用模板 metaFields 置空，不显示前置信息区
        // 后端下发的是 SchemaField（key/label），与前端常量 SCENE_META_FIELDS（field/label）同构，
        // 这里统一成前端形状后使用
        metaFields.value = isScene.value
          ? ((res?.metaFields ?? SCENE_META_FIELDS) as any[])
          : []
        resetMetaForm(isScene.value ? value : undefined)
      }
    } else {
      // 新增：场景库课题用前端常量，通用模板为空
      metaFields.value = isScene.value ? SCENE_META_FIELDS : []
      resetMetaForm()
    }
    await setConfAndFields2(detailForm, schema.value.conf, schema.value.fields, value, {
      withIndex: true,
      enhance: true
    })
    nextTick(applyFieldPermission)
    // 场景库课题新增：先弹前置信息弹框，采集后再填写表单
    if (isCreate.value && isScene.value) {
      openPreDialog()
    }
  } finally {
    formLoading.value = false
  }
}

// schema 异步加载完成后渲染表单
watch(
  () => schema.value,
  (s) => {
    if (s?.conf && s?.fields) loadForm()
  },
  { immediate: true }
)

// 路由参数变化（切换 模板 / 数据行 / 模式）时重新加载表单，避免复用实例导致数据串号
watch(
  () => [route.name, route.params.id, route.params.dataId, route.query.versionId] as const,
  () => {
    if (schema.value?.conf && schema.value?.fields) loadForm()
    else {
      detailForm.rule = []
      detailForm.option = {}
      detailForm.value = {}
      fApi.value = null
    }
  }
)

const goBack = () => {
  router.push(`/form-data/${formTemplateId.value}`)
}

/** 打开前置信息弹框（新增采集 / 顶部「编辑」重新填写） */
const openPreDialog = () => {
  if (!isScene.value) return // 通用课题无前置信息
  Object.keys(preForm).forEach((k) => delete preForm[k])
  SCENE_META_FIELDS.forEach((f) => {
    preForm[f.field] = metaForm[f.field] ?? ''
  })
  preDialogVisible.value = true
}

/** 前置信息确认：五项必填校验通过后写入 metaForm */
const confirmPreDialog = () => {
  const empty: string[] = []
  SCENE_META_FIELDS.forEach((f) => {
    const v = preForm[f.field]
    if (v === undefined || v === null || String(v).trim() === '') empty.push(f.label)
  })
  if (empty.length) {
    message.error('以下前置信息为必填：' + empty.join('、'))
    return
  }
  SCENE_META_FIELDS.forEach((f) => {
    metaForm[f.field] = preForm[f.field]
  })
  preDialogVisible.value = false
}

/** 前置信息取消：新增且尚未采集任何信息时返回列表 */
const cancelPreDialog = () => {
  preDialogVisible.value = false
  const filled = SCENE_META_FIELDS.some((f) => String(metaForm[f.field] ?? '').trim() !== '')
  if (isCreate.value && !filled) goBack()
}

/** 编辑：直接保存（不走审批） */
const handleSave = async () => {
  const f = fApi.value
  if (!f || !dataId.value) return
  try {
    await f.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    await updateData(formTemplateId.value, dataId.value, { ...detailForm.value, ...metaForm })
    message.success('保存成功')
    goBack()
  } finally {
    saving.value = false
  }
}

/** 新增：仅暂存草稿（不提交审批），行状态置 SAVED；草稿允许留空，跳过必填校验 */
const handleSaveDraft = async () => {
  if (!isCreate.value) return
  if (isCreate.value && isScene.value) {
    const empty = SCENE_META_FIELDS.filter((f) => !String(metaForm[f.field] ?? '').trim())
    if (empty.length) {
      message.error('请先填写前置信息：' + empty.map((f) => f.label).join('、'))
      openPreDialog()
      return
    }
  }
  formLoading.value = true
  try {
    await createData(formTemplateId.value, { ...detailForm.value, ...metaForm })
    message.success('暂存成功')
    goBack()
  } finally {
    formLoading.value = false
  }
}

/**
 * 提交审批：直接调后端接口（后端在 submit / change 内部经框架契约发起 BPM 流程实例），
 * 不再弹出「抄送人 / 自选审批人」弹框，审批人由流程模型节点策略决定。
 *   create → createData 拿行 id 后 submitData
 *   edit   → updateData 保存本次修改后 submitData
 *   change → changeData（保存即生效并自动重新送审）
 */
const handleSubmitApprove = async () => {
  const f = fApi.value
  if (!f) return
  try {
    await f.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    if (isCreate.value && isScene.value) {
      const empty = SCENE_META_FIELDS.filter((f) => !String(metaForm[f.field] ?? '').trim())
      if (empty.length) {
        message.error('请先填写前置信息：' + empty.map((f) => f.label).join('、'))
        openPreDialog()
        return
      }
    }
    if (isCreate.value) {
      const res = await createData(formTemplateId.value, { ...detailForm.value, ...metaForm })
      const id = res?.id
      if (!id) throw new Error('新增数据失败：未返回数据行 id')
      await submitData(formTemplateId.value, id)
    } else if (isEdit.value && dataId.value) {
      await updateData(formTemplateId.value, dataId.value, { ...detailForm.value, ...metaForm })
      await submitData(formTemplateId.value, dataId.value)
    } else if (isChange.value && dataId.value) {
      await changeData(formTemplateId.value, dataId.value, { ...detailForm.value, ...metaForm })
    } else {
      return
    }
    message.success('已提交审批，审批通过后数据生效')
    goBack()
  } catch (e: any) {
    message.error(e?.message || '提交审批失败')
  } finally {
    submitting.value = false
  }
}
</script>
