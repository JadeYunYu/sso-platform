package com.galaxy.sso.mapper;

import com.galaxy.common.mybatis.core.mapper.BaseMapperPlus;
import com.galaxy.sso.domain.SsoApp;
import com.galaxy.sso.domain.vo.SsoAppVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * SSO应用Mapper接口
 *
 * @author galaxy
 */
public interface SsoAppMapper extends BaseMapperPlus<SsoApp, SsoAppVo> {

    /**
     * 根据客户端ID查询应用
     *
     * @param clientId 客户端ID
     * @return 应用信息
     */
    SsoApp selectByClientId(@Param("clientId") String clientId);

    /**
     * 根据应用编码查询应用
     *
     * @param appCode 应用编码
     * @return 应用信息
     */
    SsoApp selectByAppCode(@Param("appCode") String appCode);

    /**
     * 查询启用了同步的应用列表
     *
     * @return 应用列表
     */
    List<SsoApp> selectSyncEnabledApps();

    /**
     * 根据用户ID查询可访问的应用列表
     *
     * @param userId 用户ID
     * @return 应用列表
     */
    List<SsoApp> selectUserApps(@Param("userId") Long userId);

}