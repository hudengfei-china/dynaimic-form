<!-- 多选题计数标记：【请选择min-max项,已选择N项】（N 随用户选择实时更新） -->
<template>
  <span class="fc-multi-count">【{{ label }},已选择{{ count }}项】</span>
</template>

<script lang="ts" setup>
defineOptions({ name: 'MultiSelectCounter' })

const props = defineProps<{
  /** 字段名（form-create field），用于读取当前已选择项数 */
  field: string
  /** 最少选择项数 */
  min?: number
  /** 最多选择项数 */
  max?: number
  /** form-create api（getValue 读取的是响应式规则值，字段变化时本组件自动重渲染） */
  api?: any
}>()

/** 已选择项数（数组值取长度；api.getValue 内部读取响应式规则，值变化自动触发重算） */
const count = computed(() => {
  const v = props.api?.getValue?.(props.field)
  return Array.isArray(v) ? v.length : 0
})

/** 选择范围文案：min+max → 「1-2项」；仅 min → 「至少N项」；仅 max → 「最多N项」 */
const label = computed(() => {
  const { min, max } = props
  const hasMin = min != null && min > 0
  const hasMax = max != null && max > 0
  if (hasMin && hasMax) return `请选择${min}-${max}项`
  if (hasMin) return `请选择至少${min}项`
  if (hasMax) return `请选择最多${max}项`
  return ''
})
</script>
