package com.galaxy.sso.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.galaxy.common.core.domain.R;
import com.galaxy.common.core.validate.AddGroup;
import com.galaxy.common.core.validate.EditGroup;
import com.galaxy.common.idempotent.annotation.RepeatSubmit;
import com.galaxy.common.log.annotation.Log;
import com.galaxy.common.log.enums.BusinessType;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.common.web.core.BaseController;
import com.galaxy.sso.domain.bo.SsoAppBo;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.service.ISsoAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

/**
 * SSO应用管理控制器
 *
 * @author galaxy
 */
@Tag(name = "SSO应用管理", description = "SSO应用的增删改查接口")
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/sso/app")
public class SsoAppController extends BaseController {

    private final ISsoAppService ssoAppService;

    /**
     * 查询应用列表
     */
    @Operation(summary = "查询应用列表")
    @SaCheckPermission("sso:app:list")
    @GetMapping("/list")
    public TableDataInfo<SsoAppVo> list(SsoAppBo appBo, PageQuery pageQuery) {
        return ssoAppService.queryList(appBo, pageQuery);
    }

    /**
     * 查询所有应用列表（不分页）
     */
    @Operation(summary = "查询所有应用列表")
    @SaCheckPermission("sso:app:list")
    @GetMapping("/listAll")
    public R<List<SsoAppVo>> listAll(SsoAppBo appBo) {
        return R.ok(ssoAppService.queryAllList(appBo));
    }

    /**
     * 查询应用详情
     *
     * @param id 应用ID
     */
    @Operation(summary = "查询应用详情")
    @SaCheckPermission("sso:app:query")
    @GetMapping("/{id}")
    public R<SsoAppVo> getInfo(@Parameter(description = "应用ID") @PathVariable Long id) {
        return R.ok(ssoAppService.queryById(id));
    }

    /**
     * 注册应用
     */
    @Operation(summary = "注册应用")
    @SaCheckPermission("sso:app:add")
    @Log(title = "SSO应用", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Long> add(@Validated(AddGroup.class) @RequestBody SsoAppBo appBo) {
        return R.ok(ssoAppService.register(appBo));
    }

    /**
     * 更新应用
     */
    @Operation(summary = "更新应用")
    @SaCheckPermission("sso:app:edit")
    @Log(title = "SSO应用", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody SsoAppBo appBo) {
        return toAjax(ssoAppService.update(appBo));
    }

    /**
     * 删除应用
     *
     * @param ids 应用ID数组
     */
    @Operation(summary = "删除应用")
    @SaCheckPermission("sso:app:remove")
    @Log(title = "SSO应用", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@Parameter(description = "应用ID数组") @PathVariable Long[] ids) {
        List<Long> idList = Arrays.asList(ids);
        return toAjax(ssoAppService.deleteByIds(idList));
    }

    /**
     * 重置应用密钥
     *
     * @param id 应用ID
     */
    @Operation(summary = "重置应用密钥")
    @SaCheckPermission("sso:app:resetSecret")
    @Log(title = "SSO应用", businessType = BusinessType.UPDATE)
    @PutMapping("/resetSecret/{id}")
    public R<String> resetSecret(@Parameter(description = "应用ID") @NotNull @PathVariable Long id) {
        String newSecret = ssoAppService.resetSecret(id);
        return R.ok("新密钥: " + newSecret, newSecret);
    }

    /**
     * 获取当前用户可访问的应用列表（用户端）
     */
    @Operation(summary = "获取当前用户可访问的应用列表")
    @GetMapping("/authorized")
    public R<List<SsoAppVo>> getAuthorizedApps() {
        Long userId = LoginHelper.getUserId();
        return R.ok(ssoAppService.queryUserApps(userId));
    }

}