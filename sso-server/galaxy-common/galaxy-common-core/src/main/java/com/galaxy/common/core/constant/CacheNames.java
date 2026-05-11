package com.galaxy.common.core.constant;

/**
 * 缓存组名称常量
 * <p>
 * key 格式为 cacheNames#ttl#maxIdleTime#maxSize
 * <p>
 * ttl 过期时间 如果设置为0则不过期 默认为0
 * maxIdleTime 最大空闲时间 根据LRU算法清理空闲数据 如果设置为0则不检测 默认为0
 * maxSize 组最大长度 根据LRU算法清理溢出数据 如果设置为0则无限长 默认为0
 * <p>
 * 例子: test#60s、test#0#60s、test#0#1m#1000、test#1h#0#500
 *
 * @author galaxy
 */
public interface CacheNames {

    /**
     * 系统配置
     */
    String SYS_CONFIG = "sys_config";

    /**
     * 数据字典
     */
    String SYS_DICT = "sys_dict";

    /**
     * 数据字典类型
     */
    String SYS_DICT_TYPE = "sys_dict_type";

    /**
     * 客户端
     */
    String SYS_CLIENT = CacheConstants.GLOBAL_REDIS_KEY + "sys_client#30d";

    /**
     * 用户账户
     */
    String SYS_USER_NAME = "sys_user_name#30d";

    /**
     * 用户名称
     */
    String SYS_NICKNAME = "sys_nickname#30d";

    /**
     * 部门
     */
    String SYS_DEPT = "sys_dept#30d";

    /**
     * OSS内容
     */
    String SYS_OSS = "sys_oss#30d";

    /**
     * OSS配置
     */
    String SYS_OSS_CONFIG = CacheConstants.GLOBAL_REDIS_KEY + "sys_oss_config";

    /**
     * 在线用户
     */
    String ONLINE_TOKEN = "online_tokens";

    /**
     * 能源设备（按设备编码缓存）
     */
    String ENERGY_DEVICE = "energy_device#30d";

    /**
     * 设备型号数据点（按型号ID缓存）
     */
    String ENERGY_DEVICE_MODEL_POINT = "energy_device_model_point#30d";

    /**
     * 能源费用配置（全局缓存）
     */
    String ENERGY_COST_CONFIG = "energy_cost_config#1h";

    /**
     * 尖峰平谷时段配置（全局缓存）
     */
    String ENERGY_PEAK_VALLEY_CONFIG = "energy_peak_valley_config#1h";

    /**
     * 碳排放因子（全局缓存）
     */
    String ENERGY_CARBON_FACTOR = "energy_carbon_factor#1h";

    /**
     * 功率因数奖惩配置（全局缓存）
     */
    String ENERGY_POWER_FACTOR_REWARD = "energy_power_factor_reward#1h";

    /**
     * 设备最新读数（按设备ID缓存，不过期）
     */
    String LATEST_READING = "latest_reading";

    /**
     * 设备远程控制配置（按型号ID缓存）
     */
    String ENERGY_DEVICE_REMOTE_CONTROL = "energy_device_remote_control#1h";

}
