# GlassDepth (جلاس ديبث)

تطبيق أندرويد واحد بيجمع فكرتين: قص الصورة (زي Depth Studio) + الودجتس الزجاجية (زي Glass Widgets).

- **قص الصورة**: Google ML Kit Subject Segmentation — الموديل بيتنزّل من خدمات جوجل بلاي أول مرة.
- **الخلفية الحية**: WallpaperService بيرسم الخلفية، والساعة، والشكل المقصوص قدامها، مع مؤثرات (مطر/تلج/نجوم) وحركة عمق مع لفّة الشاشة والميل.
- **الودجت**: AppWidgetProvider بساعة وتاريخ وبطارية على خلفية زجاجية، بيتحدّث كل دقيقة.

## Build

```
cd android
echo "sdk.dir=$ANDROID_HOME" > local.properties
GLASSDEPTH_KEYSTORE_DIR=/path/to/private/keys gradle assembleRelease
```

الـAPK بيطلع في `android/app/build/outputs/apk/release/app-release.apk`.

- JDK 17، AGP 8.5.2، Gradle 8.7، compileSdk 34، minSdk 24.
- مفتاح التوقيع **مش في الريبو** على قصد. لازم يكون في فولدر بره الريبو فيه `glassdepth.jks` و`keystore.properties` (storePassword / keyPassword / keyAlias)، وتشاور عليه بـ`GLASSDEPTH_KEYSTORE_DIR`. من غيره البناء بيطلع APK غير موقّع (للاختبار بس).
- نفس المفتاح لازم يتستخدم في أي تحديث، وإلا التحديث مش هيتثبت فوق النسخة القديمة.
