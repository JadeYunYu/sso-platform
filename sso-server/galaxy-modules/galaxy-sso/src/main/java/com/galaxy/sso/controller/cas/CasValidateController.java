package com.galaxy.sso.controller.cas;

import cn.dev33.satoken.annotation.SaIgnore;
import com.galaxy.sso.service.CasService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

/**
 * CAS验证控制器
 *
 * @author galaxy
 */
@Tag(name = "CAS验证管理", description = "CAS协议Ticket验证相关接口")
@Slf4j
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/cas")
public class CasValidateController {

    private final CasService casService;

    /**
     * CAS 2.0 Ticket验证
     *
     * @param ticket  ST票据
     * @param service 服务URL
     * @param pgtUrl  代理回调URL（可选）
     * @return XML格式验证结果
     */
    @Operation(summary = "CAS 2.0 Ticket验证")
    @GetMapping(value = "/serviceValidate", produces = MediaType.APPLICATION_XML_VALUE)
    public String serviceValidate(
            @Parameter(description = "ST票据") @RequestParam String ticket,
            @Parameter(description = "服务URL") @RequestParam String service,
            @Parameter(description = "代理回调URL") @RequestParam(required = false) String pgtUrl) {

        return casService.validate(ticket, service, pgtUrl);
    }

    /**
     * CAS 3.0 Ticket验证
     *
     * @param ticket  ST票据
     * @param service 服务URL
     * @param pgtUrl  代理回调URL（可选）
     * @return XML格式验证结果（CAS 3.0格式）
     */
    @Operation(summary = "CAS 3.0 Ticket验证")
    @GetMapping(value = "/p3/serviceValidate", produces = MediaType.APPLICATION_XML_VALUE)
    public String p3ServiceValidate(
            @Parameter(description = "ST票据") @RequestParam String ticket,
            @Parameter(description = "服务URL") @RequestParam String service,
            @Parameter(description = "代理回调URL") @RequestParam(required = false) String pgtUrl) {

        return casService.p3Validate(ticket, service, pgtUrl);
    }

    /**
     * 代理票据获取
     *
     * @param pgt    PGT ID
     * @param targetService 目标服务URL
     * @return XML格式响应
     */
    @Operation(summary = "代理票据获取")
    @GetMapping(value = "/proxy", produces = MediaType.APPLICATION_XML_VALUE)
    public String proxy(
            @Parameter(description = "PGT ID") @RequestParam String pgt,
            @Parameter(description = "目标服务URL") @RequestParam String targetService) {
        return casService.proxy(pgt, targetService);
    }

    /**
     * 代理票据验证（CAS 2.0）
     *
     * @param ticket  PT票据
     * @param service 服务URL
     * @return XML格式验证结果
     */
    @Operation(summary = "代理票据验证（CAS 2.0）")
    @GetMapping(value = "/proxyValidate", produces = MediaType.APPLICATION_XML_VALUE)
    public String proxyValidate(
            @Parameter(description = "PT票据") @RequestParam String ticket,
            @Parameter(description = "服务URL") @RequestParam String service) {
        return casService.proxyValidate(ticket, service);
    }

    /**
     * 代理票据验证（CAS 3.0）
     *
     * @param ticket  PT票据
     * @param service 服务URL
     * @return XML格式验证结果（CAS 3.0格式）
     */
    @Operation(summary = "代理票据验证（CAS 3.0）")
    @GetMapping(value = "/p3/proxyValidate", produces = MediaType.APPLICATION_XML_VALUE)
    public String p3ProxyValidate(
            @Parameter(description = "PT票据") @RequestParam String ticket,
            @Parameter(description = "服务URL") @RequestParam String service) {
        return casService.p3ProxyValidate(ticket, service);
    }

}