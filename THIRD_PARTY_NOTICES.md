# 第三方组件与素材

本清单记录仓库中的依赖、来源和应用内署名。各组件的许可与版权声明分别保留。
版本以 [应用构建脚本](app/build.gradle) 和对应模块为准。

## 应用更新

[RC Updater for Android](https://github.com/CandyTek/github-rc-updater-android) 通过 [Git 子模块](github-rc-updater-android) 按指定提交编译，使用 Apache-2.0。APK 在 `assets/rc-updater/` 中保留库的 LICENSE 和 NOTICE。

## 冻结功能

| 组件 | 仓库位置 | 使用情况 |
| --- | --- | --- |
| [黑阈停用接口](https://github.com/brevent/brevent-disabled) | `app/libs/brevent-protocol-base-3.0.7.aar` | 主应用调用黑阈接口。链接指向相关接口项目，本地 AAR 的版本取自文件名。 |
| [IceBox SDK](https://github.com/heruoxin/IceBox-SDK) | [icebox-sdk](icebox-sdk) | 保留独立的 Android Library 源码，供后续接入。主应用目前未依赖此模块。 |

黑阈 AAR 的 SHA-256 为 `9c022cdbec54cf1f94cd93c87134703b7d1276c2b60eb1a5458d486d4b1ac83e`。
仓库中未记录此 AAR 的对应上游提交、IceBox 副本的确切版本以及两者的单独授权文件。

## 本地维护记录

- IceBox 的停用 Bintray 脚本中曾标注 `com.catchingnow.icebox:SDK:1.0.5`，作者 heruoxin。
  已移除未启用的发布配置，继续用 AndroidX 注解独立构建。注释中的版本无法证明源码版本。
- APKParser 旧发布属性指向下表的上游仓库，作者 Jared Rummler，坐标
  `com.jaredrummler:apk-parser:1.0.2`（versionCode 3）。当前不向 OSSRH 发布，
  已移除未被构建引用的 POM 属性。上游仓库级 BSD 3-Clause 与文件级 Apache 声明的核对结果见下。
- PhotoView 保留本地源码与资源前缀，移除没有断言的 Android 模板测试。真实设备测试单独在 app 中运行。

## Android 代码

| 来源 | 用途或位置 | 许可记录 |
| --- | --- | --- |
| [APKParser](https://github.com/jaredrummler/APKParser) | [apk-parser](apk-parser) 中的 APK 和二进制 XML 解析代码 | 源文件保留 Jared Rummler 等作者的 Apache 2.0 声明 |
| [PhotoView](https://github.com/bm-x/PhotoView) | [photoview](photoview) 中的缩放控件 | 参见应用内署名，仓库未记录对应提交 |
| [ZXing](https://github.com/zxing/zxing) | Core 3.3.3，生成二维码 | Apache 2.0，其他声明见应用内署名 |
| [Apache Commons FileUpload](https://commons.apache.org/proper/commons-fileupload/) | 1.6.0，解析上传请求 | [NOTICE](app/src/main/assets/licenses/commons-fileupload-1.6.0-NOTICE.txt) |
| [Apache Commons IO](https://commons.apache.org/proper/commons-io/) | 2.19.0，限制上传输入流长度 | [NOTICE](app/src/main/assets/licenses/commons-io-2.19.0-NOTICE.txt) |
| [Desugar JDK Libs](https://github.com/google/desugar_jdk_libs) | NIO 2.1.5，兼容旧系统的上传输入流 | [GPLv2 + Classpath Exception](app/src/main/assets/licenses/desugar_jdk_libs_nio-2.1.5-LICENSE.txt) 和 [R8 适配代码许可](app/src/main/assets/licenses/desugar_jdk_libs_configuration_nio-2.1.5-LICENSE.txt) |
| [Volley](https://github.com/google/volley) | 1.2.1，网络请求 | Apache 2.0 |
| [AndroidX](https://android.googlesource.com/platform/frameworks/support/) | DocumentFile 1.0.1、注解及项目内修改过的 FileProvider | Apache 2.0 |

[Apache 2.0 许可全文](app/src/main/assets/licenses/Apache-2.0.txt) 随 APK 提供。
AndroidX Test Runner 1.5.2 和 Kotlin 标准库 1.9.20 仅用于设备测试，JUnit 4.13.2 用于本地测试。

[CandyReader](https://github.com/CandyTek/CandyReader/tree/acf4e26/tools) 的单设备测试流程、界面驱动、LeakCanary 日志判定和[设备端界面辅助工具](https://github.com/CandyTek/CandyReader/blob/acf4e26/app/src/androidTest/java/com/rc/novelreader/testing/Ui.java) 按本项目改编，沿用 GPLv3。仅隔离冒烟测试的 Debug 包通过 [isolated.gradle](tools/device-tests/isolated.gradle) 引入 [LeakCanary 2.14](https://github.com/square/leakcanary)（Apache 2.0）。

应用内还保留了 [APK Kit](https://github.com/ghmxr/apkextractor)、
[FileShare](https://github.com/uebian/FileShare) 与
[SmartRefreshLayout](https://github.com/scwang90/SmartRefreshLayout) 的原项目署名。
网页服务的认证、文件范围和传输处理已在本项目中修改。

## 2026-12-17 来源复核

下表列出用于比对的公开版本。本地源码没有完整的导入记录，不能用比对日期或构建注释推断精确来源。

| 对象 | 证据与本地差异 | 公开前处理 |
| --- | --- | --- |
| 黑阈 | [示例构建脚本](https://github.com/brevent/brevent-disabled/blob/83b3921d36fd5b0353936f8671090cf87c211629/brevent-protocol-base-demo/build.gradle) 使用同名坐标 3.0.7。上表的摘要只标识仓库副本 | 补可验证的原件与二进制再分发授权。无法取得时，移除 AAR 及依赖该接口的入口后重测 |
| IceBox | [1.0.5 构建记录](https://github.com/heruoxin/IceBox-SDK/blob/55dd857d74ae4d149117849293168a5b307b30b7/sdk-client/build.gradle)。忽略注释、空白与 AndroidX 包名后 6 个 Java 文件有 5 个一致，IceBox.java 等有注解差异 | 尚无独立授权记录。取得许可或从对外源码移除独立模块并调整构建 |
| PhotoView | [上游构建文件](https://github.com/bm-x/PhotoView/blob/5e20691bb7c37e4ca3f678574a16a53e5006aaa6/library/build.gradle) 注释提到 1.4.1 和 Apache 2.0。3 个 Java 文件中 2 个按上述方法一致，本地 PhotoView.java 增加 onDoubleTap2 等改动 | 注释不足以证明授权。补上游许可或更换有明确许可的缩放控件 |
| APKParser | [上游 LICENSE.txt](https://github.com/jaredrummler/APKParser/blob/4b2590b959df4d669d1b7db25e97d58344def726/LICENSE.txt) 支持旧 POM 的 BSD-3-Clause 记录，署名 Jared Rummler 和 Liu Dong。本地文件另有 Apache 2.0 文件头，解析与错误处理有本地改动 | 保留两类声明。应用内包含 BSD 条款，assets 包含 Apache 全文。逐文件保留原作者与修改记录 |

## 网页与图形资源

- [网页资源](app/src/main/assets) 中的 [jQuery](https://github.com/jquery/jquery/blob/3.4.1/LICENSE.txt) 内嵌版本为 3.4.1。[Waves](https://github.com/fians/Waves)、[download.js](https://github.com/rndme/download) 和 [Showdown](https://github.com/showdownjs/showdown) 对应上游 MIT 项目。[Code Prettify](https://github.com/google/code-prettify) 对应 Apache 2.0 项目。后四者的压缩或修改副本未保留可验证的发行标签，公开前逐件与上游发行文件核对，无法匹配时从可追溯的版本重新引入并复测离线预览及下载。已去掉未使用的脚本加载器。
- 原 [Fontello](https://fontello.com/) 字体没有字形清单，原 [Kentaury 灯塔照片](https://backiee.com/wallpaper/lighthouse-in-the-mountains/120877) 没有再分发记录。RC4 已移除字体、图片和缩略图。网页改用系统字符，抽屉使用本项目的 [Android 矢量图](app/src/main/res/drawable/bg_drawer3.xml)。
- 插画来源为 [unDraw](https://undraw.co/license)（Katerina Limpitsouni）。图标包括 [Icons8](https://icons8.com/)、[Google Fonts 图标](https://fonts.google.com/icons)、[Material Design Icons](https://github.com/Templarian/MaterialDesign) 和 [Iconfont](https://www.iconfont.cn/)。各商标归其权利人所有。未逐个对应到原件的图标仍须核查，尤其是 Iconfont 的作者许可。无法核对时替换为自行绘制或来源明确的图标。

[应用内第三方声明](app/src/main/java/com/lrqibazc/apkexport/ui/settings/OpenSourceLicenseActivity.java) 同步移除已退役素材并标注来源缺口。上述待核对项影响对外发布，现有资料不足以认定整个源码和 APK 均已获得再分发许可。
