<template>
  <div v-loading="loading" class="min-h-40px">
    <el-alert v-if="error" :title="error" type="warning" show-icon :closable="false" class="mb-10px" />

    <!-- 只读回显：按数据行所属模板的上线版本 schema 渲染，值取行详情 data -->
    <form-create
      v-if="ready"
      v-model="form.value"
      :rule="form.rule"
      :option="form.option"
      @created="onCreated"
    >
      <!-- 标题插槽：多选题（配置了最少/最多选择项数）在标题后追加计数标记 -->
      <template #title="scope">
        <FormTitleCell :scope="scope" />
      </template>
    </form-create>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { setConfAndFields2 } from '@/utils/formCreate'
import { getDataDetail } from '@/api/form/data'
import { getTemplateSchema } from '@/api/form'
import { parseFormBusinessKey } from '@/utils/workflowForm'
import FormTitleCell from '@/components/FormCreate/src/components/FormTitleCell.vue'

/**
 * 表单数据只读回显组件（BPM 审批端「业务表单」复用）。
 *
 * <p>BPM 流程模型「表单设计 → 业务表单」的「表单查看地址」指向本组件路径
 * {@code form-designer/data/form/detail}；审批详情页经 {@code registerComponent}
 * 动态加载后以 {@code <component :id="businessKey" />} 渲染。
 * businessKey = {@code form-data:{数据行id}}（存量流程也可能是裸 id），
 * 本组件先用 {@link parseFormBusinessKey} 剥离前缀得到裸 id。
 *
 * <p>本组件是<b>纯 props 驱动的只读组件</b>（区别于路由页 data/form/index.vue）：
 * 拿 id → 反查所属模板 → 拉上线版本 schema → 全字段禁用渲染。
 */
defineOptions({ name: 'FormDataBusinessView' })

const props = defineProps<{
  /** BPM 详情页以 processInstance.businessKey 传入（形如 form-data:{id}，兼容存量裸 id） */
  id: string
  /** BPM 打印场景会传 readonly / print-mode，本组件恒只读，无需区分 */
  readonly?: boolean
  printMode?: boolean
}>()

const loading = ref(false)
const error = ref('')
const ready = ref(false)
const fApi = ref<any>(null)
const form = reactive<{ rule: any[]; option: any; value: Record<string, any> }>({
  rule: [],
  option: {},
  value: {}
})

const onCreated = (api: any) => {
  fApi.value = api
  api.disabled(true)
}

onMounted(async () => {
  // businessKey 可能是 form-data:{id} / 存量裸 id，先剥离前缀得到数据行裸 id
  const dataId = parseFormBusinessKey(props.id).id
  if (!dataId) {
    error.value = '缺少数据行 id，无法回显表单数据'
    return
  }
  loading.value = true
  try {
    // 1) 取行详情：路径变量用裸 id 占位即可，后端按行自身 form_template_id 反查所属模板
    //    （见 FormDataServiceImpl#getData 的按行反查兜底）
    const detailRes = await getDataDetail(dataId, dataId)
    const detail = detailRes
    const templateId = detail?.formTemplateId
    if (!templateId) {
      error.value = '未能定位该数据行所属表单模板，无法回显'
      return
    }
    // 2) 取上线版本 schema（conf + fields），与「详情」路由页渲染口径一致
    const schemaRes = await getTemplateSchema(templateId)
    const sch = schemaRes
    if (!sch?.conf || !sch?.fields) {
      error.value = '表单模板暂无上线版本，无法回显'
      return
    }
    // 3) 渲染（值取行详情 data）
    await setConfAndFields2(form, sch.conf, sch.fields, detail?.data ?? {}, {
      withIndex: true,
      enhance: true
    })
    ready.value = true
  } catch (e: any) {
    error.value = e?.message || '回显表单数据失败'
  } finally {
    loading.value = false
  }
})
</script>
