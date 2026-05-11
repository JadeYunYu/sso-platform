package com.galaxy.system.controller.system;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import com.galaxy.common.core.domain.R;
import com.galaxy.common.log.annotation.Log;
import com.galaxy.common.log.enums.BusinessType;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.common.web.core.BaseController;
import com.galaxy.system.domain.bo.SysSiteMessageBo;
import com.galaxy.system.domain.vo.SysSiteMessageVo;
import com.galaxy.system.domain.vo.UnreadCountVo;
import com.galaxy.system.service.ISysSiteMessageService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 站内信 信息操作处理
 *
 * @author galaxy
 */
@Tag(name = "站内信", description = "站内信管理接口")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/siteMessage")
public class SysSiteMessageController extends BaseController {

    private final ISysSiteMessageService siteMessageService;

    /**
     * 获取未读消息数量
     */
    @Operation(summary = "获取未读消息数量")
    @GetMapping("/unreadCount")
    public R<UnreadCountVo> unreadCount() {
        return R.ok(siteMessageService.getUnreadCount());
    }

    /**
     * 获取最近消息列表
     *
     * @param limit 条数，默认5条
     */
    @Operation(summary = "获取最近消息列表")
    @GetMapping("/recent")
    public R<List<SysSiteMessageVo>> recentMessages(@RequestParam(required = false, defaultValue = "5") Integer limit) {
        return R.ok(siteMessageService.getRecentMessages(limit));
    }

    /**
     * 分页查询消息列表
     */
    @Operation(summary = "分页查询消息列表")
    @GetMapping("/list")
    public TableDataInfo<SysSiteMessageVo> list(SysSiteMessageBo bo, PageQuery pageQuery) {
        return siteMessageService.queryPageList(bo, pageQuery);
    }

    /**
     * 获取消息详情
     *
     * @param messageId 消息ID
     */
    @Operation(summary = "获取消息详情")
    @GetMapping(value = "/{messageId}")
    public R<SysSiteMessageVo> getInfo(@PathVariable Long messageId) {
        return R.ok(siteMessageService.getMessageById(messageId));
    }

    /**
     * 标记单条消息已读
     *
     * @param messageId 消息ID
     */
    @Operation(summary = "标记单条消息已读")
    @Log(title = "站内信", businessType = BusinessType.UPDATE)
    @PutMapping("/read/{messageId}")
    public R<Void> markAsRead(@PathVariable Long messageId) {
        return toAjax(siteMessageService.markAsRead(messageId));
    }

    /**
     * 标记全部已读
     */
    @Operation(summary = "标记全部消息已读")
    @Log(title = "站内信", businessType = BusinessType.UPDATE)
    @PutMapping("/readAll")
    public R<Void> markAllAsRead() {
        return toAjax(siteMessageService.markAllAsRead());
    }

    /**
     * 删除消息
     *
     * @param messageIds 消息ID串
     */
    @Operation(summary = "删除消息")
    @Log(title = "站内信", businessType = BusinessType.DELETE)
    @DeleteMapping("/{messageIds}")
    public R<Void> remove(@PathVariable Long[] messageIds) {
        return toAjax(siteMessageService.deleteMessageByIds(messageIds));
    }

}