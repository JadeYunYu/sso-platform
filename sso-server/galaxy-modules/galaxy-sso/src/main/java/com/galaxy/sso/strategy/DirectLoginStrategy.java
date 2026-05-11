package com.galaxy.sso.strategy;

import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.session.AppSessionInfo;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.enums.ProtocolType;
import com.galaxy.sso.service.TicketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 直接登录策略实现
 * 无CAS/OAuth2参数时的默认策略
 *
 * @author galaxy
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DirectLoginStrategy implements SsoProtocolStrategy {

    private final TicketService ticketService;

    @Override
    public boolean matches(SsoLoginBody loginBody) {
        // 直接登录模式：无service也无oauthClientId（作为兜底策略）
        return true;
    }

    @Override
    public SsoLoginVo login(SsoLoginBody loginBody, TicketGrantingTicket tgt, LoginUser loginUser) {
        SsoLoginVo loginVo = new SsoLoginVo();
        loginVo.setTgtId(tgt.getId());
        loginVo.setLoginMode(getProtocol().name());

        log.info("直接登录成功: tgtId={}, userId={}", tgt.getId(), loginUser.getUserId());

        return loginVo;
    }

    @Override
    public Map<String, Object> checkStatus(SsoLoginBody loginBody, String tgtId, boolean isLoggedIn) {
        Map<String, Object> result = new HashMap<>();

        if (isLoggedIn) {
            result.put("needLogin", false);
            result.put("tgtId", tgtId);
            TicketGrantingTicket tgt = ticketService.getTgt(tgtId);
            if (tgt != null) {
                result.put("userId", tgt.getUserId());
                result.put("username", tgt.getUsername());
            }
            log.info("直接登录状态检查：已登录，tgtId={}", tgtId);
        } else {
            result.put("needLogin", true);
            log.info("直接登录状态检查：未登录");
        }

        return result;
    }

    @Override
    public String buildNotificationContent(TicketGrantingTicket tgt, SsoAppVo app, AppSessionInfo sessionInfo, String initiatorClientId) {
        return "";
    }

    @Override
    public boolean sendNotification(SsoAppVo app, String content) {
        return false;
    }

    @Override
    public ProtocolType getProtocol() {
        return ProtocolType.direct;
    }

    @Override
    public int getPriority() {
        return 3; // 最低优先级（作为兜底）
    }
}