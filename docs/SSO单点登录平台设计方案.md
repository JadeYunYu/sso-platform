# SSO单点登录平台详细设计方案

## Context

本项目为JMC（江门市国资委）SSO单点登录平台，已完成基础架构搭建：

### 技术架构
- **后端 (sso-server)**: Spring Boot 3.5.10 + Java 17，基于Galaxy框架的Maven多模块结构
- **前端 (sso-web)**: Vue 3.5 + Vite 6.4 + Element Plus 2.13 + Pinia 3.0，pnpm workspace多包结构
- **认证框架**: Sa-Token 1.44 (JWT模式) + MyBatis-Plus 3.5.16 + Redisson 3.52

### 已实现功能
- CAS为主协议 + OAuth2辅助（协议实现待完善）
- MFA预留接口（短信/企微/钉钉/TOTP），暂不实现具体功能
- 用户同步优先使用Webhook
- 两个独立前端：管理后台 (sso-admin-web) + 用户端 (sso-user-web)
- 共享模块 (sso-shared)：API、组件、工具、Composables

### 功能模块
- **管理后台**: 用户管理、组织管理、应用管理、角色授权、审计日志
- **用户端**: 个人信息管理、我的应用列表、登录历史/会话管理

---

## 现有架构分析

### 后端模块结构
| 模块 | 文件路径 | 说明 |
|------|----------|------|
| galaxy-admin | sso-server/galaxy-admin/ | 主应用入口，启动类 |
| galaxy-common-core | sso-server/galaxy-common/galaxy-common-core/ | 核心工具、常量、异常、DTO、事件、枚举 |
| galaxy-common-mybatis | sso-server/galaxy-common/galaxy-common-mybatis/ | MyBatis-Plus配置、数据权限 |
| galaxy-common-redis | sso-server/galaxy-common/galaxy-common-redis/ | Redis/Redisson配置 |
| galaxy-common-security | sso-server/galaxy-common/galaxy-common-security/ | Sa-Token认证、LoginHelper |
| galaxy-common-support | sso-server/galaxy-common/galaxy-common-support/ | Excel、文件上传、短信支持 |
| galaxy-common-web | sso-server/galaxy-common/galaxy-common-web/ | Web工具、异常处理 |
| galaxy-system | sso-server/galaxy-modules/galaxy-system/ | 用户、部门、角色、客户端管理 |
| galaxy-sso | sso-server/galaxy-modules/galaxy-sso/ | SSO协议(CAS/OAuth2)、应用管理、Webhook同步 |

### 前端模块结构
| 模块 | 文件路径 | 说明 |
|------|----------|------|
| sso-shared | sso-web/sso-shared/ | 共享模块：API、组件、工具、Composables |
| sso-admin-web | sso-web/sso-admin-web/ | 管理后台前端（端口3001） |
| sso-user-web | sso-web/sso-user-web/ | 用户端前端（端口3000） |

### 可复用组件
| 组件 | 文件路径 | 说明 |
|------|----------|------|
| IAuthStrategy | galaxy-system/.../service/IAuthStrategy.java | 策略模式接口，支持新增认证策略 |
| LoginHelper | galaxy-common-security/.../LoginHelper.java | Sa-Token登录辅助类 |
| SysClientVo | galaxy-system/.../domain/vo/SysClientVo.java | 客户端管理，已有clientId/clientSecret |
| useSso | sso-shared/src/composables/useSso.js | SSO流程Composable |
| usePermission | sso-shared/src/composables/usePermission.js | 权限检查Composable |
| auth utils | sso-shared/src/utils/auth.js | Token/TGT管理工具 |

---

## 一、系统架构设计

### 1.1 整体架构图

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           SSO 平台                                            │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │                      SSO Server（后端服务）                              │  │
│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌────────────────┐ │  │
│  │  │ CAS Protocol│  │OAuth2 Protocol│ │ 认证引擎    │  │ 用户同步引擎   │ │  │
│  │  │ (主协议)    │  │ (辅助协议)    │ │(含MFA预留)  │  │ (Webhook优先) │ │  │
│  │  └─────────────┘  └─────────────┘  └─────────────┘  └────────────────┘ │  │
│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌────────────────┐ │  │
│  │  │ 用户中心    │  │ 组织中心    │  │ 应用管理    │  │ 角色权限中心   │ │  │
│  │  └─────────────┘  └─────────────┘  └─────────────┘  └────────────────┘ │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
│                                                                              │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │                      SSO 前端（pnpm workspace）                          │  │
│  │  ┌─────────────────┐  ┌─────────────────┐  ┌───────────────────────┐   │  │
│  │  │   sso-shared    │  │   sso-admin-web │  │   sso-user-web        │   │  │
│  │  │   （共享模块）   │  │   （管理后台）   │  │   （用户端）          │   │  │
│  │  └─────────────────┘  └─────────────────┘  └───────────────────────┘   │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                      │
                    ┌─────────────────┼─────────────────┐
                    ↓                 ↓                 ↓
            ┌──────────────┐  ┌──────────────┐  ┌──────────────┐
            │ 能碳系统      │  │ OA系统       │  │ 其他业务系统 │
            │ (SSO接入)     │  │ (SSO接入)    │  │             │
            └──────────────┘  └──────────────┘  └──────────────┘
```

### 1.2 模块划分

| 模块 | 类型 | 功能 | 说明 |
|------|------|------|------|
| sso-server | 后端 | SSO核心服务 | Spring Boot 3.5 + Sa-Token，CAS + OAuth2协议实现 |
| sso-shared | 前端共享 | 共享模块 | API、组件、工具、Composables、样式 |
| sso-admin-web | 前端 | 管理后台 | Vue 3 + Element Plus，用户/组织/应用/角色管理、审计日志 |
| sso-user-web | 前端 | 用户端 | Vue 3 + Element Plus，个人信息、应用列表、登录历史 |
| sso-sdk | SDK | 接入工具包 | Java SDK + JavaScript SDK（待实现） |

---

## 二、项目目录结构

### 2.1 后端目录结构（已实现）

```
jmc-sso/
├── sso-server/                            # SSO后端服务（Spring Boot 3.5）
│   ├── pom.xml                            # 父POM，版本管理
│   ├── galaxy-admin/                      # 主应用入口
│   │   ├── pom.xml
│   │   ├── Dockerfile
│   │   └ src/main/
│   │       ├── java/com/galaxy/
│   │       │   └ GalaxyApplication.java  # 启动类
│   │       └ resources/
│   │           ├── application.yml        # 主配置
│   │           ├── application-dev.yml    # 开发环境
│   │           ├── application-prod.yml   # 生产环境
│   │           └ banner.txt
│   │           └ i18n/                   # 国际化
│   ├── galaxy-common/                     # 公共模块
│   │   ├── pom.xml
│   │   ├── galaxy-common-core/            # 核心模块 ✓
│   │   │   └── src/main/java/com/galaxy/common/core/
│   │   │       ├── enums/                 # 枚举类 ✓
│   │   │       │   ├── EventType.java     # 事件类型枚举
│   │   │       │   └ ResourceType.java    # 资源类型枚举
│   │   │       └ event/                   # 事件类 ✓
│   │   │       │   └ SsoSyncEvent.java    # SSO同步事件
│   │   │       ├── constant/              # 常量类
│   │   │       ├── exception/             # 异常类
│   │   │       ├── domain/                # DTO
│   │   │       └ utils/                  # 工具类
│   │   │       └── service/               # 服务接口
│   │   ├── galaxy-common-mybatis/         # MyBatis-Plus模块
│   │   ├── galaxy-common-redis/           # Redis模块
│   │   ├── galaxy-common-security/        # 安全认证模块
│   │   ├── galaxy-common-support/         # 支持模块
│   │   └ galaxy-common-web/              # Web模块
│   └── galaxy-modules/                    # 业务模块
│       ├── pom.xml
│       ├── galaxy-system/                 # 系统管理模块（用户/部门/角色） ✓
│       │   └── src/main/java/com/galaxy/system/
│       │       ├── service/impl/
│       │       │   ├── SysUserServiceImpl.java # 发布用户事件
│       │       │   └ SysDeptServiceImpl.java # 发布部门事件
│       │       └ listener/
│       │       │   └ UserActionListener.java # 用户行为监听
│       │       └ controller/             # 用户/部门/角色控制器
│       │       └ domain/                 # 实体类
│       │       └ mapper/                 # Mapper接口
│       └ galaxy-sso/                      # SSO单点登录模块 ✓
│           ├── pom.xml                    # 模块依赖配置
│           └── src/main/java/com/galaxy/sso/
│               ├── config/                # 配置类 ✓
│               │   ├── SsoConfig.java     # SSO模块配置
│               │   ├── CasProperties.java # CAS配置属性
│               │   └ OAuth2Properties.java # OAuth2配置属性
│               ├── constant/              # 常量类 ✓
│               │   └ SsoConstants.java    # SSO常量
│               ├── controller/            # 控制器 ✓
│               │   ├── cas/               # CAS协议端点
│               │   │   ├── CasLoginController.java
│               │   │   ├── CasValidateController.java
│               │   │   └ CasLogoutController.java
│               │   ├── oauth2/            # OAuth2协议端点
│               │   │   ├── OAuth2AuthorizeController.java
│               │   │   ├── OAuth2TokenController.java
│               │   │   └ OAuth2DiscoveryController.java
│               │   └ SsoLoginController.java # SSO统一登录
│               │   └ SsoAuthLogController.java # 认证日志管理
│               ├── domain/                # 实体类 ✓
│               │   ├── SsoApp.java        # SSO应用实体
│               │   ├── SsoWebhookLog.java # Webhook推送日志实体
│               │   ├── SsoAuthLog.java    # 认证日志实体
│               │   ├── bo/                # 业务对象
│               │   │   ├── SsoAppBo.java
│               │   │   ├── SsoWebhookLogBo.java
│               │   │   └ SsoAuthLogBo.java
│               │   └ vo/                  # 视图对象
│               │   │   ├── SsoAppVo.java
│               │   │   ├── SsoWebhookLogVo.java
│               │   │   └ SsoAuthLogVo.java
│               │   └ dto/                 # 数据传输对象
│               │   │   └ RequestInfo.java # 请求信息DTO
│               ├── listener/              # 事件监听器 ✓
│               │   └ WebhookEventListener.java # Webhook事件监听
│               ├── mapper/                # Mapper接口 ✓
│               │   ├── SsoAppMapper.java
│               │   ├── SsoWebhookLogMapper.java
│               │   └ SsoAuthLogMapper.java
│               ├── service/               # 服务接口 ✓
│               │   ├── TicketService.java         # Ticket管理
│               │   ├── CasService.java            # CAS协议服务
│               │   ├── OAuth2Service.java         # OAuth2协议服务
│               │   ├── WebhookService.java        # Webhook同步服务
│               │   ├── ISsoAppService.java        # 应用管理服务
│               │   ├── ISsoWebhookLogService.java # Webhook日志服务
│               │    ISsoAuthLogService.java       # 认证日志服务
│               │   ├── strategy/          # 认证策略
│               │   │   └ AuthStrategy.java
│               │   └── impl/               # 服务实现
│               │       ├── CasServiceImpl.java
│               │       ├── OAuth2ServiceImpl.java
│               │       ├── WebhookServiceImpl.java
│               │       ├── SsoWebhookLogServiceImpl.java
│               │       └ SsoAuthLogServiceImpl.java
│               └── resources/mapper/      # Mapper XML ✓
│                   ├── SsoAppMapper.xml
│                   ├── SsoWebhookLogMapper.xml
│                   └ SsoAuthLogMapper.xml
└── sso-web/                               # SSO前端（Vue 3 + Vite）
    ├── package.json                       # 根package.json
    ├── pnpm-workspace.yaml                # pnpm workspace配置
    ├── pnpm-lock.yaml
    ├── sso-shared/                        # 共享模块
    ├── sso-admin-web/                     # 管理后台前端（端口3001）
    └ sso-user-web/                       # 用户端前端（端口3000）
