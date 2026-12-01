<template>
  <ContentWrap :body-style="{ padding: '0px' }" class="!mb-0">
    <!-- 顶部工具栏 -->
    <DesignerToolbar
      :template-code="template?.templateCode"
      :template-name="template?.templateName"
      :current-version="template?.currentVersion"
      :field-count="fieldCount"
      :saving="saving"
      @save="handleSave"
      @preview="handlePreview"
      @show-json="handleShowJson"
      @close="handleClose"
    />
    <!-- 表单设计器：左控件库 / 中画布 / 右属性面板由 fc-designer 自带 -->
    <div
      class="h-[calc(100vh-var(--top-tool-height)-var(--tags-view-height)-var(--app-content-padding)-var(--app-content-padding)-52px)]"
    >
      <fc-designer class="my-designer" ref="designer" :config="designerConfig" />
    </div>
  </ContentWrap>

  <!-- 预览弹窗 -->
  <Dialog v-model="previewVisible" title="表单预览" width="800">
    <form-create v-if="previewVisible" :rule="previewForm.rule" :option="previewForm.option">
      <!-- 标题插槽：多选题（配置了最少/最多选择项数）在标题后追加计数标记 -->
      <template #title="scope">
        <FormTitleCell :scope="scope" />
      </template>
    </form-create>
  </Dialog>

  <!-- JSON Schema 弹窗 -->
  <Dialog v-model="jsonVisible" title="JSON Schema" width="800">
    <el-input type="textarea" :model-value="jsonText" :rows="22" readonly />
  </Dialog>
</template>

<script lang="ts" setup>
import { useRoute, useRouter } from 'vue-router'
import { useTagsViewStore } from '@/store/modules/tagsView'
import FcDesigner from '@form-create/designer'
import { useFormCreateDesigner } from '@/components/FormCreate'
import FormTitleCell from '@/components/FormCreate/src/components/FormTitleCell.vue'
import {
  decodeConf,
  decodeFields,
  encodeConf,
  encodeFields,
  setConfAndFields,
  setConfAndFields2
} from '@/utils/formCreate'
import {
  getTemplate,
  getTemplateSchema,
  getTemplateVersionSchema,
  saveTemplateSchema,
  updateTemplateVersionSchema
} from '@/api/form'
import type { FormSchema, FormTemplate } from '@/api/form'
import DesignerToolbar from '@/views/form-designer/components/DesignerToolbar.vue'

defineOptions({ name: 'FormDesignerDesign' })

const message = useMessage() // 消息弹窗
const route = useRoute() // 路由
const { push, currentRoute } = useRouter() // 路由
const { delView } = useTagsViewStore() // 视图操作

/** 路由参数：模板 id（后端 schema / 版本等接口都按 id 取数，见差异 17） */
const id = route.params.id as string
/**
 * 路由 query：
 * - mode = 'edit'：编辑指定版本（来自版本管理列表「表单设计」入口），保存时原地更新该版本画布（不新增版本号）；
 * - 缺省 'design'：设计表单 / 复制表单，进入时带出上线版本那条，无上线则最新版本那条（由后端 /get/schema 取数顺序保证）。
 */
const mode = computed(() => (route.query.mode as string) || 'design')
const editVersionId = computed(() => (route.query.versionId as string) || undefined)

const template = ref<FormTemplate>() // 模板基本信息
const saving = ref(false) // 保存中
const dirty = ref(false) // 是否有未保存的修改
const schemaLoaded = ref(false) // 草稿是否已加载完成（用于区分「用户改动」与「回填」）
const designer = ref() // 设计器实例
useFormCreateDesigner(designer, { supportSceneDict: true }) // 设计器增强（表单设计器入口：字典选择器支持系统字典 / 场景业务字典切换）

/** 表单设计器配置（与 BPM 表单设计器保持一致） */
const designerConfig = ref({
  showPreviewBtn: false, // 隐藏设计器工具栏内置「预览」按钮（预览统一走页面顶部的「预览」按钮）
  switchType: [], // 是否可以切换组件类型,或者可以相互切换的字段
  autoActive: true, // 是否自动选中拖入的组件
  useTemplate: false, // 是否生成 vue2 语法的模板组件
  formOptions: {
    form: {
      labelWidth: '100px' // 设置默认的 label 宽度
    },
    // 默认不显示提交/重置按钮：业务表单提交走页面底部自定义按钮组，设计器画布不内嵌提交按钮
    submitBtn: { show: false },
    resetBtn: { show: false }
  }, // 定义表单配置默认值
  fieldReadonly: false, // 配置 field 是否可以编辑
  hiddenDragMenu: false, // 隐藏拖拽操作按钮
  hiddenDragBtn: false, // 隐藏拖拽按钮
  hiddenMenu: [], // 隐藏部分菜单
  hiddenItem: [], // 隐藏部分组件
  hiddenItemConfig: {}, // 隐藏组件的部分配置项
  disabledItemConfig: {}, // 禁用组件的部分配置项
  showSaveBtn: false, // 不显示内置保存按钮（用自定义工具栏）
  showConfig: true, // 是否显示右侧的配置界面
  showBaseForm: true, // 是否显示组件的基础配置表单
  showControl: true, // 是否显示组件联动
  showPropsForm: true, // 是否显示组件的属性配置表单
  showEventForm: true, // 是否显示组件的事件配置表单
  showValidateForm: true, // 是否显示组件的验证配置表单
  showFormConfig: true, // 是否显示表单配置
  showInputData: true, // 是否显示录入按钮
  showDevice: true, // 是否显示多端适配选项
  appendConfigData: [] // 定义渲染规则所需的 formData
})

