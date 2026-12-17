# 权限与数据流

首次启动时，用户同意后应用才会扫描已安装的软件。导出和分享针对安装包，不包含被导出应用的私有数据。

## Android 权限

| 权限 | 触发场景与影响 |
| --- | --- |
| QUERY_ALL_PACKAGES | 首次同意后读取可见安装包，在私有数据库中缓存名称、包名和隐藏项 |
| READ_EXTERNAL_STORAGE、WRITE_EXTERNAL_STORAGE | 导出、直接访问文件和接收所需。系统版本、旧式共享存储策略和用户选定的目录授权共同决定可用性。拒绝存储权限仍可搜索 |
| INTERNET、ACCESS_NETWORK_STATE、ACCESS_WIFI_STATE、FOREGROUND_SERVICE | 网络状态与地址、设备发现和传输、网页前台服务、主动市场查询。关闭分享停止监听并撤销会话 |
| REQUEST_INSTALL_PACKAGES、REQUEST_DELETE_PACKAGES | 用户发起安装或卸载。安装来源授权和最终确认由系统处理，取消不应报成功 |
| me.piebridge.brevent.permission.BREVENT_DISABLED、KILL_BACKGROUND_PROCESSES | 黑阈停用接口与旧的本应用进程清理调用。缺少后端时仍可正常导出 |
| android.permission.INSTALL_SHORTCUT、com.android.launcher.permission.INSTALL_SHORTCUT | 创建桌面快捷方式的旧兼容入口。新系统走启动器的固定快捷方式确认 |

`allowBackup=false`，不依赖自动备份恢复私有偏好、数据库或临时缓存。共享存储中的导出文件独立存在。不同厂商的设备间迁移行为仍可能不同，参见 [Android 备份说明](https://developer.android.com/identity/data/autobackup)。

## 网络和分享

- “检查更新”通过 HTTPS 请求本项目的 GitHub Releases。启动检查、预发布版和备用清单默认关闭。启用备用清单后，GitHub API 请求失败或受限时会尝试从最新正式版下载 `updates.json`。GitHub 可看到网络请求的来源地址，检查不上传应用清单、文件、设备名称或账号信息。
- 选择下载后，更新包写入应用私有缓存。前台服务用于显示下载进度，通知不可用时可从“检查更新”返回进度页。只有用户点击安装才会把安装包提交给系统。
- 查询市场或打开对应市场页面时，会把选定的包名发给相应站点。在“关于”页点击项目主页会打开 GitHub。
- 设备发现会广播设备名。直传接收方能看到来源地址和文件信息。网页分享和直传都在局域网使用明文，配对和确认无法防止旁听。请在可信网络上使用，操作完成后关闭服务。
- 网页文件模式只共享导出目录中的 `WebShare` 子目录。开启上传前请核对分享范围，使用后及时关闭。
- 系统分享向选定的应用授予文件的只读访问权。接收方可能保存副本。请先确认分享对象和文件内容。

## 提交反馈

请勿上传应用清单、原始日志、二维码、配对码、会话信息或私人 APK。提交截图前检查状态栏、通知、网络信息与路径。更多说明见[安全反馈](../SECURITY.md)。
