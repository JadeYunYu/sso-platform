package com.galaxy.sso.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.galaxy.common.core.enums.NormalDisable;
import com.galaxy.common.redis.utils.RedisUtils;
import com.galaxy.sso.domain.SsoApp;
import com.galaxy.sso.domain.SsoAuthLog;
import com.galaxy.sso.domain.SsoWebhookLog;
import com.galaxy.sso.domain.vo.*;
import com.galaxy.sso.enums.AuthType;
import com.galaxy.sso.mapper.SsoAppMapper;
import com.galaxy.sso.mapper.SsoAuthLogMapper;
import com.galaxy.sso.mapper.SsoWebhookLogMapper;
import com.galaxy.sso.service.IDashboardService;
import com.galaxy.system.domain.SysUser;
import com.galaxy.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.galaxy.sso.constant.SsoConstants.TGT_KEY_PREFIX;

/**
 * Dashboard统计服务实现
 *
 * @author galaxy
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements IDashboardService {

    private final SysUserMapper sysUserMapper;
    private final SsoAppMapper ssoAppMapper;
    private final SsoAuthLogMapper ssoAuthLogMapper;
    private final SsoWebhookLogMapper ssoWebhookLogMapper;

    @Override
    public DashboardStatsVo getDashboardStats() {
        DashboardStatsVo stats = new DashboardStatsVo();

        // 1. 用户总数
        Long userCount = sysUserMapper.selectCount(
            new LambdaQueryWrapper<SysUser>().eq(SysUser::getStatus, "0"));
        stats.setUserCount(userCount);

        // 2. 应用总数
        Long appCount = ssoAppMapper.selectCount(
            new LambdaQueryWrapper<SsoApp>().eq(SsoApp::getStatus, "0"));
        stats.setAppCount(appCount);

        // 3. 活跃会话数（统计Redis中的TGT数量）
        Collection<String> tgtKeys = RedisUtils.keys(TGT_KEY_PREFIX + "*");
        stats.setActiveSessionCount((long) tgtKeys.size());

        // 4. 今日登录统计
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        Long todayLoginCount = ssoAuthLogMapper.selectCount(
            new LambdaQueryWrapper<SsoAuthLog>()
                .eq(SsoAuthLog::getAuthType, AuthType.LOGIN.getCode())
                .between(SsoAuthLog::getAuthTime, todayStart, todayEnd));
        stats.setTodayLoginCount(todayLoginCount);

        Long todayLoginSuccess = ssoAuthLogMapper.selectCount(
            new LambdaQueryWrapper<SsoAuthLog>()
                .eq(SsoAuthLog::getAuthType, AuthType.LOGIN.getCode())
                .eq(SsoAuthLog::getStatus, NormalDisable.NORMAL.getCode())
                .between(SsoAuthLog::getAuthTime, todayStart, todayEnd));
        stats.setTodayLoginSuccess(todayLoginSuccess);
        stats.setTodayLoginFail(todayLoginCount - todayLoginSuccess);

        // 5. 登录趋势（近7天）
        stats.setLoginTrendData(getLoginTrend(7));

        // 6. Webhook同步状态
        stats.setWebhookStats(getWebhookStats(todayStart, todayEnd));

        return stats;
    }

    @Override
    public List<LoginTrendVo> getLoginTrend(Integer days) {
        List<LoginTrendVo> trendList = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime dayEnd = LocalDateTime.of(date, LocalTime.MAX);

            LoginTrendVo trend = new LoginTrendVo();
            trend.setDate(date.format(formatter));

            Long successCount = ssoAuthLogMapper.selectCount(
                new LambdaQueryWrapper<SsoAuthLog>()
                    .eq(SsoAuthLog::getAuthType, AuthType.LOGIN.getCode())
                    .eq(SsoAuthLog::getStatus, NormalDisable.NORMAL.getCode())
                    .between(SsoAuthLog::getAuthTime, dayStart, dayEnd));
            trend.setSuccess(successCount);

            Long failCount = ssoAuthLogMapper.selectCount(
                new LambdaQueryWrapper<SsoAuthLog>()
                    .eq(SsoAuthLog::getAuthType, AuthType.LOGIN.getCode())
                    .eq(SsoAuthLog::getStatus, NormalDisable.DISABLE.getCode())
                    .between(SsoAuthLog::getAuthTime, dayStart, dayEnd));
            trend.setFail(failCount);

            trendList.add(trend);
        }

        return trendList;
    }

    @Override
    public List<AppRankVo> getAppLoginRank(String period, Integer limit) {
        LocalDateTime startTime;

        switch (period) {
            case "week":
                startTime = LocalDateTime.of(LocalDate.now().minusDays(7), LocalTime.MIN);
                break;
            case "month":
                startTime = LocalDateTime.of(LocalDate.now().minusDays(30), LocalTime.MIN);
                break;
            default: // today
                startTime = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        }

        // 直接SQL统计，使用日志表中的appName，效率更高
        List<AppRankVo> rankList = ssoAuthLogMapper.selectAppLoginRank(
            AuthType.LOGIN.getCode(), NormalDisable.NORMAL.getCode(), startTime, limit);

        // 设置排名
        for (int i = 0; i < rankList.size(); i++) {
            rankList.get(i).setRank(i + 1);
        }

        return rankList;
    }

    @Override
    public List<SsoAuthLogVo> getRecentAuthLogs(Integer limit) {
        return ssoAuthLogMapper.selectVoList(
            new LambdaQueryWrapper<SsoAuthLog>()
                .orderByDesc(SsoAuthLog::getAuthTime)
                .last("LIMIT " + limit));
    }

    /**
     * 获取Webhook同步状态
     */
    private WebhookStatsVo getWebhookStats(LocalDateTime startTime, LocalDateTime endTime) {
        WebhookStatsVo stats = new WebhookStatsVo();

        Long todayPush = ssoWebhookLogMapper.selectCount(
            new LambdaQueryWrapper<SsoWebhookLog>()
                .between(SsoWebhookLog::getCreateTime, startTime, endTime));
        stats.setTodayPush(todayPush);

        Long successCount = ssoWebhookLogMapper.selectCount(
            new LambdaQueryWrapper<SsoWebhookLog>()
                .eq(SsoWebhookLog::getSuccess, 1)
                .between(SsoWebhookLog::getCreateTime, startTime, endTime));
        stats.setSuccessCount(successCount);
        stats.setFailCount(todayPush - successCount);

        if (todayPush > 0) {
            stats.setSuccessRate((double) successCount / todayPush * 100);
        } else {
            stats.setSuccessRate(100.0);
        }

        // 获取最近失败日志（最多2条）
        List<SsoWebhookLog> failLogs = ssoWebhookLogMapper.selectList(
            new LambdaQueryWrapper<SsoWebhookLog>()
                .eq(SsoWebhookLog::getSuccess, 0)
                .orderByDesc(SsoWebhookLog::getCreateTime)
                .last("LIMIT 2"));

        List<WebhookFailLogVo> failLogVos = new ArrayList<>();
        for (SsoWebhookLog log : failLogs) {
            WebhookFailLogVo failLogVo = new WebhookFailLogVo();
            // 直接使用日志中的appName
            failLogVo.setAppName(log.getAppName());
            failLogVo.setPushTime(log.getCreateTime());
            failLogVo.setErrorMsg(log.getErrorMsg());
            failLogVos.add(failLogVo);
        }
        stats.setRecentFailLogs(failLogVos);

        return stats;
    }

}