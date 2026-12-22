-keepattributes *Annotation*
-keepclassmembers class tv.lumen.browser.MainActivity$Guard {
    @android.webkit.JavascriptInterface <methods>;
}
# OkHttp keep rules
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