```

### 2.2 后端技术栈版本

| 技术 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 3.5.10 | 后端框架 |
| Java | 17 | JDK版本 |
| Sa-Token | 1.44.0 | 认证框架 |
| MyBatis-Plus | 3.5.16 | ORM框架 |
| Redisson | 3.52.0 | Redis客户端 |
| Hutool | 5.8.43 | Java工具库 |
| Lock4j | 2.2.7 | 分布式锁 |
| ip2region | 3.3.2 | IP地址定位 |
| SMS4j | 3.3.5 | 短信发送 |
| JustAuth | 1.16.7 | 第三方登录 |
| weixin-java | 4.6.0 | 企业微信SDK |

### 2.3 前端技术栈版本

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.5.26 | 前端框架 |
| Vite | 6.4.1 | 构建工具 |
| Element Plus | 2.13.1 | UI组件库 |
| Pinia | 3.0.4 | 状态管理 |
| Vue Router | 4.6.4 | 路由管理 |
| Axios | 1.13.2 | HTTP请求 |
| js-cookie | 3.0.5 | Cookie管理 |
| @vueuse/core | 14.1.0 | Vue工具库 |
| dayjs | 1.11.19 | 日期处理 |
| sass-embedded | 1.97.2 | CSS预处理器 |

---

## 三、CAS协议详细设计

### 3.1 协议架构概述

CAS（Central Authentication Service）协议是本SSO平台的核心认证协议。根据协议规范，CAS系统分为两类角色：

| 角色 | 说明 | 本项目对应 |
|------|------|-----------|
| CAS Server | 提供登录页面和票据验证服务 | sso-server |
| CAS Client | 业务应用，验证票据需由**后端**发起 | 外部业务系统、sso-admin-web |

**关键协议原则**：
- **ST（Service Ticket）验证必须由客户端后端发起**，不能由前端直接调用
- CAS Client SDK（如 Java CAS Client）期望调用 `/cas/serviceValidate` 端点
- 前后端分离应用需要提供"客户端后端接口"供前端调用

### 3.2 CAS端点分类

#### 3.2.1 CAS Server标准端点（供外部应用后端调用）

| 端点 | URL | 方法 | 返回格式 | 调用方 | 功能 |
|------|-----|------|---------|--------|------|
| 登录 | `/cas/login` | GET/POST | HTML重定向 | 用户浏览器 | CAS登录页面 |
| 验证(CAS2.0) | `/cas/serviceValidate` | GET | XML | **客户端后端** | Ticket验证 |
| 验证(CAS3.0) | `/cas/p3/serviceValidate` | GET | XML | **客户端后端** | 扩展验证 |
| 注销 | `/cas/logout` | GET/POST | 重定向 | 用户浏览器 | 单点登出 |
| 代理 | `/cas/proxy` | GET | XML | 客户端后端 | 代理票据获取 |
| 代理验证 | `/cas/proxyValidate` | GET | XML | 客户端后端 | 代理票据验证 |

**标准验证流程**：
```
外部业务应用（使用 CAS Client SDK）
         │
         │  1. 用户访问 → 检测未登录 → 重定向到 /cas/login?service=xxx
         ↓
用户浏览器 → CAS Server 登录页 → 输入账号密码 → 认证成功
         │
         │  2. CAS Server 生成 ST → 重定向回业务应用（带ticket参数）
         ↓
业务应用前端 → 收到 ticket → 请求【自己的后端】
         │
         │  3. 业务应用【后端】调用 /cas/serviceValidate?ticket=ST&service=URL
         ↓
CAS Server → 验证 ticket → 返回 XML 用户信息
         │
         │  4. 业务应用后端解析 XML → 创建本地 Session → 返回前端 token
         ↓
业务应用前端 → 存储 token → 登录成功
```

#### 3.2.2 内部客户端后端接口（供前端应用调用）

sso-admin-web、sso-user-web 等内部前端应用，其后端恰好是 sso-server，因此需要特殊处理：

| 端点 | URL | 方法 | 返回格式 | 调用方 | 内部实现 |
|------|-----|------|---------|--------|---------|
| Ticket验证 | `/sso/ticket/validate` | POST | JSON+Token | 前端 | `ticketService.validateSt()` + 生成Sa-Token |

**内部接口与标准接口的关系**：
```
┌─────────────────────────────────────────────────────────────────────────┐
│                         sso-server                                       │
│                                                                          │
│  ┌────────────────────────────┐    ┌─────────────────────────────────┐  │
│  │ /cas/serviceValidate       │    │ /sso/ticket/validate            │  │
│  │ (标准CAS Server端点)        │    │ (客户端后端接口)                 │  │
│  │                            │    │                                 │  │
│  │ 返回: XML格式用户信息       │    │ 返回: JSON + Sa-Token Token     │  │
│  │ 调用方: 外部应用后端        │    │ 调用方: 内部前端(sso-admin-web) │  │
│  │                            │    │                                 │  │
│  │ ┌────────────────────────┐ │    │ ┌───────────────────────────┐   │  │
│  │ │ ticketService          │ │    │ │ ticketService             │   │  │
│  │ │ .validateSt()          │ │    │ │ .validateSt()             │   │  │
│  │ │ (共享验证逻辑)          │ │    │ │ (共享验证逻辑)             │   │  │
│  │ └────────────────────────┘ │    │ └───────────────────────────┘   │  │
│  └────────────────────────────┘    └─────────────────────────────────┘  │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

**核心代码共享**：
```java
// CasServiceImpl.java - 标准CAS验证端点
@GetMapping("/cas/serviceValidate")
public String serviceValidate(String ticket, String service) {
    CasValidationResult result = ticketService.validateSt(ticket, service);
    return buildSuccessXml(result);  // 返回 XML
}

// SsoLoginServiceImpl.java - 内部客户端接口
@PostMapping("/sso/ticket/validate")
public SsoLoginVo validateTicketForFrontend(String ticket, String service) {
    CasValidationResult result = ticketService.validateSt(ticket, service);  // 共享验证逻辑
    // ... 生成 Sa-Token token
    loginVo.setAccessToken(StpUtil.getTokenValue());
    return loginVo;  // 返回 JSON + Token
}
```

### 3.3 CAS认证流程

#### 3.3.1 第三方应用接入流程（标准CAS协议）

```
┌─────────┐                              ┌─────────────┐                    ┌─────────────┐
│  用户   │                              │  业务系统   │                    │  SSO Server │
│         │                              │  (有后端)   │                    │ (CAS Server)│
└────┬────┘                              └──────┬──────┘                    └──────┬──────┘
     │  1. 访问业务系统                          │                                  │
     │─────────────────────────────────────────→│                                  │
     │                                          │                                  │
     │  2. 检测未登录，重定向到CAS               │                                  │
     │←─────────────────────────────────────────│                                  │
     │      Location: /cas/login?service=URL    │                                  │
     │                                          │                                  │
     │  3. 显示CAS登录页面                       │                                  │
     │─────────────────────────────────────────────────────────────────────────→│
     │                                          │                                  │
     │  4. 用户输入账号密码                      │                                  │
     │─────────────────────────────────────────────────────────────────────────→│
     │                                          │                                  │
     │  5. 认证成功，生成TGT + ST                │                                  │
     │←─────────────────────────────────────────────────────────────────────────│
     │      Location: business-url?ticket=ST    │                                  │
     │                                          │                                  │
     │                                          │  6. 业务系统【后端】验证Ticket    │
     │                                          │──────────────────────────────────→│
     │                                          │  GET /cas/serviceValidate        │
     │                                          │  ?ticket=ST&service=URL          │
     │                                          │                                  │
     │                                          │  7. 返回XML用户信息               │
     │                                          │←──────────────────────────────────│
     │                                          │                                  │
     │  8. 创建本地会话，返回Token               │                                  │
     │←─────────────────────────────────────────│                                  │
     │                                          │                                  │
```

