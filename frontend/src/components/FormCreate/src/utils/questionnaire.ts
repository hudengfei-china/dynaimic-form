/**
 * 问卷星渲染增强（作用于渲染表单：预览 / 表单数据新增、编辑、详情、版本详情等）：
 *
 * 1. 提示信息行：字段配置了提示信息（rule.info）时，在「标题与选项之间」插入一行
 *    浅灰色提示文字（保留原悬浮提示 icon 不动）；
 * 2. 字典选择器提示联动：字典选择器（DictSelect）的提示信息默认为所选字典类型的
 *    描述（系统字典 = remark、场景业务字典 = description），用户自定义 info 优先；
 *    字典描述为空则不显示提示行。
 *
 * 字典描述优先读共享缓存（dictCache：设计器页面进入时已随画布拉取并填充，
 * 预览等后续渲染零额外请求），未命中才兜底请求。不修改 node_modules。
 *
 * 多选「【多选】」标记由 CSS 实现（见 index.scss 的 :has(.el-checkbox-group)），此处不处理。
 */

import { getSimpleDictTypeList } from '@/api/system/dict/dict.type'
import { getFormDictByCode } from '@/api/form/dict'
import { dictCache } from './dictCache'

/** 读取字段的提示信息（兼容字符串 / 对象两种形态） */
const getRuleInfo = (rule: any): string => {
  const info = rule?.info
  if (!info) return ''
  if (typeof info === 'string') return info
  return info.info || ''
}

/** 取字典类型描述：优先共享缓存（零请求），未命中才兜底请求 */
const getDictDescription = async (
  source: string | undefined,
  type: string | undefined
): Promise<string> => {
  if (!type) return ''
  // 共享缓存命中（含「命中但描述为空」）直接返回，避免额外请求
  const cached = dictCache.getDictDescription(source, type)
  if (cached !== undefined) return cached
  let desc = ''
  try {
    if (source === 'scene') {
      const d = await getFormDictByCode(type)
      desc = d?.description || ''
    } else {
      const list = (await getSimpleDictTypeList()) || []
      // 顺便填充共享缓存，后续字典/预览不再重复请求
      dictCache.setDictTypes('system', list)
      desc = list.find((t) => t.type === type)?.remark ?? ''
    }
  } catch {
    desc = ''
  }
  dictCache.setDescription(source, type, desc)
  return desc
}

/** 提示行规则：浅灰色文字（type: div + native，不参与表单数据收集） */
const makeTipRule = (text: string) => {
  return {
    type: 'div',
    native: true,
    style: {
      color: '#909399',
      fontSize: '12px',
      lineHeight: '1.6',
      marginTop: '2px',
      marginBottom: '8px',
      wordBreak: 'break-all',
      whiteSpace: 'pre-line',
      width: '100%'
    },
    children: [text]
  }
}

/** 解析字段的最终提示信息（字典选择器默认联动字典描述） */
const resolveTip = async (rule: any): Promise<string> => {
  const info = getRuleInfo(rule)
  if (info) return info
  if (rule.type === 'DictSelect') {
    return getDictDescription(rule.props?.dictSource, rule.props?.dictType)
  }
  return ''
}

/**
 * 遍历规则树，为有提示信息的字段通过 rule.prefix 在组件前插入提示行（幂等）。
 * 注意：不能用 rule.children 插提示（children 是组件默认插槽，会渲染成下拉选项等）。
 * 返回原 rules 数组（原地增强）。
 */
export async function enhanceQuestionnaireRules(rules: any[]): Promise<any[]> {
  const walk = async (list: any[]) => {
    for (const rule of list) {
      if (!rule || typeof rule !== 'object') continue
      // 先递归子节点（容器 children / 子表单字段），再处理自身
      if (Array.isArray(rule.children)) {
        await walk(rule.children)
      }
      // 只处理可录入字段（有 field）
      if (!rule.field) continue
      const tip = await resolveTip(rule)
      if (!tip) continue
      // 幂等：避免重复插入；已有 prefix 时跳过，避免覆盖业务前缀
      if (rule.__fcTip || rule.prefix) continue
      rule.__fcTip = true
      rule.prefix = makeTipRule(tip)
    }
  }
  await walk(rules)
  return rules
}
