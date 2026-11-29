# РУ-ТОРЧИК — айдентика Android TV

Знак: пятиугольный щит знака качества СССР с серпом и молотом.
Палитра: глубокий красный, золото, красное поле, кремовый текст.

## Что внутри

- `android/res/` — иконки, adaptive layers, TV-плашка, цвета;
- `android/AndroidManifest-snippet.xml` — готовый фрагмент манифеста;
- `android/README.md` — что работает на Android 6–7.1, 8+ и 13+;
- `android/AndroidTheme-splash.xml` — тема полноэкранной заставки;
- `brand/svg/` — векторные мастеры;
- `brand/png/` — PNG 1024, 1280×720, 320×180, 1024×500, 1920×1080 splash;
- `brand/brand-sheet.html` — витрина;
- `playstore/` — icon-512, feature graphic, TV banner;
- `android/res/drawable-nodpi/tv_splash.png` — splash screen 1920×1080.

## Пересборка

```bash
python brand_pack.py            # PNG для TV-баннеров
python brand_pack.py --webp     # WebP q95 для TV-баннеров, PNG остаётся в playstore
```

Скрипт заново собирает весь сет, Android-ресурсы, витрину и `../ru-torchik-brand-pack.zip`. Флаг `--webp-quality 90` меняет качество.

## Подключение

Целевая ОС — **Android 6+ (minSdk 23)**. Скопируйте `android/res/` в `app/src/main/res/` и укажите в манифесте:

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

На Android 6–7.1 используются обычные PNG-иконки; adaptive icon подхватывается с Android 8, monochrome — с Android 13. Для Android TV обязателен `android:banner`, иначе приложение не появится в лончере.
