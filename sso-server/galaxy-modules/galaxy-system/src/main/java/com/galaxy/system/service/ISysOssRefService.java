package com.galaxy.system.service;

import com.galaxy.system.domain.bo.SysOssRefBo;
import com.galaxy.system.domain.vo.SysOssRefVo;
import com.galaxy.system.domain.vo.SysOssVo;

import java.util.List;

/**
 * 附件关联 服务层
 *
 * @author galaxy
 */
public interface ISysOssRefService {

    /**
     * 根据业务类型和业务ID查询附件列表
     *
     * @param bizType 业务类型
     * @param bizId   业务对象ID
     * @return 附件列表（包含OSS信息）
     */
    List<SysOssRefVo> queryListByBiz(String bizType, Long bizId);

    /**
     * 根据业务类型和业务ID查询OSS对象列表
     *
     * @param bizType 业务类型
     * @param bizId   业务对象ID
     * @return OSS对象列表
     */
    List<SysOssVo> queryOssListByBiz(String bizType, Long bizId);

    /**
     * 保存业务对象的附件关联
     * 先删除旧的关联，再插入新的关联
     *
     * @param bizType 业务类型
     * @param bizId   业务对象ID
     * @param ossIds  OSS对象ID列表
     */
    void saveBizOss(String bizType, Long bizId, List<Long> ossIds);

    /**
     * 删除业务对象的附件关联
     *
     * @param bizType 业务类型
     * @param bizId   业务对象ID
     */
    void deleteByBiz(String bizType, Long bizId);

    /**
     * 批量删除业务对象的附件关联
     *
     * @param bizType 业务类型
     * @param bizIds  业务对象ID列表
     */
    void deleteByBizIds(String bizType, List<Long> bizIds);

    /**
     * 新增附件关联
     *
     * @param bo 附件关联业务对象
     * @return 是否成功
     */
    Boolean insertByBo(SysOssRefBo bo);

    /**
     * 批量新增附件关联
     *
     * @param boList 附件关联业务对象列表
     * @return 是否成功
     */
    Boolean batchInsert(List<SysOssRefBo> boList);

}