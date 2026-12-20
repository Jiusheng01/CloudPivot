# Keep default rules. The app has no reflection-based serialization.
-keep class com.journeyapps.barcodescanner.** { *; }
-keep class com.google.zxing.** { *; }

# ===== 阶段二十七：R8 规则（OkHttp / kotlinx.serialization / WebView JS 桥） =====

# --- kotlinx.serialization：云枢 errcode/data 包裹响应通过编译期生成 serializer 反射解析 ---
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.quanlian.office.**$$serializer { *; }
-keepclassmembers class com.quanlian.office.** { *** Companion; }
-keepclasseswithmembers class com.quanlian.office.** { kotlinx.serialization.KSerializer serializer(...); }

# --- OkHttp / Okio（官方建议规则）---
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- WebView JS 桥：@JavascriptInterface 方法名不得混淆（H5 window.CloudPivotDownload.saveBase64 依赖）---
-keepclassmembers class com.quanlian.office.MainActivity$DownloadBridge { @android.webkit.JavascriptInterface <methods>; }

# --- Compose ---
-dontwarn androidx.compose.**
