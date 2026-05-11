package com.galaxy.common.oss.core;

import cn.hutool.core.util.IdUtil;
import com.galaxy.common.core.utils.SpringUtils;
import com.galaxy.common.oss.config.LocalStorageConfig;
import com.galaxy.common.oss.constant.OssConstant;
import lombok.extern.slf4j.Slf4j;
import com.galaxy.common.core.constant.Constants;
import com.galaxy.common.core.utils.DateUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.core.utils.file.FileUtils;
import com.galaxy.common.oss.entity.UploadResult;
import com.galaxy.common.oss.enums.AccessPolicyType;
import com.galaxy.common.oss.exception.OssException;
import com.galaxy.common.oss.properties.OssProperties;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.function.Consumer;

/**
 * 本地文件存储实现
 * 将文件存储在本地文件系统中
 *
 * @author galaxy
 */
@Slf4j
public class LocalStorageClient implements FileStorageClient {

    /**
     * 配置Key
     */
    private final String configKey;

    /**
     * 配置属性
     */
    private final OssProperties properties;

    /**
     * 本地配置属性
     */
    private final LocalStorageConfig localStorageConfig;

    /**
     * 本地存储根路径
     */
    private final String basePath;

    /**
     * 构造方法
     *
     * @param configKey     配置键
     * @param ossProperties 配置属性
     */
    public LocalStorageClient(String configKey, OssProperties ossProperties) {
        this.configKey = configKey;
        this.properties = ossProperties;
        this.localStorageConfig = SpringUtils.getBean(LocalStorageConfig.class);
        this.basePath = StringUtils.isNotEmpty(properties.getLocalStoragePath())
            ? properties.getLocalStoragePath()
            : System.getProperty("user.dir") + "/upload";

        // 初始化存储目录
        initStorageDirectory();
    }

    /**
     * 初始化存储目录
     */
    private void initStorageDirectory() {
        try {
            Path path = Paths.get(basePath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.info("创建本地存储目录: {}", basePath);
            }
        } catch (IOException e) {
            throw new OssException("创建本地存储目录失败: " + e.getMessage());
        }
    }

    @Override
    public UploadResult upload(Path filePath, String key, String md5Digest, String contentType) {
        try {
            Path targetPath = Paths.get(basePath, key);
            // 创建父目录
            Files.createDirectories(targetPath.getParent());
            // 复制文件
            Files.copy(filePath, targetPath);

            return UploadResult.builder()
                .url(getUrl() + StringUtils.SLASH + key)
                .filename(key)
                .eTag(String.valueOf(System.currentTimeMillis()))
                .build();
        } catch (Exception e) {
            throw new OssException("上传文件失败: " + e.getMessage());
        } finally {
            FileUtils.del(filePath);
        }
    }

    @Override
    public UploadResult upload(InputStream inputStream, String key, Long length, String contentType) {
        try {
            Path targetPath = Paths.get(basePath, key);
            // 创建父目录
            Files.createDirectories(targetPath.getParent());
            // 写入文件
            Files.copy(inputStream, targetPath);

            return UploadResult.builder()
                .url(getUrl() + StringUtils.SLASH + key)
                .filename(key)
                .eTag(String.valueOf(System.currentTimeMillis()))
                .build();
        } catch (Exception e) {
            throw new OssException("上传文件失败: " + e.getMessage());
        }
    }

    @Override
    public UploadResult uploadSuffix(byte[] data, String suffix, String contentType) {
        return upload(new ByteArrayInputStream(data), getPath(properties.getPrefix(), suffix), (long) data.length, contentType);
    }

    @Override
    public UploadResult uploadSuffix(InputStream inputStream, String suffix, Long length, String contentType) {
        return upload(inputStream, getPath(properties.getPrefix(), suffix), length, contentType);
    }

