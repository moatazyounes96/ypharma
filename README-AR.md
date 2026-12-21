# فهرس السورس الكامل — pharmadex

## ١. إيه ده، وفين اتقص منين

- الريبو: `github.com/moatazyounes96/ypharma` — الفرع `obsidian`.
- الكوميت اللي اتقص منه: `be855cd` (رأس الفرع، ٢١ ديسمبر ٢٠٢٦ ١٦:٤٩ +٠٢:٠٠).
- الشجرة دي = السورس اللي اتبنى منه **1.0.51** (build #557، `versionCode` 1358) + كل الشغل اللي بعده.
  الإصدار **1.0.52 ما اتنشرش**: اتعمله بناء مرتين (#558 و #559) واتقفل قبل النشر، واللي على الأجهزة لحد دلوقتي هو 1.0.51.
- الأرشيف اللي فات كان مقصوص من `b24faa7` (سورس **1.0.46**). الفرق بين الاتنين مكتوب في القسم ٢.
- عدد الملفات: ١٢٥١ ملف + الفهرس ده. الحجم قبل الضغط ~٢٥ ميجا (أغلبه خطوط وصور).
- الأرشيف مفيهوش `.git` (تاريخ الكوميتات) ولا مخرجات بناء.

## ٢. اللي اتغيّر من الأرشيف اللي فات

**شريط نتيجة البحث (اللي في شاشة النتائج):**
- اتعمل بتصميم «الشيت الموحّد» على ٥ كوميتات: `9afb17a` (عمود السعر)، `d2c8be9` (شريط الإتاحة وأيقونة الشكل الدوائي)، `c42aa8f` (شيت واحد + التنت + سطر الميتا)، `2e772c2` (العلامة المائية + كبسولة التركيز)، `0fc38d6` (حبوب المواد الفعالة + تظليل اللي اتكتب في البحث).
- **اترجع بالكامل** لتصميم 1.0.50 في `7dfc7d0`: الكارت بحواف 18/15، أيقونة الشكل 40dp، الاسم وشارة التركيز، سطر (الحالة · الشكل · الطريق · العبوة · الشركة)، خانة السعر 66–80dp، وشريط المادة الفعالة سطر واحد.
- اللي **فضل** من الشغل ده: `7258f35` (اللوجو بيختار المجموعة اللي الثيم بيطلبها: `png` للفاتح و`png_mono` للغامق) و`39c27aa` (تلوين النسخة الأحادية أبيض، لأن الباك بيخزنها سودة والغامق كان بيطلع علامة مائية مش باينة).

**الخلفية والثيمات:**
- `c0085b2`: خلفية واحدة لكل الصفحات من الثيم اللي بيتختار في الإعدادات، بدل ما كل صفحة ترسم خلفيتها.

**التذكيرات والجرعات:**
- `a5ec97b`: طلب إذن الإشعارات، وكارت الجرعة بيمشي مع الساعة (متأخرة/مستحقة)، والتأجيل بقى مفتاح بدل ما يعلّق.
- `5d59113`: ألارمات مضبوطة (exact alarms) + ساعة مرفوعة فوق الشاشة + سبب رفض واضح.
- `5f0add0`: نطاق العمر تغطية مش أهلية — الرفض بينسب الفلتر اللي رفض فعلًا (الكلوي) مش العمر.
- `61666af`: اسم النطاق اللي الطريقة نفسها بتقوله.

**أسعار العبوات (صفحة الدوا):**
- `b57675c`: فصل أسعار العبوات عن النشرة، وحالة «مفيش سعر» في صف واحد.
- `a3f8778`: الصفوف المسعّرة بس هي اللي تعتبر عبوات.
- `1827a10`: عبوة واحدة مسعّرة كفاية عشان البلوك يظهر.

**الأدوات والـCI:**
- `0f18682`: حارس الـAPK بياخد مجموعة ABIs صريحة. `d1dfa34`: version code فاضي = مفيش توقع.
- `b5c513d`: خطوة «الملف المنشور (شبكة)» بترفع سجلها وXML نتيجتها لما تفشل.
- `be855cd`: نفس الخطوة بتحاول ٣ مرات (٣٠ ثانية بينهم) وبتبلّغ المحاولة الأخيرة — لأن #558 و #559 وقعوا فيها في دقيقتين على نفس الكوميت، و #560 عدّت نفس القراءة بنجاح.

**البيانات (مش في الأرشيف — بتتحمّل من الـCDN):**
| الباك | النسخة اللي التطبيق بيشوفها دلوقتي |
|---|---|
| medicines | `2026122015` |
| logos | `2026122102` |
| prices | `2026122103` |
| doses | `2026121901` |
| leaflets | `2026122004` |

## ٣. تبني إزاي (خطوات قصيرة)

1. JDK 17 + Android SDK 34 (`compileSdk 34`, `minSdk 26`).
2. `cp local.properties.example local.properties` واملا القيم: روابط ومفاتيح Supabase (`SUPABASE_PRIMARY_*`, `SUPABASE_SECONDARY_*`, `AUTH_URL`, `AUTH_PUBLISHABLE_KEY`, `CLINICAL_*`) و`sdk.dir`.
   البناء بيقف ويقول اسم الخاصية الناقصة، ومفيش قيم بديلة مدسوسة في الكود بالعمد.
3. `./gradlew :app:assembleDebug` للبناء، و`./gradlew :app:testDebugUnitTest` للاختبارات.
4. للتوقيع زي الإصدار: متغيرات `PHARMADEX_KEYSTORE_FILE` (وأسرار الـkeystore) — الـCI بيعملها من أسرار الريبو.

`app/google-services.json` موجود في الأرشيف لأنه إعداد Firebase العميل ومحتاجه بناء `google-services` (مفتاح عميل، مش مفتاح سيرفر، ومش سر — هو في الريبو نفسه).

## ٤. الجذر — كل حاجة ووظيفتها

| المسار | إيه ده |
|---|---|
| `app/` | موديول التطبيق: الكود والموارد والاختبارات (التفصيل في القسم ٥) |
| `db/` | سكيما قاعدة الجهاز والهجرات (migrations) وأدوات بناء الباكات (القسم ٦) |
| `ci/` | سكربتات الـCI: بناء الباكات وتشفيرها والتحقق منها، سحب الإموليتور، فحص الـAPK، كتابة `local.properties` |
| `.github/workflows/` | ٣١ workflow: البناء والإصدار، الاختبارات، الإموليتور، رفع الباكات، لقطات الشاشة (القسم ٨) |
| `ci/github-workflows/android.yml` | نسخة احتياطية من نفس الـworkflow الأساسي (لأن كتابة `.github` محجوبة عن بعض بيئات الشغل) |
| `workers/` | سورس Cloudflare Workers: `prices.js`, `cosmetics.js`, `biocides.js` (مصادر الأسعار) |
| `server/ratings/` | PHP قديم لخدمة تقييمات/تعليقات Talk (`Ratings.php`, `Http.php`, سكيما) |
| `catalogue-signing/` | `sign-manifest.py` + مثال مانيفست — توقيع نسخ الباكات |
| `tools/` | `apk_guard.py` (فحص الـAPK قبل ما صف فيد يشاور عليه)، `offline_bundle.py` (بناء بندل الأوفلاين)، `dose_acceptance.py` |
| `docs/` | قواعد البيانات والجرعات والتداخلات، طوابير المراجعة، ملاحظات الهارنس، شرائح الرئيسية |
| `design/`, `design-assets/`, `reference-design/`, `icon-sheets/`, `proposal-img/`, `assets/icons/` | هوية وأيقونات وموك-أب ومقترحات تصميم |
| `licenses/` | تراخيص الخطوط (OFL) |
| `gradle/`, `gradlew`, `gradlew.bat`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` | إعداد Gradle |
| `local.properties.example` | نموذج الإعدادات السرية (الملف الحقيقي مش في الريبو) |
| `CHANGES.md`, `CHANGES-fonts.md`, `BUILD-NOTES.md`, `BUILD_GUIDE.md`, `REVIEW-FINDINGS.md`, `MERGE-NOTES.md` | سجل التغييرات وملاحظات البناء والمراجعة |
| `README-ANDROID.md`, `SOURCE-STATUS.md`, `MANIFEST.md`, `MANIFEST-0.1.49-fonts.md`, `ICON-PROPOSAL.*`, `FIXES-0.1.49.1.md`, `fonts-verification.md` | وثائق من حقبة 0.1.x — **تاريخية**، مش وصف الشكل الحالي (واحدة منها بتقول التطبيق أونلاين-أونلي، وده اتغيّر) |
| `app_screens_preview.html`, `survey.py`, `survey2.py`, `leaflet-*.txt` | معاينة شاشات، سكربتات مسح، ونصوص/إزاحات شغل النشرات القديم |

## ٥. الكود: `app/src/main/java/com/younes/pharmadex`

**الجذر (١١ ملف):**
`MainActivity.kt` (التنقل والـnav graph وشريط التابات والخلفية الموحّدة)، `I18n.kt` (النصوص عربي/إنجليزي)، `Models.kt`، `Recents.kt` (آخر البحثات + المحفوظات، محلي)، `AppUpdater.kt` (فحص التحديث وتثبيت الـAPK)، `Digits.kt` (أرقام عربية/لاتينية)، `Perf.kt`، `ErrorReporter.kt`، `Ui.kt`، `CategoryLabels.kt`، `HomeSlideDebug.kt`.

**`data/` (٤٦ ملف) — كل الوصول للبيانات:**
- القاعدة المحلية والباكات: `DeviceDb.kt` (أجزاء القاعدة ونسخها والتحقق)، `OfflineBundle.kt` (بندل البحث)، `CatalogueSealing.kt` (فك تشفير الباكات)، `CatalogueManifest.kt` + `CatalogueAutoUpdate.kt`، `PackPrefs.kt` (اختيار الباكات)، `PackSize.kt`.
- اللوجوهات: `CompanyLogoStore.kt` (بيقرا اللوجو من باك اللوجوهات، ويختار `png` أو `png_mono` حسب الثيم؛ شركة مفيهاش لوجو في مجموعتها = مفيش علامة مائية أصلًا).
- البحث والقراءة المحلية: `NameIndex.kt` + `NameIndexParser.kt`، `LocalDetail.kt`، `LocalInteractions.kt` + `LocalInteractionsFivePack.kt`، `LocalDose.kt` + `LocalDoseGeneric.kt`، `LocalLeaflet.kt` + `LeafletText.kt`، `SearchDedupe.kt`، `StrengthStandard.kt`، `StaticCatalog.kt`، `CatalogLocalize.kt`، `DeviceCache.kt`.
- الحساب والأمان: `AuthStore.kt`، `SignupCheck.kt` + `SignupFields.kt` (قاعدة مقارنة تأكيد كلمة السر)، `SecureStore.kt` (تشفير التوكنات في AndroidKeyStore)، `CommunityApi.kt` (Talk)، `PushService.kt` + `LocalPushInbox.kt` + `NotifApplyClear.kt` + `NotifUpdateClear.kt`.
- الجرعات والتداخلات: `DoseEngine.kt`، `DoseGate.kt` + `DoseGatePrefs.kt`، `InteractionProfile.kt`، `SourceDoseMethods.kt`، `IngredientKey.kt`.
- قديم/احتياطي: `RetiredHosts.kt` (BASE وKEY **فاضيين بالعمد**: هوستس الكتالوج/التفاصيل/النشرة/الكلينيكال اتشالت، فأي مسار لسه بينادي عليها بيرجع «مفيش بيانات» بدل ما يروح للسيرفر)، `CloudCatalogRepository.kt` (طبقة الكتالوج السحابي القديمة، فيها روابط مشروعين).
- `data/v3/`: `PdApi.kt` (عميل Supabase الموحّد، schema `api`، بهيدرز `Accept-Profile`/`Content-Profile`)، `PdCatalog.kt`، `PdLeaflet.kt`.

**`ui/theme/`:** `Tokens.kt`، `FourTheme.kt` (الثيمات الأربعة STANDARD/GLASS × LIGHT/DARK + كروت وعلامة مائية)، `AppThemeEngine.kt`، `Apothecary.kt`، `HeaderStatusBar.kt`.

**`ui/components/`:** `Components.kt`، `NewDesignComponents.kt`، `RedesignedComponents.kt`، `PdIcons.kt`، `PdLogo.kt`، `DosageForms.kt`، `ProductImages.kt`، `AuthorAvatars.kt`، `RoleAvatars.kt`، `LanguageTag.kt`، `PdFormIcons.kt`، `PdRouteIcons.kt`، `PdPullRefresh.kt`، `UserIdentity.kt`.

**`ui/screens2/` (٥٧ ملف) — الشاشات:**
- الأساس: `HomeScreen.kt` + `HomeRedesign.kt`، `SearchScreen.kt`، `DetailScreen.kt` + `DetailRedesign.kt` + `DetailTokens.kt` (جدول ألوان/مقاسات الكروت)، `ScreensChrome.kt` (الهيدر المنحني `DdCurvedHeader` وإطار الشاشة)، `PdDesign.kt`، `PdControls.kt`.
- البحث والنتائج: `CatalogResultCard.kt` (**كارت نتيجة البحث — دلوقتي هو تصميم 1.0.50**)، `SuggestionRow.kt`، `AvailabilityLabel.kt`، `CleanTradeName.kt`، `StrengthText.kt`، `AlternativesScreen.kt`، `LasaPageScreen.kt`، `CosmeticHeroFields.kt`.
- التداخلات والجرعات: `InteractionsScreen.kt` + `InteractionSeverity.kt`، `DoseScreen.kt` + `DoseHeroCard.kt` + `DoseHeaderFour.kt` (فيه `DoseStepper`: مؤشر الخطوات الأربعة) + `DoseEngineUi.kt` + `DoseReminderSheet.kt` + `SourceDoseBidi.kt` + `ArNum.kt`.
- الحساب: `LoginScreen.kt`، `FirstRunSetup.kt`، `OtpCodeScreen.kt`، `ForgotEmailScreen.kt`، `ResetPasswordScreen.kt`، `PasswordChangeScreen.kt`، `EditAccountScreen.kt`، `VerificationScreen.kt`، `ProfileScreen.kt`، `UserProfileScreen.kt`، `AvatarCropDialog.kt`.
- المحتوى والمجتمع: `CommunityScreen.kt`، `DmScreens.kt`، `PostCreateScreen.kt`، `BlockedUsersScreen.kt`، `NotificationsScreen.kt` + `NotifClassifier.kt`.
- الإعدادات والتحديثات: `SettingsScreen.kt`، `UpdatesScreen.kt` + `UpdateSection.kt` + `DbUpdateBar.kt` + `DbSectionCard.kt`، `StorageScreen.kt`، `ToolsHubScreen.kt`، `SavedScreen.kt`، `SupportScreen.kt`، `PolicyScreens.kt`.
- الافتتاح: `SplashScreen.kt`، `MorphIntro.kt`، `SplashExit.kt`، `PlantBackdrop.kt`.

**`reminders/` — تذكيرات الدوا:** `data/` (Room: `Entities.kt`, `Daos.kt`, `RemindersDatabase.kt`, `RemindersRepository.kt`, `TypeConverters.kt`)، `alarm/` (`AlarmScheduler.kt`, `AlarmReceiver.kt`, `BootAndRebootReceiver.kt`, `DoseActionReceiver.kt`, `DailyDoseWindowWorker.kt`)، `ui/` (خطط، إضافة/تعديل، جرعات اليوم، الالتزام، إعدادات، دليل البطارية)، `notification/`، `export/MedicationReportPdfGenerator.kt` (تقرير PDF)، `backup/EncryptedBackupManager.kt` (نسخة احتياطية مشفرة)، `widget/NextDoseWidgetProvider.kt`.

**`security/AntiScrapingGuard.kt`** و**`screens/Misc.kt`**.

**الموارد:** `res/values` + `res/values-ar` (النصوص عربي/إنجليزي)، `res/font` (Cairo للعربي، Quicksand للإنجليزي، وغيرها)، `res/drawable-nodpi` (صور الانترو)، `res/mipmap-*` (الأيقونة)، `assets/brand`, `assets/morph`، و`app/src/debug/AndroidManifest.xml`، و`app/schemas/` (سكيما Room للـreminders).

## ٦. البيانات: الباكات، السكيما، والأوفلاين والتشفير

**أجزاء القاعدة** (`data/DeviceDb.kt` → `Part`): `medicines` (إلزامي)، `logos` (إلزامي، بييجي مع الأدوية)، `interactions`، `doses`، `prices` (مفتوحين افتراضيًا)، `leaflets` (مقفول افتراضيًا)، و`static`/`changing`/`leaflet` أجزاء قديمة اتلغت وموجودة بس عشان جهاز قديم يقدر يمسحها. الاختيار محفوظ في `PackPrefs.kt`.

**شكل الجزء على الجهاز:** `<part>.v1.db` (بعد فك الضغط والتشفير) + `<part>.v1.db.part` (تحميل مؤقت) + `<part>.v1.version` (نسخة **موقّعة** ES256) + `<part>.v1.meta`. النسخة الموقعة بتتحقق قبل ما الملف يبقى هو القاعدة.

**التشفير** (`data/CatalogueSealing.kt`): صيغة `PDENC1` — هيدر ٢٨ بايت + AES-256-GCM على قطع ٦٤ كيلوبايت، نونس لكل قطعة مشتق من نونس أساسي. المفتاح **جوه الـAPK** بالعمد: الغرض منع السحب الجماعي للكتالوج، مش حماية من حد بيفك الـAPK.

**الضغط:** xz لباكات القاعدة، gzip لباك النشرة. أدوات البناء والتشفير: `ci/pack_file.py`، التحقق قبل الرفع: `ci/verify_one.py`، التوقيع: `catalogue-signing/sign-manifest.py`.

**باكات اللوجوهات:** جدول `logo(name_key, png, png_mono, ink, width, height, updated_at)` — `png` اللوجو الملوّن، و`png_mono` نسخة أحادية اللون (سودة مع قناة شفافية، والتطبيق بيلوّنها أبيض على الثيمات الغامقة). شركة `png_mono` بتاعتها `NULL` معناها مفيش علامة مائية على الغامق، مش إنه يستخدم الملوّن.

**البحث على الجهاز** (`data/OfflineBundle.kt`): بندل واحد `pd-bundle` جواه أقسام `#products`, `#ingredients`, `#interactions`, `#dose_rules`، وترتيب النتائج نفسه بتاع فهرس الأسماء (تطابق تام، بادئة اسم، بادئة كلمة، مادة فعالة، احتواء).

**سكيما قاعدة الجهاز — `db/`:**
- `new_catalog_schema.sql` + `new_catalog_views.sql` (كتالوج الأدوية والمواد والأسماء)، `details_schema.sql` + `details_views.sql` (تفاصيل المنتج).
- `migrations/` (جرعات، ATC/البدائل، قفل جداول الجرعات، تعديلات مسجلة) و`interaction/` (DDL + أزواج التداخلات) و`talk/` (سكيما المجتمع/الإشعارات) و`auth/profiles.sql`.
- `build_device_db.sh` (بناء قاعدة الجهاز)، `rebrand_device_db.py`، `build_leaflet_pack.py`، `db/pipeline/` (استخراج التركيب وحراسته)، `DEVICE-DB.md` و`NEW-CATALOG.md` و`README.md` للشرح.

## ٧. اللي لسه محتاج شبكة

المستخدمون والتوكن وتسجيل الدخول (`AUTH_URL`)، ومجتمع Talk والإشعارات، وجدول إصدارات التطبيق، ومصادر الأسعار عبر الـWorkers (`workers/prices.js`, `cosmetics.js`, `biocides.js`). كل الباقي (الكتالوج، التفاصيل، التداخلات، الجرعات، النشرة، الأسعار المخزنة) بيقرا من الباكات المحلية. `RetiredHosts.kt` فاضي بالعمد عشان أي مسار قديم مايرجعش للسيرفر بالغلط.

## ٨. البناء والإصدار (CI)

- **`.github/workflows/android.yml` («Android build»)** — البناء الأساسي. dispatch بمُدخلات: `publish` (افتراضيًا **مقفول** للـdispatch؛ push على `main` بينشر زي ما كان)، `universal_release`، `arm64_only`، `version_code`/`version_name`، `skip_screenshot_matrix`، `dose_offline_frame`، `render_all`. الـpublish guard بيرفض ABIs زيادة إلا لو `universal_release` مفتوح.
- **الترقيم** (`app/build.gradle.kts`): الافتراضي `versionCode = 1 + رقم التشغيل` و`versionName = 1.0.<رقم التشغيل>` (و`-dev` لأي workflow مش «Android build»). الإصدارات اللي بتنشر بتتحدد من الـdispatch بـ`version_code`/`version_name`، وآخر واحد منشور **1.0.51 / 1358**.
- **التوقيع:** `PHARMADEX_KEYSTORE_FILE` + متغيرات الـkeystore من أسرار الريبو، ونفس المفتاح للـdebug والـrelease عشان التحديث يعمل in-place.
- **خطوة «الملف المنشور (شبكة)»:** بتقرا الباك المنشور فعلًا من الـCDN بمفتاح البناء قبل أي تجميع. بتحاول ٣ مرات (٣٠ ثانية بينهم)، ولو فشلت بترفع `real-file-test.log` وXML النتيجة و`build/chain-steps.log` كـartifact.
- **`compile-check.yml`** — بيبني ويرجّع سجل التجميع على الفرع نفسه (عشان الوكيل يقرا النتيجة من غير توكن).
- **`publish-pack.yml`** — باك من فولدر Drive → R2 → قراءة من الـWorker والتأكد إن اللي بيتقدّم هو اللي اتوقّع.
- **`test.yml`** (اختبارات الوحدة)، **`emulator.yml`** و**`emu-full.yml`** (إموليتور)، **`firstrun-states.yml`** (أول تشغيل على إموليتور، بيتفعّل بـpush على `qa/firstrun-1281` وممكن ياخد لحد ٩٠ دقيقة)، **`device-1262.yml`** و**`device-sweep.yml`** (أدلة على جهاز)، **`report-pdf-device.yml`**، **`screens-render.yml`** و**`screenshots.yml`** و**`detail-frames.yml`** و**`interactions-render.yml`** و**`notif-release-frame.yml`** و**`talk-badge-frame.yml`** و**`matrix-class.yml`** (لقطات واختبارات بصرية)، **`form-guard-daily.yml`**، **`leaflet-*`** (٥ workflows للنشرات)، **`live-schema-check.yml`**، **`host-ops.yml`**، **`brand-upload.yml`**، **`changing-upload.yml`**، **`catalog-arabic-count.yml`**، **`published-file-test.yml`**، **`androidtest-compile.yml`**.

## ٩. الاختبارات

- `app/src/test/` — ١٦٧ ملف Kotlin: اختبارات وحدة + لقطات Roborazzi (شاشات، جرعات، ثيمات، إتاحة). منها `SignupCheckTest.kt` (تأكيد كلمة السر)، `FirstRunPassphraseTest.kt` (سباق المفتاح)، `DeviceDbTest.kt`, `CatalogueManifestTest.kt`, `DoseTierTest.kt`, `AuthFlowTest.kt`, `RealPublishedFileTest.kt` (بيقرا الملف المنشور فعلًا من الشبكة، بيتشغّل في الـCI بس).
- `app/src/androidTest/` — ٥ اختبارات على جهاز/إموليتور (لغات الشاشات، تقرير PDF، الجرعات والبحث، الودجت، الأقسام السبعة).
- `ci/qa.py` — مسح شامل للتطبيق بيكتب PASS/FAIL وبياخد لقطة لكل حالة.

## ١٠. حالة شغل التصميم — إيه اللي اتقفل وإيه اللي لسه

**اتقفل ومستقر في الشجرة دي:**
- كارت نتيجة البحث رجع لتصميم 1.0.50 (القسم ٢). مفيش أي أثر للشيت الموحّد.
- خلفية واحدة لكل الصفحات من الثيم المختار (`MainActivity.kt` + `ui/theme/`).
- اللوجوهات من باك اللوجوهات بالمجموعة اللي الثيم بيطلبها، والأحادية متلوّنة أبيض على الغامق.

**مستني قراره (الكود ما اتلمسش):**
- **الهيدر الموحّد**: لوجو في النص + اسم الصفحة، ومؤشر الخطوات الأربعة ينزل جوه الصفحة أصغر. اتعملت ٩ صور موك-أب (هيدر على ٤ ثيمات + شاشة نتائج وشاشة دوا فاتح وغامق + نسخة بزر رجوع) ومستنية ردّه.
  مكان المؤشر دلوقتي: `ui/screens2/DoseHeaderFour.kt` → `DoseStepper` جوه هيدر شاشة الجرعة (٤ شرط: دوا، مريض، طريقة، نتيجة). الهيدرز الحالية: `DdCurvedHeader` في `ScreensChrome.kt`، و`SearchHeader` جوه `SearchScreen.kt`، و`DoseHeaderFour`.
- **حد البحث في النسخة المجانية** (٥٠ بحث) — الحد ما اتغيّرش ومستني قراره.
- **أرشيف لوحة الأدمن** — محتاج إعادة بناء تطابق الهاشات الحيّة قبل ما يتأرش.

## ١١. اللي مستثنى وليه

- `compile-log.txt` و`ci/test-log.txt` — مخرجات بناء/تشغيل، مش سورس.
- `NOTE-EXCLUDED.txt` — مذكرة قديمة من أرشيف سابق بقت مضللة (بتقول إن `google-services.json` مستثنى وهو موجود)، فاتشالت.
- `.git` — تاريخ الكوميتات (الأرشيف شجرة ملفات بس).
- `local.properties` — مش في الريبو أصلًا؛ فيه الروابط والمفاتيح. البديل: `local.properties.example` + `ci/write-local-properties.sh`.
- مفاتيح التوقيع (`*.jks`) وأي ملف أسرار — مفيش ولا واحد منهم في الريبو (`.gitignore` بيمنعهم)، فالـkeystore عندك في Drive وأسرار الـCI في GitHub.
- مفيش أي باك (`.pdenc`) أو قاعدة (`.db`) أو APK جوه الريبو — الباكات بتتبني وتترفع على R2 مش على git.
- سايب `ci/ADBKeyboard.apk` (٢٠ كيلو) زي ما هو: أداة اختبار من طرف تالت بتستخدمها سكربتات الإموليتور، مش مخرج بناء للتطبيق.

## ١٢. تنبيهات لازم تعرفها

1. **الريبو عام (public)** على GitHub — يعني السورس ده مقروء لأي حد عنده الرابط. لو مش مقصود، اقفله من Settings ← Danger Zone ← Change visibility.
2. تعليق مكتوب في `app/build.gradle.kts` بيقول إن مفاتيح Supabase قديمة كانت متكومتة وبقت في **تاريخ** الريبو، ولازم تتغيّر (rotate) من لوحة Supabase. الأرشيف مفيهوش تاريخ، بس الريبو فيه.
3. ملفات الجذر المذكورة في القسم ٤ (`README-ANDROID.md`, `SOURCE-STATUS.md`, `MANIFEST*`, `ICON-PROPOSAL*`, `FIXES-0.1.49.1.md`) من حقبة 0.1.x وبتوصف تطبيق أونلاين-أونلي — متعتمدهاش كوصف للشكل الحالي.
4. الشجرة دي فيها كود **1.0.52 اللي ما اتنشرش** (الشغل اللي بعد 1.0.51)، فلو بنيت منها APK هتطلع نسخة أحدث من اللي على الأجهزة. ده مقصود: دي أحدث نسخة سورس.