/** 控件数：不含 divider / desc 等布局控件，与后端 fieldCount 口径一致 */
const fieldCount = ref(0)
watch(
  () => designer.value?.getRule(),
  (rules: any[]) => {
    fieldCount.value = (rules || []).filter(
      (rule) => rule.type !== 'divider' && rule.type !== 'desc'
    ).length
    // 草稿回填也会触发变化，加载完成前的改动不计入「未保存」
    if (schemaLoaded.value) {
      dirty.value = true
    }
  },
  { deep: true }
)

/**
 * 保存：
 * - 需求 2（design 模式）：每次保存直接生成一条新版本号的数据（后端 save/schema 已实现「每保存一次冻结新版本」）；
 * - 需求 3（edit 模式）：原地更新指定版本的画布，不新增版本号。
 * 保存前弹出确认框，文案按模式区分。
 */
const handleSave = async () => {
  const isEdit = mode.value === 'edit' && !!editVersionId.value
  const tip = isEdit
    ? `将更新该版本（版本id=${editVersionId.value}）的画布数据，是否继续？`
    : '后台将直接生成一条新版本号的数据，是否继续？'
  try {
    await ElMessageBox.confirm(tip, '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })
  } catch {
    return // 用户取消
  }
  saving.value = true
  try {
    const payload: FormSchema = {
      name: template.value?.templateName,
      conf: encodeConf(designer),
      fields: encodeFields(designer)
    }
    if (mode.value === 'edit' && editVersionId.value) {
      // 需求 3：编辑某版本画布并保存
      await updateTemplateVersionSchema(editVersionId.value, payload)
      message.success('版本画布已更新')
      // 编辑完成回到版本管理列表（刷新可见）
      push(`/form-designer/version/${id}`)
    } else {
      // 需求 2：每次保存直接生成一条新版本（后端 save/schema 改造后生效）
      await saveTemplateSchema(id, payload)
      message.success('已生成新版本')
    }
    dirty.value = false
  } finally {
    saving.value = false
  }
}

/** 预览：把当前设计器数据灌进 form-create 渲染（只读，不收集数据） */
const previewForm = ref<{ rule?: any[]; option?: any }>({})
const previewVisible = ref(false)
const handlePreview = async () => {
  // 字典描述走共享缓存（dictCache，页面进入时已随画布拉取刷新），预览零额外请求
  await setConfAndFields2(previewForm, encodeConf(designer), encodeFields(designer), undefined, {
    withIndex: true,
    enhance: true
  })
  previewVisible.value = true
}

/** JSON Schema：只读展示当前设计器导出的表单结构（对应后端 conf / fields 的还原形态） */
const jsonVisible = ref(false)
const jsonText = ref('')
const handleShowJson = () => {
  const payload = {
    name: template.value?.templateName,
    option: decodeConf(encodeConf(designer)),
    rule: decodeFields(encodeFields(designer))
  }
  jsonText.value = JSON.stringify(payload, null, 2)
  jsonVisible.value = true
}

/** 关闭：删掉当前页签并回列表 */
const handleClose = () => {
  delView(unref(currentRoute))
  push('/form-designer/index')
}

/** 离开页面：有未保存改动时二次确认（含点「关闭」、切页签等所有离开路径） */
onBeforeRouteLeave(async (_to, _from, next) => {
  if (!dirty.value) {
    next()
    return
  }
  try {
    await ElMessageBox.confirm('当前草稿有未保存的修改，离开后会丢失，确定离开吗？', '提示', {
      type: 'warning',
      confirmButtonText: '确定离开',
      cancelButtonText: '继续编辑'
    })
    next()
  } catch {
    // 用户选择「继续编辑」
    next(false)
  }
})

/**
 * 初始化：带出初始化数据
 * - 需求 3（mode='edit'）：加载指定版本（versionId）的画布
 * - 需求 1 / 4（design）：后端 /get/schema 取数顺序 = 上线版本 → 最新版本 → 模板草稿
 */
onMounted(async () => {
  const res = await getTemplate(id)
  template.value = res

  await nextTick()
  let schema: FormSchema | undefined
  if (mode.value === 'edit' && editVersionId.value) {
    // 需求 3：版本管理「表单设计」进入，加载指定版本的画布
    const vRes = await getTemplateVersionSchema(editVersionId.value)
    schema = vRes
  } else {
    // 需求 1 / 4：设计表单 / 复制表单；取数顺序由后端 /get/schema 保证（上线→最新→草稿）
    const sRes = await getTemplateSchema(id)
    schema = sRes
  }
  if (schema?.conf && schema.fields?.length) {
    setConfAndFields(designer, schema.conf, schema.fields)
  }
  schemaLoaded.value = true
})
</script>

<style>
.my-designer {
  ._fc-l,
  ._fc-m,
  ._fc-r {
    border-top: none;
  }
}
</style>
