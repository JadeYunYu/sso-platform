package com.galaxy.common.core.constant;

import java.math.BigDecimal;

/**
 * 常量封装
 */
public class CommonConst {
    /**
     * 常量字符串 - 空字符串
     */
    public static final String EMPTY = "";
    /**
     * 双减号
     */
    public static final String DOUBLE_MINUS_SIGN = "--";
    /**
     * 百分比
     */
    public static final String PERCENTAGE = "%";
    /**
     * 字符串数字 -1
     */
    public static final String STR_NUMBER_MINUS_ONE = "-1";

    /**
     * 大写字母 M
     */
    public static final String WORD_M = "M";
    /**
     * 大写字母 Y
     */
    public static final String WORD_Y = "Y";
    /**
     * 大写字母 D
     */
    public static final String WORD_D = "D";
    /**
     * 数字 0
     */
    public static final int DIGIT_0 = 0;
    /**
     * 数字 1
     */
    public static final int DIGIT_1 = 1;
    /**
     * 数字 2
     */
    public static final int DIGIT_2 = 2;
    /**
     * 数字 3
     */
    public static final int DIGIT_3 = 3;
    /**
     * 数字 4
     */
    public static final int DIGIT_4 = 4;
    /**
     * 数字 5
     */
    public static final int DIGIT_5 = 5;
    /**
     * 数字 6
     */
    public static final int DIGIT_6 = 6;
    /**
     * 数字 7
     */
    public static final int DIGIT_7 = 7;
    /**
     * 数字 8
     */
    public static final int DIGIT_8 = 8;
    /**
     * 数字 9
     */
    public static final int DIGIT_9 = 9;
    /**
     * 数字 10
     */
    public static final int DIGIT_10 = 10;
    /**
     * 数字 11
     */
    public static final int DIGIT_11 = 11;
    /**
     * 数字 12
     */
    public static final int DIGIT_12 = 12;
    /**
     * 数字 13
     */
    public static final int DIGIT_13 = 13;
    /**
     * 数字 14
     */
    public static final int DIGIT_14 = 14;
    /**
     * 数字 15
     */
    public static final int DIGIT_15 = 15;
    /**
     * 数字 16
     */
    public static final int DIGIT_16 = 16;
    /**
     * 数字 23
     */
    public static final int DIGIT_23 = 23;
    /**
     * 数字 24
     */
    public static final int DIGIT_24 = 24;
    /**
     * 数字 30
     */
    public static final int DIGIT_30 = 30;
    /**
     * 数字 31
     */
    public static final int DIGIT_31 = 31;
    /**
     * 数字 32
     */
    public static final int DIGIT_32 = 32;
    /**
     * 数字 3600
     */
    public static final int DIGIT_3600 = 3600;
    /**
     * 数字 50
     */
    public static final int DIGIT_50 = 50;
    /**
     * 数字 59
     */
    public static final int DIGIT_59 = 59;
    /**
     * 数字 150
     */
    public static final int DIGIT_150 = 150;
    /**
     * 数字 100
     */
    public static final int DIGIT_100 = 100;
    /**
     * 数字 1000
     */
    public static final int DIGIT_1000 = 1000;
    /**
     * 数字 -1
     */
    public static final int DIGIT_MINUS_1 = -1;
    /**
     * 数字 -3
     */
    public static final int DIGIT_MINUS_3 = -3;


    /**
     * 数字 500
     */
    public static final int DIGIT_500 = 500;

    /**
     * 数字 10000
     */
    public static final int DIGIT_10000 = 10000;
    /**
     * 数字 100000000
     */
    public static final int DIGIT_100000000 = 100000000;
    /**
     * 最小值初始化
     */
    public static final double MIN_INIT_VALUE = -99;
    /**
     * DOUBLE 数字0.0
     */
    public static final Double DOUBLE_ZERO = 0.0;


    /**
     * 正常状态
     */
    public static final Integer STATUS_NORMAL = 0;

    /**
     * 禁用状态
     */
    public static final Integer STATUS_DISABLE = -1;

    /**
     * 删除标志
     */
    public static final Integer DEL_FLAG_1 = 1;

    /**
     * 未删除
     */
    public static final Integer DEL_FLAG_0 = 0;

    /**
     * 系统日志类型： 登录
     */
    public static final int LOG_TYPE_1 = 1;

    /**
     * 系统日志类型： 操作
     */
    public static final int LOG_TYPE_2 = 2;

    /**
     * 操作日志类型： 查询
     */
    public static final int OPERATE_TYPE_1 = 1;

    /**
     * 操作日志类型： 添加
     */
    public static final int OPERATE_TYPE_2 = 2;

    /**
     * 操作日志类型： 更新
     */
    public static final int OPERATE_TYPE_3 = 3;

    /**
     * 操作日志类型： 删除
     */
    public static final int OPERATE_TYPE_4 = 4;

    /**
     * 操作日志类型： 倒入
     */
    public static final int OPERATE_TYPE_5 = 5;

    /**
     * 操作日志类型： 导出
     */
    public static final int OPERATE_TYPE_6 = 6;

    /**
     * 百分之0
     */
    public static final String PERCENTAGE_ZERO = "0.00%";

    /**
     * 百分号
     */
    public static final String PERCENTAGE_FLAG = "%";

    /**
     * 保留两位小数
     */
    public static final String KEEP_TWO_DECIMAL = "%.2f";

    /**
     * 租户1
     */
    public static final int TENANT_1 = 1;




