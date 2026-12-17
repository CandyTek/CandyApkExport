# CandyApkExport 测试平台

平台沿用 CandyReader 的三层测试方式。主机负责单元测试，AndroidX 在应用进程内用真实组件和本地样本验证功能，Python 通过 ADB 操作界面、模拟高负载并分析 LeakCanary 日志。平台随本仓库提供，运行时无需另行检出 CandyReader。

## 快速开始

使用 JDK 17、Android SDK 35、Build Tools 34.0.0、ADB 和 Python 3.9 以上版本。Python 只用标准库。请确认 `JAVA_HOME`、`ANDROID_HOME` 指向本机 JDK 和 SDK，且 `adb` 在 PATH 中。在仓库根目录执行。Windows 使用 `python`，Linux 和 macOS 可替换为 `python3`。

```powershell
git submodule update --init --recursive
python tools/devtest.py --host-only
python tools/devtest.py --device emulator-5554 --full
```

第二条命令中的 `emulator-5554` 换成专用测试机的序列号、IPv4 或 `IPv4:端口`。只给 IP 时会连接 5555。也可以设置 `DEVICE` 或 `ANDROID_SERIAL`。命令行参数优先。设备需已授权、解锁并保持亮屏，运行时请勿同时操作它。

| 需求 | 命令 |
| --- | --- |
| 只检查主机脚本、Debug 和 Release 单测、覆盖率与 Lint | `python tools/devtest.py --host-only` |
| 无设备时检查上述项目并编译隔离的测试、调试、泄漏检测和 R8 包 | `python tools/devtest.py --full --build-only` |
| 设备功能回归，API 21 起 | `python tools/devtest.py --device emulator-5554` |
| 只运行某个方法，多个类或方法用逗号分隔 | `python tools/devtest.py --device emulator-5554 "com.lrqibazc.apkexport.ui.viewer.ExportRoundTripTest#exportedApkIsByteIdenticalAndStillParses"` |
| 设备回归后覆盖安装隔离 R8 包，验证二维码、配对和更新入口 | `python tools/devtest.py --device emulator-5554 --r8` |
| 仅检查分包预览与直传中断恢复 | `python tools/devtest.py --device emulator-5554 "com.lrqibazc.apkexport.ui.install.BundleInstallTest,com.lrqibazc.apkexport.transfer.TransferRecoveryTest"` |
| 查看压力测试场景，无需设备 | `python tools/smoke.py --list` |
| 只运行指定场景和泄漏检查，API 26 起 | `python tools/smoke.py --device emulator-5554 export_apk inspect_apk foreground_restart` |
| 在模拟器上运行所有确定性场景和泄漏检查，跳过 Monkey | `python tools/smoke.py --device emulator-5554 --deterministic` |

Git Bash 下可使用 `DEVICE=emulator-5554 sh tools/devtest.sh --full`。全量模式需要 API 26 或更新系统。依次执行主机检查、设备回归、一次性能采样、R8 分享验证和冒烟测试。任一步骤失败返回非零状态。若需单独重跑，按上表选择相应层。

## 更新回归

`python tools/devtest.py --device emulator-5554 com.rc.updater.AppUpdateTest` 运行更新专项用例。构建脚本用隔离 ID 和调试密钥生成一个版本名为 `999.0`、版本码递增的 APK，只放进测试运行器的 assets。用例在内存中模拟 GitHub 响应，通过真实更新服务下载测试包，确认摘要、签名、版本和清单校验通过后出现安装按钮，并检查损坏文件无法安装。独立用例还会用同一份签名有效的 APK 验证版本标签或功能版本不符时会拒绝安装。用例停在安装确认之前，不访问 GitHub，也不修改设备的安装来源设置。

`--r8` 另测精简后的设置项、非导出组件和安装元数据。更新库自己的 JVM 测试覆盖版本比较、渠道、限流、备用清单与断点续传，执行 `bash gradlew :updater:testDebugUnitTest :updater:lintDebug` 可单独复查。

## 各层覆盖范围

- **主机**。JUnit 验证 APK 导出、二进制 XML、ZIP 文件分类与排序、批量任务、分享缓存和会话。分包测试将实际导出的 `.apks` 读回，对比每个文件的字节，并覆盖空条目、重名、截断、写入失败和预览后分包清单变化。回环 UDP 和 TCP 测试覆盖无效报文、中文多文件清单、长度不符、写失败、取消和重试。JaCoCo 的 `ui` 行统计 JVM 测到的界面包代码，设备用例另计。
- **设备**。AndroidX 自动发现 `app/src/androidTest` 下的用例。临时 SQLite 库验证新装、升级、重开和隐藏名单。真实测试包用于验证导出、清单解析、详情摘要、键盘操作、列表复用与 XML 查看器。性能用例 `measure` 单独运行。
- **界面与泄漏**。脚本从应用菜单导出隔离包并比对 SHA-256，从 ZIP 列表搜索、打开清单并返回，还会验证重启后恢复排序。其余场景包括多选、旋转、大小字体与密度、销毁后台活动、后台进程终止与恢复、滚动渲染和反复打开设置。每个场景检查前台窗口及目标进程崩溃和 ANR。仅隔离冒烟包包含 LeakCanary。即使只选一个场景也要销毁设置页、切到后台并检验日志。发现应用泄漏、未观察到应用对象、分析失败或未完成都会报错。观察期没有触发堆转储并不证明所有页面都没有泄漏。

