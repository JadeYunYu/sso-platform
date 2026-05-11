package com.galaxy.system.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.galaxy.common.mybatis.core.mapper.BaseMapperPlus;
import com.galaxy.system.domain.SysNotice;
import com.galaxy.system.domain.bo.MyNoticeQueryBo;
import com.galaxy.system.domain.vo.SysNoticeVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 通知公告表 数据层
 *
 * @author galaxy
 */
public interface SysNoticeMapper extends BaseMapperPlus<SysNotice, SysNoticeVo> {

    /**
     * 查询当前用户可见的公告列表（分页）
     *
     * @param page  分页参数
     * @param query 查询条件
     * @return 公告列表
     */
    Page<SysNoticeVo> selectMyNoticePage(Page<SysNoticeVo> page, @Param("query") MyNoticeQueryBo query);

    /**
     * 查询当前用户未读公告数量
     *
     * @param query 查询条件
     * @return 未读数量
     */
    int selectUnreadCount(@Param("query") MyNoticeQueryBo query);

    /**
     * 查询当前用户可见的所有公告ID列表
     *
     * @param query 查询条件
     * @return 公告ID列表
     */
    List<Long> selectVisibleNoticeIds(@Param("query") MyNoticeQueryBo query);

}