**Java CAS Client SDK 接入示例**：
```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.jasig.cas.client</groupId>
    <artifactId>cas-client-core</artifactId>
    <version>3.6.2</version>
</dependency>
```

```yaml
# application.yml
cas:
  server-url-prefix: https://sso.jmc.com/cas
  server-login-url: https://sso.jmc.com/cas/login
  client-host-url: https://app.example.com

# CAS Client 自动处理：
# 1. 检测未登录 → 重定向到 CAS 登录页
# 2. 收到 ticket → 后端调用 /cas/serviceValidate 验证
# 3. 验证成功 → 创建本地 Session
```

#### 3.3.2 内部前端应用接入流程（前后端分离）

```
┌─────────┐                              ┌─────────────┐                    ┌─────────────┐
│  用户   │                              │sso-admin-web│                    │  SSO Server │
│         │                              │  (前端)     │                    │(既是Server  │
└────┬────┘                              └──────┬──────┘                    │又是Client) │
     │  1. 访问管理后台                          │                          └──────┬──────┘
     │─────────────────────────────────────────→│                                  │
     │                                          │                                  │
     │  2. 路由守卫检测未登录                     │                                  │
     │←─────────────────────────────────────────│                                  │
     │      重定向到 sso-user-web 登录页         │                                  │
     │                                          │                                  │
     │  3. 在 sso-user-web 登录                  │                                  │
     │─────────────────────────────────────────────────────────────────────────→│
     │                                          │                                  │
     │  4. 登录成功，生成TGT + ST                 │                                  │
     │←─────────────────────────────────────────────────────────────────────────│
     │      重定向回 sso-admin-web?ticket=ST     │                                  │
     │                                          │                                  │
     │                                          │  5. 前端请求客户端后端接口        │
     │                                          │──────────────────────────────────→│
     │                                          │  POST /sso/ticket/validate       │
     │                                          │  {ticket, service, clientId}     │
     │                                          │                                  │
     │                                          │  6. 返回JSON + Sa-Token Token    │
     │                                          │←──────────────────────────────────│
     │                                          │                                  │
     │  7. 前端存储Token，清理URL                │                                  │
     │←─────────────────────────────────────────│                                  │
     │                                          │                                  │
```

**前端路由守卫处理**：
```javascript
// router/index.js - sso-admin-web
router.beforeEach(async (to, from, next) => {
  // 1. 首先检查 URL 中是否有 ticket 参数
  const ticket = urlParams.get('ticket')
  if (ticket) {
    // 调用客户端后端接口验证 ticket
    const response = await validateTicketLogin({
      ticket, service: window.location.origin, clientId: 'sso-admin-web'
    })
    if (response.code === 200) {
      setToken(response.data.accessToken)
      setTgt(response.data.tgtId)
      // 清理 URL 参数，继续访问
      next({ path: to.path, replace: true })
    }
  }

  // 2. 检查是否已登录（有 token 和 tgt）
  if (hasToken && hasTgt) {
    next()  // 已登录，放行
  } else {
    // 未登录，重定向到统一登录页
    window.location.href = `${ssoLoginUrl}?service=${encodeURIComponent(currentUrl)}`
  }
})
```

### 3.4 Ticket类型设计

| Ticket类型 | 前缀 | 格式 | 有效期 | 说明 |
|------------|------|------|--------|------|
| Service Ticket | ST- | ST-{uuid}-{timestamp} | 10秒 | 服务票据，一次性使用 |
| Ticket Granting Ticket | TGT- | TGT-{uuid}-{userId} | 2小时 | 登录票据，存储会话 |
| Proxy Ticket | PT- | PT-{uuid}-{timestamp} | 10秒 | 代理票据（预留） |
| Proxy Granting Ticket | PGT- | PGT-{uuid}-{userId} | 2小时 | 代理授权票据（预留） |

### 3.4 Ticket存储策略

```java
// Redis存储结构
// TGT存储：sso:tgt:{tgtId} -> {userId, username, createTime, authLevel, mfaMethods}
// ST存储：sso:st:{stId} -> {userId, username, serviceUrl, createTime, used}
// TGT关联用户：sso:tgt:user:{userId} -> {tgtIdSet}

// 有效期配置
tgt-expire: 7200      # 2小时
st-expire: 10         # 10秒
pgt-expire: 7200      # 2小时（预留）
```

### 3.5 CAS响应格式（CAS 2.0 XML）

```xml
<!-- 成功响应 -->
<cas:serviceResponse xmlns:cas="http://www.yale.edu/tp/cas">
    <cas:authenticationSuccess>
        <cas:user>zhangsan</cas:user>
        <cas:attributes>
            <cas:userId>1001</cas:userId>
            <cas:realName>张三</cas:realName>
            <cas:deptId>101</cas:deptId>
            <cas:deptName>技术部</cas:deptName>
            <cas:email>zhangsan@jmc.com</cas:email>
            <cas:phone>13800138000</cas:phone>
            <cas:authLevel>L2</cas:authLevel>
            <cas:authTime>2026-04-27T10:30:00Z</cas:authTime>
            <cas:roles>admin,user</cas:roles>
        </cas:attributes>
    </cas:authenticationSuccess>
</cas:serviceResponse>

<!-- 失败响应 -->
<cas:serviceResponse xmlns:cas="http://www.yale.edu/tp/cas">
    <cas:authenticationFailure code="INVALID_TICKET">
        Ticket ST-xxx-xxx 不存在或已过期
    </cas:authenticationFailure>
</cas:serviceResponse>
```

---

## 四、前后端分离SSO登录流程设计

### 4.1 架构概述

本SSO平台采用前后端分离架构，主要组件：

| 组件 | 说明 | 端口/域名 |
|------|------|----------|
| sso-server | SSO服务端 + 业务API服务端 | 8080 |
| sso-user-web | 统一登录前端（用户端） | 3000 |
| sso-admin-web | 管理后台前端 | 3001 |
| 其他业务应用 | 如能碳系统等 | 各自端口 |

**关键设计决策：**

1. **TGT存储位置**：TGT核心数据存储在SSO Server的Redis中，不依赖前端Cookie共享
2. **前端存储TGT ID**：前端localStorage存储TGT ID引用，用于状态检查
3. **跳转地址配置**：由前端环境变量配置，不增加后端负担

### 4.2 TGT存储与状态感知

#### TGT存储策略

```
┌─────────────────────────────────────────────────────────────┐
│                     SSO Server (Redis)                       │
│                                                              │
│  TGT存储：sso:tgt:{tgtId} → {userId, username, ...}          │
│  ST存储：sso:st:{stId} → {userId, tgtId, serviceUrl, ...}    │
│                                                              │
│  前端不直接存储TGT数据，只存储TGT ID引用                       │
└─────────────────────────────────────────────────────────────┘
```

#### 为什么不使用Cookie共享？

| 方案 | 问题 |
|------|------|
| Cookie共享（同父域名） | 业务应用可能部署在不同域名，无法共享Cookie |
| Cookie跨域 | 安全风险，浏览器限制 |

**正确方案**：前端localStorage存储TGT ID，通过请求参数传递给后端验证。

### 4.3 统一登录接口设计

| 接口 | URL | 方法 | 功能 |
|------|-----|------|------|
| 状态检查 | `/sso/check` | GET | 检查TGT是否有效，判断登录状态 |
| 统一登录 | `/sso/login` | POST | 登录认证，创建TGT，返回ST跳转 |
| Ticket验证 | `/sso/ticket/validate` | POST | 验证ST，创建本地会话，返回Token |
| 统一登出 | `/sso/logout` | POST | 销毁TGT和本地会话 |

### 4.4 单点登录完整流程