### 首次启动、权限与导出

```powershell
python tools/smoke.py --device emulator-5554 --deterministic first_run permission_cycle export_apk foreground_restart
```

- `first_run` 保留首次使用提示，先拒绝再打开，确认同意后出现应用行。选择多个场景时该项最先运行。其余场景单独执行时预置同意状态。
- `permission_cycle` 只对新安装的隔离包执行撤销和重新授予，分别核对系统报告的权限和搜索结果。部分定制系统把两项存储权限固定为安装时授权，此时记为 `SKIP` 并保留原因。汇总值为 `null`。显式点名该项时跳过会返回非零退出码。在真机上不自动点击系统权限或安装确认。
- CI 在 API 29 及以上的临时模拟器上另跑 `python tools/devtest.py --device emulator-5554 --r8 --emulator-prompts`。脚本检查模拟器标记，撤销本轮新装隔离包的两项存储权限。测试通过“设置 → 杂项”发起请求，在系统权限控制器窗口核对应用名和按钮资源 ID，先拒绝，再次请求后同意。每次回到应用都检查两项权限的实际状态。报告在同轮目录的 `storage-prompt.txt`。窗口不匹配、按钮缺失或验证失败均判失败。API 21 无运行时权限，不运行该用例。系统安装确认另行人工核对。
- `export_apk` 通过界面导出测试包。隔离的 `-PsmokeLeaks` 构建额外包含受 `android.permission.DUMP` 保护的测试组件，只读取本应用固定路径下的导出样本并返回摘要，脚本与已安装 APK 的 SHA-256 比较。普通 Debug 和 Release 都不含该组件。
- `foreground_restart` 选择不同的排序方式，停止前台进程并重新启动，再核对选中项和列表。读取界面树如遇窗口切换，只重试读取，每次先确认前台包名。不会重复发送上一次输入。
- 每次冒烟运行单独启动带标签过滤的 `adb logcat`，用唯一标记划分场景。日志实时读取，避免小容量日志缓冲区被 WebView 启动输出覆盖。日志流中断、标记缺失均计为失败。结束时仅停止本次采集进程，不清空设备日志或修改日志缓冲区。
- 对已经停止的进程，未达到转储阈值的短暂保留对象不计入新进程。已经开始但未完成的堆分析、明确的转储失败和应用泄漏仍计为失败。当前进程必须有实际观察记录。

[Android checks](../.github/workflows/android.yml) 定义了各系统的测试范围。提交兼容性报告时请列明 API 级别、构建类型、已执行的场景和跳过原因。

### 本地样本与网络故障

设备用例沿用 CandyReader 的主线程操作和条件等待方式。`testing/Ui` 负责启动和销毁页面、把界面线程的断言交回 JUnit。`testing/MiniApk` 在应用缓存中生成临时 ZIP，用 3,000 个资源文件检验筛选与多选，用正常、重复和损坏的分包检验安装提示。预览用例只点击取消或关闭，并核对安装会话数。

传输用例在设备的 `127.0.0.1` 上使用临时端口。HTTP 检查配对、目录隔离、上传中断后重试、Range 下载和撤销。直传模拟对端超时、只发 512 字节就断开，再分块发送完整测试 APK，检查进度、文件摘要和重名文件保护。无需第二台手机，整个过程保持 ADB 网络连接。

真机默认执行确定性场景。**一次性模拟器**上默认额外跑两轮各 6000 次 Monkey 事件，种子为 11 和 23。随机输入可能修改测试环境或触发应用功能，勿使用存有真实数据的模拟器。持续集成配置 API 21、29、33、35 的设备用例及 R8 分享，并在 API 26 以上的矩阵设备上执行确定性场景和泄漏检查。

## 调试和报告

```powershell
$env:ANDROID_SERIAL = "emulator-5554"
python tools/devtest.py --keep
python tools/uidrive.py main assert:listviewApp tap:filter01 dump:sort shot:build/device-tests/sort
python tools/performance.py --runs 5
adb -s $env:ANDROID_SERIAL uninstall com.lrqibazc.apkexport.p2test.test
adb -s $env:ANDROID_SERIAL uninstall com.lrqibazc.apkexport.p2test
```

