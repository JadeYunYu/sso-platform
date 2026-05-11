package com.galaxy.sso.mapper;

import com.galaxy.common.mybatis.core.mapper.BaseMapperPlus;
import com.galaxy.sso.domain.SsoAuthLog;
import com.galaxy.sso.domain.vo.AppRankVo;
import com.galaxy.sso.domain.vo.SsoAuthLogVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * SSO认证日志Mapper接口
 *
 * @author galaxy
 */
public interface SsoAuthLogMapper extends BaseMapperPlus<SsoAuthLog, SsoAuthLogVo> {

    /**
     * 查询应用登录排名（直接SQL统计，使用日志表中的appName）
     *
     * @param authType 认证类型
     * @param status   状态
     * @param startTime 开始时间
     * @param limit    限制数量
     * @return 应用登录排名列表
     */
    @Select("""
        SELECT
            app_id AS appId,
            app_name AS appName,
            COUNT(*) AS loginCount
        FROM sso_auth_log
        WHERE auth_type = #{authType}
          AND status = #{status}
          AND app_id IS NOT NULL
          AND auth_time >= #{startTime}
        GROUP BY app_id, app_name
        ORDER BY loginCount DESC
        LIMIT #{limit}
        """)
    List<AppRankVo> selectAppLoginRank(@Param("authType") String authType,
                                        @Param("status") String status,
                                        @Param("startTime") java.time.LocalDateTime startTime,
                                        @Param("limit") Integer limit);

}