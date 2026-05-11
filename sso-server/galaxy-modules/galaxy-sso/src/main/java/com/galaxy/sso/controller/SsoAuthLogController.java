package com.galaxy.sso.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.galaxy.common.core.domain.R;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.common.web.core.BaseController;
import com.galaxy.sso.domain.SsoAuthLog;
import com.galaxy.sso.domain.bo.SsoAuthLogBo;
import com.galaxy.sso.domain.vo.SsoAuthLogVo;
import com.galaxy.sso.mapper.SsoAuthLogMapper;
import com.galaxy.sso.service.ISsoAuthLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * SSO认证日志控制器
 *
 * @author galaxy
 */
@Tag(name = "SSO认证日志", description = "SSO认证日志查询与统计接口")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/sso/authLog")
public class SsoAuthLogController extends BaseController {

    private final ISsoAuthLogService ssoAuthLogService;
    private final SsoAuthLogMapper authLogMapper;

    /**
     * 查询认证日志列表
     */
    @Operation(summary = "查询认证日志列表")
    @SaCheckPermission("sso:authLog:list")
    @GetMapping("/list")
    public TableDataInfo<SsoAuthLogVo> list(SsoAuthLogBo authLogBo, PageQuery pageQuery) {
        return ssoAuthLogService.queryPageList(authLogBo, pageQuery);
    }

    /**
     * 查询认证日志详情
     *
     * @param id 日志ID
     */
    @Operation(summary = "查询认证日志详情")
    @SaCheckPermission("sso:authLog:query")
    @GetMapping("/{id}")
    public R<SsoAuthLogVo> getInfo(@Parameter(description = "日志ID") @PathVariable Long id) {
        return R.ok(authLogMapper.selectVoById(id));
    }

    /**
     * 统计认证日志
     */
    @Operation(summary = "统计认证日志")
    @SaCheckPermission("sso:authLog:statistics")
    @GetMapping("/statistics")
    public R<Map<String, Object>> statistics(SsoAuthLogBo authLogBo) {
        return R.ok(ssoAuthLogService.statistics(authLogBo));
    }

    /**
     * 查询当前用户的认证日志（用户中心）
     * 无需管理员权限，用户只能查看自己的登录历史
     */
    @Operation(summary = "查询我的登录历史")
    @GetMapping("/my")
    public TableDataInfo<SsoAuthLogVo> myHistory(PageQuery pageQuery) {
        Long userId = LoginHelper.getUserId();
        LambdaQueryWrapper<SsoAuthLog> lqw = new LambdaQueryWrapper<>();
        lqw.eq(SsoAuthLog::getUserId, userId)
           .orderByDesc(SsoAuthLog::getAuthTime);
        IPage<SsoAuthLogVo> page = authLogMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

}