```
┌──────────────────────────────────────────────────────────────────────────────────┐
│                              SSO 单点登录完整流程                                  │
└──────────────────────────────────────────────────────────────────────────────────┘

用户访问 sso-admin-web (localhost:3001)
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤1: 前端路由守卫检查                                              │
│                                                                     │
│  sso-admin-web 前端:                                                │
│  - 检查 localStorage/Cookie 是否有 token                           │
│  - 无 token → 未登录，准备跳转                                      │
└─────────────────────────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤2: 跳转到统一登录页                                              │
│                                                                     │
│  前端跳转:                                                           │
│  window.location.href = VITE_SSO_LOGIN_URL + ?service=当前URL       │
│                                                                     │
│  例如: localhost:3000/login?service=localhost:3001                 │
└─────────────────────────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤3: sso-user-web 检查登录状态                                     │
│                                                                     │
│  sso-user-web 前端:                                                 │
│  - 从 localStorage 获取 tgtId                                       │
│  - 调用后端 /sso/check?tgtId=xxx&service=localhost:3001             │
└─────────────────────────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤4: 后端验证TGT                                                   │
│                                                                     │
│  SSO Server:                                                        │
│  - 从 Redis 查询 tgtId 是否有效                                     │
│  - 有效 → 生成 ST，返回 {needLogin: false, redirectUrl: ...}       │
│  - 无效 → 返回 {needLogin: true}                                    │
└─────────────────────────────────────────────────────────────────────┘
    │
    ├──────────────────────────────────────┐
    │                                      │
    │ TGT有效                               │ TGT无效
    ▼                                      ▼
┌─────────────────────────────┐    ┌─────────────────────────────────────┐
│ 步骤5a: 已登录，直接跳转      │    │ 步骤5b: 显示登录表单                 │
│                             │    │                                     │
│  返回 redirectUrl:          │    │  显示用户名/密码/验证码表单          │
│  localhost:3001?ticket=ST   │    │                                     │
│                             │    └─────────────────────────────────────┘
│  前端跳转到 sso-admin-web   │    │                                     │
└─────────────────────────────┘    │                                     │
    │                              ▼                                     │
    │                        ┌─────────────────────────────────────┐     │
    │                        │ 步骤6: 用户提交登录                   │     │
    │                        │                                     │     │
    │                        │  调用 /sso/login POST                │     │
    │                        │  参数: username, password, service  │     │
    │                        │                                     │     │
    │                        └─────────────────────────────────────┘     │
    │                              │                                     │
    │                              ▼                                     │
    │                        ┌─────────────────────────────────────┐     │
    │                        │ 步骤7: 登录成功                       │     │
    │                        │                                     │     │
    │                        │  后端:                               │     │
    │                        │  1. 验证用户名密码                   │     │
    │                        │  2. 创建 TGT (存Redis)               │     │
    │                        │  3. 创建 Sa-Token session            │     │
    │                        │  4. 生成 ST                          │     │
    │                        │                                     │     │
    │                        │  返回:                               │     │
    │                        │  {token, tgtId, redirectUrl}         │     │
    │                        │                                     │     │
    │                        │  前端:                               │     │
    │                        │  - localStorage存储 tgtId            │     │
    │                        │  - Cookie存储 token                  │     │
    │                        │  - 跳转到 redirectUrl                │     │
    │                        └─────────────────────────────────────┘     │
    │                              │                                     │
    └──────────────────────────────┴─────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤8: sso-admin-web 处理 ticket 回调                               │
│                                                                     │
│  sso-admin-web 前端 (/login?ticket=ST-xxx):                         │
│  1. 检测 URL 中的 ticket 参数                                       │
│  2. 调用 /sso/ticket/validate POST                                  │
│     参数: ticket, service, clientId                                 │
│                                                                     │
│  SSO Server:                                                        │
│  1. 验证 ST 是否有效                                                │
│  2. 获取关联的用户信息                                              │
│  3. 创建 Sa-Token session (为sso-admin-web)                         │
│  4. 返回 {token, tgtId}                                             │
│                                                                     │
│  前端:                                                              │
│  - Cookie存储 token                                                 │
│  - localStorage存储 tgtId                                           │
│  - 清除 URL 中的 ticket 参数                                        │
│  - 跳转到首页 /dashboard                                            │
└─────────────────────────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤9: 登录完成                                                      │
│                                                                     │
│  后续请求:                                                           │
│  - Authorization Header 或 Cookie 携带 token                        │
│  - Sa-Token 验证 token 有效性                                       │
│  - 正常访问业务API                                                   │
└─────────────────────────────────────────────────────────────────────┘
```

### 4.5 单点登出流程

```
用户在 sso-admin-web 点击登出
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤1: 调用登出接口                                                  │
│                                                                     │
│  调用 /sso/logout POST                                              │
│  参数: tgtId (从localStorage获取)                                   │
└─────────────────────────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤2: 后端销毁会话                                                  │
│                                                                     │
│  SSO Server:                                                        │
│  1. 销毁当前 Sa-Token session                                       │
│  2. 从 Redis 销毁 TGT                                               │
│  3. 销毁关联的所有 ST                                                │
│                                                                     │
│  返回: {success: true}                                              │
└─────────────────────────────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────────────┐
│ 步骤3: 前端清理                                                      │
│                                                                     │
│  清除:                                                              │
│  - Cookie中的 token                                                 │
│  - localStorage中的 tgtId                                           │
│                                                                     │
│  跳转到统一登录页或首页                                              │
└─────────────────────────────────────────────────────────────────────┘
```

### 4.6 多应用单点登录示例

用户已登录场景：

```
用户已经在 sso-user-web 登录过（localStorage有tgtId）
    │
    ▼
用户访问 sso-admin-web (localhost:3001)
    │
    ▼
前端跳转到 sso-user-web/login?service=localhost:3001
    │
    ▼
sso-user-web 检查状态: /sso/check?tgtId=TGT-xxx&service=localhost:3001
    │
    ▼
后端验证 TGT 有效，直接生成 ST
    │
    ▼
返回 redirectUrl: localhost:3001?ticket=ST-yyy
    │
    ▼
前端直接跳转（无需再次输入密码）
    │
    ▼
sso-admin-web 验证 ticket 获取 token
    │
    ▼
登录完成 ✓ 单点登录成功
```

### 4.7 前端配置说明

**架构说明**：
- 所有前端应用的后端都是同一个 sso-server
- 前端通过 `VITE_APP_BASE_API = '/api'` 代理访问后端
- 开发环境：Vite 代理转发 `/api` → `http://127.0.0.1:8080`
- 生产环境：Nginx 代理转发 `/api` → 后端服务
- **不需要单独配置服务器地址**

#### sso-user-web 配置（统一登录页前端）

```bash
# .env.development / .env.production

VITE_APP_TITLE = SSO用户中心

# API配置 - 前端通过代理访问后端
VITE_APP_BASE_API = '/api'

# Sa-Token客户端ID
VITE_APP_CLIENT_ID = 'e5cd7e4891bf95d1d19206ce24a7b32e'

# 注意：sso-user-web 不需要 VITE_SSO_LOGIN_URL
# 因为它本身就是统一登录页
```

#### sso-admin-web 配置（管理后台前端）

```bash
# .env.development
VITE_APP_TITLE = SSO管理后台

# API配置 - 前端通过代理访问后端
VITE_APP_BASE_API = '/api'
VITE_APP_CLIENT_ID = 'sso-admin-web'

# SSO统一登录页地址（未登录时跳转）
VITE_SSO_LOGIN_URL = 'http://localhost:3000/login'

# .env.production
VITE_APP_TITLE = SSO管理后台
VITE_APP_BASE_API = '/api'
VITE_APP_CLIENT_ID = 'sso-admin-web'
VITE_SSO_LOGIN_URL = 'https://sso.jmc.com/login'
```

#### 配置变量说明

| 变量 | sso-user-web | sso-admin-web | 说明 |
|------|--------------|---------------|------|
| `VITE_APP_BASE_API` | ✅ 需要 | ✅ 需要 | API代理路径，所有后端请求通过此路径 |
| `VITE_APP_CLIENT_ID` | ✅ 需要 | ✅ 需要 | Sa-Token客户端标识 |
| `VITE_SSO_LOGIN_URL` | ❌ 不需要 | ✅ 需要 | 统一登录页地址，未登录时跳转 |
| `VITE_SSO_SERVER_URL` | ❌ 不需要 | ❌ 不需要 | **已移除**，通过代理访问 |
| `VITE_SERVICE_URL` | ❌ 不需要 | ❌ 不需要 | **已移除**，动态获取 |

### 4.8 数据流向图

