<template>
  <div class="h-50px flex items-center justify-between px-20px border-bottom border-solid">
    <!-- 左侧：模板信息 -->
    <div class="flex items-center gap-10px overflow-hidden">
      <span class="text-16px font-bold truncate">{{ templateName || '设计表单' }}</span>
      <el-tag v-if="templateCode" size="small" type="info">{{ templateCode }}</el-tag>
      <el-tag v-if="currentVersion" size="small" type="success">{{ currentVersion }}</el-tag>
      <el-tag v-else size="small" type="info">未上线</el-tag>
      <el-tag size="small">控件数 {{ fieldCount }}</el-tag>
    </div>
    <!-- 右侧：操作 -->
    <div class="flex items-center gap-8px flex-shrink-0">
      <el-button size="small" @click="emit('preview')">
        <Icon icon="ep:view" /> 预览
      </el-button>
      <el-button size="small" @click="emit('showJson')">
        <Icon icon="ep:document" /> JSON Schema
      </el-button>
      <el-button size="small" type="primary" :loading="saving" @click="emit('save')">
        <Icon icon="ep:select" /> 保存草稿
      </el-button>
      <el-button size="small" @click="emit('close')">
        <Icon icon="ep:close" /> 关闭
      </el-button>
    </div>
  </div>
</template>

<script lang="ts" setup>
defineOptions({ name: 'FormDesignerToolbar' })

defineProps({
  /** 模板编码 */
  templateCode: { type: String, default: '' },
  /** 模板名称 */
  templateName: { type: String, default: '' },
  /** 当前上线版本 */
  currentVersion: { type: String, default: '' },
  /** 当前设计器内的控件数 */
  fieldCount: { type: Number, default: 0 },
  /** 保存中 */
  saving: { type: Boolean, default: false }
})

const emit = defineEmits(['save', 'preview', 'showJson', 'close'])
</script>
