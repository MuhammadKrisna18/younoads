-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.**
-dontwarn jdk.dynalink.**
-dontwarn java.lang.invoke.**
-dontwarn java.beans.**
-dontwarn org.w3c.**
-dontwarn javax.xml.**

-keep class org.schabi.newpipe.** { *; }
-dontwarn org.schabi.newpipe.**
-keep class com.grack.nanojson.** { *; }
-dontwarn com.grack.nanojson.**

-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.jsoup.**
-dontwarn org.slf4j.**

-keep class com.example.yoouutt.data.model.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