    @Override
    public UploadResult uploadSuffix(java.io.File file, String suffix) {
        try {
            return upload(file.toPath(), getPath(properties.getPrefix(), suffix), null, FileUtils.getMimeType(suffix));
        } catch (Exception e) {
            throw new OssException("上传文件失败: " + e.getMessage());
        }
    }

    @Override
    public void download(String key, OutputStream out, Consumer<Long> consumer) {
        try {
            // 移除URL前缀获取相对路径
            String relativePath = removeBaseUrl(key);
            Path filePath = Paths.get(basePath, relativePath);

            if (!Files.exists(filePath)) {
                throw new OssException("文件不存在: " + relativePath);
            }

            long fileSize = Files.size(filePath);
            if (consumer != null) {
                consumer.accept(fileSize);
            }

            Files.copy(filePath, out);
        } catch (OssException e) {
            throw e;
        } catch (Exception e) {
            throw new OssException("下载文件失败: " + e.getMessage());
        }
    }

    @Override
    public void delete(String path) {
        try {
            String relativePath = removeBaseUrl(path);
            Path filePath = Paths.get(basePath, relativePath);

            if (Files.exists(filePath)) {
                Files.delete(filePath);
                // 删除空父目录
                deleteEmptyParentDirs(filePath.getParent());
            }
        } catch (Exception e) {
            throw new OssException("删除文件失败: " + e.getMessage());
        }
    }

    /**
     * 删除空的父目录
     */
    private void deleteEmptyParentDirs(Path dir) {
        try {
            Path basePath = Paths.get(this.basePath);
            while (!dir.equals(basePath)) {
                if (Files.isDirectory(dir) && Files.list(dir).findFirst().isEmpty()) {
                    Files.delete(dir);
                    dir = dir.getParent();
                } else {
                    break;
                }
            }
        } catch (IOException e) {
            log.warn("清理空目录失败: {}", e.getMessage());
        }
    }

    @Override
    public String getUrl() {
        String domain = properties.getDomain();
        if (StringUtils.isNotEmpty(domain)) {
            // 如果domain包含完整URL
            if (domain.startsWith(Constants.HTTPS) || domain.startsWith(Constants.HTTP)) {
                return domain;
            }
            // 否则根据isHttps拼接
            String header = OssConstant.IS_HTTPS.equals(properties.getIsHttps()) ? Constants.HTTPS : Constants.HTTP;
            return header + domain;
        }
        return localStorageConfig.getUrlPrefix();
    }

    @Override
    public String getConfigKey() {
        return configKey;
    }

    @Override
    public AccessPolicyType getAccessPolicy() {
        // 本地存储默认为public，所有文件通过静态资源映射直接访问
        return AccessPolicyType.PUBLIC;
    }

    @Override
    public boolean checkPropertiesSame(Object properties) {
        if (properties instanceof OssProperties) {
            return this.properties.equals(properties);
        }
        return false;
    }

    /**
     * 生成唯一的文件路径
     *
     * @param prefix 前缀
     * @param suffix 后缀
     * @return 文件路径
     */
    public String getPath(String prefix, String suffix) {
        String uuid = IdUtil.fastSimpleUUID();
        String datePath = DateUtils.datePath();
        String path = StringUtils.isNotEmpty(prefix)
            ? prefix + StringUtils.SLASH + datePath + StringUtils.SLASH + uuid
            : datePath + StringUtils.SLASH + uuid;
        return path + suffix;
    }

    /**
     * 移除URL前缀获取相对路径
     *
     * @param path 完整路径或URL
     * @return 相对路径
     */
    private String removeBaseUrl(String path) {
        String url = getUrl();
        if (path.startsWith(url)) {
            return path.substring(url.length()).replaceFirst("^" + StringUtils.SLASH, "");
        }
        // 如果是相对路径直接返回
        return path.replaceFirst("^" + StringUtils.SLASH, "");
    }

    /**
     * 获取本地存储根路径
     *
     * @return 根路径
     */
    public String getBasePath() {
        return basePath;
    }
}
