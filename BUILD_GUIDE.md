# pharmadex Android Application - دليل البناء والتشغيل

تطبيق الصيدلية والأدوية الذكي المتكامل - مبني بأحدث تقنيات أندرويد (Jetpack Compose + Material 3).

---

## 📁 محتويات الحزمة (Package Contents)
1. **app/**: كود التطبيق المصدري الكامل بلغة Kotlin مع Jetpack Compose.
   - ui/components/NewDesignComponents.kt: كارت الدواء المعتمد بالمللي مع العلامات المائية وخانات المواد الفعالة والمواصفات.
   - ui/components/PdIcons.kt: الأيقونات المتجهية لجميع الأقسام والأشكال (الأدوية البشرية، المستحضرات الحيوية، مستحضرات التجميل، المبيدات، المطهرات، العبوة 3D، مسار الدواء الفموي، القرص المقسم، دورق المعمل، المصنع).
   - ui/screens2/SearchScreen.kt: شاشة البحث مع شريط الأقسام الخمسة والفرز السريع.
   - ui/screens2/HomeScreen.kt, DetailScreen.kt, SettingsScreen.kt.
2. **app_screens_preview.html**: ملف المعاينة التفاعلي لجميع شاشات التطبيق وكروت الأدوية (يمكن فتحه مباشرة في أي متصفح مثل Chrome أو Edge).
3. **design-assets/**: شعار التطبيق وأيقوناته الرسمية (بدون خلفية وباللون المعتمد).
4. **reference-design/**: ملفات تصميم الكارت الأصلية المطابقة بالمللي.
5. **gradlew & gradlew.bat**: أدوات بناء Gradle Wrapper الجاهزة.

---

## 🛠 متطلبات التشغيل (Prerequisites)
- **Android Studio:** إصدار Flamingo أو Hedgehog أو Iguana أو Koala أو أحدث.
- **JDK:** Java Development Kit إصدار 17 أو 21.
- **Android SDK:** Compile SDK 34, Min SDK 26, Target SDK 34.

---

## 🚀 خطوات البناء والتشغيل (How to Build & Run)

### الطريقة الأولى: عبر Android Studio (الأسهل)
1. قم بفك ضغط ملف pharmadex-full-project.zip.
2. افتح **Android Studio** واختر **Open**.
3. حدد المجلد الرئيسي للمشروع (المجلد الذي يحتوي على build.gradle.kts و settings.gradle.kts).
4. انتظر حتى ينتهي Android Studio من مزامنة المشروع (**Gradle Sync**).
5. اضغط على زر **Run ▶** لتشغيل التطبيق على المحاكي (Emulator) أو هاتفك المتصل.

### الطريقة الثانية: عبر سطر الأوامر (Command Line)
- **على Windows:**
  ```
  gradlew.bat assembleDebug
  ```
- **على Mac / Linux:**
  ```bash
  chmod +x gradlew
  ./gradlew assembleDebug
  ```
- ستجد ملف الـ APK الناتج في المسار:
  app/build/outputs/apk/debug/app-debug.apk

---

## 💡 ملاحظات فنية
- يدعم التطبيق التبديل الكامل بين اللغتين **العربية** و**الإنجليزية** مع اتجاه RTL/LTR متجاوب.
- جميع كروت الأدوية مطابقة تماماً للموك آب المعتمد مع إزالة أي إنجليزية عدا الاسم التجاري الإنجليزي.
