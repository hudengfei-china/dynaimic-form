<template>
  <Dialog v-model="dialogVisible" title="字典引用情况" width="720">
    <el-table v-loading="loading" :data="list">
      <el-table-column
        align="center"
        label="模板名称"
        prop="templateName"
        show-overflow-tooltip
      />
      <el-table-column
        align="center"
        label="模板编码"
        prop="templateCode"
        show-overflow-tooltip
      />
      <el-table-column align="center" label="引用位置" prop="location" />
    </el-table>
    <template #footer>
      <el-button @click="dialogVisible = false">关闭</el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>
// 字典引用情况：后端 /usage 入参 dictCode，返回 DictUsageVO[]。
// 注意：DictUsageVO 后端实际字段为 templateId/templateCode/templateName/location/fieldKeys，
// 无规划提示词里的 usage / fieldKey（见清单差异）。
import { ref } from 'vue'
import { getFormDictUsage } from '@/api/form/dict'
import type { DictUsageVO } from '@/api/form/dict'

defineOptions({ name: 'FormDesignerDictUsageDialog' })

const dialogVisible = ref(false) // 弹窗是否展示
const loading = ref(false) // 加载中
const list = ref<DictUsageVO[]>([]) // 引用列表

/** 打开弹窗（入参 dictCode，非 dictId） */
const open = async (dictCode: string) => {
  dialogVisible.value = true
  loading.value = true
  try {
    const res = await getFormDictUsage(dictCode)
    list.value = res || []
  } finally {
    loading.value = false
  }
}
defineExpose({ open }) // 提供 open 方法
</script>
