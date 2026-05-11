package com.galaxy.common.oss.factory;

import com.galaxy.common.core.utils.SpringUtils;
import lombok.extern.slf4j.Slf4j;
import com.galaxy.common.core.constant.CacheNames;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.json.utils.JsonUtils;
import com.galaxy.common.oss.constant.OssConstant;
import com.galaxy.common.oss.core.FileStorageClient;
import com.galaxy.common.oss.core.LocalStorageClient;
import com.galaxy.common.oss.core.OssClient;
import com.galaxy.common.oss.exception.OssException;
import com.galaxy.common.oss.properties.OssProperties;
import com.galaxy.common.redis.utils.CacheUtils;
import com.galaxy.common.redis.utils.RedisUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 文件上传Factory
 * 支持OSS云存储和本地存储两种模式
 *
 * @author galaxy
 */
@Slf4j
public class OssFactory {

    private static final Map<String, FileStorageClient> CLIENT_CACHE = new ConcurrentHashMap<>();
    private static final ReentrantLock LOCK = new ReentrantLock();

    /**
     * 存储类型常量
     */
    private static final String STORAGE_TYPE_OSS = "oss";
    private static final String STORAGE_TYPE_LOCAL = "local";

    /**
     * 获取默认实例
     */
    public static FileStorageClient instance() {
        // 获取redis 默认类型
        String configKey = RedisUtils.getCacheObject(OssConstant.DEFAULT_CONFIG_KEY);
        if (StringUtils.isEmpty(configKey)) {
            throw new OssException("文件存储服务类型无法找到!");
        }
        return instance(configKey);
    }

    /**
     * 根据类型获取实例
     */
    public static FileStorageClient instance(String configKey) {
        String json = CacheUtils.get(CacheNames.SYS_OSS_CONFIG, configKey);
        if (json == null) {
            throw new OssException("系统异常, '" + configKey + "'配置信息不存在!");
        }
        OssProperties properties = JsonUtils.parseObject(json, OssProperties.class);
        FileStorageClient client = CLIENT_CACHE.get(configKey);
        // 客户端不存在或配置不相同则重新构建
        if (client == null || !client.checkPropertiesSame(properties)) {
            LOCK.lock();
            try {
                client = CLIENT_CACHE.get(configKey);
                if (client == null || !client.checkPropertiesSame(properties)) {
                    client = createClient(configKey, properties);
                    CLIENT_CACHE.put(configKey, client);
                    log.info("创建文件存储实例 key => {}, type => {}", configKey, properties.getStorageType());
                    return CLIENT_CACHE.get(configKey);
                }
            } finally {
                LOCK.unlock();
            }
        }
        return client;
    }

    /**
     * 根据配置创建对应的存储客户端
     *
     * @param configKey  配置键
     * @param properties 配置属性
     * @return 文件存储客户端
     */
    private static FileStorageClient createClient(String configKey, OssProperties properties) {
        String storageType = properties.getStorageType();
        if (STORAGE_TYPE_LOCAL.equals(storageType)) {
            return new LocalStorageClient(configKey, properties);
        } else {
            // 默认使用OSS存储
            return new OssClient(configKey, properties);
        }
    }

}
