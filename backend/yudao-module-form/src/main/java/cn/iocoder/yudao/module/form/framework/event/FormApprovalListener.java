package cn.iocoder.yudao.module.form.framework.event;

import cn.iocoder.yudao.module.bpm.api.event.BpmProcessInstanceStatusEvent;
import cn.iocoder.yudao.module.form.enums.FormConstants;
import cn.iocoder.yudao.module.form.service.data.FormDataService;
import cn.iocoder.yudao.module.form.service.version.FormTemplateVersionService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/**
 * 动态表单审批结果监听器。
 *
 * 同时处理两类业务：
 * 1. form-data:xxx 数据行提交/变更审批；
 * 2. form-version:xxx 模板版本发布审批。
 */
@Component
@Slf4j
public class FormApprovalListener implements ApplicationListener<BpmProcessInstanceStatusEvent> {

    @Resource
    private FormDataService formDataService;
    @Resource
    private FormTemplateVersionService formTemplateVersionService;

    @Override
    public void onApplicationEvent(BpmProcessInstanceStatusEvent event) {
        String businessKey = event.getBusinessKey();
        if (businessKey == null) {
            return;
        }
        if (businessKey.startsWith(FormConstants.BUSINESS_KEY_PREFIX_DATA)) {
            formDataService.onProcessResult(event.getId(), businessKey, event.getStatus(),
                    event.getReason(), null);
        } else if (businessKey.startsWith(FormConstants.BUSINESS_KEY_PREFIX_VERSION)) {
            formTemplateVersionService.onProcessResult(event.getId(), businessKey, event.getStatus(),
                    event.getReason(), null);
        }
    }
}
