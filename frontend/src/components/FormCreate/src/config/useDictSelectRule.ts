import { generateUUID } from '@/utils'
import * as DictDataApi from '@/api/system/dict/dict.type'
import { getFormDictListAll } from '@/api/form/dict'
import { localeProps, makeRequiredRule } from '@/components/FormCreate/src/utils'
import { selectRule } from '@/components/FormCreate/src/config/selectRule'
import { dictCache } from '@/components/FormCreate/src/utils/dictCache'
import { cloneDeep } from 'lodash-es'
import { useRouter } from 'vue-router'

/** 字典选择器规则配置项 */
export interface DictSelectRuleOption {
  /** 是否支持「字典来源」切换（表单设计器入口为 true，BPM/infra 为 false，默认仅系统字典） */
  supportSceneDict?: boolean
}

/**
 * 字典选择器规则，如果规则使用到动态数据则需要单独配置不能使用 useSelectRule。
 *
 * 字典来源（仅 supportSceneDict = true 时展示「字典来源」选择）：
 * - 系统字典：getSimpleDictTypeList（dictType = 系统字典 type）
 * - 场景业务字典：getFormDictListAll（dictType = 场景业务字典 dictCode）
 */
export const useDictSelectRule = (option: DictSelectRuleOption = {}) => {
  const label = '字典选择器'
  const name = 'DictSelect'
  const rules = cloneDeep(selectRule)
  const supportSceneDict = option.supportSceneDict ?? false

  // 设计器页面每次进入（setup 阶段，早于画布渲染）清空字典共享缓存：
  // 画布随后重新拉取最新字典数据；同一次会话内的预览弹窗等直接命中缓存，零额外请求
  dictCache.clear()

  // 给「选择器类型」追加联动：仅多选框（checkbox）时展示「可被勾选的最大数量」（max 字段）
  // control 语义：method='hidden' 实际为「条件成立时显示」，故 checkbox 命中时展示 max
  const selectTypeRule = rules.find((r) => r.field === 'selectType')
  if (selectTypeRule) {
    selectTypeRule.control = [
      ...(selectTypeRule.control ?? []),
      // 多选框：显示「最少 / 最大勾选数量」
      { value: 'checkbox', condition: '==', method: 'hidden', rule: ['max', 'min'] },
      // 下拉框：显示「最少选择项数」（「最多」复用下拉多选的 multipleLimit）
      { value: 'select', condition: '==', method: 'hidden', rule: ['min'] }
    ]
  }

  const sysDictOptions = ref<{ label: string; value: string }[]>([]) // 系统字典类型下拉
  const sceneDictOptions = ref<{ label: string; value: string }[]>([]) // 场景业务字典下拉
  const router = useRouter()

  /**
   * 跳转「编辑字典」页面（当前页签直接跳转）：
   * - 场景业务字典 → `/form-designer/dict?dictCode=xxx`（字典列表按编码预筛，只显示当前所选字典）
   * - 系统字典 → `/system/dict?dictType=xxx`（字典管理列表按「字典编码」预筛，只显示当前所选字典）
   * 设计器路由 noCache，离开会丢失未保存草稿，故跳转前弹确认框提醒用户保存
   */
  const openDictEditor = (dictSource: string | undefined, dictType: string | undefined) => {
    if (!dictType) return
    const target =
      dictSource === 'scene'
        ? { path: '/form-designer/dict', query: { dictCode: dictType } }
        : { path: '/system/dict', query: { dictType } }
    ElMessageBox.confirm(
      '设计器中未保存的修改在离开后会丢失。若还需要保留当前设计内容，请先取消并保存草稿后再操作。',
      '前往字典维护页',
      { confirmButtonText: '继续前往', cancelButtonText: '留在设计器', type: 'warning' }
    )
      .then(() => {
        router.push(target)
      })
      .catch(() => {})
  }

  onMounted(async () => {
    // 系统字典（所有入口默认可用）
    const sysData = await DictDataApi.getSimpleDictTypeList().catch(() => [])
    sysDictOptions.value = (sysData ?? []).map((item) => ({ label: item.name, value: item.type }))
    // 写入共享缓存（含 remark 描述），供提示信息联动 / 预览等场景零请求复用
    dictCache.setDictTypes('system', sysData ?? [])
    // 场景业务字典（不分页，仅表单设计器入口加载）
    if (supportSceneDict) {
      const sceneData = await getFormDictListAll().catch(() => [])
      sceneDictOptions.value = (sceneData ?? []).map((item) => ({
        label: item.dictName ?? '',
        value: item.dictCode ?? ''
      }))
      // 写入共享缓存（含 description 描述）
      dictCache.setDictTypes('scene', sceneData ?? [])
    }
  })

  return {
    icon: 'icon-doc-text',
    label,
    name,
    rule() {
      return {
        type: name,
        field: generateUUID(),
        title: label,
        info: '',
        $required: false
      }
    },
    props(rule: any, { t, api: designerApi }) {
      // 首次渲染属性面板时，按当前组件的「字典来源」初始化「字典类型」下拉的选项：
      // 原实现固定用系统字典 options，首次选中「场景业务字典」组件时，已存的 dictCode
      // 匹配不到选项导致显示为空（切换来源 / 重新选中后才恢复）
      const currentSource: string = rule?.props?.dictSource ?? 'system'
      const dictTypeRule = {
        type: 'select',
        field: 'dictType',
        title: '字典类型',
        value: '',
        options: currentSource === 'scene' ? sceneDictOptions.value : sysDictOptions.value,
        // 可搜索：字典类型较多时支持输入关键字过滤
        props: { filterable: true },
        // 选择字典类型后，自动把「字段名称」（基础配置）同步为该字典名称；再次切换字典类型时同样联动。
        // 值为空（如切换来源清空）时保留原名称，不自动改动。
        // 注意：要用 props() 传入的设计器主画布 api（含 activeRule），
        // 而非 update 回调第三个参数（属性表单自身 api，无 activeRule）。
        update: (value: string) => {
          if (!value) return
          const hit = [...sysDictOptions.value, ...sceneDictOptions.value].find(
            (o) => o.value === value
          )
          const active = designerApi?.activeRule
          if (!hit || !active) return
          // 设计器处理属性变化时会先销毁再重建 activeRule 的 deep watch（handleChange），
          // 同步修改 title 会落在 watch 销毁窗口内被丢弃（画布变了但基础配置不刷新）；
          // 因此延迟到 nextTick（change 处理完成、watch 已重建）后再修改，确保触发同步
          nextTick(() => {
            if (designerApi?.activeRule === active) {
              active.title = hit.label
            }
          })
        }
      }
      const propRules: any[] = [makeRequiredRule()]
      if (supportSceneDict) {
        propRules.push(
          {
            type: 'select',
            field: 'dictSource',
            title: '字典来源',
            value: 'system',
            options: [
              { label: '系统字典', value: 'system' },
              { label: '场景业务字典', value: 'scene' }
            ],
            // 切换来源时，更新「字典类型」下拉的选项并清空已选值。
            // 注意：form-create 初始化属性表单时会以 origin='init' 触发一次 update，
            // 此时组件已保存的 dictType 会被误清空（首次选中组件字典类型显示为空的根因之一），
            // 故 init 触发时直接跳过，初始化的 options 由 dictTypeRule 按当前来源给定
            update: (value: string, _$rule: any, api: any, ctx?: { origin?: string }) => {
              if (ctx?.origin === 'init') return
              const opts = value === 'scene' ? sceneDictOptions.value : sysDictOptions.value
              api.updateRule('dictType', { options: opts })
              api.setValue('dictType', '')
            }
          },
          dictTypeRule
        )
      } else {
        propRules.push(dictTypeRule)
      }
      // 「编辑字典」：紧跟在「字典类型」之后，按当前所选字典跳转维护页（设计器内快捷维护字典项）
      // field 用 __ 前缀：localeProps 不覆盖 title、handleChange 不把按钮值写回 activeRule，仅用于渲染
      propRules.push({
        type: 'ElButton',
        field: '__editDictBtn',
        props: { type: 'primary', link: true, size: 'small' },
        children: ['编辑字典'],
        on: {
          click: () => {
            const active = designerApi?.activeRule
            if (!active) return
            // 字典来源 / 字典类型存在 rule.props 下
            const dictProps = (active.props ?? {}) as Record<string, any>
            openDictEditor(dictProps.dictSource, dictProps.dictType)
          }
        }
      })
      propRules.push(
        {
          type: 'select',
          field: 'valueType',
          title: '字典值类型',
          value: 'str',
          options: [
            { label: '数字', value: 'int' },
            { label: '字符串', value: 'str' },
            { label: '布尔值', value: 'bool' }
          ]
        },
        // 「可被勾选的最大数量」：仅多选框（checkbox）时展示（见顶部 selectType 追加的 control 联动），
        // 经 DictSelect 的 v-bind="attrs" 透传给 el-checkbox-group 的 max，原生限制勾选数量。
        // value 显式为 undefined（不能用 null）：
        // - Element Plus 判断 isLimitDisabled 只排除 undefined，null 会被当作 0 导致 checkbox 全部禁用；
        // - Vue 透传时忽略 undefined 属性，不会把 max 传给 el-checkbox-group；
        // - 兜底逻辑为未设置过的组件写入 undefined 键，切换组件时 formData 显式携带键以清除残留
        // 「最少选择项数」：仅多选框 / 下拉多选时展示（见 selectTypeRule 的 control 联动）。
        // 仅用于前端计数提示（【请选择min-max项,已选择N项】），element 多选原生无 min 校验
        {
          type: 'inputNumber',
          field: 'min',
          title: '最少选择项数',
          value: undefined,
          props: { min: 1 }
        },
        {
          type: 'inputNumber',
          field: 'max',
          title: '可被勾选的最大数量',
          value: undefined,
          props: { min: 1 }
        },
        ...rules
      )
      // 兜底：组件「从未设置过」的属性字段（rule.props 中无对应键）按规则定义的默认值补齐。
      // 否则属性表单按 rule.props 生成 formData 时缺键，切换选中组件后会残留上一个组件的值
      //（典型现象：先选「多选框」组件，再选「下拉框」组件，「选择器类型」仍显示多选框）
      // 写入的默认值与 DictSelect 组件渲染默认一致，不改变组件行为；
      // 规则项需显式声明 value（含 value: undefined，如 max）才参与兜底
      propRules.forEach((fieldRule: any) => {
        const key = fieldRule?.field
        if (
          !key ||
          key.indexOf('__') === 0 ||
          key === 'formCreate$required' ||
          !('value' in fieldRule) ||
          !rule?.props ||
          rule.props[key] !== undefined
        ) {
          return
        }
        rule.props[key] = cloneDeep(fieldRule.value)
      })
      return localeProps(t, name + '.props', propRules)
    }
  }
}
