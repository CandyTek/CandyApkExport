# CandyApkExport

[English guide](README.en.md)

在 Android 上查找、导出和分享已安装应用。可以单独保存 APK，批量备份，查看安装包里的文件和 AndroidManifest.xml，或在可信局域网内传输。

**2.0 RC4（14）尚未发布。** 最低 Android 5.0（API 21）。正式发布后，请从 [GitHub Releases](https://github.com/CandyTek/CandyApkExport/releases) 获取签名 APK，按发布说明核对摘要。开发者可按下文从源码构建。已有安装升级前请阅读[更新记录和回退说明](CHANGELOG.md)。

## 应用更新

在 **设置 → 关于 → 手动更新** 查询 GitHub Releases，默认只检查正式版。**更新频次** 可选每天、每周或永远不检查。自动检查默认关闭，开启后会在启动时按所选周期检查，按渠道从上次成功检查算起。预发布版和备用清单可以单独开启。

发现新版本时，选择 **跳过此版本** 可停止该版本的自动提醒，选择 **不再提示** 会关闭自动检查。两种情况下都可以手动更新。选择 **立即更新** 开始下载，可以暂停、续传或转到后台。再次点“手动更新”可回到进度页。应用核对摘要、包名、签名和版本等信息后才显示安装按钮，最后由 Android 确认安装。自行构建的 APK 可能与正式版签名不同，无法直接覆盖。仓库没有可用版本时可从提示页前往发布页查看。

## 第一次导出

1. 阅读首次启动的说明。接受后，应用在本地扫描已安装的软件并缓存名称。拒绝存储权限仍可搜索。导出前请授予所需权限，并在设置中选择可写目录。不同系统对共享存储的限制可能不同。
2. 搜索应用名、拼音或包名。点一条结果，选择 **备份应用**。批量操作时长按一条结果，勾选其他应用后点导出按钮。若启用了「点击直达」，请先切回普通菜单。
3. 从侧栏打开 **文件浏览** 查看结果。可点击路径逐级返回，在当前目录搜索、排序、显示隐藏项或新建文件夹。默认文件夹是共享存储中的 `备份ApkExport`。导出的是安装文件，应用内的账号、设置、游戏存档等数据不包含在内。

<p>
  <img src="docs/images/settings.png" width="270" alt="设置首页，自定义入口位于外观和杂项之间">
</p>

图为 Android 13 上隔离测试版的设置页。正式包名是 `com.lrqibazc.apkexport`。

### 列表和筛选

- 在 **设置 → 自定义 → 列表字体** 选择系统字体，或从文件选择器导入 TTF、OTF、TTC 字体并预览。单个文件最大 64 MB，新导入的字体会替换上一次的副本。可随时恢复系统默认字体。
- 右侧栏按本机和已安装应用的实际 API 级别生成筛选刻度。Android 7.0 及以上还可以按最低 SDK 筛选。
- 在应用的 **活动列表** 中长按一行，可复制类名或组件名、运行活动、创建快捷方式或打开应用设置。系统限制启动的活动仍可复制名称。

### 命名和分包

默认命名规则为 `?P-?C`。例如，包名为 `org.example.reader`、版本码为 12 的普通应用会导出为 `org.example.reader-12.apk`。已有同名文件会尝试增加 `(1)`、`(2)` 等后缀。

| 规则 | 含义 |
| --- | --- |
| `?N`、`?P` | 应用名、包名 |
| `?V`、`?C`、`?A` | 版本名、版本码、批量序号 |
| `?Y`、`?M`、`?D` | 年、月、日 |
| `?H`、`?I`、`?S` | 时、分、秒 |

普通应用生成单个 `.apk`。列表里带绿色多层安卓图标的应用会生成含基础包和已安装分包的 `.apks`。保留整份文件，使用本应用打开后核对清单，再按系统提示安装。分包可能与另一台设备的架构、语言或屏幕密度不兼容。请只安装来源可信的文件。

## 分享和接收

- **系统分享**　点应用 → 分享应用，在系统选择器中选目标应用。返回可取消。接收方取得的是本次分享文件的只读访问权，已另存的副本由对方保管。
- **设备直传**　将两台设备接入同一可信局域网。接收方从侧栏打开「接收文件」，发送方点应用 → 直接发送 → 目标设备。核对来源、文件列表、总大小和保存位置后确认。新版等待 30 秒，部分旧版只等 10 秒。兼容 RC3 等采用原版协议的设备，以及采用确认协议的版本。两端均支持批量传输时，多个文件共用一条连接。
- **网页下载**　点应用 → 二维码，开启分享。应用模式只提供选中的 APK 或 APKS。扫描二维码或使用分享端复制的链接即可自动验证。手动打开屏幕上显示的地址，或扫描已失效的链接时，输入当前的 8 位一次性码。
- **网页文件传输**　从侧栏打开网页文件传输。**默认共享主存储根目录，允许上传。** 可在「设置 → 传输 → 网页可访问目录」选择范围并确认，与 APK 导出目录互相独立。仅在 Android 存储权限允许的范围内读写，上传不会覆盖同名文件。可单独关闭上传。

「使用一次性码」默认开启。每个码只能使用一次，5 分钟后失效。点二维码可提前换码。关闭此选项后，有网页访问密码时需要输入密码，**没有密码时，网络内任何能连接到设备的人都能访问**。请勿转发含码链接。浏览器会话持续 30 分钟，下载链接仅对创建它的会话有效，5 分钟后过期。更改认证方式、正在使用的密码或共享目录会停止当前分享。使用后请在分享端关闭开关，单独关闭浏览器标签页会让服务继续运行。

**直传与网页分享均未加密。** 设备发现会广播设备名。一次性码和接收确认不能防止同一网络中的人旁听。请勿在公共网络上传输敏感文件。仅主动使用市场查询或打开市场网页时才向对应站点提交包名。冻结操作依赖黑阈。更多信息见[权限与数据流](docs/PRIVACY.md)。

## English quick start

RC4 is an unreleased candidate for Android 5.0 and later. Once published, obtain the signed APK from [GitHub Releases](https://github.com/CandyTek/CandyApkExport/releases) and verify its checksum. Review the first-run notice, grant storage access when needed and select a writable folder. Search for an app, tap it and choose **Export app**. Keep all parts of a split install together in the exported `.apks` file.

Choose **Share app** for the Android chooser. **Send directly** also supports older LAN peers. Confirm the incoming files on the receiving device. For browser access, scan the QR code or enter the current eight-digit code. File sharing defaults to the shared storage root with uploads enabled. Disabling codes without setting a password allows anyone on the network to connect. Use a trusted network and stop sharing when done. Both modes send unencrypted data.

## 反馈

请在[项目 Issues](https://github.com/CandyTek/CandyApkExport/issues) 提交脱敏反馈。安全问题请先阅读 [SECURITY.md](SECURITY.md)，公开页面不要提交含码链接、一次性码、私有 APK、完整日志或敏感复现细节。参与开发请参阅[贡献指南](CONTRIBUTING.md)与[行为准则](CODE_OF_CONDUCT.md)。

## 构建与检查

请使用 `git clone --recurse-submodules https://github.com/CandyTek/CandyApkExport.git` 获取源码和更新库。GitHub 自动生成的源码 ZIP 不含子模块内容。使用 JDK 17、Android SDK 35 和 Build Tools 34.0.0。项目使用 Gradle Wrapper 8.9，最低 Android API 21，目标 API 29。

```powershell
git submodule update --init --recursive
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:assembleRelease
```

Linux 和 macOS 下将命令开头替换为 `bash gradlew`。Debug 默认使用 Android 调试密钥，Release 输出未签名 APK。详见[贡献指南](CONTRIBUTING.md)和[设备测试](tools/device-tests/README.md)。

## 自动化测试

安装 Python 3.9+，将 Android SDK 的 `platform-tools` 加入 PATH。从仓库根目录运行以下命令，将示例序列号换成测试机的序列号或 IP。

```powershell
python tools/devtest.py --host-only
python tools/devtest.py --device emulator-5554 --full
python tools/smoke.py --list
```

全量测试包含主机脚本、Debug 和 Release 单测、JaCoCo、Lint、AndroidX 设备回归、性能采样、R8 分享验证、界面压力测试和 LeakCanary 检查。请使用已解锁的 API 26 或更新的测试设备。脚本只在指定设备上安装独立包，结束后自动卸载。API 21 起可单独运行设备回归。

每次全量运行会在 `build/device-tests/full-*/results.json` 汇总结果。可按[测试平台指南](docs/TESTING.md)单独复测 APK 导出、清单查看、分包预览、传输中断恢复或进程重启等场景。

## 冻结功能与许可

当前应用使用黑阈接口。`icebox-sdk` 作为独立模块保留，便于后续扩展冻结功能。可执行 `bash gradlew :icebox-sdk:assembleDebug` 单独构建。

参见 [GPLv3](LICENSE) 和[第三方组件与素材](THIRD_PARTY_NOTICES.md)。
