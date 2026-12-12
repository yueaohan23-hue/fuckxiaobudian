package io.github.yueaohan23_hue.fuckxiaobudianad;

/** 广告 SDK / 广告 Activity / 广告域名 / 广告控件资源名的判定规则。 */
public final class AdPolicy {

    /** 小步点 2.6.8 里实测出现的广告 SDK 命名空间 */
    private static final String[] SDK_PREFIXES = {
            "com.bytedance.sdk.openadsdk.",
            "com.byazt.",
            "com.kwad.",
            "com.qq.e.",
            "com.baidu.mobads.",
            "com.beizi.",
            "biz.beizi.adn.",
            "com.bz.",
            "com.sy.adsdk.",
            "com.gt.sdk.",
            "xyz.adscope.amps.",
            "com.kc.",
            "com.octopus.ad.",
            "com.qumeng.advlib.",
            "com.sigmob.sdk.",
            "com.meishu.sdk.",
            "com.mercury.sdk.",
            "cj.mobile.",
            "com.fancy.mpsdk.",
            "com.anythink.",
            "com.bykv.vk.",
            "com.ss.android.ads."
    };

    /** 类名里带这些词的 View / Dialog 基本都是广告控件 */
    private static final String[] AD_CLASS_KEYWORDS = {
            "adsdk", "adview", "adcontainer", "advert", "advertise", "adsplash", "splashad",
            "nativead", "bannerad", "interstitialad", "rewardvideo", "fullscreenvideo",
            "adwebview", "adactivity", "adlayout", "adimage", "adtext", "adbutton",
            "shakead", "shakelistener"
    };

    /** 资源名（entryName）里带这些词的控件按广告处理 */
    private static final String[] AD_RES_KEYWORDS = {
            "advert", "adsdk", "ad_", "_ad", "adlayout", "adcontainer", "banner", "ksad_",
            "gdt_", "ptg_", "interstitial", "splash_ad", "native_ad", "reward", "popup_ad"
    };

    private static final String[] AD_HOSTS = {
            "pangolin.snssdk.com", "is.snssdk.com", "api.pangolin-sdk-toutiao.com",
            "gromore.pangolin-sdk-toutiao.com", "ad.toutiao.com", "adnet.qq.com",
            "ad.mobile.qq.com", "gdt.qq.com", "mi.gdt.qq.com", "c2s.qq.com", "adxserver.qq.com",
            "sdk.kwad.com", "ad-sdk.kuaishou.com", "adservice.kuaishou.com", "adservice.kuaishou.cn",
            "api.ads.mobvista.com", "ms.applovin.com", "ads.mobvista.com",
            "adash-emas.cn-hangzhou.aliyuncs.com", "api.sigmob.cn", "adservice.sigmob.cn",
            "sdk.beizi.cn", "biz.beizi.cn", "adscope.cn", "ads.adscope.cn",
            "api.octopusad.com", "adv.qumeng.com", "ads.anythink.io", "anythink.io"
    };

    public static boolean sdkClass(String name) {
        if (name == null) return false;
        for (int i = 0; i < SDK_PREFIXES.length; i++) {
            if (name.startsWith(SDK_PREFIXES[i])) return true;
        }
        return false;
    }

    private static boolean classKeyword(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        int dot = lower.lastIndexOf('.');
        String simple = dot >= 0 ? lower.substring(dot + 1) : lower;
        for (int i = 0; i < AD_CLASS_KEYWORDS.length; i++) {
            if (simple.contains(AD_CLASS_KEYWORDS[i])) return true;
        }
        return false;
    }

    /** 是否广告 View / Dialog 类 */
    public static boolean adViewClass(String name) {
        return sdkClass(name) || classKeyword(name);
    }

    /** 是否广告 Activity */
    public static boolean adActivity(String name) {
        return adViewClass(name);
    }

    public static boolean adResourceName(String entryName) {
        if (entryName == null) return false;
        String lower = entryName.toLowerCase();
        for (int i = 0; i < AD_RES_KEYWORDS.length; i++) {
            if (lower.contains(AD_RES_KEYWORDS[i])) return true;
        }
        return false;
    }

    public static boolean adUrl(String url) {
        if (url == null) return false;
        String lower = url.toLowerCase();
        for (int i = 0; i < AD_HOSTS.length; i++) {
            if (lower.contains(AD_HOSTS[i])) return true;
        }
        return false;
    }

    /** 是不是小步点自己的开屏页 */
    public static boolean isSplash(String activityName) {
        if (activityName == null) return false;
        if (Config.SPLASH.equals(activityName)) return true;
        return activityName.startsWith(Config.PKG) && activityName.toLowerCase().contains("splash");
    }

    /** 当前调用栈里有没有广告 SDK 的帧 */
    public static boolean sdkCaller() {
        StackTraceElement[] frames = Thread.currentThread().getStackTrace();
        for (int i = 0; i < frames.length && i < 40; i++) {
            String name = frames[i].getClassName();
            if (name.startsWith("io.github.yueaohan23_hue.fuckxiaobudianad.")) continue;
            if (name.startsWith("de.robv.android.xposed.")) continue;
            if (sdkClass(name)) return true;
        }
        return false;
    }

    private AdPolicy() {
    }
}
