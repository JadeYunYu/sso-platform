package com.galaxy.system.controller.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.galaxy.system.service.ISysNoticeReadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import com.galaxy.common.core.domain.R;
import com.galaxy.common.core.service.DictService;
import com.galaxy.common.idempotent.annotation.RepeatSubmit;
import com.galaxy.common.log.annotation.Log;
import com.galaxy.common.log.enums.BusinessType;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.common.sse.utils.SseMessageUtils;
import com.galaxy.common.web.core.BaseController;
import com.galaxy.system.domain.bo.SysNoticeBo;
import com.galaxy.system.domain.vo.SysNoticeVo;
import com.galaxy.system.service.ISysNoticeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 公告 信息操作处理
 *
 * @author galaxy
 */
@Tag(name = "通知公告", description = "通知公告的增删改查接口")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/notice")
public class SysNoticeController extends BaseController {

    private final ISysNoticeService noticeService;
    private final ISysNoticeReadService noticeReadService;
    private final DictService dictService;

    /**
     * 获取通知公告列表
     */
    @Operation(summary = "获取通知公告列表")
    @SaCheckPermission("system:notice:list")
    @GetMapping("/list")
    public TableDataInfo<SysNoticeVo> list(SysNoticeBo notice, PageQuery pageQuery) {
        return noticeService.selectPageNoticeList(notice, pageQuery);
    }

    /**
     * 获取当前用户可见的公告列表（我的公告）
     */
    @Operation(summary = "获取我的公告列表")
    @GetMapping("/myList")
    public TableDataInfo<SysNoticeVo> myList(SysNoticeBo notice, PageQuery pageQuery) {
        return noticeService.selectPageMyNoticeList(notice, pageQuery);
    }

    /**
     * 获取未读公告数量
     */
    @Operation(summary = "获取未读公告数量")
    @GetMapping("/unreadCount")
    public R<Integer> getUnreadCount() {
        return R.ok(noticeReadService.getUnreadCount());
    }

    /**
     * 根据通知公告编号获取详细信息
     *
     * @param noticeId 公告ID
     */
    @Operation(summary = "根据公告ID获取详细信息")
    @SaCheckPermission("system:notice:query")
    @GetMapping(value = "/{noticeId}")
    public R<SysNoticeVo> getInfo(@PathVariable Long noticeId) {
        SysNoticeVo vo = noticeService.selectNoticeById(noticeId);
        return R.ok(vo);
    }

    /**
     * 根据通知公告编号获取详细信息（用户端查看，增加阅读量）
     *
     * @param noticeId 公告ID
     */
    @Operation(summary = "查看公告详情（增加阅读量）")
    @GetMapping(value = "/view/{noticeId}")
    public R<SysNoticeVo> viewNotice(@PathVariable Long noticeId) {
        SysNoticeVo vo = noticeService.selectNoticeById(noticeId);
        // 增加阅读量
        noticeService.incrementViewCount(noticeId);
        return R.ok(vo);
    }


    /**
     * 批量标记公告为已读
     */
    @Operation(summary = "批量标记公告为已读")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PostMapping("/batch/read")
    public R<Void> markAsReadBatch(@RequestBody List<Long> noticeIds) {
        noticeReadService.markAsReadBatch(noticeIds);
        return R.ok();
    }

    /**
     * 标记所有公告为已读
     */
    @Operation(summary = "标记所有公告为已读")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PostMapping("/markAll")
    public R<Void> markAllAsRead() {
        noticeReadService.markAllAsRead();
        return R.ok();
    }

    /**
     * 新增通知公告
     */
    @Operation(summary = "新增通知公告")
    @SaCheckPermission("system:notice:add")
    @Log(title = "通知公告", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated @RequestBody SysNoticeBo notice) {
        int rows = noticeService.insertNotice(notice);
        if (rows <= 0) {
            return R.fail();
        }
        return R.ok();
    }

    /**
     * 修改通知公告
     */
    @Operation(summary = "修改通知公告")
    @SaCheckPermission("system:notice:edit")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SysNoticeBo notice) {
        return toAjax(noticeService.updateNotice(notice));
    }

    /**
     * 删除通知公告
     *
     * @param noticeIds 公告ID串
     */
    @Operation(summary = "删除通知公告")
    @SaCheckPermission("system:notice:remove")
    @Log(title = "通知公告", businessType = BusinessType.DELETE)
    @DeleteMapping("/{noticeIds}")
    public R<Void> remove(@PathVariable Long[] noticeIds) {
        return toAjax(noticeService.deleteNoticeByIds(noticeIds));
    }

    /**
     * 发布公告
     *
     * @param noticeId 公告ID
     */
    @Operation(summary = "发布公告")
    @SaCheckPermission("system:notice:edit")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PutMapping("/publish/{noticeId}")
    public R<Void> publish(@PathVariable Long noticeId) {
        SysNoticeVo notice = noticeService.selectNoticeById(noticeId);
        int rows = noticeService.publishNotice(noticeId);
        if (rows > 0) {
            // 发布时推送消息
            String type = dictService.getDictLabel("sys_notice_type", notice.getNoticeType());
            SseMessageUtils.publishAll("[" + type + "] " + notice.getNoticeTitle());
        }
        return toAjax(rows);
    }

    /**
     * 撤回公告
     *
     * @param noticeId 公告ID
     */
    @Operation(summary = "撤回公告")
    @SaCheckPermission("system:notice:edit")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PutMapping("/revoke/{noticeId}")
    public R<Void> revoke(@PathVariable Long noticeId) {
        return toAjax(noticeService.revokeNotice(noticeId));
    }

    /**
     * 置顶/取消置顶
     *
     * @param noticeId 公告ID
     */
    @Operation(summary = "置顶或取消置顶公告")
    @SaCheckPermission("system:notice:edit")
    @Log(title = "通知公告", businessType = BusinessType.UPDATE)
    @PutMapping("/toggleTop/{noticeId}")
    public R<Void> toggleTop(@PathVariable Long noticeId) {
        return toAjax(noticeService.toggleTop(noticeId));
    }
}