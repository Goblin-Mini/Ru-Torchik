-keep class com.github.dimzon.rutorushka.tv.data.** { *; }

# dnsjava references JRE-only DNS SPI services that never exist on Android.
-dontwarn sun.net.spi.nameservice.NameService
-dontwarn sun.net.spi.nameservice.NameServiceDescriptor
