<template>
  <!-- 业务人员填写表单：只展示已发布（上线）的表单模板，点击等同于表单数据页「新增」 -->
  <el-input
    v-model="searchName"
    class="!w-50% mb-15px"
    placeholder="请输入模板名称 / 编码"
    clearable
  >
    <template #prefix>
      <Icon icon="ep:search" />
    </template>
  </el-input>

  <ContentWrap
    class="position-relative pb-20px"
    :class="{ 'form-fill-container': filteredList.length }"
    v-loading="loading"
  >
    <el-row v-if="filteredList.length" :gutter="20" class="!flex-nowrap">
      <!-- 左侧分类：按课题类型 -->
      <el-col :span="5">
        <div class="flex flex-col">
          <div
            v-for="category in categories"
            :key="category.value"
            class="flex items-center p-10px cursor-pointer text-14px rounded-md"
            :class="activeCategory === category.value ? 'text-#3e7bff bg-#e8eeff' : ''"
            @click="activeCategory = category.value"
          >
            {{ category.label }}（{{ category.count }}）
          </div>
        </div>
      </el-col>
      <!-- 右侧模板卡片：按课题类型分组 -->
      <el-col :span="19">
        <el-scrollbar height="620">
          <div v-for="group in groupedTemplates" :key="group.type" class="mb-20px pl-10px">
            <h3 class="text-18px font-bold mb-10px mt-5px">{{ group.label }}</h3>
            <div class="grid grid-cols-3 gap-15px">
              <el-card
                v-for="template in group.list"
                :key="template.id"
                shadow="hover"
                class="cursor-pointer"
                @click="handleFill(template)"
              >
                <div class="flex items-center">
                  <div class="form-fill-icon">
                    <span style="font-size: 12px; color: #fff">
                      {{ subString(template.templateName || '', 0, 2) }}
                    </span>
                  </div>
                  <div class="ml-10px overflow-hidden">
                    <div class="text-14px truncate">{{ template.templateName }}</div>
                    <div class="text-12px text-gray-400 truncate">
                      {{ template.templateCode }} · {{ template.currentVersion }}
                    </div>
                  </div>
                </div>
              </el-card>
            </div>
          </div>
        </el-scrollbar>
      </el-col>
    </el-row>
    <el-empty
      v-else
      class="!py-200px"
      :image-size="200"
      :description="list.length ? '没有找到搜索结果' : '暂无可填写的表单模板'"
    />
  </ContentWrap>
</template>

<script lang="ts" setup>
import { getTemplatePage } from '@/api/form'
import type { FormTemplateVO } from '@/api/form'
import { subString } from '@/utils/index'

defineOptions({ name: 'FormDataFill' })

const router = useRouter()

const loading = ref(true)
const searchName = ref('')
const list = ref<FormTemplateVO[]>([])
/** 左侧分类：全部 / 场景库课题 / 通用课题 */
const activeCategory = ref<'ALL' | 'scene' | 'common'>('ALL')

/** 拉取已发布（上线）模板；currentVersion 非空为二次保险 */
const getList = async () => {
  loading.value = true
  try {
    const res = await getTemplatePage({ status: 'PUBLISHED', pageNo: 1, pageSize: 200 })
    list.value = (res?.records ?? []).filter((t) => !!t.currentVersion)
  } finally {
    loading.value = false
  }
}

/** 是否场景库课题（与表单数据页 / 列表页口径一致） */
const isScene = (t: FormTemplateVO) => t.subjectType === 'scene'

const categories = computed(() => [
  { value: 'ALL' as const, label: '全部', count: list.value.length },
  {
    value: 'scene' as const,
    label: '场景库课题',
    count: list.value.filter((t) => isScene(t)).length
  },
  {
    value: 'common' as const,
    label: '通用课题',
    count: list.value.filter((t) => !isScene(t)).length
  }
])

const filteredList = computed(() => {
  const keyword = searchName.value.trim().toLowerCase()
  return list.value.filter((t) => {
    if (activeCategory.value === 'scene' && !isScene(t)) return false
    if (activeCategory.value === 'common' && isScene(t)) return false
    if (!keyword) return true
    return (
      (t.templateName ?? '').toLowerCase().includes(keyword) ||
      (t.templateCode ?? '').toLowerCase().includes(keyword)
    )
  })
})

const groupedTemplates = computed(() => {
  const scene = filteredList.value.filter((t) => isScene(t))
  const common = filteredList.value.filter((t) => !isScene(t))
  const groups: { type: string; label: string; list: FormTemplateVO[] }[] = []
  if (scene.length) groups.push({ type: 'scene', label: '场景库课题', list: scene })
  if (common.length) groups.push({ type: 'common', label: '通用课题', list: common })
  return groups
})

/** 点击模板 = 表单数据页「新增」：进入新增数据路由页（场景库课题会先弹前置信息） */
const handleFill = (template: FormTemplateVO) => {
  router.push(`/form-data/${template.id}/create`)
}

onMounted(getList)
</script>

<style scoped>
.form-fill-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  background-color: #3e7bff;
  border-radius: 6px;
  flex-shrink: 0;
}

.form-fill-container {
  min-height: 700px;
}
</style>
