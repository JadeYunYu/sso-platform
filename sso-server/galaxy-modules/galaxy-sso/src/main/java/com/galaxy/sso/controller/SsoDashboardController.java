package com.galaxy.sso.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.galaxy.common.core.domain.R;
import com.galaxy.common.web.core.BaseController;
import com.galaxy.sso.domain.vo.AppRankVo;
import com.galaxy.sso.domain.vo.DashboardStatsVo;
import com.galaxy.sso.domain.vo.LoginTrendVo;
import com.galaxy.sso.domain.vo.SsoAuthLogVo;
import com.galaxy.sso.service.IDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Dashboard统计控制器
 *
 * @author galaxy
 */
@Tag(name = "Dashboard统计", description = "管理后台首页统计接口")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/sso/dashboard")
public class SsoDashboardController extends BaseController {

    private final IDashboardService dashboardService;

    /**
     * 获取Dashboard统计数据
     */
    @Operation(summary = "获取Dashboard统计数据")
    @SaCheckPermission("sso:dashboard:view")
    @GetMapping("/stats")
    public R<DashboardStatsVo> getStats() {
        return R.ok(dashboardService.getDashboardStats());
    }

    /**
     * 获取登录趋势
     * @param days 天数（默认7天）
     */
    @Operation(summary = "获取登录趋势")
    @SaCheckPermission("sso:dashboard:view")
    @GetMapping("/loginTrend")
    public R<List<LoginTrendVo>> getLoginTrend(
        @Parameter(description = "天数") @RequestParam(defaultValue = "7") Integer days) {
        return R.ok(dashboardService.getLoginTrend(days));
    }

    /**
     * 获取应用登录排行
     * @param period 时间范围：today/week/month
     * @param limit 返回数量（默认5）
     */
    @Operation(summary = "获取应用登录排行")
    @SaCheckPermission("sso:dashboard:view")
    @GetMapping("/appRank")
    public R<List<AppRankVo>> getAppLoginRank(
        @Parameter(description = "时间范围") @RequestParam(defaultValue = "today") String period,
        @Parameter(description = "返回数量") @RequestParam(defaultValue = "5") Integer limit) {
        return R.ok(dashboardService.getAppLoginRank(period, limit));
    }

    /**
     * 获取最近认证日志
     * @param limit 返回数量（默认10）
     */
    @Operation(summary = "获取最近认证日志")
    @SaCheckPermission("sso:dashboard:view")
    @GetMapping("/recentAuthLogs")
    public R<List<SsoAuthLogVo>> getRecentAuthLogs(
        @Parameter(description = "返回数量") @RequestParam(defaultValue = "10") Integer limit) {
        return R.ok(dashboardService.getRecentAuthLogs(limit));
    }

}