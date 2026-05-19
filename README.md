# DroidSockS

一个运行在 Android 设备上的本地 SOCKS5 代理服务器,使用 Kotlin + Jetpack Compose 实现。
将手机变为局域网内的 SOCKS5 代理出口,可供同一 Wi-Fi 下的其他设备(PC、平板等)使用手机的网络出口。

## 截图

<p align="center">
  <img src="https://justmiho.github.io/picx-images-hosting/Screenshot_20260519-164353.7w7g9qs33j.webp" width="320" alt="DroidSockS Dashboard 截图" />
</p>

## 功能特性

- **SOCKS5 服务器**:纯 Kotlin 实现,支持 CONNECT 命令、IPv4 / IPv6 / 域名解析
- **可选鉴权**:支持用户名/密码认证(RFC 1929),留空则匿名访问
- **前台服务**:以 `dataSync` 类型前台服务运行,关闭 Activity 后代理仍可工作
- **实时统计**:上下行字节数、瞬时速率、历史曲线
- **网络信息卡**:展示内网 IP、外网 IP / 归属地、网络探测结果
- **Material 3 + Compose**:Dashboard / Profiles / Tools 多视图

## 技术栈

| 项目 | 版本 |
| --- | --- |
| Kotlin | 2.0.21 |
| AGP | 9.0.1 |
| Compose BOM | 2024.09.00 |
| minSdk | 24 (Android 7.0) |
| targetSdk / compileSdk | 36 |
| Java | 11 |

## 项目结构

```
app/src/main/java/io/github/justmiho/droidsocks/
├── MainActivity.kt
├── socks5/
│   ├── Socks5Server.kt        # SOCKS5 协议核心实现
│   ├── Socks5Service.kt       # 前台 Service 宿主
│   ├── Socks5Controller.kt    # 状态与统计的 StateFlow 单例
│   ├── Socks5Profile.kt       # 端口/账号持久化
│   └── Socks5Link.kt
├── net/                       # IP 探测、本地 IP 获取
└── ui/
    ├── HomeScreen.kt
    ├── dashboard/             # 启动按钮、速率、流量、IP 卡片等
    ├── profiles/
    ├── tools/
    └── theme/
```

## 构建与运行

需要 Android Studio(支持 AGP 9.x)以及 JDK 11+。

```bash
# 调试构建
./gradlew assembleDebug

# 安装到已连接的设备
./gradlew installDebug
```

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `INTERNET` | 代理转发流量 |
| `ACCESS_NETWORK_STATE` | 读取网络状态 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` | 后台保持代理运行 |
| `POST_NOTIFICATIONS` | 显示运行中通知(Android 13+) |

## 使用方式

1. 启动应用,在 Dashboard 中配置监听端口(默认 1080),可选填用户名/密码
2. 点击启动按钮,服务进入前台运行
3. 在其他设备上将 SOCKS5 代理指向 `手机内网 IP:端口` 即可

## 致谢

DroidSockS 的 Dashboard 视觉风格与网络检测功能在交互层面参考了
[FlClash](https://github.com/chen08209/FlClash)(GPL-3.0)。
本项目 UI 与代码均为基于 Jetpack Compose 与 Kotlin 独立重写,未引用其源码。

## License

本项目以 [GPL-3.0](LICENSE) 协议开源。任何基于本项目的衍生作品须以同等协议开源并保留版权声明。
