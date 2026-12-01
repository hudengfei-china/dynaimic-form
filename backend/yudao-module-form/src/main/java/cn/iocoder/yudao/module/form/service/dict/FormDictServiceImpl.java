package cn.iocoder.yudao.module.form.service.dict;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictItemPageReqVO;
import cn.iocoder.yudao.module.form.controller.admin.dict.vo.FormDictPageReqVO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictDataDO;
import cn.iocoder.yudao.module.form.dal.dataobject.dict.FormDictTypeDO;
import cn.iocoder.yudao.module.form.dal.dataobject.template.FormTemplateDO;
import cn.iocoder.yudao.module.form.dal.dataobject.version.FormTemplateVersionDO;
import cn.iocoder.yudao.module.form.dal.mysql.dict.FormDictDataMapper;
import cn.iocoder.yudao.module.form.dal.mysql.dict.FormDictTypeMapper;
import cn.iocoder.yudao.module.form.dal.mysql.template.FormTemplateMapper;
import cn.iocoder.yudao.module.form.dal.mysql.version.FormTemplateVersionMapper;
import cn.iocoder.yudao.module.form.enums.ErrorCodeConstants;
import cn.iocoder.yudao.module.form.enums.FormConstants;
import cn.iocoder.yudao.module.form.framework.schema.FormSchemaConverter;
import cn.iocoder.yudao.module.form.framework.schema.SchemaField;
import cn.iocoder.yudao.module.form.framework.util.PinyinCodeUtil;
import cn.iocoder.yudao.module.system.api.dict.DictDataApi;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 表单字典 Service 实现。
 *
 * 字典落库仍使用 system_dict_type / system_dict_data，保证与系统管理侧同一份数据；
 * 表单侧只叠加来源标记、唯一性校验与引用检查。
 */
@Service
@Slf4j
public class FormDictServiceImpl implements FormDictService {

    /** 字典编码合法格式：字母开头，后接字母 / 数字 / 下划线 */
    private static final String DICT_CODE_PATTERN = "^[A-Za-z][A-Za-z0-9_]*$";
    /** 自动生成编码的最大长度（对应 system_dict_type.type 列宽） */
    private static final int DICT_CODE_MAX_LEN = 64;

    @Resource
    private FormDictTypeMapper formDictTypeMapper;
    @Resource
    private FormDictDataMapper formDictDataMapper;
    @Resource
    private FormTemplateMapper formTemplateMapper;
    @Resource
    private FormTemplateVersionMapper formTemplateVersionMapper;
    @Resource
    private FormSchemaConverter formSchemaConverter;
    @Resource
    private DictDataApi dictDataApi;

    @Override
    public PageResult<FormDictTypeDO> pageDicts(FormDictPageReqVO reqVO) {
        return formDictTypeMapper.selectPage(reqVO);
    }

    @Override
    public List<FormDictTypeDO> listDesignerDicts() {
        return formDictTypeMapper.selectDesignerDicts();
    }

    @Override
    public FormDictTypeDO getDict(Long id) {
        FormDictTypeDO dict = formDictTypeMapper.selectById(id);
        if (dict == null) {
            throw exception(ErrorCodeConstants.FORM_DICT_NOT_EXISTS);
        }
        return dict;
    }

    @Override
    public FormDictTypeDO getDictByCode(String dictCode) {
        return formDictTypeMapper.selectByType(dictCode);
    }