```
┌─────────────────────────────────────────────────────────────────────┐
│                           localStorage                               │
│                                                                     │
│  sso-user-web:                                                      │
│    tgtId: "TGT-xxx-xxx"  ← 登录成功后存储                            │
│                                                                     │
│  sso-admin-web:                                                     │
│    tgtId: "TGT-xxx-xxx"  ← ticket验证后存储                          │
│                                                                     │
│  其他业务应用:                                                       │
│    tgtId: "TGT-xxx-xxx"  ← 同样流程                                  │
│                                                                     │
│  注意: tgtId 是 TGT 的引用，用于状态检查                              │
│       TGT 实体数据始终存储在 SSO Server 的 Redis 中                   │
└─────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│                           Cookie                                     │
│                                                                     │
│  sso-user-web:                                                      │
│    Sso-Token: "xxx"  ← Sa-Token，用于API认证                         │
│                                                                     │
│  sso-admin-web:                                                     │
│    Sso-Token: "yyy"  ← 自己的Sa-Token                                │
│                                                                     │
│  其他业务应用:                                                       │
│    各应用独立的 Token                                                │
│                                                                     │
│  注意: Token 是应用级别的，不共享                                     │
│       每个应用通过 ticket 验证获取自己的 token                        │
└─────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│                     SSO Server Redis                                 │
│                                                                     │
│  sso:tgt:TGT-xxx → {userId, username, createTime, ...}              │
│                                                                     │
│  所有应用共享这个 TGT 数据                                            │
│  用于验证用户是否已登录                                               │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 五、OAuth2/OIDC协议详细设计

### 5.1 协议架构概述

OAuth2（Open Authorization 2.0）是本SSO平台的辅助认证协议，支持 OIDC（OpenID Connect）扩展。根据协议规范，OAuth2 系统分为两类角色：

| 角色 | 说明 | 本项目对应 |
|------|------|-----------|
| Authorization Server | 授权服务器，提供授权和Token服务 | sso-server |
| Client | 业务应用，需要用户授权 | 外部业务系统 |

**关键协议原则**：
- **授权码（code）换取 Token 必须由客户端后端发起**，需要 client_secret
- OAuth2 SDK 期望调用 `/oauth2/token` 端点，携带 client_id + client_secret
- 前后端分离应用需要提供"客户端后端接口"供前端调用

### 5.2 OAuth2端点分类

#### 5.2.1 OAuth2 Server标准端点（供外部应用后端调用）

| 端点 | URL | 方法 | 返回格式 | 调用方 | 功能 | 标准 |
|------|-----|------|---------|--------|------|------|
| 授权 | `/oauth2/authorize` | GET | HTML重定向 | 用户浏览器 | 授权码获取页面 | RFC 6749 |
| Token | `/oauth2/token` | POST | JSON | **客户端后端** | code换Token（需client_secret） | RFC 6749 |
| 用户信息 | `/oauth2/userinfo` | GET | JSON | 客户端后端 | 获取用户信息 | OIDC Core |
| Token撤销 | `/oauth2/revoke` | POST | 空响应(200) | **客户端后端** | 仅撤销Token，不销毁TGT | RFC 7009 |
| 结束会话 | `/oauth2/end_session` | POST | JSON/重定向 | **客户端后端** | 销毁TGT和所有Token，单点退出 | OIDC Session Mgmt |
| 发现文档 | `/oauth2/.well-known/openid-configuration` | GET | JSON | 客户端后端 | OIDC配置发现 | OIDC Discovery |
| JWKSet | `/oauth2/jwks` | GET | JSON | 客户端后端 | JWT公钥 | OIDC/JWT |

**端点职责区分**：

| 端点 | 销毁对象 | 影响范围 | 适用场景 |
|------|----------|----------|----------|
| `/oauth2/revoke` | 单个Token | 仅当前应用 | Token泄露、切换账户、主动丢弃Token |
| `/oauth2/end_session` | TGT + 所有Token | 所有SSO应用 | 用户主动退出登录、彻底结束会话 |

**注意**：`/oauth2/logout` 是 `/oauth2/end_session` 的兼容路径，建议使用标准路径。

**标准授权码流程**：
```
外部业务应用（使用 OAuth2 SDK）
         │
         │  1. 用户访问 → 检测未登录 → 重定向到 /oauth2/authorize
         ↓
用户浏览器 → OAuth2 授权页 → 登录 → 同意授权
         │
         │  2. Authorization Server 生成 code → 重定向回业务应用
         ↓
业务应用前端 → 收到 code → 请求【自己的后端】
         │
         │  3. 业务应用【后端】调用 /oauth2/token
         │     POST { code, client_id, client_secret, redirect_uri }
         ↓
Authorization Server → 验证 client_secret → 返回 access_token
         │
         │  4. 业务应用后端存储 token → 返回前端 session
         ↓
业务应用前端 → 登录成功
```

#### 5.2.2 内部客户端后端接口（供前端应用调用）

对于内部前端应用，由于没有独立的 client_secret 后端，需要特殊处理：

| 端点 | URL | 方法 | 返回格式 | 调用方 | 说明 |
|------|-----|------|---------|--------|------|
| 授权码换Token | `/sso/oauth2/token` | POST | JSON+Sa-Token | 前端 | 内部调用，生成Sa-Token |

**注意**：OAuth2 标准要求 client_secret 由后端持有，前端不应直接调用 `/oauth2/token`。
内部接口 `/sso/oauth2/token` 是特殊设计，用于内部前端应用。

### 5.3 OAuth2授权码流程

```
┌─────────┐                              ┌─────────────┐                    ┌─────────────┐
│  用户   │                              │  业务系统   │                    │  SSO Server │
└────┬────┘                              └──────┬──────┘                    └──────┬──────┘
     │  1. 访问业务系统                          │                                  │
     │─────────────────────────────────────────→│                                  │
     │                                          │                                  │
     │  2. 重定向到OAuth2授权页面                │                                  │
     │←─────────────────────────────────────────│                                  │
     │                                          │                                  │
     │  3. 检查用户登录状态                      │                                  │
     │─────────────────────────────────────────────────────────────────────────→│
     │                                          │                                  │
     │  4. 若未登录，显示登录页面                │                                  │
     │←─────────────────────────────────────────────────────────────────────────│
     │                                          │                                  │
     │  5. 用户认证（含MFA预留）                 │                                  │
     │─────────────────────────────────────────────────────────────────────────→│
     │                                          │                                  │
     │  6. 显示授权确认页面（可选）              │                                  │
     │←─────────────────────────────────────────────────────────────────────────│
     │                                          │                                  │
     │  7. 用户同意授权                          │                                  │
     │─────────────────────────────────────────────────────────────────────────→│
     │                                          │                                  │
     │  8. 生成授权码并重定向                    │                                  │
     │←─────────────────────────────────────────────────────────────────────────│
     │                                          │                                  │
     │                                          │  9. 用授权码换取Token             │
     │                                          │──────────────────────────────────→│
     │                                          │                                  │
     │                                          │  10. 返回Token                    │
     │                                          │←──────────────────────────────────│
     │                                          │                                  │
     │  11. 创建本地会话                         │                                  │
     │←─────────────────────────────────────────│                                  │
```

### 5.4 Token结构设计

**Access Token (JWT)**：
```json
{
  "header": {
    "alg": "RS256",
    "typ": "JWT",
    "kid": "sso-key-2026"
  },
  "payload": {
    "iss": "https://sso.jmc.com",
    "sub": "1001",
    "aud": "ecms-client",
    "exp": 1714567890,
    "iat": 1714564290,
    "jti": "token-uuid-xxx",
    "scope": "openid profile",
    "client_id": "ecms-client",
    "username": "zhangsan",
    "dept_id": "101",
    "dept_name": "技术部",
    "auth_level": "L2",
    "amr": ["pwd"]
  }
}
```

---

## 六、MFA预留设计

### 6.1 MFA策略接口（预留）

```java
/**
 * MFA策略接口
 * 预留接口，暂不实现具体功能
 */
public interface MfaStrategy {
    String getType();            // MFA类型标识
    String getDisplayName();     // MFA显示名称
    void sendChallenge(Long userId);  // 发送验证码/挑战（预留）
    boolean verify(Long userId, String code);  // 验证MFA响应（预留）
    MfaBindingResult bind(Long userId);  // 用户绑定MFA（预留）
    void unbind(Long userId);    // 用户解绑MFA（预留）
}
```

### 6.2 认证级别配置

| 级别 | 名称 | 认证要求 | MFA方式（预留） |
|------|------|----------|-----------------|
| L1 | 基础认证 | 用户名+密码 | 无 |
| L2 | 增强认证 | 密码 + MFA | sms（预留） |
| L3 | 强认证 | 密码 + 强MFA | totp/wechat/dingtalk（预留） |
| L4 | 最高认证 | L3 + 设备绑定 + IP白名单 | totp + 设备（预留） |

---

## 七、用户同步详细设计（Webhook优先）

### 7.1 同步架构

本系统采用 **Spring Event + Webhook** 架构实现用户同步，通过事件机制实现跨模块解耦：

**架构设计原则**：
- **模块依赖关系**：galaxy-sso → galaxy-system（单向依赖，不可反向）
- **解耦方案**：galaxy-system 发布事件 → galaxy-sso 监听事件 → 执行Webhook推送
- **异步处理**：使用 `@Async` 异步推送，不影响主业务性能

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           galaxy-system 模块                                 │
│  ┌─────────────┐                                                            │
│  │ 用户/部门CRUD│  SysUserServiceImpl / SysDeptServiceImpl                  │
│  └─────────────┘                                                            │
│         ↓                                                                   │
│  ┌─────────────────────────────────────────────────────────────────────────┐│
│  │                       ApplicationEventPublisher                         ││
│  │  发布 SsoSyncEvent 事件                                                 ││
│  │  参数: EventType(CREATED/UPDATED/DELETED)                               ││
│  │       ResourceType(USER/DEPT)                                           ││
│  │       resourceId, resourceName, data                                    ││
│  └─────────────────────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────────────────────┘
                                      ↓ Spring Event
┌─────────────────────────────────────────────────────────────────────────────┐
│                           galaxy-sso 模块                                    │
│  ┌─────────────────────────────────────────────────────────────────────────┐│
│  │                       WebhookEventListener                              ││
│  │  @Async @EventListener 监听 SsoSyncEvent                                ││
│  └─────────────────────────────────────────────────────────────────────────┘│
│         ↓                                                                   │
│  ┌─────────────────────────────────────────────────────────────────────────┐│
│  │                       WebhookServiceImpl                                ││
│  │  1. 构建事件数据结构                                                     ││
│  │  2. 查询启用同步且包含该资源类型的应用配置                                ││
│  │  3. 异步推送Webhook（带签名）                                            ││
│  │  4. 记录推送日志到 sso_webhook_log                                       ││
│  └─────────────────────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────────────────────┘
                                      ↓ Webhook推送
         ┌────────────────────────────┼────────────────────────────┐
         ↓                            ↓                            ↓
  ┌────────────────┐          ┌────────────────┐          ┌────────────────┐
  │ 能碳系统       │          │ OA系统         │          │ 其他系统       │
  │ /api/sso/sync  │          │ /api/sso/sync  │          │                │
  └────────────────┘          └────────────────┘          └────────────────┘
```

### 7.1.1 核心类设计

**事件枚举（galaxy-common-core）**：

```java
// EventType.java - 事件类型枚举
@Getter
public enum EventType {
    CREATED("created", "创建"),
    UPDATED("updated", "更新"),
    DELETED("deleted", "删除");
    private final String code;
    private final String name;
}

// ResourceType.java - 资源类型枚举
@Getter
public enum ResourceType {
    USER("user", "用户"),
    DEPT("dept", "部门");
    private final String code;
    private final String name;
}
```

