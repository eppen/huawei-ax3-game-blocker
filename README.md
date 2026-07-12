# 华为路由 AX3 Pro new 游戏拦截插件

禁止访问游戏相关 App 和网站的华为路由器插件，适配 **AX3 Pro new** 及同系列 OpenEE 平台路由器。

## 功能特性

- **游戏 App 拦截**：覆盖王者荣耀、和平精英、原神、崩坏星穹铁道等 20+ 主流手游
- **游戏网站拦截**：拦截 Steam、Epic、TapTap、4399 等游戏平台和社区
- **DNS 黑名单**：通过 dnsmasq 将游戏域名解析到 0.0.0.0，阻止访问
- **分类管理**：按游戏平台、手游、直播、下载站、社区等分类批量控制
- **自定义域名**：支持手动添加额外域名到黑名单
- **Web 管理界面**：浏览器访问 `http://<路由器IP>:22880` 进行管理

## 技术架构

```
┌─────────────────────────────────────────┐
│           Web 管理界面 (HTML/JS)         │
│              端口 22880                  │
├─────────────────────────────────────────┤
│         REST API (GameBlockerREST)       │
├─────────────────────────────────────────┤
│    BlockerService → GameRuleEngine       │
│         ↓              ↓                 │
│    配置管理        DNS/iptables 规则     │
├─────────────────────────────────────────┤
│      OpenEE 平台 + OSGI Bundle (JVM)     │
│         华为路由 AX3 Pro new 固件          │
└─────────────────────────────────────────┘
```

## 前置条件

1. **Debug 固件**：向华为开发者发送路由器序列号，申请 Debug 版本固件
2. **开发环境**：JDK 1.8 + Maven 3.6+
3. **（可选）华为 SDK**：从华为开发者官网下载路由器插件 SDK

## 快速开始

### 1. 编译插件

```bash
cd huawei-ax3-game-blocker

# 直接编译（无需华为 SDK）
mvn clean package

# 或使用完整构建脚本（生成 .apk 安装包）
bash scripts/build-apk.sh
```

### 2. 安装到路由器

```bash
# 方式一：使用华为官方插件上传工具
# 将 target/ax3-game-blocker-1.0.0.apk 上传至路由器

# 方式二：Debug 固件手动安装
scp target/ax3-game-blocker-1.0.0.jar root@192.168.3.1:/opt/openeE/bundles/
```

### 3. 访问管理界面

浏览器打开：`http://192.168.3.1:22880`

## 项目结构

```
huawei-ax3-game-blocker/
├── pom.xml                          # Maven OSGI Bundle 配置
├── src/main/java/
│   └── com/huawei/gameblocker/
│       ├── Activator.java           # OSGI 插件入口
│       ├── api/                     # REST API
│       ├── config/                  # 配置管理
│       ├── data/                    # 黑名单数据加载
│       ├── filter/                  # DNS/iptables 规则引擎
│       ├── service/                 # 核心业务服务
│       └── util/                    # HTTP 服务器、Shell 执行器
├── src/main/resources/
│   ├── blocklist/
│   │   ├── domains.json             # 游戏网站域名库
│   │   └── apps.json                # 游戏 App 特征域名
│   └── META-INF/permissions.perm    # OSGI 权限声明
├── www/                             # Web 管理界面
│   ├── index.html
│   ├── css/style.css
│   └── js/app.js
└── scripts/
    ├── build-apk.sh                 # 构建安装包
    └── install-sdk.sh               # 安装华为 SDK
```

## API 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/status` | 获取拦截状态 |
| GET | `/api/apps` | 获取游戏 App 列表 |
| GET | `/api/categories` | 获取网站分类列表 |
| GET | `/api/domains` | 获取自定义域名 |
| POST | `/api/toggle` | 开启/关闭拦截 `{"enabled": true}` |
| POST | `/api/config` | 更新设置 |
| POST | `/api/app/toggle` | 切换 App 拦截 `{"appId": "...", "block": true}` |
| POST | `/api/category/toggle` | 切换分类拦截 |
| POST | `/api/domain/add` | 添加自定义域名 |
| DELETE | `/api/domain/{domain}` | 删除自定义域名 |

## 拦截原理

### 网站拦截
通过 dnsmasq 的 `address` 指令将游戏域名解析到 `0.0.0.0`：

```
address=/steampowered.com/0.0.0.0
address=/pvp.qq.com/0.0.0.0
```

### App 拦截
手游没有独立的系统级 API 可调用，本插件通过拦截 App 联网时使用的域名来实现等效阻断。每个游戏 App 配置了其主要服务器域名列表。

### 设备定向拦截
默认拦截所有设备。关闭"拦截所有设备"后，可通过 API 配置目标 MAC 地址，仅对指定设备生效。

## 注意事项

1. **需要 Debug 固件**：普通消费版固件不支持安装第三方插件
2. **DNS 绕过**：使用 DoH/DoT 或手动 DNS 可能绕过拦截，建议在路由器关闭加密 DNS
3. **移动数据**：本插件仅管控连接路由器 Wi-Fi 的设备，移动数据网络不受影响
4. **官方替代方案**：AX3 Pro new 自带的「儿童上网保护」已支持游戏 App 拦截，可在智慧生活 App 中直接使用

## 扩展黑名单

编辑以下文件后重新编译部署：

- `src/main/resources/blocklist/domains.json` — 添加游戏网站域名
- `src/main/resources/blocklist/apps.json` — 添加游戏 App 及其联网域名

## 许可证

MIT License