`uidrive.py` 也支持 `settings`、`long:控件ID`、`text:ASCII`、`key:4`、`xy:x,y`、`longxy:x,y` 和 `wait:秒数`。点击优先匹配资源 ID，也可按文本或无障碍描述查找。脚本只对隔离包的前台窗口发出输入。`performance.py` 同样接受 `--device`，可按[双机采样步骤](#paired)复测。两台设备的传输验证和局域网测速需另行进行。

`build/performance.json` 中的 `mainCreate`、`firstPreDraw` 和 `listPreDraw` 单位是微秒，分别记录主页面创建完成、首次准备绘制、首批应用行准备绘制。三项从同一个 `PRE_ON_CREATE` 回调开始计时，在已启动的测试进程内采集。`coldMs` 是另一次独立冷启动的毫秒值。准备绘制的时间不代表屏幕已经显示内容。比较多轮结果时，请固定样本数量、缓存状态和构建类型。

全量运行开始时打印本次报告目录。结束后先看 `results.json` 的 `passed` 字段。失败或按 Ctrl+C 中断时会保留已执行阶段的结果，未执行的阶段没有对应字段。

| 结果 | 位置 |
| --- | --- |
| 单测、JaCoCo 和 Lint | `app/build/reports/` |
| 全量汇总、设备用例输出、R8 输出 | `build/device-tests/full-*/` 下的 `results.json`、`debug.txt`、`r8.txt` |
| 全量运行的逐场景耗时、错误、失败截图与泄漏日志 | `build/device-tests/full-*/smoke/` |
| 单独运行的 AndroidX 输出和成功标志 | `build/device-tests/instrumentation-*/` |
| 单独运行的冒烟结果、失败截图、LeakCanary 和 Monkey 日志 | `build/device-tests/smoke-*/` |
| 性能样本 | `build/performance.json` |

## 隔离和清理

所有安装都校验 Gradle 输出中的隔离包名，仅操作指定设备。若已有 `.p2test` 或 `.p2test.test`，脚本会停止，避免覆盖已有数据。默认在成功、异常或 Ctrl+C 退出时卸载本次安装的包。只有 `--keep` 成功时保留。ADB 断开或主机进程被强制结束时，请检查测试包和设备设置，确认属于本轮测试后再按上面的命令清理。

压力测试临时修改旋转方向、字体比例、屏幕密度和“不保留活动”，退出相应场景时恢复之前的值。日志使用标记分段，不清空系统日志。真机上的报告和截图可能包括应用名，请保留在本机。

[旧 Root 套件](../tools/device-tests/README.md)会覆盖安装原包，修改偏好并执行分包安装，独立运行。单机隔离测试不验证正式签名覆盖升级、两台真机互传、外置存储授权界面或系统安装确认。

<a id="paired"></a>
## 双机直传与性能采样

在两台专用设备上启用 ADB，解锁屏幕并接入同一可信局域网。下面用 `$sender` 和 `$receiver` 表示两台设备的 IPv4 地址（ADB 端口 5555）。确保隔离包尚未安装，且两台设备的 TCP 和 UDP 26565 端口空闲。

```powershell
python tools/devtest.py --build-only --r8
python tools/paired.py $sender $receiver
```

双机脚本检查 APK 的隔离标识，安装刚构建的两个包。它先启动接收端，再启动发送端，验证等待超时、拒绝、异常截断、紧接的两批接收和重复文件名。测试完成后卸载两台设备上本次安装的隔离包。常规设备回归排除这个需要两台设备的用例和单独运行的性能测试。

以下是另一次独立测试。先用上述构建命令生成隔离包。主机需有标准 Android 调试密钥，并允许测试机连接主机临时监听的 TCP 端口。每台设备会临时安装 **301 个无权限、无代码的样本 APK**。请预留安装和清理时间。脚本拒绝已被占用的样本包名前缀。

```powershell
python tools/devtest.py --device $sender --prebuilt --keep
python tools/devtest.py --device $receiver --prebuilt --keep
python tools/installed_benchmark.py $sender $receiver --runs 5
```

脚本在退出时卸载本轮安装的性能样本，结果在 `build/performance-api<API>.json`。同一 API 的设备请分开测量并分别保存结果。上面的 `--keep` 会保留两个隔离包。确认是自己本轮安装的包后，分别执行下列清理命令。

```powershell
foreach ($ip in @($sender, $receiver)) {
    $serial = "${ip}:5555"
    adb -s $serial uninstall com.lrqibazc.apkexport.p2test.test
    adb -s $serial uninstall com.lrqibazc.apkexport.p2test
    adb -s $serial shell pm list packages org.apktoolhua.bench.
}
```

样本包列表应为空。若设备掉线或进程被强制中断，只清理核实属于本轮的样本。不要提交原始报告、个人设备标识、配对信息或测试画面。如需分享结果，请仅提供脱敏后的汇总统计。
