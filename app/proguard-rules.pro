# R8 rules for the release build.

# Keep line numbers so crash stack traces stay readable.
-keepattributes SourceFile,LineNumberTable

# kotlinx.serialization ships its own rules; keep the cached-rates model anyway so a release-only JSON problem can
# never break the offline exchange-rate cache.
-keep class com.samuelcruz.bochuyendoi.core.currency.** { *; }
