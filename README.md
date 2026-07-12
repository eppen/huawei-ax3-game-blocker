# 华为路由 AX3 Pro new 游戏拦截插件

禁止访问游戏相关 App 和网站的华为路由器插件，适配 **AX3 Pro new** 及同系列 OpenEE 平台路由器。

> 官方文档：[智能路由器开放平台业务介绍](https://developer.huawei.com.cn/consumer/cn/doc/smarthome-Guides/31101)

## 功能特性

- **游戏 App 拦截**：覆盖王者荣耀、和平精英、原神、崩坏星穹铁道等 20+ 主流手游
- **游戏网站拦截**：拦截 Steam、Epic、TapTap、4399 等游戏平台和社区
- **DNS 黑名单**：通过 dnsmasq 将游戏域名解析到 0.0.0.0，阻止访问
- **分类管理**：按游戏平台、手游、直播、下载站、社区等分类批量控制
- **自定义域名**：支持手动添加额外域名到黑名单
- **Web 管理界面**：浏览器访问 `http://<路由器IP>:22880` 进行管理
- **HiLink 集成**：注册 `RESTResource` + `HttpService`，支持智慧生活 App 加载 H5

## 技术架构（对齐 OpenEE 官方模型）

```
┌─────────────────────────────────────────────────────────────┐
│  H5 管理页 (www/)                                            │
│  · 浏览器直连 :22880  · HttpService /gameblocker  · 智慧生活  │
├─────────────────────────────────────────────────────────────┤
│  HiLink RESTResource  (/api/gameblocker/*)                  │
│  ApiRequestHandler（统一 API 路由）                            │
├─────────────────────────────────────────────────────────────┤
│  BlockerService → GameRuleEngine                             │
│                        ↓                                     │
│  RouterServiceAdapter（优先 OSGi RouterService，回退 Shell）   │
├─────────────────────────────────────────────────────────────┤
│  OpenEE 平台 + OSGi Bundle (JVM)                              │
└─────────────────────────────────────────────────────────────┘
```

### 官方术语对照

| 官方术语 | 本项目对应 |
|----------|------------|
| **OpenEE** | 华为路由 JVM + OSGi 运行环境 |
| **Bundle** | `target/ax3-game-blocker-1.0.0.jar` |
| **Plugin (APK)** | `target/ax3-game-blocker-1.0.0.apk`（非 Android APK） |
| **RouterService** | `OsgiRouterServiceAdapter` → DNS/防火墙 |
| **RESTResource** | `HiLinkRestRegistrar` → `/api/gameblocker` |
| **H5 页面** | `src/main/resources/www/` |

## 前置条件

| 条件 | 必须 | 说明 |
|------|------|------|
| **Debug 固件** | ✅ | 普通消费版固件无法安装第三方插件 |
| JDK 1.8 + Maven 3.6+ | ✅ | 编译 OSGi Bundle |
| OpenEESDK | 推荐 | `bash scripts/install-sdk.sh ./sdk` |

## 快速开始

### 1. 编译插件

```bash
cd huawei-ax3-game-blocker

# 基础编译（无 SDK 也可构建）
mvn clean package

# 安装 SDK 后编译（可选）
bash scripts/install-sdk.sh ./sdk
mvn clean package -Pwith-hilink-sdk

# 生成官方格式 Plugin APK
bash scripts/build-apk.sh
```

### 2. 安装到路由器（需 Debug 固件）

```bash
# 方式一：华为官方插件上传工具
# 上传 target/ax3-game-blocker-1.0.0.apk

# 方式二：Debug 固件手动部署 Bundle
scp target/ax3-game-blocker-1.0.0.jar root@192.168.3.1:/opt/openEE/bundles/
# 部分固件路径为 /opt/openeE/bundles/，以实际为准
```

### 3. 访问管理界面

| 入口 | 地址 | 场景 |
|------|------|------|
| 本地 HTTP | `http://192.168.3.1:22880` | Debug 直连浏览器 |
| HttpService | `http://192.168.3.1/gameblocker/` | OpenEE 官方静态资源 |
| HiLink REST | `/api/gameblocker/*` | 智慧生活 App H5 调 API |

## 官方开发流程对照

参考 [31101 文档 §5 应用开发步骤](https://developer.huawei.com.cn/consumer/cn/doc/smarthome-Guides/31101)：

| 官方步骤 | 本项目状态 |
|----------|------------|
| 1. 阅读开放平台说明 | ✅ README + 架构说明 |
| 2. 搭建开发环境 (JDK/Maven/SDK) | ✅ `pom.xml` + `install-sdk.sh` |
| 3. 开发 Java Bundle (Activator) | ✅ `Activator.java` |
| 4. 开发 H5 页面 | ✅ `src/main/resources/www/` |
| 5. 注册 RESTResource | ✅ `HiLinkRestRegistrar` |
| 6. 接入 RouterService | ✅ `OsgiRouterServiceAdapter` |
| 7. 打包 Plugin APK | ✅ `scripts/build-apk.sh` |
| 8. Debug 固件 + 安装工具调试 | ⚠️ 需向华为申请 Debug 固件 |
| 9. 商用认证上架 | ⚠️ 未实施（需华为评审） |

## 项目结构

```
huawei-ax3-game-blocker/
├── pom.xml
├── src/main/java/com/huawei/gameblocker/
│   ├── Activator.java              # OSGi 入口
│   ├── api/
│   │   ├── ApiRequestHandler.java  # 统一 REST 处理
│   │   └── GameBlockerRESTService.java
│   ├── platform/
│   │   ├── HiLinkRestRegistrar.java      # HiLink RESTResource
│   │   ├── OsgiHttpServiceRegistrar.java # HttpService H5
│   │   ├── OsgiRouterServiceAdapter.java # RouterService
│   │   ├── ShellRouterServiceAdapter.java
│   │   └── PlatformBootstrap.java
│   ├── filter/GameRuleEngine.java
│   ├── service/BlockerService.java
│   └── util/HttpServer.java        # 本地 Debug HTTP 回退
├── src/main/resources/
│   ├── www/                        # H5（canonical 源）
│   │   ├── index.html
│   │   ├── manifest.json           # H5 元数据
│   │   ├── css/style.css
│   │   └── js/app.js
│   ├── blocklist/
│   └── META-INF/permissions.perm
└── scripts/
    ├── build-apk.sh
    └── install-sdk.sh
```

## Plugin APK 结构

```
ax3-game-blocker-1.0.0.apk
├── META-INF/MANIFEST.MF    # Application-Id, Bundle-File, H5-Entry, Api-Base-Path ...
├── plugin.json             # 应用描述（与 MANIFEST 一致）
├── ax3-game-blocker.jar    # OSGi Bundle
└── www/                    # H5 静态资源
    ├── index.html
    ├── manifest.json
    ├── css/
    └── js/
```

## API 接口

| 方法 | 路径 | HiLink 路径 | 说明 |
|------|------|-------------|------|
| GET | `/api/status` | `/api/gameblocker/status` | 获取拦截状态 |
| GET | `/api/apps` | `/api/gameblocker/apps` | 游戏 App 列表 |
| GET | `/api/categories` | `/api/gameblocker/categories` | 网站分类 |
| GET | `/api/domains` | `/api/gameblocker/domains` | 自定义域名 |
| POST | `/api/toggle` | `/api/gameblocker/toggle` | 开启/关闭 |
| POST | `/api/config` | `/api/gameblocker/config` | 更新设置 |
| POST | `/api/app/toggle` | `/api/gameblocker/app/toggle` | 切换 App |
| POST | `/api/category/toggle` | `/api/gameblocker/category/toggle` | 切换分类 |
| POST | `/api/domain/add` | `/api/gameblocker/domain/add` | 添加域名 |
| DELETE | `/api/domain/{d}` | `/api/gameblocker/domain/{d}` | 删除域名 |

## 拦截原理

### 网站拦截
通过 dnsmasq `address` 指令将游戏域名解析到 `0.0.0.0`：

```
address=/steampowered.com/0.0.0.0
address=/pvp.qq.com/0.0.0.0
```

### 路由后端优先级

1. **RouterService**（OSGi 官方接口，SDK 可用时）
2. **Shell 回退**（Debug 固件 root 权限，修改 dnsmasq/iptables）

管理页「路由后端」字段显示当前使用的后端（`routerservice:...` 或 `shell`）。

## 注意事项

1. **需要 Debug 固件**：普通消费版固件（如 4.2.0.18 V5R2）不支持安装第三方插件
2. **无 Debug 固件替代方案**：使用智慧生活 App「儿童上网保护」
3. **DNS 绕过**：DoH/DoT 或手动 DNS 可能绕过拦截
4. **移动数据**：仅管控连接路由器 Wi-Fi 的设备

## 相关链接

- [智能路由器开放平台业务介绍](https://developer.huawei.com.cn/consumer/cn/doc/smarthome-Guides/31101)
- [HUAWEI HiLink 智能硬件概览](https://developer.huawei.com/consumer/cn/doc/overview/Smart_Home)

## 许可证

MIT License
