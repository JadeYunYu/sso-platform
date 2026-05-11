package com.galaxy.common.oss.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import com.galaxy.common.core.constant.CacheNames;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.json.utils.JsonUtils;
import com.galaxy.common.oss.properties.OssProperties;
import com.galaxy.common.redis.utils.CacheUtils;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * 本地文件存储静态资源映射配置
 * 将本地存储目录映射为可访问的URL路径
 *
 * @author galaxy
 */
@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "local-storage")
public class LocalStorageConfig implements WebMvcConfigurer {

    /**
     * 是否启用本地存储资源映射
     */
    private boolean enabled = true;

    /**
     * URL访问路径前缀
     */
    private String urlPrefix = "/attachment";

    /**
     * 默认本地存储路径
     */
    private String defaultPath = System.getProperty("user.dir") + "/upload";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!enabled) {
            return;
        }

        // 获取所有存储配置，找出本地存储的配置
        try {
            // 先尝试从缓存获取本地存储配置
            String localConfigJson = CacheUtils.get(CacheNames.SYS_OSS_CONFIG, "local");
            if (StringUtils.isNotEmpty(localConfigJson)) {
                OssProperties properties = JsonUtils.parseObject(localConfigJson, OssProperties.class);
                if ("local".equals(properties.getStorageType())) {
                    String localStoragePath = properties.getLocalStoragePath();
                    if (StringUtils.isNotEmpty(localStoragePath)) {
                        addResourceMapping(registry, localStoragePath);
                        return;
                    }
                }
            }
        } catch (Exception e) {
            log.debug("未找到本地存储配置，使用默认路径");
        }

        // 使用默认路径
        addResourceMapping(registry, defaultPath);
    }

    /**
     * 添加资源映射
     */
    private void addResourceMapping(ResourceHandlerRegistry registry, String localStoragePath) {
        String location = "file:" + localStoragePath;
        if (!localStoragePath.endsWith("/") && !localStoragePath.endsWith("\\")) {
            location += "/";
        }

        registry.addResourceHandler(urlPrefix + "/**")
            .addResourceLocations(location);

        log.info("本地存储静态资源映射: {} -> {}", urlPrefix + "/**", location);
    }
}
