# Android 6+ (minSdk 23)

Скопируйте `res/` в `app/src/main/res/`.

## Что работает на какой версии

- Android 6–7.1 (API 23–25): обычные PNG-иконки `mipmap-*/ic_launcher.png` и `ic_launcher_round.png`.
- Android 8+ (API 26+): adaptive icon `mipmap-anydpi-v26/ic_launcher.xml`.
- Android 13+ (API 33+): monochrome-слой `mipmap-anydpi-v33/ic_launcher.xml`.
- Android TV: `drawable-*/tv_banner.png` или `.webp`, обязательный `android:banner` в манифесте.

## Splash screen

`drawable-nodpi/tv_splash.png` — полноэкранная заставка 1920×1080 для холодного старта на Android TV.

Готовая тема: `AndroidTheme-splash.xml`.

```xml
<style name="Theme.RuTorchik.Splash" parent="@android:style/Theme.Material.NoActionBar">
    <item name="android:windowBackground">@drawable/tv_splash</item>
    <item name="android:windowFullscreen">true</item>
</style>
```

На Android 12+ системный splash может перекрывать `windowBackground`; для него используйте цвет фона red-classic и иконку приложения. На Android 6–11 тема работает как обычная полноэкранная заставка.

## Манифест

Смотрите `AndroidManifest-snippet.xml`. Минимум:

Сборка с WebP для TV-баннера:

```bash
python brand_pack.py --webp --webp-quality 95
```

```xml
<uses-sdk android:minSdkVersion="23" android:targetSdkVersion="35" />
<uses-feature android:name="android.software.leanback" android:required="false" />
<uses-feature android:name="android.hardware.touchscreen" android:required="false" />

<application
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:banner="@drawable/tv_banner"
    android:label="@string/app_name">
```

`android:roundIcon` появился в API 25, на Android 6 он просто игнорируется.
`android:banner` нужен для появления приложения в TV-лончере.
