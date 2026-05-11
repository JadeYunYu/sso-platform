package com.galaxy.common.oss.core;

import com.galaxy.common.oss.entity.UploadResult;
import com.galaxy.common.oss.enums.AccessPolicyType;

import java.io.File;
import java.io.InputStream;
import java.time.Duration;
import java.util.function.Consumer;

/**
 * 文件存储客户端接口
 * 支持多种存储方式：OSS云存储、本地存储等
 *
 * @author galaxy
 */
public interface FileStorageClient {

    /**
     * 上传文件
     *
     * @param filePath    本地文件路径
     * @param key         存储键
     * @param md5Digest   MD5哈希值（可选）
     * @param contentType 内容类型
     * @return 上传结果
     */
    UploadResult upload(java.nio.file.Path filePath, String key, String md5Digest, String contentType);

    /**
     * 上传 InputStream
     *
     * @param inputStream 输入流
     * @param key         存储键
     * @param length      流长度
     * @param contentType 内容类型
     * @return 上传结果
     */
    UploadResult upload(InputStream inputStream, String key, Long length, String contentType);

    /**
     * 上传 byte[] 数据
     *
     * @param data        字节数组
     * @param suffix      文件后缀
     * @param contentType 内容类型
     * @return 上传结果
     */
    UploadResult uploadSuffix(byte[] data, String suffix, String contentType);

    /**
     * 上传 InputStream（自动生成key）
     *
     * @param inputStream 输入流
     * @param suffix      文件后缀
     * @param length      流长度
     * @param contentType 内容类型
     * @return 上传结果
     */
    UploadResult uploadSuffix(InputStream inputStream, String suffix, Long length, String contentType);

    /**
     * 上传文件（自动生成key）
     *
     * @param file   文件
     * @param suffix 文件后缀
     * @return 上传结果
     */
    UploadResult uploadSuffix(File file, String suffix);

    /**
     * 下载文件到输出流
     *
     * @param key      存储键
     * @param out      输出流
     * @param consumer 内容长度消费者
     */
    void download(String key, java.io.OutputStream out, Consumer<Long> consumer);

    /**
     * 删除文件
     *
     * @param path 文件路径
     */
    void delete(String path);

    /**
     * 获取访问URL
     *
     * @return 访问URL
     */
    String getUrl();

    /**
     * 获取配置Key
     *
     * @return 配置Key
     */
    String getConfigKey();

    /**
     * 获取访问策略类型
     *
     * @return 访问策略类型
     */
    AccessPolicyType getAccessPolicy();

    /**
     * 检查配置是否相同
     *
     * @param properties 配置属性
     * @return 是否相同
     */
    boolean checkPropertiesSame(Object properties);

    /**
     * 生成临时访问URL（用于私有桶类型）
     * 默认实现返回文件原始URL，适用于公开访问的存储
     *
     * @param fileName 文件名
     * @param duration 临时URL有效期
     * @return 临时访问URL
     */
    default String createPresignedGetUrl(String fileName, Duration duration) {
        return getUrl() + "/" + fileName;
    }
}