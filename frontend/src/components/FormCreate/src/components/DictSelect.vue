<!-- 数据字典 Select 选择器 -->
<template>
  <el-select
    v-if="selectType === 'select'"
    v-model="selectedValue"
    class="w-1/1"
    v-bind="attrs"
    @change="handleChange"
  >
    <el-option
      v-for="(dict, index) in options"
      :key="index"
      :label="dict.label"
      :value="dict.value"
    />
  </el-select>
  <el-radio-group
    v-if="selectType === 'radio'"
    v-model="selectedValue"
    class="w-1/1"
    v-bind="attrs"
    @change="handleChange"
  >
    <el-radio v-for="(dict, index) in options" :key="index" :value="dict.value">
      {{ dict.label }}
    </el-radio>
  </el-radio-group>
  <el-checkbox-group
    v-if="selectType === 'checkbox'"
    v-model="selectedValue"
    class="w-1/1"
    v-bind="attrs"
    @change="handleChange"
  >
    <el-checkbox
      v-for="(dict, index) in options"
      :key="index"
      :label="dict.label"
      :value="dict.value"
    />
  </el-checkbox-group>
</template>

<script lang="ts" setup>
import { getStrDictOptions, getIntDictOptions, getBoolDictOptions } from '@/utils/dict'
import { getDictItemListByCode } from '@/api/form/dict'
import type { FormDictItemVO } from '@/api/form/dict'
import { dictCache } from '../utils/dictCache'

defineOptions({ name: 'DictSelect' })

const attrs = useAttrs()

// 接受父组件参数
interface Props {
  dictType: string // 字典类型：系统字典 = type；场景业务字典 = dictCode
  dictSource?: 'system' | 'scene' // 字典来源：system 系统字典 / scene 场景业务字典
  modelValue?: any // 选中值，由 form-create 默认 modelValue 绑定
  valueType?: 'str' | 'int' | 'bool' // 字典值类型
  selectType?: 'select' | 'radio' | 'checkbox' // 选择器类型，下拉框 select、多选框 checkbox、单选框 radio
  formCreateInject?: any
}

const props = withDefaults(defineProps<Props>(), {
  dictSource: 'system',
  valueType: 'str',
  selectType: 'select'
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: any): void
}>()

const selectedValue = ref<any>()

watch(
  () => props.modelValue,
  (newValue) => {
    selectedValue.value = newValue
  },
  { immediate: true }
)

// 场景业务字典项缓存使用模块级共享缓存（dictCache）：设计器画布首次拉取后，
// 预览弹窗等后续实例直接命中，不再重复请求；设计器页面重新进入时由 useDictSelectRule 清空
const options = ref<{ label: string; value: any }[]>([])

/** 场景业务字典：按 valueType 把 itemValue 转成 str / int / bool */
const convertSceneValue = (v: string) => {
  if (props.valueType === 'int') return parseInt(v)
  if (props.valueType === 'bool') return v === 'true'
  return v
}

const loadOptions = async () => {
  const type = props.dictType
  if (!type) {
    options.value = []
    return
  }
  if (props.dictSource === 'scene') {
    // 场景业务字典：按 dictCode 取「启用」字典项（/form/dict/item/listByCode）；字典不存在返回空列表
    const cached = dictCache.getSceneItems(type)
    if (cached) {
      options.value = cached.map((o) => ({
        label: o.itemText ?? '',
        value: convertSceneValue(String(o.itemValue ?? ''))
      }))
      return
    }
    const items = (await getDictItemListByCode(type).catch(() => [])) ?? []
    dictCache.setSceneItems(type, items)
    options.value = items.map((i: FormDictItemVO) => ({
      label: i.itemText ?? '',
      value: convertSceneValue(String(i.itemValue ?? ''))
    }))
  } else {
    // 系统字典：dictStore 缓存同步读取，getXxxDictOptions 内部已按 valueType 转换
    let list: any[]
    switch (props.valueType) {
      case 'int':
        list = getIntDictOptions(type)
        break
      case 'bool':
        list = getBoolDictOptions(type)
        break
      default:
        list = getStrDictOptions(type)
    }
    options.value = list.map((o) => ({ label: o.label, value: o.value }))
  }
}

watch(() => [props.dictType, props.dictSource, props.valueType], loadOptions, { immediate: true })

const handleChange = (value: any) => {
  emit('update:modelValue', value)
}
</script>
