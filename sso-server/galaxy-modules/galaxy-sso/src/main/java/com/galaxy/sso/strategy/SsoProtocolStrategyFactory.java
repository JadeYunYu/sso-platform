package com.galaxy.sso.strategy;

import com.galaxy.sso.domain.dto.SsoLoginBody;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * SSO协议策略工厂
 * 根据请求参数自动选择合适的协议策略
 *
 * @author galaxy
 */
@Slf4j
@Component
public class SsoProtocolStrategyFactory {

    private final List<SsoProtocolStrategy> strategies;

    public SsoProtocolStrategyFactory(List<SsoProtocolStrategy> strategies) {
        // 按优先级排序：CAS > OAuth2 > Direct
        this.strategies = strategies.stream()
            .sorted(Comparator.comparingInt(SsoProtocolStrategy::getPriority))
            .toList();
        log.info("SSO协议策略初始化完成，已加载策略: {}",
            strategies.stream().map(SsoProtocolStrategy::getProtocol).toList());
    }

    /**
     * 根据请求参数获取匹配的策略
     *
     * @param loginBody 登录请求参数
     * @return 匹配的策略
     */
    public SsoProtocolStrategy getStrategy(SsoLoginBody loginBody) {
        return strategies.stream()
            .filter(s -> s.matches(loginBody))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("无法匹配登录协议"));
    }

    /**
     * 获取指定协议的退出通知策略
     *
     * @param protocol 协议类型（cas/oauth2）
     * @return 退出通知策略
     */
    public SsoProtocolStrategy getStrategy(String protocol) {
        return strategies.stream().filter(s -> s.getProtocol().name().equals(protocol))
                .findFirst().orElse(null);
    }

    /**
     * 获取所有策略
     *
     * @return 策略列表
     */
    public List<SsoProtocolStrategy> getAllStrategies() {
        return strategies;
    }
}