    /**
     * {@code 500 Server Error} (HTTP/1.0 - RFC 1945)
     */
    public static final Integer SC_INTERNAL_SERVER_ERROR_500 = 500;
    /**
     * {@code 200 OK} (HTTP/1.0 - RFC 1945)
     */
    public static final Integer SC_OK_200 = 200;

    /**
     * 访问权限认证未通过 510
     */
    public static final Integer SC_JEECG_NO_AUTHZ = 510;

    /**
     * 登录用户Shiro权限缓存KEY前缀
     */
    public static String PREFIX_USER_SHIRO_CACHE = "shiro:cache:org.jeecg.config.shiro.ShiroRealm.authorizationCache:";
    /**
     * 登录用户Token令牌缓存KEY前缀
     */
    public static final String PREFIX_USER_TOKEN = "user:token:";

    /**
     * 唯一登录登录用户Token令牌缓存KEY前缀
     */
    public static final String PREFIX_ONLY_USER_TOKEN = "only:user:token:";

    /**
     * 唯一登录登录被离线后标识前缀
     */
    public static final String PREFIX_ONLY_USER_SINGLE_TOKEN = "prefix_only_user_single_token_";

    /**
     * 登录用户租户redis缓存信息名称
     */
    public static final String PREFIX_TENANT_INFO_NAME = "sys:tenant:name:";

    /**
     * Token缓存时间：3600秒即一小时
     */
    public static final int TOKEN_EXPIRE_TIME = 3600;

    /**
     * 表单设计器新增 Flag
     */
    public static final String DESIGN_FORM_URL_TYPE_ADD = "add";
    /**
     * 表单设计器修改 Flag
     */
    public static final String DESIGN_FORM_URL_TYPE_EDIT = "edit";
    /**
     * 表单设计器详情 Flag
     */
    public static final String DESIGN_FORM_URL_TYPE_DETAIL = "detail";
    /**
     * 表单设计器复用数据 Flag
     */
    public static final String DESIGN_FORM_URL_TYPE_REUSE = "reuse";
    /**
     * 表单设计器编辑 Flag （已弃用）
     */
    public static final String DESIGN_FORM_URL_TYPE_VIEW = "view";
  /**
     * 文件外链接有效天数
     */
    public static final Integer UPLOAD_EFFECTIVE_DAYS = 1;

    /**
     * sys_user 表 username 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_SYS_USER_USERNAME = "uniq_sys_user_username";
    /**
     * sys_user 表 work_no 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_SYS_USER_WORK_NO = "uniq_sys_user_work_no";
    /**
     * sys_user 表 phone 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_SYS_USER_PHONE = "uniq_sys_user_phone";
    /**
     * sys_user 表 email 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_SYS_USER_EMAIL = "uniq_sys_user_email";
    /**
     * sys_quartz_job 表 job_class_name 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_JOB_CLASS_NAME = "uniq_job_class_name";
    /**
     * sys_position 表 code 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_CODE = "uniq_code";
    /**
     * sys_role 表 code 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_SYS_ROLE_CODE = "uniq_sys_role_role_code";
    /**
     * sys_depart 表 code 唯一键索引
     */
    public static final String SQL_INDEX_UNIQ_DEPART_ORG_CODE = "uniq_depart_org_code";
    /**
     * 在线聊天 是否为默认分组
     */
    public static final String IM_DEFAULT_GROUP = "1";
    /**
     * 在线聊天 图片文件保存路径
     */
    public static final String IM_UPLOAD_CUSTOM_PATH = "imfile";
    /**
     * 在线聊天 用户状态
     */
    public static final String IM_STATUS_ONLINE = "online";

    /**
     * 在线聊天 SOCKET消息类型
     */
    public static final String IM_SOCKET_TYPE = "chatMessage";

    /**
     * 在线聊天 是否开启默认添加好友 1是 0否
     */
    public static final String IM_DEFAULT_ADD_FRIEND = "1";

    /**
     * 在线聊天 用户好友缓存前缀
     */
    public static final String IM_PREFIX_USER_FRIEND_CACHE = "sys:cache:im:im_prefix_user_friend_";

    /**
     * 公文文档上传自定义路径
     */
    public static final String UPLOAD_CUSTOM_PATH_OFFICIAL = "officialdoc";
    /**
     * 公文文档下载自定义路径
     */
    public static final String DOWNLOAD_CUSTOM_PATH_OFFICIAL = "officaldown";

    /**
     * WPS存储值类别(1 code文号 2 text（WPS模板还是公文发文模板）)
     */
    public static final String WPS_TYPE_1 = "1";
    public static final String WPS_TYPE_2 = "2";


    public final static String X_ACCESS_TOKEN = "X-Access-Token";
    public final static String X_SIGN = "X-Sign";
    public final static String X_TIMESTAMP = "X-TIMESTAMP";
    public final static String TOKEN_IS_INVALID_MSG = "Token失效，请重新登录!";
    public final static String TOKEN_IS_SINGLE_MSG = "您已经在其他地方登录!";

    /**
     * 多租户 请求头
     */
    public final static String TENANT_ID = "tenant-id";

    /**
     * 微服务读取配置文件属性 服务地址
     */
    public final static String CLOUD_SERVER_KEY = "spring.cloud.nacos.discovery.server-addr";

    public static final String WHERE = "WHERE";
    public static final String ADMIN = "admin";
    public static final String ADMIN_NAME = "管理员";
    public static final String LOCAL_IP = "127.0.0.1";


    /**
     * 启动
     */
    public static final String START = "启动";


}
