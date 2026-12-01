<!-- 渲染表单的标题单元格（配合 form-create 的 #title 作用域插槽）：
     注意不要输出 .fc-form-title 类 —— form-create 的 makeInfo 会把插槽内容
     再包一层 .fc-form-title（序号样式挂在该层 ::before 上），
     若此处重复输出同名类会导致序号显示两次（如 1.1.）。
     多选题配置了最少/最多选择项数时，在标题后追加计数标记。 -->
<template>
  <span>
    {{ title }}
    <MultiSelectCounter
      v-if="counter"
      :field="counter.field"
      :min="counter.min"
      :max="counter.max"
      :api="counter.api"
    />
  </span>
</template>

<script lang="ts" setup>
/**
 * 多选题计数标记的识别规则（与设计器属性面板的配置字段对应）：
 * - checkbox（多选框）：props.min / props.max（最少 / 最多选择项数）
 * - select（选择器）：props.multiple = true 且 props.multipleLimit（最多选择项数）
 * - DictSelect（字典选择器）：
 *   - 下拉框多选（selectType = select 且 multiple = true）：props.min / props.multipleLimit
 *   - 多选框（selectType = checkbox）：props.min / props.max
 * 未配置 min / max 时不显示计数标记（退回普通标题 / 【多选】标记）。
 */
defineOptions({ name: 'FormTitleCell' })

const props = defineProps<{
  /** form-create #title 插槽作用域：{ title, rule, options } */
  scope: any
}>()

const rule = computed(() => props.scope?.rule ?? {})
const title = computed(() => props.scope?.title ?? rule.value?.title?.title ?? '')
const api = computed(() => rule.value?.__fc__?.$handle?.api ?? null)

/** 多选题的计数配置；非多选或未配置 min / max 时返回 null（不显示标记） */
const counter = computed(() => {
  const r = rule.value
  if (!r?.field) return null
  const p = r.props ?? {}
  let min: number | undefined
  let max: number | undefined
  if (r.type === 'checkbox') {
    min = p.min
    max = p.max
  } else if (r.type === 'select') {
    if (p.multiple === true) max = p.multipleLimit
  } else if (r.type === 'DictSelect') {
    if (p.selectType === 'select' && p.multiple === true) {
      // 字典选择器 · 下拉框多选：最多 = multipleLimit，最少 = min
      min = p.min
      max = p.multipleLimit
    } else {
      // 字典选择器 · 多选框：max 透传给 el-checkbox-group，min 为最少项数
      min = p.min
      max = p.max
    }
  }
  const hasMin = min != null && min > 0
  const hasMax = max != null && max > 0
  if (!hasMin && !hasMax) return null
  return {
    field: r.field,
    min: hasMin ? min : undefined,
    max: hasMax ? max : undefined,
    api: api.value
  }
})
</script>
