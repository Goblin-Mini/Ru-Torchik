# Keep source file and line attributes so release stack traces can be retraced
# against the mapping.txt produced by R8 for every release.
-keepattributes SourceFile,LineNumberTable

-keep class com.github.dimzon.rutorushka.tv.data.** { *; }

# dnsjava references JRE-only DNS SPI services that never exist on Android.
-dontwarn sun.net.spi.nameservice.NameService
-dontwarn sun.net.spi.nameservice.NameServiceDescriptor
