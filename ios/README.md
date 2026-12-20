# 云枢 CloudPivot · iOS 测试工程 0.1.0

这是独立 iPhone 原生工程（Swift + UIKit + WKWebView），**不是 .ipa，也不是 APK 转换产物**。业务仍由现有 H5 提供，无需重写审批流程。适用于 iOS 16 起，仅依赖 Apple 系统框架，无 CocoaPods、SPM 包或远端构建服务。解压后直接打开 `CloudPivot.xcodeproj`。

## 取材与边界

基线为私库 Jiusheng01/CloudPivot 已发布 Android 默认分支 `b1837d46725e746649fbc8b447c72b521b63428e` 的 README、AppPrefs、设置、扫码、主界面与图标；业务 H5 入口取自该基线：`https://zc.quanlianbao.cn/mobile/`。iOS 使用同一套「云核」图标；安装目标独立，签名前确认公司可用的 Bundle ID。未将实验分支的 Compose 原生原型或原生 API 探针当成稳定功能。未改动 Android 仓库或云枢服务器。

**已有代码**：独立 WKWebView、网页登录与持久化网页会话、返回/刷新/加载与错误提示、设置/关于、公司 HTTPS 源配置、确认后清除缓存或会话、HTTPS 同源二维码、用户触发的外链确认，以及同源普通附件的 WebKit 下载与系统分享。文件上传使用 WebKit 自带文件选择器，不注入脚本、不读取密码或 Cookie。切换服务器先清除当前 App 的旧网页数据并重建 WebView；不改变 Safari 的数据。扫码不用于替安卓业务系统重新授权。iOS 只允许明确同源（含端口）；SSO 跨站登录、跨源附件 CDN、H5 特有 blob/base64 下载、开放平台 JS 桥、消息推送和实验分支原生页面未实现或未验证。禁止在未确认域名所有权的情况下扩大信任范围。

## 自己的 iPhone 先试

1. 在已安装**完整 Xcode 和 iOS SDK** 的 Mac 上打开工程；选择 CloudPivot target → Signing & Capabilities，勾选 Automatically manage signing，选择本机已登录的本人/公司 Team。Bundle Identifier 用该 Team 能注册、且之后能持续维护的值，不要占用现有正式应用标识。
2. 连接并信任 iPhone，按 Xcode 提示在手机上启用开发者模式；在 Xcode 顶部选择这台手机并点 ▶ Run。本人免费 Apple Account 可用于本人设备上的限时开发测试，不能把包自由发给同事。若 Xcode 报设备系统版本高于当前 SDK，应先配置可支持该设备的 Xcode。
3. 第一次真实联调只用公司同意的测试环境/账号。此包**没有**预置或导出任何账号、证书或描述文件。不要把 Apple Account 密码、私钥、p12、描述文件、云枢登录信息放在聊天、工程或 Git 内。

## 在 Mac 做本地检查

在工程目录执行 `bash scripts/build.sh simulator`：先跑真实 Swift URL 策略测试，再构建模拟器 .app。它不能装在 iPhone 上。模拟器离线冒烟：启动一个 iPhone 模拟器，`xcrun simctl list devices booted` 找到对应 UDID，再执行 `bash scripts/build.sh smoke <UDID>`。启动后应看到「离线自检」；可打开更多→设置。离线模式只存在于 Debug 模拟器，不连接业务域名、不验证真实登录。

## 给已注册 iPhone 导出本地签名 IPA

需要 Apple Developer Program 团队的授权、匹配的 Bundle ID、签名身份和包含目标设备的 provisioning profile。推荐 Xcode 选择 Any iOS Device → Product → Archive → Organizer → Distribute App → 按 Xcode 版本选 Release Testing（旧称 Ad Hoc）→ 注册设备、签名并 Export。导出的 IPA 仍只适用于被允许的设备。公司多人持续内测可改用 TestFlight，须授权上传 App Store Connect，并遵守外部测试审核等要求；本工程没有上传或开启 TestFlight。

已有本机签名材料时，可用 `TEAM_ID=实际团队 BUNDLE_ID=实际标识 bash scripts/build.sh archive`。输出归档，不会上传；导出命令为 `bash scripts/build.sh export "<.xcarchive 路径>" "<该团队本地导出的 ExportOptions.plist>"`。脚本仅允许调试/已注册设备测试导出，不创建签名身份、不上传 Apple，不提供通用描述文件。未下载签名材料时，先在 Xcode 的账号/签名界面完成所需授权。

[Apple：账号与设备测试](https://developer.apple.com/help/account/basics/about-your-developer-account) · [Apple：向注册设备分发](https://developer.apple.com/documentation/xcode/distributing-apps-to-your-development-devices) · [Apple：TestFlight](https://developer.apple.com/testflight/)

## 验收表（未在 iPhone 上执行）

- 模拟器：编译后离线启动，设置、关于、非法 HTTP 地址拒绝、无相机提示。
- 真机：用授权测试账号全新登录、切换组织、强退重开验证会话，退出后不再显示已登录数据；切换服务器不能看到旧网页或返回旧页面。
- 同一测试账号、设备网络对照 Safari 与 iOS 客户端：打开门户、列表与同一个二级详情；分别记录「能进路由」和「内容正确显示」。两端空白不直接断言客户端故障。
- 独立测试记录验证单个文件选择/上传、正常 HTTPS 附件下载、扫码打开同源页面、无相机权限提示、扫码陌生域名拒绝。未获得授权不测试生产审批、写入、跨组织记录或第三方 SSO。
- 这次交付环境是 Linux、没有 Xcode/iOS SDK；已做静态工程与包结构检查，没有声称通过 Apple 编译、模拟器运行、真机登录、签名或分发。上线前还需基于实际 H5 数据处理完成公司隐私/分发审核。

## GitHub Actions 无签名编译

`ci/ios-simulator-build` 上的 iOS 源码更新会触发 `iOS simulator build`。该工作流使用 GitHub 的 macOS runner，先运行 URL 规则测试，再构建并上传只适用于 iOS 模拟器的 `.app` ZIP。不需要 Apple 账号，不签名，不发布，不联调云枢服务器。