**事件类（galaxy-common-core）**：

```java
// SsoSyncEvent.java - 统一同步事件
@Getter
public class SsoSyncEvent {
    private final EventType eventType;      // 事件类型
    private final ResourceType resourceType; // 资源类型
    private final Long resourceId;           // 资源ID
    private final String resourceName;       // 资源名称
    private final Map<String, Object> data;  // 资源详细数据
    private final LocalDateTime timestamp;   // 事件时间
}
```

**事件发布（galaxy-system）**：

```java
// SysUserServiceImpl.java - 用户CRUD发布事件
private void publishUserEvent(EventType eventType, Long userId, String username, SysUserBo user) {
    Map<String, Object> data = new HashMap<>();
    if (user != null) {
        data.put("dept_id", user.getDeptId());
        data.put("phone", user.getPhone());
        data.put("email", user.getEmail());
        data.put("status", user.getStatus());
    }
    eventPublisher.publishEvent(new SsoSyncEvent(eventType, ResourceType.USER, userId, username, data));
}

// SysDeptServiceImpl.java - 部门CRUD发布事件
private void publishDeptEvent(EventType eventType, Long deptId, String deptName, SysDeptBo dept) {
    Map<String, Object> data = new HashMap<>();
    if (dept != null) {
        data.put("parent_id", dept.getParentId());
        data.put("leader", dept.getLeader());
        data.put("status", dept.getStatus());
    }
    eventPublisher.publishEvent(new SsoSyncEvent(eventType, ResourceType.DEPT, deptId, deptName, data));
}
```

**事件监听与推送（galaxy-sso）**：

```java
// WebhookEventListener.java - 监听事件并触发推送
@Async
@EventListener
public void onSsoSyncEvent(SsoSyncEvent event) {
    webhookService.publishEvent(
        event.getEventType(),
        event.getResourceType(),
        event.getResourceId(),
        event.getResourceName(),
        event.getData()
    );
}
```

### 7.1.2 模块职责分工

| 模块 | 职责 | 核心类 |
|------|------|--------|
| galaxy-common-core | 定义事件类和枚举 | SsoSyncEvent, EventType, ResourceType |
| galaxy-system | 发布资源变更事件 | SysUserServiceImpl, SysDeptServiceImpl |
| galaxy-sso | 监听事件、推送Webhook、记录日志 | WebhookEventListener, WebhookServiceImpl, SsoWebhookLog |

### 7.2 Webhook事件格式

Webhook推送的请求体采用统一格式，通过 `event_type` 和 `resource_type` 区分具体事件：

```json
{
  "event_type": "created",
  "resource_type": "user",
  "resource_id": 1001,
  "resource_name": "zhangsan",
  "timestamp": "2026-04-27T10:30:00",
  "version": "1.0",
  "data": {
    "dept_id": 101,
    "dept_name": "技术部",
    "phone": "13800138000",
    "email": "zhangsan@jmc.com",
    "status": "0",
    "real_name": "张三"
  }
}
```

**请求头**：

| Header | 说明 | 示例 |
|--------|------|------|
| Content-Type | 内容类型 | application/json |
| X-Sso-Signature | HMAC-SHA256签名 | sha256=xxx |
| X-Sso-Event-Type | 事件类型 | created/updated/deleted |
| X-Sso-Resource-Type | 资源类型 | user/dept |
| X-Sso-App-Id | 目标应用ID | 1001 |

**签名验证**：

接收方应使用 client_secret 对请求体进行 HMAC-SHA256 签名验证：

```java
String expectedSignature = hmacSha256(payload, clientSecret);
if (expectedSignature.equals(receivedSignature)) {
    // 签名验证通过
}
```

### 7.3 事件类型定义

采用枚举设计，事件类型与资源类型分离：

**事件类型（EventType）**：

| 事件类型 | Code | 说明 |
|----------|------|------|
| CREATED | created | 资源创建 |
| UPDATED | updated | 资源更新 |
| DELETED | deleted | 资源删除 |

**资源类型（ResourceType）**：

| 资源类型 | Code | 说明 | data字段 |
|----------|------|------|----------|
| USER | user | 用户 | dept_id, phone, email, status, real_name |
| DEPT | dept | 部门 | parent_id, leader, phone, email, status |

**事件组合示例**：

| 组合 | 说明 | 触发时机 |
|------|------|----------|
| created + user | 用户创建 | insertUser() |
| updated + user | 用户更新 | updateUser() |
| deleted + user | 用户删除 | deleteUserById() |
| created + dept | 部门创建 | insertDept() |
| updated + dept | 部门更新 | updateDept() |
| deleted + dept | 部门删除 | deleteDeptById() |

---

## 八、数据库设计

### 8.1 核心表结构说明

**重要说明**：本SSO平台复用 galaxy-system 模块的用户管理体系：
- **sys_user**：用户表（复用，不新建 sso_user）
- **sys_dept**：部门表（复用）
- **sys_role**：角色表（复用）
- **sys_client**：客户端表（扩展为 sso_app）

SSO专用新建表：
- **sso_app**：应用注册表（扩展 SysClient，支持CAS/OAuth2协议配置）
- **sso_auth_log**：认证日志表
- **sso_webhook_log**：Webhook推送日志表（记录每次推送详情）

**注意**：CAS Ticket（ST/TGT）和OAuth2票据（授权码、Token）使用Redis存储，不建立数据库表。
原因：票据为短期临时数据，Redis天然支持过期机制和高频访问。详见3.4节。

#### sys_user（用户表 - 复用现有）

现有 sys_user 表结构已满足SSO需求，需新增以下字段：

```sql
-- sys_user 表新增字段（扩展）
ALTER TABLE sys_user ADD COLUMN auth_level CHAR(2) DEFAULT 'L1' COMMENT '默认认证级别' AFTER status;
ALTER TABLE sys_user ADD COLUMN mfa_enabled TINYINT DEFAULT 0 COMMENT 'MFA是否启用（预留）' AFTER auth_level;
ALTER TABLE sys_user ADD COLUMN mfa_type VARCHAR(20) COMMENT 'MFA类型（预留）' AFTER mfa_enabled;
ALTER TABLE sys_user ADD COLUMN mfa_secret VARCHAR(100) COMMENT 'TOTP密钥（预留）' AFTER mfa_type;
ALTER TABLE sys_user ADD COLUMN pwd_update_time DATETIME COMMENT '密码更新时间' AFTER mfa_secret;
ALTER TABLE sys_user ADD COLUMN pwd_expire_time DATETIME COMMENT '密码过期时间' AFTER pwd_update_time;
```

#### sso_app（应用注册表）

```sql
CREATE TABLE sso_app (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '应用ID',
    app_code        VARCHAR(50) NOT NULL UNIQUE COMMENT '应用编码',
    app_name        VARCHAR(100) NOT NULL COMMENT '应用名称',
    app_type        VARCHAR(20) COMMENT '应用类型',
    protocol        VARCHAR(20) NOT NULL COMMENT '协议：cas/oauth2',
    client_id       VARCHAR(50) NOT NULL UNIQUE COMMENT '客户端ID',
    client_secret   VARCHAR(100) NOT NULL COMMENT '客户端密钥',
    service_urls    TEXT COMMENT '回调地址（JSON数组），CAS为service URL，OAuth2为redirect_uri',
    scopes          VARCHAR(255) COMMENT '授权范围',
    security_level  CHAR(2) DEFAULT 'L1' COMMENT '应用安全级别（预留）',
    -- CAS配置
    enable_single_logout TINYINT(1) DEFAULT 1 COMMENT '是否启用单点登出（应用级控制）',
    logout_url      VARCHAR(255) COMMENT '退出回调地址（SSO退出时通知应用）',
    -- OAuth2配置
    access_token_expire INT COMMENT 'Access Token有效期（秒），应用级配置优先于全局配置',
    refresh_token_expire INT COMMENT 'Refresh Token有效期（秒），应用级配置优先于全局配置',
    grant_types     VARCHAR(255) COMMENT '支持的授权方式（JSON数组）',
    -- 用户同步配置
    sync_enabled    TINYINT DEFAULT 0 COMMENT '是否启用用户同步',
    sync_resources  VARCHAR(255) COMMENT '需要同步的资源类型（JSON数组，如["user","dept"]）',
    sync_base_url   VARCHAR(255) COMMENT 'Webhook统一接口地址',
    -- 其他信息
    logo            VARCHAR(255) COMMENT '应用Logo',
    description     VARCHAR(500) COMMENT '应用描述',
    home_url        VARCHAR(255) COMMENT '应用首页URL',
    status          CHAR(1) DEFAULT '0' COMMENT '状态',
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    del_flag        CHAR(1) DEFAULT '0'
) COMMENT 'SSO应用注册表';
```

**字段说明**：

| 字段 | 类型 | 说明 |
|------|------|------|
| service_urls | TEXT | 统一回调地址，CAS协议为service URL，OAuth2协议为redirect_uri，JSON数组格式 |

**配置优先级说明**：

| 配置项 | 配置位置 | 说明 |
|--------|----------|------|
| TGT有效期 | 全局配置 `sso.cas.tgt-expire` | TGT为全局登录会话，统一管理 |
| ST有效期 | 全局配置 `sso.cas.st-expire` | ST为一次性票据，统一管理 |
| 单点登出 | 应用级 `enable_single_logout` | 每个应用独立控制是否参与单点登出 |
| Access Token有效期 | 应用级优先 `access_token_expire` > 全局 `sso.oauth2.access-token-expire` |
| Refresh Token有效期 | 应用级优先 `refresh_token_expire` > 全局 `sso.oauth2.refresh-token-expire` |