    @Override
    public boolean checkDictCodeUnique(String dictCode, Long excludeId) {
        if (StrUtil.isBlank(dictCode)) {
            return true;
        }
        FormDictTypeDO dict = formDictTypeMapper.selectByType(dictCode);
        return dict == null || (excludeId != null && Objects.equals(dict.getId(), excludeId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormDictTypeDO addDict(FormDictTypeDO dict) {
        // 编码留空 → 按名称拼音首字母自动生成（用户性别 → yhxb），与 dtps 一致
        String code = StrUtil.trimToNull(dict.getType());
        if (code == null) {
            code = generateCode(dict.getName());
        }
        validateCodeFormat(code);
        if (!checkDictCodeUnique(code, null)) {
            throw exception(ErrorCodeConstants.FORM_DICT_CODE_DUPLICATE);
        }
        dict.setType(code);
        if (dict.getStatus() == null) {
            dict.setStatus(0);
        }
        // 数据隔离：场景业务字典建的字典打 FORM_DESIGNER 来源，系统字典管理查不到
        dict.setSource(FormConstants.DICT_SOURCE_FORM_DESIGNER);
        dict.setRemark(markDesignerRemark(dict.getRemark()));
        formDictTypeMapper.insert(dict);
        return dict;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateDict(FormDictTypeDO dict) {
        FormDictTypeDO exists = getDict(dict.getId());
        // 编码创建后不允许修改：设计器、数据行、历史版本都按编码引用它
        if (StrUtil.isNotBlank(dict.getType()) && !Objects.equals(exists.getType(), dict.getType())) {
            List<Map<String, Object>> usage = findDictUsage(exists.getType());
            if (!usage.isEmpty()) {
                throw exception(ErrorCodeConstants.FORM_DICT_IN_USE, exists.getType());
            }
        }
        dict.setType(exists.getType());
        // 来源保持 FORM_DESIGNER 不变（编辑不改变字典归属；老数据 source 为 null 时回填）
        dict.setSource(StrUtil.blankToDefault(exists.getSource(), FormConstants.DICT_SOURCE_FORM_DESIGNER));
        dict.setRemark(markDesignerRemark(dict.getRemark()));
        return formDictTypeMapper.updateById(dict) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDict(Long id) {
        FormDictTypeDO dict = getDict(id);
        // 被模板草稿 / 任一版本引用时禁止删除，避免设计器打开后选项凭空消失
        List<Map<String, Object>> usage = findDictUsage(dict.getType());
        if (!usage.isEmpty()) {
            throw exception(ErrorCodeConstants.FORM_DICT_IN_USE, dict.getType());
        }
        formDictDataMapper.delete(FormDictDataDO::getDictType, dict.getType());
        return formDictTypeMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDictBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }
        boolean result = false;
        for (Long id : ids) {
            result = deleteDict(id) || result;
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> findDictUsage(String dictCode) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (StrUtil.isBlank(dictCode)) {
            return result;
        }
        String code = StrUtil.trim(dictCode);

        // ① 模板草稿
        for (FormTemplateDO template : safeList(formTemplateMapper.selectByDesignerText(code))) {
            List<String> keys = collectFieldKeys(template.getConf(), template.getFields(),
                    f -> StrUtil.equals(f.getDictCode(), code), null);
            if (!keys.isEmpty()) {
                result.add(usageRow(template.getId(), template.getCode(), template.getName(), "草稿", keys));
            }
        }
        // ② 各版本快照
        for (FormTemplateVersionDO version : safeList(formTemplateVersionMapper.selectByDesignerText(code))) {
            List<String> keys = collectFieldKeys(version.getConf(), version.getFields(),
                    f -> StrUtil.equals(f.getDictCode(), code), null);
            if (keys.isEmpty()) {
                continue;
            }
            result.add(usageRow(version.getTemplateId(), version.getTemplateCode(),
                    resolveTemplateName(version.getTemplateId(), version.getTemplateCode()),
                    "版本 " + StrUtil.blankToDefault(version.getVersion(), String.valueOf(version.getId())), keys));
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> findItemValueUsage(Long dictId, String itemValue) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (dictId == null || StrUtil.isBlank(itemValue)) {
            return result;
        }
        FormDictTypeDO dict = formDictTypeMapper.selectById(dictId);
        if (dict == null) {
            return result;
        }
        String code = dict.getType();
        String value = StrUtil.trim(itemValue);

        for (FormTemplateDO template : safeList(formTemplateMapper.selectByDesignerText(value))) {
            List<String> keys = collectFieldKeys(template.getConf(), template.getFields(),
                    f -> StrUtil.equals(f.getDictCode(), code), value);
            if (!keys.isEmpty()) {
                result.add(usageRow(template.getId(), template.getCode(), template.getName(), "草稿", keys));
            }
        }
        for (FormTemplateVersionDO version : safeList(formTemplateVersionMapper.selectByDesignerText(value))) {
            List<String> keys = collectFieldKeys(version.getConf(), version.getFields(),
                    f -> StrUtil.equals(f.getDictCode(), code), value);
            if (keys.isEmpty()) {
                continue;
            }
            result.add(usageRow(version.getTemplateId(), version.getTemplateCode(),
                    resolveTemplateName(version.getTemplateId(), version.getTemplateCode()),
                    "版本 " + StrUtil.blankToDefault(version.getVersion(), String.valueOf(version.getId())), keys));
        }
        return result;
    }

    @Override
    public PageResult<FormDictDataDO> pageItems(FormDictItemPageReqVO reqVO) {
        return formDictDataMapper.selectPage(reqVO);
    }

    @Override
    public List<FormDictDataDO> listItems(String dictType) {
        return formDictDataMapper.selectByDictType(dictType);
    }

    @Override
    public List<FormDictDataDO> listEnabledItemsByCode(String dictCode) {
        List<FormDictDataDO> result = new ArrayList<>();
        if (StrUtil.isBlank(dictCode)) {
            return result;
        }
        int sort = 0;
        for (var dto : dictDataApi.getDictDataList(dictCode)) {
            FormDictDataDO item = new FormDictDataDO();
            item.setLabel(dto.getLabel());
            item.setValue(dto.getValue());
            item.setDictType(dto.getDictType());
            item.setStatus(dto.getStatus());
            item.setSort(sort++);
            result.add(item);
        }
        return result;
    }

    @Override
    public boolean checkItemValueUnique(String dictType, String value, Long excludeId) {
        if (StrUtil.isBlank(value)) {
            return true;
        }
        FormDictDataDO item = formDictDataMapper.selectByDictTypeAndValue(dictType, value);
        return item == null || (excludeId != null && Objects.equals(item.getId(), excludeId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FormDictDataDO addItem(FormDictDataDO item) {
        // 对齐 dtps：dictType 一律以 dictId 查库推导，忽略请求体传值（前端只传 dictId，不传 dictType）
        FormDictTypeDO dict = getDict(item.getDictId());
        String dictType = dict.getType();
        item.setDictType(dictType);
        if (!checkItemValueUnique(dictType, item.getValue(), null)) {
            throw exception(ErrorCodeConstants.FORM_DICT_ITEM_VALUE_DUPLICATE);
        }
        if (StrUtil.isBlank(item.getValue())) {
            item.setValue(String.valueOf(nextItemValue(dictType)));
        }
        if (item.getSort() == null) {
            item.setSort(0);
        }
        if (item.getStatus() == null) {
            item.setStatus(0);
        }
        formDictDataMapper.insert(item);
        return item;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateItem(FormDictDataDO item) {
        FormDictDataDO exists = formDictDataMapper.selectById(item.getId());
        if (exists == null) {
            throw exception(ErrorCodeConstants.FORM_DICT_ITEM_NOT_EXISTS);
        }
        // 数据值不允许修改，只能新增或禁用
        item.setValue(exists.getValue());
        item.setDictType(exists.getDictType());
        return formDictDataMapper.updateById(item) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteItem(Long id) {
        FormDictDataDO item = formDictDataMapper.selectById(id);
        if (item == null) {
            throw exception(ErrorCodeConstants.FORM_DICT_ITEM_NOT_EXISTS);
        }
        // 被设计器按「字典 + 数据值」引用时禁止删除
        FormDictTypeDO dict = formDictTypeMapper.selectByType(item.getDictType());
        if (dict != null && !findItemValueUsage(dict.getId(), item.getValue()).isEmpty()) {
            throw exception(ErrorCodeConstants.FORM_DICT_ITEM_IN_USE, item.getLabel());
        }
        return formDictDataMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteItemBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }
        boolean result = false;
        for (Long id : ids) {
            result = deleteItem(id) || result;
        }
        return result;
    }

    // ==================================================================
    //  内部方法
    // ==================================================================

    /**
     * 按名称生成字典编码：拼音首字母 → 小写；结果为空回退 {@code dict_<uuid>}；
     * 重名时追加 {@code _2 / _3}，保证唯一。
     */
    private String generateCode(String name) {
        String base = PinyinCodeUtil.firstLetters(name);
        if (StrUtil.isBlank(base)) {
            base = "dict_" + IdUtil.fastSimpleUUID().substring(0, 8);
        }
        if (base.length() > DICT_CODE_MAX_LEN - 4) {
            base = base.substring(0, DICT_CODE_MAX_LEN - 4);
        }
        String code = base;
        int suffix = 1;
        while (formDictTypeMapper.selectByType(code) != null) {
            code = base + "_" + (++suffix);
        }
        return code;
    }

    private void validateCodeFormat(String code) {
        if (StrUtil.isBlank(code) || !code.matches(DICT_CODE_PATTERN)) {
            throw exception(ErrorCodeConstants.FORM_DICT_CODE_INVALID);
        }
    }

    /**
     * 从设计器快照里挑出「引用指定字典」的字段 key。
     *
     * @param itemValue 非空时再叠加一层过滤：字段选项 / 默认值里必须出现过该数据值
     */
    private List<String> collectFieldKeys(String conf, List<String> fields,
                                          java.util.function.Predicate<SchemaField> dictMatcher,
                                          String itemValue) {
        List<String> keys = new ArrayList<>();
        try {
            for (SchemaField f : formSchemaConverter.toFields(conf, fields)) {
                if (f == null || StrUtil.isBlank(f.getKey()) || !dictMatcher.test(f)) {
                    continue;
                }
                if (StrUtil.isNotBlank(itemValue) && !matchesItemValue(f, itemValue)) {
                    continue;
                }
                keys.add(f.getKey());
            }
        } catch (Exception e) {
            log.warn("[collectFieldKeys] 设计器配置解析失败，已跳过引用统计", e);
        }
        return keys;
    }

    /** 字段是否引用了某个具体数据值（内联选项 / 默认值） */
    private static boolean matchesItemValue(SchemaField f, String itemValue) {
        if (f.getOptions() != null) {
            for (SchemaField.Option opt : f.getOptions()) {
                if (opt != null && StrUtil.equals(StrUtil.trim(opt.getValue()), itemValue)) {
                    return true;
                }
            }
        }
        return f.getDefaultValue() != null && StrUtil.equals(String.valueOf(f.getDefaultValue()), itemValue);
    }

    private Map<String, Object> usageRow(Long templateId, String templateCode, String templateName,
                                         String location, List<String> keys) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("templateId", templateId);
        row.put("templateCode", templateCode);
        row.put("templateName", StrUtil.blankToDefault(templateName, templateCode));
        row.put("location", location);
        row.put("fieldKeys", keys);
        return row;
    }

    private String resolveTemplateName(Long templateId, String templateCode) {
        if (templateId == null) {
            return templateCode;
        }
        FormTemplateDO template = formTemplateMapper.selectById(templateId);
        return template != null ? template.getName() : templateCode;
    }

    private static <T> List<T> safeList(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }

    private static String markDesignerRemark(String remark) {
        String value = StrUtil.blankToDefault(remark, "");
        return value.startsWith(FormConstants.FORM_DICT_REMARK_PREFIX)
                ? value : FormConstants.FORM_DICT_REMARK_PREFIX + value;
    }

    private int nextItemValue(String dictType) {
        List<FormDictDataDO> items = formDictDataMapper.selectByDictType(dictType);
        int max = 0;
        for (FormDictDataDO item : items) {
            if (StrUtil.isNumeric(item.getValue())) {
                max = Math.max(max, Integer.parseInt(item.getValue()));
            }
        }
        return max + 1;
    }
}
