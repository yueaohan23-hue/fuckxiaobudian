# 小步点去广告

lsposed模块，需要root，致敬清新和minimax m4，交流群1131916638

<!-- PROJECT SHIELDS -->

<!-- PROJECT LOGO -->
<br />

<p align="center">
  <a href="https://github.com/yueaohan23-hue/fuckxiaobudian">
    <img src="小步点图标_透明_512.png" alt="Logo" width="80" height="80">
  </a>

  <h3 align="center">草泥马的小步点广告</h3>
  <p align="center">
    去除小步点广告，非常强大，内置很多策略，未唤醒的广告也能消杀，草泥马的小步点制作者，fuck you，致敬清新和MiniMax M4，交流群1131916638
    <br />
    <a href="https://github.com/yueaohan23-hue/fuckxioabudian"><strong>探索本项目的文档 »</strong></a>
    <br />
    <br />
    <a href="https://github.com/yueaohan23-hue/fuckxioabudian/releases/new">查看应用包</a>
    ·
    <a href="https://github.com/yueaohan23-hue/fuckxioabudian/issues">报告Bug</a>
    ·
    <a href="https://github.com/yueaohan23-hue/fuckxioabudian/issues">提出新特性</a>
  </p>

</p>


 本篇README.md面向使用者
 
## 目录

- [上手指南](#上手指南)
- [安装步骤](#安装步骤)
- [部署策略](#部署策略)
- [编译办法](#编译办法)
- [贡献者](#贡献者)
- [如何参与开源项目](#如何参与开源项目)
- [作者](#作者)


### 上手指南

需要lsp模块，作者lsp版本为2.1.1（7790），API 102
小步点版本2.6.8
有问题进群1131916638


###### **安装步骤**

1. 安装apk
2. lsp里激活模块
3.重启小步点



### 部署策略

模块只在目标应用主进程内生效，共 12 类策略、26 个 hook 点。

### 编译办法
./setup-tools.sh   # 下载 android.jar / android-old.jar / xposed-api.jar / r8.jar
./build.sh         # javac → d8 → aapt → zipalign → apksigner，产物在 out/

**界面层**

| 策略 | Hook 点 | 做法 |
|---|---|---|
| 开屏广告 | `Instrumentation.callActivityOnCreate` | `SplashActivity` 创建完成后直接 `startActivity(MainActivity)` 并 `finish()`，不等待广告 |
| 广告页面 | 同上 | 类名命中广告 SDK 命名空间或广告关键词的 Activity（插屏 / 激励视频 / 全屏视频）立即 `setResult(CANCELED)` + `finish()` |
| 弹窗广告 | `Dialog.show`、`PopupWindow.showAtLocation / showAsDropDown`、`WindowManager.addView` | 类名属于广告 SDK 或调用栈来自广告 SDK 时直接不弹；已弹出的再扫描内容，含广告控件则 `dismiss()` |
| 广告控件 | `View.setVisibility`、`ViewGroup.addView`、`View.onAttachedToWindow` | 广告 View 强制 `GONE`；每次界面恢复后按 0 / 0.3 / 0.8 / 1.5 / 3 / 6 秒扫描 6 轮视图树兜底 |
| 自动跳过 | 在开屏页与广告页中查找按钮 | 按资源 id（`btnJump`、`closeAdvertLayout`、`ksad_splash_skip_*`、`iv_ad_skip_countdown`）与资源名（skip / jump / close）自动 `performClick()`，恢复后重试 4 次 |

**跳转层**

| 策略 | Hook 点 | 做法 |
|---|---|---|
| 跳转拦截 | `Instrumentation.execStartActivity`（全部重载） | 拦截广告 Activity 的启动；广告 SDK 发起的、跳往外部 App 的 Intent 与带广告域名的隐式跳转一律拦掉 |
| 摇一摇跳转 | `SensorManager.registerListener` | 监听器来自广告 SDK，或类名含 `shake` 时直接返回 `true`，假装注册成功 |
| 运动传感器 | 同上 | 加速度计 / 重力 / 陀螺仪 / 线性加速度 / 旋转矢量一律不注册（无论调用方），计步传感器不受影响 |

**请求与网络层**

| 策略 | Hook 点 | 做法 |
|---|---|---|
| 广告请求 | `TTAdSdk.getAdManager` → `createAdNative` → `TTAdNative.load*`，以及 22 个 SDK 入口类 | 穿山甲所有 `load*` 直接失败、不回调；优量汇 / 快手 / Sigmob / 倍孜 / 百度 / AnyThink / 曲盟 / 章鱼 / AdScope 等入口的 `load* / show* / request*` 短路 |
| 广告域名 | `InetAddress.getByName / getAllByName`、`okhttp3.Request$Builder.build` | 28 个广告域名 DNS 直接解析到 `127.0.0.1`；OkHttp 请求在构建时改写成本机空地址 |
| 广告网页 | `WebView.loadUrl` | 广告域名落地页不加载 |
| 广告服务与通知 | `ContextWrapper / ContextImpl.startService / bindService`、`NotificationManager.notify` | 广告 SDK 自己的 Service 无法启动与绑定；SDK 发出的通知栏推送被吞掉 |

**覆盖的广告 SDK 命名空间**

```
com.bytedance.sdk.openadsdk.  com.byazt.            com.kwad.
com.qq.e.                     com.baidu.mobads.     com.beizi.
biz.beizi.adn.                com.bz.               com.sy.adsdk.
com.gt.sdk.                   xyz.adscope.amps.     com.kc.
com.octopus.ad.               com.qumeng.advlib.    com.sigmob.sdk.
com.meishu.sdk.               com.mercury.sdk.      cj.mobile.
com.fancy.mpsdk.              com.anythink.         com.bykv.vk.
com.ss.android.ads.
```

### 贡献者

清新
MiniMax M4

#### 如何参与开源项目

贡献使开源社区成为一个学习、激励和创造的绝佳场所。你所作的任何贡献都是**非常感谢**的。

### 作者

清新@yueaohan-hue
群1131916638

### 版权说明

该项目签署了MIT 授权许可，详情请参阅 [LICENSE.txt](https://github.com/shaojintian/Best_README_template/blob/master/LICENSE.txt)
