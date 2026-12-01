package cn.iocoder.yudao.module.form.service.data;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataCompareVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataDetailVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataDiffVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataPageReqVO;
import cn.iocoder.yudao.module.form.controller.admin.data.vo.FormDataPageVO;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataDO;
import cn.iocoder.yudao.module.form.dal.dataobject.data.FormDataVersionDO;

import java.util.List;
import java.util.Map;

/**
 * 表单数据 Service
 */
public interface FormDataService {

    /**
     * 数据分页：返回动态列（columns / metaFields）+ 动态行（data / labels）。
     */
    FormDataPageVO pageData(String templateCodeOrId, FormDataPageReqVO reqVO);

    /**
     * 数据详情：列 = 全部数据字段（含未进列表的），data / labels 取当前生效版本快照。
     */
    FormDataDetailVO getData(String templateCodeOrId, Long dataId);

    /**
     * 取数据行实体（不做 VO 组装，供内部/回调链路使用）。
     */
    FormDataDO getDataEntity(String templateCodeOrId, Long dataId);

    FormDataDO addData(String templateCodeOrId, Map<String, Object> data);

    FormDataDO updateData(String templateCodeOrId, Long dataId, Map<String, Object> data);

    FormDataDO changeData(String templateCodeOrId, Long dataId, Map<String, Object> data);

    FormDataDO submitData(String templateCodeOrId, Long dataId);

    boolean deleteData(String templateCodeOrId, Long dataId);

    boolean deleteDataBatch(String templateCodeOrId, List<Long> dataIds);

    List<FormDataVersionDO> listDataVersions(Long dataId);

    /**
     * 行级版本对比：同一条数据行的 2-8 个历史版本横向对比（含字典文案快照）。
     */
    FormDataDiffVO diffDataVersions(Long dataId, List<Long> versionIds);

    /**
     * 数据行对比：2-8 条数据行按字段矩阵横向对比（多数表决标红）。
     */
    FormDataCompareVO compareDataRows(String templateCodeOrId, List<Long> dataIds);

    /**
     * 接收 BPM 审批结果回调
     */
    void onProcessResult(String processInstanceId, String businessKey, Integer status,
                         String reason, String approverId);
}