#### sso_webhook_log（Webhook推送日志表）

```sql
CREATE TABLE sso_webhook_log (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '日志ID',
    app_id          BIGINT NOT NULL COMMENT '应用ID',
    app_name        VARCHAR(100) COMMENT '应用名称',
    event_type      VARCHAR(20) NOT NULL COMMENT '事件类型(CREATED/UPDATED/DELETED)',
    resource_type   VARCHAR(20) NOT NULL COMMENT '资源类型(USER/DEPT)',
    resource_id     BIGINT NOT NULL COMMENT '资源ID',
    resource_name   VARCHAR(100) COMMENT '资源名称',
    webhook_url     VARCHAR(500) COMMENT 'Webhook地址',
    request_body    TEXT COMMENT '请求体(JSON)',
    response_code   INT COMMENT 'HTTP响应状态码',
    response_body   TEXT COMMENT '响应体',
    success         TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否成功(0失败/1成功)',
    error_msg       VARCHAR(500) COMMENT '错误信息',
    duration_ms     INT COMMENT '耗时(毫秒)',
    create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) COMMENT 'Webhook推送日志表';

-- 索引设计
CREATE INDEX idx_app_event ON sso_webhook_log(app_id, event_type, resource_type);
CREATE INDEX idx_resource ON sso_webhook_log(resource_type, resource_id);
CREATE INDEX idx_create_time ON sso_webhook_log(create_time);
```

**日志字段说明**：

| 字段 | 类型 | 说明 |
|------|------|------|
| app_id | BIGINT | 目标应用ID，关联 sso_app.id |
| event_type | VARCHAR | 事件类型：created/updated/deleted |
| resource_type | VARCHAR | 资源类型：user/dept |
| resource_id | BIGINT | 资源ID（用户ID或部门ID） |
| success | TINYINT | 推送结果：0失败/1成功 |
| duration_ms | INT | 推送耗时（毫秒），用于性能监控 |

#### 票据存储（Redis方案）

所有CAS/OAuth2票据使用Redis存储，Key模式如下：

| 票据类型 | Redis Key | 说明 |
|----------|-----------|------|
| TGT | `sso:tgt:{tgtId}` | TicketGrantingTicket对象 |
| ST | `sso:st:{stId}` | ServiceTicket对象 |
| OAuth2授权码 | `sso:oauth:code:{code}` | OAuth2AuthorizationCode对象 |
| OAuth2 Token | `sso:oauth:token:{token}` | OAuth2AccessToken对象 |
| 用户-TGT关联 | `sso:user:tgt:{userId}` | 用户所有TGT ID集合 |

**优势**：
- 天然支持过期机制，无需定时清理
- 高频访问性能优异
- 分布式部署天然共享

---

## 九、前端详细设计

### 9.1 共享模块（sso-shared）

#### 已实现文件结构

```
sso-shared/
├── package.json                # 导出配置
└── src/
    ├── index.js                # 主入口
    ├── api/                    # API接口
    │   ├── index.js            # API统一导出
    │   ├── user.js             # 用户API
    │   ├── app.js              # 应用API
    │   ├── session.js          # 会话API
    │   ├── cas.js              # CAS协议API
    │   └ oauth2.js             # OAuth2协议API
    ├── components/             # 共享组件
    │   ├── index.js            # 组件统一导出
    │   ├── Pagination/index.vue # 分页组件 ✓
    │   ├── AppCard/index.vue   # 应用卡片组件 ✓
    │   ├── AvatarUpload/index.vue # 头像上传组件 ✓
    │   ├── PasswordInput/index.vue # 密码输入组件 ✓
    │   ├── DictTag/index.vue   # 字典标签组件 ✓
    │   └ SvgIcon/index.vue     # SVG图标组件 ✓
    ├── composables/            # Vue Composables
    │   ├── index.js            # Composables统一导出
    │   ├── useSso.js           # SSO流程Composable ✓
    │   ├── usePermission.js    # 权限检查Composable ✓
    │   └ useMessage.js         # 消息提示Composable ✓
    ├── config/                 # 配置
    │   ├── index.js
    │   └ sso.js                # SSO配置
    ├── constants/              # 常量
    │   ├── index.js
    │   ├── errorCode.js        # 错误码
    │   └ sso.js                # SSO常量
    ├── styles/                 # 样式
    │   ├── index.scss          # 主样式
    │   └ variables.scss        # SCSS变量
    └── utils/                  # 工具函数
        ├── index.js            # 工具统一导出
        ├── auth.js             # Token/TGT管理 ✓
        ├── request.js          # Axios封装 ✓
        ├── cache.js            # 缓存工具
        ├── crypto.js           # 加密工具
        ├── jsencrypt.js        # RSA加密
        ├── validate.js         # 验证工具
        └ common.js             # 通用工具
```

#### 导出配置（package.json）

```json
{
  "exports": {
    ".": "./src/index.js",
    "./components": "./src/components/index.js",
    "./components/*": "./src/components/*/index.vue",
    "./utils": "./src/utils/index.js",
    "./utils/*": "./src/utils/*.js",
    "./api": "./src/api/index.js",
    "./api/*": "./src/api/*.js",
    "./composables": "./src/composables/index.js",
    "./composables/*": "./src/composables/*.js",
    "./styles": "./src/styles/index.scss",
    "./constants": "./src/constants/index.js",
    "./constants/*": "./src/constants/*.js",
    "./config": "./src/config/index.js",
    "./config/*": "./src/config/*.js"
  }
}
```

### 9.2 管理后台前端（sso-admin-web）

#### 已实现文件结构

```
sso-admin-web/
├── package.json                # 依赖配置（Vue 3.5, Element Plus 2.13, Pinia 3.0）
├── vite.config.js              # Vite配置（端口3001）
├── index.html
├── .env.development            # 开发环境变量
├── .env.production             # 生产环境变量
└ src/
    ├── main.js                 # 入口文件
    ├── App.vue                 # 根组件
    ├── layout/index.vue        # 布局组件
    ├── router/index.js         # 路由配置
    ├── store/                  # Pinia Store
    │   ├── index.js
    │   └ modules/
    │   ├── index.js
    │   └ user.js               # 用户Store
    ├── directive/              # 自定义指令
    │   ├── index.js
    │   └ permission/index.js   # 权限指令 v-hasPermi
    ├── styles/index.scss       # 样式
    └ views/                    # 页面视图（已实现）
        ├── login/index.vue     # 登录页 ✓
        ├── dashboard/index.vue # 管理首页 ✓
        ├── user/index.vue      # 用户管理 ✓
        ├── dept/index.vue      # 组织管理 ✓
        ├── app/                 # 应用管理 ✓
        │   ├── index.vue       # 应用列表
        │   └ detail.vue        # 应用详情
        ├── role/index.vue      # 角色管理 ✓
        ├── log/                 # 审计日志 ✓
        │   ├── auth.vue        # 认证日志
        │   └ sync.vue          # 同步日志
        ├── settings/index.vue  # 系统设置 ✓
        ├── profile/index.vue   # 个人信息 ✓
        └ error/404.vue         # 错误页面 ✓
```

#### 路由结构（设计）

```
/admin/
├── /login              # 管理员登录
├── /dashboard          # 管理首页（统计概览）
├── /user/              # 用户管理
│   ├── /list           # 用户列表（CRUD）
│   ├── /import         # 批量导入
│   ├── /detail/:id     # 用户详情
│   └── /auth/:id       # 用户授权角色
├── /dept/              # 组织管理
│   ├── /list           # 组织树+列表
│   └── /detail/:id     # 部门详情
├── /app/               # 应用管理
│   ├── /list           # 应用列表
│   ├── /register       # 注册新应用
│   ├── /detail/:id     # 应用详情
│   ├── /config/:id     # 安全配置
│   └── /sync/:id       # 同步配置
├── /role/              # 角色管理
│   ├── /list           # 角色列表
│   ├── /detail/:id     # 角色详情
│   ├── /permission/:id # 权限配置
│   └── /authUser/:id   # 授权用户
├── /log/               # 审计日志
│   ├── /auth           # 认证日志
│   ├── /sync           # 同步日志
│   └── /oper           # 操作日志
├── /settings/          # 系统设置
│   ├── /general        # 通用设置
│   ├── /cas            # CAS配置
│   ├── /oauth2         # OAuth2配置
│   └── /mfa            # MFA配置（预留）
└── /profile/           # 管理员个人
    ├── /info           # 个人信息
    └── /pwd            # 修改密码
```

### 9.3 用户端前端（sso-user-web）

#### 已实现文件结构

```
sso-user-web/
├── package.json                # 依赖配置（Vue 3.5, Element Plus 2.13, Pinia 3.0）
├── vite.config.js              # Vite配置（端口3000）
├── index.html
├── .env.development            # 开发环境变量
├── .env.production             # 生产环境变量
└ src/
    ├── main.js                 # 入口文件
    ├── App.vue                 # 根组件
    ├── layout/index.vue        # 用户端布局
    ├── router/index.js         # 路由配置
    ├── store/                  # Pinia Store
    │   ├── index.js
    │   └ modules/
    │   ├── index.js
    │   └ user.js               # 用户Store
    ├── styles/index.scss       # 样式
    └ views/                    # 页面视图（已实现）
        ├── login/index.vue     # 用户登录页 ✓
        ├── home/index.vue      # 首页/我的应用 ✓
        ├── profile/             # 个人信息 ✓
        │   ├── index.vue       # 基本信息
        │   └ password.vue      # 密码修改
        ├── session/             # 会话管理 ✓
        │   ├── index.vue       # 登录历史
        │   ├── active.vue      # 活跃会话
        └ error/404.vue         # 错误页面 ✓
```

