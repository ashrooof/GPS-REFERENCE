# Preserve annotations used by the JavaScript bridge while allowing implementation names to be obfuscated.
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod

# WebView JavaScript interface methods are called by name from the HTML asset.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep native entry points referenced by Android and service declarations.
# R8 also honors manifest component references automatically.
