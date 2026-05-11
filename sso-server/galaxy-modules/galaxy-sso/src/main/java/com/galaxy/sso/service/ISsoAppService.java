package com.galaxy.sso.service;

import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.domain.bo.SsoAppBo;
import com.galaxy.sso.domain.vo.SsoAppVo;

import java.util.List;

/**
 * SSO应用服务接口
 *
 * @author galaxy
 */
public interface ISsoAppService {

    /**
     * 查询应用列表（分页）
     *
     * @param appBo     查询条件
     * @param pageQuery 分页参数
     * @return 应用列表
     */
    TableDataInfo<SsoAppVo> queryList(SsoAppBo appBo, PageQuery pageQuery);

    /**
     * 查询应用列表（不分页，用于内部查询）
     *
     * @param appBo 查询条件
     * @return 应用列表
     */
    List<SsoAppVo> queryList(SsoAppBo appBo);

    /**
     * 查询所有应用列表（不分页，只返回正常状态的应用）
     *
     * @param appBo 查询条件
     * @return 应用列表
     */
    default List<SsoAppVo> queryAllList(SsoAppBo appBo) {
        return queryList(appBo);
    }

    /**
     * 查询应用详情
     *
     * @param id 应用ID
     * @return 应用详情
     */
    SsoAppVo queryById(Long id);

    /**
     * 根据客户端ID查询应用
     *
     * @param clientId 客户端ID
     * @return 应用详情
     */
    SsoAppVo queryByClientId(String clientId);

    /**
     * 根据客户端ID查询应用
     *
     * @param serviceUrl 客户端地址
     * @return 应用详情
     */
    SsoAppVo queryByServiceUrl(String serviceUrl);

    /**
     * 根据应用编码查询应用
     *
     * @param appCode 应用编码
     * @return 应用详情
     */
    SsoAppVo queryByAppCode(String appCode);

    /**
     * 注册应用
     *
     * @param appBo 应用信息
     * @return 应用ID
     */
    Long register(SsoAppBo appBo);

    /**
     * 更新应用
     *
     * @param appBo 应用信息
     * @return 是否成功
     */
    boolean update(SsoAppBo appBo);

    /**
     * 删除应用
     *
     * @param ids 应用ID列表
     * @return 是否成功
     */
    boolean deleteByIds(List<Long> ids);

    /**
     * 重置客户端密钥
     *
     * @param id 应用ID
     * @return 新的密钥
     */
    String resetSecret(Long id);

    /**
     * 获取用户可访问的应用列表
     *
     * @param userId 用户ID
     * @return 应用列表
     */
    List<SsoAppVo> queryUserApps(Long userId);

    /**
     * 获取所有应用的回调URL列表（用于白名单验证）
     * CAS协议：service URL
     * OAuth2协议：redirect_uri
     *
     * @return 所有应用的回调URL列表
     */
    List<String> getAllRegisteredCallbackUrls();

}