#### 路由结构（设计）

```
/user/
├── /login              # 用户登录页（CAS/OAuth2入口）
├── /home               # 首页（我的应用）
├── /apps               # 应用列表（网格/列表视图）
├── /profile/           # 个人信息
│   ├── /info           # 基本信息
│   ├── /avatar         # 头像修改
│   ├── /password       # 密码修改
│   ├── /phone          # 手机绑定
│   └── /email          # 邮箱绑定
├── /session/           # 会话管理
│   ├── /history        # 登录历史
│   ├── /active         # 活跃会话
│   └── /terminate      # 终止会话
├── /mfa/               # MFA设置（预留）
│   ├── /setup          # MFA设置入口
│   ├── /sms            # 短信MFA（预留）
│   ├── /totp           # TOTP MFA（预留）
│   ├── /wechat         # 企业微信（预留）
│   └── /dingtalk       # 钉钉（预留）
└── /404                # 错误页面
```

---

## 十、API接口设计

### 10.1 SSO统一登录API（前后端分离）

| 接口 | 方法 | 说明 |
|------|------|------|
| `/sso/login` | POST | 统一登录接口，返回token、tgtId、ticket |
| `/sso/check` | GET | 登录状态检查，验证tgtId是否有效 |
| `/sso/ticket/validate` | POST | 前端Ticket验证，验证ST获取token |
| `/sso/logout` | POST | 统一退出登录，销毁TGT和本地会话 |
| `/sso/consent` | POST | OAuth2授权确认 |

#### `/sso/check` 登录状态检查

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| service | String | 否 | CAS服务URL（业务应用的回调地址） |
| oauth_client_id | String | 否 | OAuth2客户端ID |
| redirect_uri | String | 否 | OAuth2重定向URI |
| scope | String | 否 | OAuth2授权范围 |
| state | String | 否 | OAuth2状态参数 |
| tgt_id | String | 否 | TGT ID（从localStorage获取） |

**响应示例：**

```json
// 已登录，生成ST跳转
{
  "code": 200,
  "data": {
    "needLogin": false,
    "ticket": "ST-xxx-xxx",
    "redirectUrl": "http://localhost:3001?ticket=ST-xxx-xxx"
  }
}

// 未登录
{
  "code": 200,
  "data": {
    "needLogin": true,
    "service": "http://localhost:3001"
  }
}
```

#### `/sso/login` 统一登录

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 是 | 用户名 |
| password | String | 是 | 密码 |
| clientId | String | 是 | Sa-Token客户端ID |
| grantType | String | 是 | 授权类型（password） |
| code | String | 是 | 验证码 |
| uuid | String | 是 | 验证码UUID |
| service | String | 否 | CAS服务URL（有则CAS模式） |

**响应示例：**

```json
{
  "code": 200,
  "data": {
    "access_token": "xxx",
    "expireIn": 7200,
    "tgtId": "TGT-xxx-xxx",
    "ticket": "ST-yyy-yyy",
    "redirectUrl": "http://localhost:3001?ticket=ST-yyy-yyy",
    "loginMode": "cas"
  }
}
```

#### `/sso/ticket/validate` 前端Ticket验证

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| ticket | String | 是 | ST票据 |
| service | String | 是 | 服务URL（前端应用回调地址） |
| clientId | String | 否 | 客户端ID（默认sso-admin-web） |

**响应示例：**

```json
{
  "code": 200,
  "data": {
    "access_token": "xxx",
    "expireIn": 7200,
    "tgtId": "TGT-xxx-xxx",
    "loginMode": "ticket"
  }
}
```

### 10.2 CAS协议API（标准协议）

| 接口 | 方法 | 说明 |
|------|------|------|
| `/cas/login` | GET/POST | CAS登录页面 |
| `/cas/serviceValidate?ticket=ST&service=URL` | GET | CAS 2.0验证 |
| `/cas/p3/serviceValidate?ticket=ST&service=URL` | GET | CAS 3.0验证 |
| `/cas/logout` | GET/POST | 单点登出 |

### 10.3 OAuth2协议API

| 接口 | 方法 | 说明 | 标准 |
|------|------|------|------|
| `/oauth2/authorize` | GET | 授权页面 | RFC 6749 |
| `/oauth2/token` | POST | Token交换 | RFC 6749 |
| `/oauth2/userinfo` | GET | 用户信息（Bearer Token认证） | OIDC Core |
| `/oauth2/revoke` | POST | Token撤销（仅撤销单个Token，不销毁TGT） | RFC 7009 |
| `/oauth2/end_session` | POST | 结束会话（销毁TGT和所有Token，单点退出） | OIDC Session Mgmt |
| `/oauth2/logout` | POST | 结束会话（end_session的兼容路径） | OIDC Session Mgmt |
| `/oauth2/.well-known/openid-configuration` | GET | OIDC发现文档 | OIDC Discovery |
| `/oauth2/jwks` | GET | JWT公钥 | OIDC/JWT |

### 10.4 用户管理API

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/user/list` | GET | 用户列表（分页） |
| `/api/user/{id}` | GET | 用户详情 |
| `/api/user` | POST | 创建用户 |
| `/api/user` | PUT | 更新用户 |
| `/api/user/{id}` | DELETE | 删除用户 |
| `/api/user/status` | PUT | 状态变更 |
| `/api/user/import` | POST | 批量导入 |
| `/api/user/export` | GET | 导出用户 |

### 10.5 组织管理API

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/dept/tree` | GET | 组织树 |
| `/api/dept/list` | GET | 部门列表 |
| `/api/dept/{id}` | GET | 部门详情 |
| `/api/dept` | POST | 创建部门 |
| `/api/dept` | PUT | 更新部门 |
| `/api/dept/{id}` | DELETE | 删除部门 |

### 10.6 应用管理API

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/app/list` | GET | 应用列表 |
| `/api/app/{id}` | GET | 应用详情 |
| `/api/app` | POST | 注册应用 |
| `/api/app` | PUT | 更新应用 |
| `/api/app/{id}` | DELETE | 删除应用 |
| `/api/app/{id}/config` | PUT | 安全配置 |
| `/api/app/{id}/sync` | PUT | 同步配置 |
| `/api/app/{id}/secret` | POST | 重置密钥 |

### 10.7 用户端API

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/profile` | GET | 个人信息 |
| `/api/profile` | PUT | 更新信息 |
| `/api/profile/avatar` | POST | 上传头像 |
| `/api/profile/password` | PUT | 修改密码 |
| `/api/session/list` | GET | 会话列表 |
| `/api/session/history` | GET | 登录历史 |
| `/api/session/{id}/terminate` | POST | 终止会话 |
| `/api/app/authorized` | GET | 已授权应用 |

---

## 十一、实施计划

### 11.1 阶段划分

| 阶段 | 内容 | 状态 | 产出 |
|------|------|------|------|
| 阶段1 | galaxy-sso模块搭建 | ✓ 已完成 | SSO模块骨架、配置类、常量、Domain、Service接口、Controller |
| 阶段2 | CAS协议实现 | 进行中 | TicketService实现、CasService实现、CAS端点完善 |
| 阶段3 | OAuth2协议实现 | 待开始 | OAuth2Service实现、Token生成、OIDC发现文档 |
| 阶段4 | 用户管理完善 | ✓ 已完成 | 复用galaxy-system的sys_user表和用户服务 |
| 阶段5 | 应用管理完善 | ✓ 已完成 | SsoApp表设计、ISsoAppService实现 |
| 阶段6 | Webhook同步 | 待开始 | WebhookService实现、事件发布、推送机制 |
| 阶段7 | 管理后台前端 | ✓ 已完成 | 用户/组织/应用/角色管理页面 |
| 阶段8 | 用户端前端 | ✓ 已完成 | 个人信息、应用列表、会话管理 |
| 阶段9 | 审计日志 | 进行中 | 认证日志、同步日志 |
| 阶段10 | 能碳系统接入 | 待开始 | SSO认证策略、前端改造 |
| 阶段11 | 测试部署 | 待开始 | 功能测试、安全测试、部署 |

### 11.2 MVP版本（最小可用）

**核心功能**：
- ✓ CAS登录和Ticket验证
- ✓ 用户管理（CRUD）
- ✓ 应用注册和管理
- ✓ 管理后台前端页面框架
- ✓ 用户端前端页面框架

**待完善**：
- OAuth2协议实现
- Webhook同步机制
- MFA功能（预留接口）
- 完整的业务系统接入

---

## 十二、测试清单

1. **CAS协议测试**：
   - 登录流程完整性
   - Ticket生成和验证
   - 单点登出功能
   - 多应用登录状态同步

2. **OAuth2协议测试**：
   - 授权码流程
   - Token生成和刷新
   - UserInfo接口
   - OIDC发现文档

3. **用户同步测试**：
   - Webhook签名验证
   - 事件推送可靠性
   - 重试机制验证

4. **管理后台测试**：
   - 用户CRUD操作
   - 组织树管理
   - 应用注册配置
   - 角色授权管理

5. **用户端测试**：
   - 个人信息修改
   - 密码修改流程
   - 会话管理功能
   - 应用跳转测试

6. **安全测试**：
   - Token有效期验证
   - 签名验证测试
   - 登录限流测试
   - 密码强度校验