package com.galaxy.sso.service;

import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.domain.bo.SsoUserConsentBo;
import com.galaxy.sso.domain.vo.SsoUserConsentVo;

import java.util.List;

/**
 * 用户授权确认服务接口
 *
 * @author galaxy
 */
public interface ISsoUserConsentService {

    /**
     * 检查用户是否已授权过指定客户端
     *
     * @param userId   用户ID
     * @param clientId 客户端ID
     * @param scopes   授权范围（可选，用于检查授权范围是否匹配）
     * @return 是否已授权
     */
    boolean hasConsented(Long userId, String clientId, String scopes);

    /**
     * 保存用户授权记录
     *
     * @param userId    用户ID
     * @param username  用户名
     * @param clientId  客户端ID
     * @param appId     应用ID
     * @param appName   应用名称
     * @param scopes    授权范围
     * @param ipaddr    IP地址
     * @param userAgent User-Agent
     * @return 授权记录ID
     */
    Long saveConsent(Long userId, String username, String clientId, Long appId, String appName,
                     String scopes, String ipaddr, String userAgent);

    /**
     * 撤销用户授权记录
     *
     * @param userId   用户ID
     * @param clientId 客户端ID
     * @return 是否成功
     */
    boolean revokeConsent(Long userId, String clientId);

    /**
     * 撤销用户所有授权记录
     *
     * @param userId 用户ID
     * @return 是否成功
     */
    boolean revokeAllConsents(Long userId);

    /**
     * 查询用户的授权记录列表
     *
     * @param userId 用户ID
     * @return 授权记录列表
     */
    List<SsoUserConsentVo> queryUserConsents(Long userId);

    /**
     * 分页查询授权记录
     *
     * @param bo    查询条件
     * @param query 分页参数
     * @return 分页结果
     */
    TableDataInfo<SsoUserConsentVo> queryPageList(SsoUserConsentBo bo, PageQuery query);

    /**
     * 清理过期授权记录
     *
     * @return 清理数量
     */
    int cleanExpiredConsents();

}