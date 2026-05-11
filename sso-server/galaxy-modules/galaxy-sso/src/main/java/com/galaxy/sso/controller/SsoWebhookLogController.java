package com.galaxy.sso.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.galaxy.common.core.domain.R;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.common.web.core.BaseController;
import com.galaxy.sso.domain.bo.SsoWebhookLogBo;
import com.galaxy.sso.domain.vo.SsoWebhookLogVo;
import com.galaxy.sso.service.ISsoWebhookLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * Webhook推送日志控制器
 *
 * @author galaxy
 */
@Tag(name = "Webhook推送日志", description = "Webhook推送日志查询接口")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/sso/webhookLog")
public class SsoWebhookLogController extends BaseController {

    private final ISsoWebhookLogService webhookLogService;

    /**
     * 查询推送日志列表
     */
    @Operation(summary = "查询推送日志列表")
    @SaCheckPermission("sso:webhookLog:list")
    @GetMapping("/list")
    public TableDataInfo<SsoWebhookLogVo> list(SsoWebhookLogBo bo, PageQuery pageQuery) {
        return webhookLogService.queryList(bo, pageQuery);
    }

    /**
     * 查询推送日志详情
     *
     * @param id 日志ID
     */
    @Operation(summary = "查询推送日志详情")
    @SaCheckPermission("sso:webhookLog:query")
    @GetMapping("/{id}")
    public R<SsoWebhookLogVo> getInfo(@Parameter(description = "日志ID") @PathVariable Long id) {
        return R.ok(webhookLogService.queryById(id));
    }

    /**
     * 删除推送日志
     *
     * @param ids 日志ID数组
     */
    @Operation(summary = "删除推送日志")
    @SaCheckPermission("sso:webhookLog:remove")
    @DeleteMapping("/{ids}")
    public R<Void> remove(@Parameter(description = "日志ID数组") @PathVariable Long[] ids) {
        return toAjax(webhookLogService.deleteByIds(ids));
    }

    /**
     * 清空推送日志
     */
    @Operation(summary = "清空推送日志")
    @SaCheckPermission("sso:webhookLog:clear")
    @DeleteMapping("/clear")
    public R<Void> clear() {
        return toAjax(webhookLogService.clearAll());
    }

}