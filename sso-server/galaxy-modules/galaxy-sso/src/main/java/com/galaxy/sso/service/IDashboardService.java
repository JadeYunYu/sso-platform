package com.galaxy.sso.service;

import com.galaxy.sso.domain.vo.AppRankVo;
import com.galaxy.sso.domain.vo.DashboardStatsVo;
import com.galaxy.sso.domain.vo.LoginTrendVo;
import com.galaxy.sso.domain.vo.SsoAuthLogVo;

import java.util.List;

/**
 * Dashboard统计服务接口
 *
 * @author galaxy
 */
public interface IDashboardService {

    /**
     * 获取Dashboard统计数据
     */
    DashboardStatsVo getDashboardStats();

    /**
     * 获取登录趋势
     * @param days 天数（默认7天）
     */
    List<LoginTrendVo> getLoginTrend(Integer days);

    /**
     * 获取应用登录排行
     * @param period 时间范围：today/week/month
     * @param limit 返回数量
     */
    List<AppRankVo> getAppLoginRank(String period, Integer limit);

    /**
     * 获取最近认证日志
     * @param limit 返回数量
     */
    List<SsoAuthLogVo> getRecentAuthLogs(Integer limit);

}