# pharmadex — Android (نسخة تجريبية)

## التثبيت
1. حمّل ملف الـAPK على الموبايل.
2. ثبّت الـAPK واسمح بالتثبيت من مصادر غير معروفة عند الطلب. (لو عندك نسخة أقدم، ثبّت فوقها — بياناتك محفوظة.)
3. افتح التطبيق. لا يوجد أي ملف قاعدة بيانات تستورده يدويًا.

## كيف يعمل الفهرس الآن
- الفهرس (الأدوية، المواد الفعالة، الأسماء العربية) يُقدَّم من السيرفر. التطبيق يحتاج إنترنت للبحث وعرض تفاصيل الصنف.
- البيانات الوحيدة المحفوظة على الموبايل هي **قائمة الأسماء**، وتتحدث أسبوعيًا. هي التي تشغّل اقتراحات البحث واختيار الصنف في التذكيرات وعلى منصة Talk، وتعمل بدون إنترنت.
- لا توجد قاعدة بيانات أوفلاين داخل التطبيق، ولا استيراد يدوي، ولا ملفات `.db` تُنسخ إلى الموبايل.

## ملاحظات
- التحديثات القادمة (الأيقونة والواجهة) تُثبَّت فوق نفس النسخة بدون فقدان بياناتك.
- الكود المصدري وملفات التحقق وملاحظات مفتاح التوقيع محفوظة في مجلد technical.
- النسخ السابقة من الـAPK والأجزاء المقسّمة القديمة في سلة المهملات وقابلة للاسترجاع.

EN: The catalog is served online; the app needs a network connection to search and to open a drug
detail page. The only data kept on the device is the weekly names catalog, which powers search
suggestions and product picking in reminders and on the Talk platform, and works offline. There is
no bundled offline database, no manual import step, and no `.db` file to copy onto the phone.
Technical artifacts in technical/; superseded APKs in Trash (recoverable).
