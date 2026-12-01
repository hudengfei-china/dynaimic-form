/**
 * 针对 https://github.com/xaboy/form-create-designer 封装的工具类
 */
import { isRef } from 'vue'
import formCreate from '@form-create/element-ui'
import { enhanceQuestionnaireRules } from '@/components/FormCreate/src/utils/questionnaire'

/** 编码表单 Conf */
export const encodeConf = (designerRef: object) => {
  // @ts-ignore
  // 关联案例：https://gitee.com/yudaocode/yudao-ui-admin-vue3/pulls/834/
  return formCreate.toJson(designerRef.value.getOption())
}

/** 解码表单 Conf */
export const decodeConf = (conf: string) => {
  return formCreate.parseJson(conf)
}

/** 编码表单 Fields */
export const encodeFields = (designerRef: object) => {
  // @ts-ignore
  const rule = designerRef.value.getRule()
  const fields: string[] = []
  rule.forEach((item: any) => {
    fields.push(formCreate.toJson(item))
  })
  return fields
}

/** 解码表单 Fields */
export const decodeFields = (fields: string[]) => {
  const rule: object[] = []
  fields.forEach((item) => {
    rule.push(formCreate.parseJson(item))
  })
  return rule
}

/** 设置表单的 Conf 和 Fields，适用 FcDesigner 场景 */
export const setConfAndFields = (designerRef: object, conf: string, fields: string[]) => {
  // @ts-ignore
  designerRef.value.setOption(decodeConf(conf))
  // @ts-ignore
  designerRef.value.setRule(decodeFields(fields))
}

/** 序号样式类：渲染表单按上下顺序显示字段序号（样式见 src/styles/FormCreate/index.scss） */
const INDEXED_FORM_CLASS = 'fc-indexed-form'

/**
 * 给 option.form 注入序号样式类 + 问卷星布局：
 * - labelPosition = 'top'：标题（序号 + 题干）独占一行，控件/选项另起一行并顶格左对齐，
 *   避免「标题在左、选项在右」同行展示（labelWidth 缩进也随之失效）。
 */
const withFormIndexClass = (option: any) => {
  const formConf = option.form || (option.form = {})
  const cls = Array.isArray(formConf.class) ? [...formConf.class] : [formConf.class]
  if (!cls.includes(INDEXED_FORM_CLASS)) {
    cls.push(INDEXED_FORM_CLASS)
  }
  formConf.class = cls.filter(Boolean)
  formConf.labelPosition = 'top'
}

/** 设置表单的 Conf 和 Fields，适用 form-create 场景 */
export const setConfAndFields2 = async (
  detailPreview: object,
  conf: string,
  fields: string[],
  value?: object,
  options?: { withIndex?: boolean; enhance?: boolean }
) => {
  if (isRef(detailPreview)) {
    // @ts-ignore
    detailPreview = detailPreview.value
  }

  // @ts-ignore
  detailPreview.option = decodeConf(conf)
  // @ts-ignore
  let rule = decodeFields(fields)

  // 需求：渲染表单按上下顺序显示字段序号（预览 / 表单数据新增、编辑、详情等）
  if (options?.withIndex) {
    // @ts-ignore
    withFormIndexClass(detailPreview.option)
    // 需求：提示信息行 / 字典选择器提示联动（多选【多选】标记由 CSS 实现）；
    // 字典描述优先读共享缓存（dictCache），零额外请求
    if (options?.enhance) {
      rule = await enhanceQuestionnaireRules(rule)
    }
  }

  // @ts-ignore
  detailPreview.rule = rule

  if (value) {
    // @ts-ignore
    detailPreview.value = value
  }
}
