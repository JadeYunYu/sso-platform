package com.galaxy.sso.mapper;

import com.galaxy.common.mybatis.core.mapper.BaseMapperPlus;
import com.galaxy.sso.domain.SsoUserConsent;
import com.galaxy.sso.domain.vo.SsoUserConsentVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户授权确认记录Mapper接口
 *
 * @author galaxy
 */
@Mapper
public interface SsoUserConsentMapper extends BaseMapperPlus<SsoUserConsent, SsoUserConsentVo> {

    /**
     * 根据用户ID和客户端ID查询授权记录
     *
     * @param userId   用户ID
     * @param clientId 客户端ID
     * @return 授权记录
     */
    @Select("SELECT * FROM sso_user_consent WHERE user_id = #{userId} AND client_id = #{clientId} AND status = '0' AND (expire_time IS NULL OR expire_time > NOW()) ORDER BY consent_time DESC LIMIT 1")
    SsoUserConsent selectByUserAndClient(@Param("userId") Long userId, @Param("clientId") String clientId);

}