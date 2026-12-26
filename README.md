# 倒数日 APP

安卓倒数日应用：添加/编辑/删除重要日子，置顶大数字显示还剩几天，支持颜色、备注、每年重复、纪念日（已过天数）模式。数据只存本机。

## 当前版本
- v3.5（versionCode 12）：蓝白卡片风界面（可切回玻璃皮肤风）、去掉倒数本页与拍照按钮、我的页只留账号+设置入口、新增「更多」页自研小软件下载（东东音乐/东东视频/番茄专注/习惯打卡，源码在 `mini-apps/`，中文下载页：音乐.html / 视频.html / 专注.html / 打卡.html）。
- v1.3（versionCode 4）：修复检查更新地址（改连本仓库 jiangyuan23/-）。
- v1.2（versionCode 3）：7套皮肤+自定义皮肤。
- v1.1（versionCode 2）：苹果通透玻璃 UI、新增检查更新、版本显示、更新日志。
- v1.0（versionCode 1）：首版。

## 检查更新怎么用
打开 APP 拉到最下面，点「检查更新」。APP 会读取本仓库的 `version.json`：
- 有新版：弹窗显示更新日志，点「下载安装」自动下载并调起安装（首次需允许安装未知应用）。
- 无新版：提示已是最新版。

说明：APK 以 Base64 文本 `dao-shu-ri.apk.b64` 存放（推送工具只支持文本文件），APP 下载后自动解码安装。

## 以后发新功能流程
1. 改源码（`src/com/dongdong/daoshuri/`），同步改 `MainActivity` 里的 `VERSION_CODE` / `VERSION_NAME` / `CHANGELOG`。
2. 升 versionCode（`AndroidManifest.xml` 与 `build.sh` 同步）。
3. 本地跑 `build.sh` 打包签名自检（需要 JDK17 + Android SDK build-tools 34，签名 keystore 只存本地、不要提交到仓库）。
4. 把新 APK 转 Base64 覆盖 `dao-shu-ri.apk.b64`，更新 `version.json`（versionCode、versionName、changelog、download_url），推送到 main 分支。
5. 手机上旧版点「检查更新」即可升级，数据保留（同包名同签名覆盖安装）。

## 构建
原生 Java 单 Activity，无第三方依赖。`build.sh` 用 aapt2/d8/zipalign/apksigner 手动打包，minSdk 24，targetSdk 34。
