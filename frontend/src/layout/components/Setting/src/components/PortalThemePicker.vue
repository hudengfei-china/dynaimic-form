<script setup lang="ts">
import { PORTAL_THEMES } from '@/config/portalThemes'
import { useAppStore } from '@/store/modules/app'

defineOptions({ name: 'PortalThemePicker' })

const { t } = useI18n()
const appStore = useAppStore()

const current = computed({
  get: () => appStore.portalThemeId,
  set: (id: string) => appStore.applyPortalTheme(id)
})
</script>

<template>
  <ElRadioGroup v-model="current" class="portal-theme-picker">
    <ElRadioButton v-for="theme in PORTAL_THEMES" :key="theme.id" :value="theme.id">
      {{ t(theme.nameKey) }}
    </ElRadioButton>
  </ElRadioGroup>
</template>

<style scoped>
.portal-theme-picker {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
