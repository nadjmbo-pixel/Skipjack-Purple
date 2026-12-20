# وثيقة تسليم شاملة لـ ChatGPT — مشروع nbtube

> **الغرض من هذه الوثيقة:** إعطاء أي مساعد ذكاء اصطناعي (وخصوصاً ChatGPT) صورة كاملة ودقيقة عن حالة المستودع، وما تم إنجازه، وما لم يُنجز بعد، وكيفية البناء والتحقق، قبل اقتراح أي تعديل أو كتابة أي كود.
>
> **آخر تحديث لهذه الوثيقة:** 2026-12-20
> **المستودع:** https://github.com/nadjmbo-pixel/Skipjack-Purple
> **الفرع الرئيسي:** `main`
> **آخر commit برمجي مُتحقق منه:** `5973cff` (ثم يُضاف commit توثيقي لهذه الوثيقة فقط)
> **المشروع الأصلي (Upstream):** https://github.com/arnauluengo/Skipjack — ترخيص GPL-3.0

---

## 1. ملخص سريع

المشروع اسمه **nbtube**، وهو تطبيق أندرويد لمشاهدة يوتيوب بدون إعلانات مبني على مشروع **Skipjack** مفتوح المصدر (Kotlin + Jetpack Compose + Media3 + NewPipeExtractor). صاحب المستودع يريد:

1. أن يكون مستودعه (`nadjmbo-pixel/Skipjack-Purple`) هو المستودع الكامل للمشروع، وليس مجرد سكربت تعديل.
2. تغيير هوية التطبيق وشكله (الاسم، الحزمة، الأيقونات، الثيم، النصوص، الروابط).
3. **الحفاظ الكامل على وظائف Skipjack** دون حذف ميزات.
4. هوية بصرية جديدة: **داكن/أحادي (Dark / Monochrome)**، مع **لمسة لون واحدة** اختارها المالك: **أزرق سماوي**.
5. عدم الاعتماد على ألوان بنفسجية/violet القديمة في الهوية الجديدة.

المستودع الأصلي كان يحتوي فقط على `scripts/apply-purple.py` وسير عمل يبني Skipjack من مستودع upstream ويطبّق عليه تعديلات صغيرة. الآن `main` يحتوي على **كامل كود Skipjack** (مع سجل commits الأصلي، 163 commit) فوقه commits إعادة العلامة والتخصيص.

---

## 2. حالة المستودع الحالية

### الفروع على GitHub

| الفرع | الحالة |
|---|---|
| `main` | المشروع الكامل الجديد **nbtube** — هذا هو الفرع الرئيسي والعمل الجاري. |
| `legacy-patch-builder` | محفوظ من المستودع القديم: سكربت `scripts/apply-purple.py` + workflow بناء Skipjack Purple + ملفا `OPENCODE_MASTER_BRIEF.md` القديمان. لا يُستخدم الآن. |
| `fix/startup-hardening` | فرع قديم من المستودع القديم، تُرك دون تعديل. |

### سلسلة الـ commits المهمة على `main`

| Commit | الرسالة | المحتوى |
|---|---|---|
| `880ae9d` | Move 1.9.10 notes into its section | آخر commit من upstream Skipjack قبل إعادة العلامة. |
| `ff285b0` | Rebrand as nbtube with Midnight dark monochrome theme | نقل كامل كود Skipjack، تغيير الحزمة إلى `com.nbtube.app`، استبدال الاسم والروابط والنصوص، أزرار/أيقونات جديدة، حذف بطاقات التواصل/التبرع من الواجهة. |
| `a31aea9` | Match Midnight theme to NBTUBE tokens and import project reference | إضافة `OPENCODE_MASTER_BRIEF.md` من المستودع القديم وتعديل الثيم (ثم عُدّل لاحقاً إلى الرمادي/الأزرق). |
| `52f244d` | Switch nbtube theme and icons to dark monochrome with sky-blue accent | الثيم والأيقونات النهائية: رمادي داكن + لمسة أزرق سماوي. |
| `5973cff` | CI: rely on preinstalled Android SDK like the previous working workflow | إصلاح سير العمل بعد فشل خطوة `android-actions/setup-android@v3`. |

> ملاحظة: الـ commits `87ddf37` و `7d644c7` الخاصة بإضافة/تحديث `OPENCODE_MASTER_BRIEF.md` كانت على `main` القديم، ومحتواها موجود في `main` الحالي (الملف `OPENCODE_MASTER_BRIEF.md` أحدث نسخة)، لكن تاريخها موجود في فرع `legacy-patch-builder`.

### حالة العمل المحلي

المجلد المحلي `/root/projects/Skipjack-Purple` متزامن مع `origin/main`. لا توجد تغييرات غير محفوظة.

---

## 3. ما تم تنفيذه بالتفصيل

### 3.1 استيراد المشروع الأصلي كاملاً

- تم استنساخ Skipjack الأصلي مع كامل تاريخه (163 commit + tags) ثم دفع هذا التاريخ إلى `nadjmbo-pixel/Skipjack-Purple` قوةً (force push) مع الحفاظ على العمل القديم في `legacy-patch-builder`.
- بقيت ملفات المشروع الأصلية كما هي تقريباً، بما فيها `LICENSE` (GPL-3.0) و `CHANGELOG.md` و `docs/`.
- `OPENCODE_MASTER_BRIEF.md` موجود في جذر المستودع، وهو مرجع المنتج/الهوية الذي كتبه المالك (أو وكيل آخر). انتبه: المرجع الحالي هو الوثيقة التنفيذية الجديدة، وتحتوي على اتجاهات وميزات مقترحة (Scene Search، Video Memory، Focus Trails، Pulse Rooms...) **لم تُنفَّذ بعد**؛ لا تعتبر ما فيه ميزات موجودة.

### 3.2 تغيير اسم الحزمة والهوية البرمجية

- `app/build.gradle.kts`:
  - `namespace = "com.nbtube.app"`
  - `applicationId = "com.nbtube.app"`
- نقل مجلدات الكود:
  - `app/src/main/java/com/mytube/app/` → `app/src/main/java/com/nbtube/app/`
  - `app/src/debug/java/com/mytube/app/` → `app/src/debug/java/com/nbtube/app/`
  - `app/src/test/java/com/mytube/app/` → `app/src/test/java/com/nbtube/app/`
- استبدال `com.mytube` بـ `com.nbtube` في كل الملفات التي تحتويه (بما فيها `package` و `BuildConfig` و`AndroidManifest` والإعدادات والاختبارات والـ docs النصية).
- `ACTION_RESULT` في `Updater.kt` أصبح `"com.nbtube.app.UPDATE_RESULT"`.
- `rootProject.name = "nbtube"` في `settings.gradle.kts`.
- أسماء داخلية قديمة بقيت بلا تغيير عن قصد لتقليل المخاطر: `MyTubeApplication`، `MyTubeTheme`، `MyTubeApp`، `MyTubeApplication.kt`، بعض وسوم اللوج `"MyTube"`. هذه أسماء داخلية غير ظاهرة للمستخدم.

### 3.3 تغيير الاسم والنصوص الظاهرة

- `app/src/main/res/values/strings.xml`: `app_name` = **`nbtube`** (بحروف صغيرة حسب اختيار المالك؛ مرجع `OPENCODE_MASTER_BRIEF.md` يكتب الاسم NBTUBE بحروف كبيرة).
- استُبدلت عبارة `Skipjack` بـ `nbtube` في **جميع** ملفات النصوص `app/src/main/res/values*/strings*.xml` لكل اللغات (14 لغة) وفي النصوص البرمجية الظاهرة للمستخدم (عناوين الشاشات، شاشة الإعدادات، الإشعارات، تقارير المشكلة...).
- بقي مفتاح المورد `captions_look_skipjack` كما هو (اسم مفتاح داخلي) بينما قيمته المعروضة أصبحت `nbtube`؛ وكذلك enum `CaptionSettings.Look.nbtube` (كان `Look.Skipjack`) و`nbtubeTime` في regex السجلات.
- عناوين الشاشات الرئيسية في `Screens.kt` أصبحت `ScreenHeader(title = "nbtube", ...)`.
- ملاحظة: أسماء مثل `MyTube` في تعليقات الكود أو وسوم اللوج لم تُغيَّر كلها؛ ليست ظاهرة للمستخدم.

### 3.4 الثيم الجديد (Midnight) والهوية اللونية

الملف: `app/src/main/java/com/nbtube/app/Theme.kt`

- أُضيف ثابت `const val SEED_NBTUBE = "#101010"` كمعرّف ثيم nbtube.
- أُضيف `nbTubeScheme(dark: Boolean)` مع ألوان مكتوبة يدوياً ومطابقة لرموز `OPENCODE_MASTER_BRIEF.md` (النسخة الداكنة/الرمادية) مع **لمسة الأزرق السماوي** التي اختارها المالك:

  **الوضع الداكن (الافتراضي):**
  - `background` / `surface`: `#101010` (Near Black)
  - `surfaceContainerHigh`: `#202020` (Charcoal)
  - `surfaceVariant`: `#303030` (Graphite)
  - `outline`: `#777777` (Mid Grey)
  - `onSurfaceVariant` / `secondary`: `#BDBDBD` (Light Grey)
  - `onSurface` / `onBackground`: `#F2F2F2` (Off White)
  - `primary`: `#5BC8FF` (أزرق سماوي — اللمسة الوحيدة) و`onPrimary`: `#062033`
  - `primaryContainer`: `#0B3A52` و`onPrimaryContainer`: `#D9F2FF`
  - ألوان الأخطاء قياسية في Material 3.

  **الوضع الفاتح:** خلفيات بيضاء/رمادية محايدة (`#FAFAFA`, `#F2F2F2`, `#E4E4E4`...) مع `primary = #0369A1` (أزرق أغمق للتباين) و`onPrimary = White`.

- الثيم مضاف أول قائمة `BRAND_THEMES` باسم **"Midnight"**:
  `ThemeChoice("Midnight", SEED_NBTUBE)`.
- `schemeFor(...)` يعالج `SEED_NBTUBE` أولاً ويعيد `nbTubeScheme(dark)`، وباقي ثيمات Skipjack الأصلية (YouTube، Lagoon، Cream Rose، Erica، Lilac Air، Jai، Pumpkin، Moonstone، Iris، Harbor...) بقيت متاحة كما هي.
- `ThemeSettings.init`:
  - الثيم الافتراضي عند أول تشغيل: `SEED_NBTUBE` بدلاً من تلقائي/ورق الجدار أو Cream Rose.
  - الوضع الافتراضي: **`dark`** بدلاً من `system`.
  - AMOLED الافتراضي: **`false`** للحفاظ على خلفية `#101010` من الرموز (يمكن للمستخدم تفعيله من الإعدادات).
  - منطق ترحيل قيمة `mode = "amoled"` القديمة بقي سليماً.
- **لم أغيّر** `ExpressiveShapes` أو الخطوط أو بنية الشاشات؛ التغيير البصري الأساسي هو الألوان والثيم والأيقونات.

### 3.5 الأيقونات والعلامة التجارية

كلها ملفات Vector Drawable في `app/src/main/res/drawable/` (لا صور نقطية جديدة):

- شعار التشغيل الجديد (مثلث Play بحواف دائرية):
  - `ic_mark_nbtube.xml` (جديد) — يستخدمه هيدر الشاشات بدلاً من `ic_mark_chevrons.xml` المحذوف. في `AppIcon.kt` أصبح كل الخيارات تشير إلى `R.drawable.ic_mark_nbtube` (وخيارا Pill ما زالا يستخدمان `ic_mark_pill`).
- أيقونات اختيار أيقونة التطبيق (72x72):
  - `ic_icon_red.xml`: مربع داكن `#202020` + Play أزرق سماوي `#5BC8FF` (الأيقونة الافتراضية).
  - `ic_icon_black.xml`: مربع فاتح `#F2F2F2` + Play `#101010`.
  - `ic_icon_dark_pill.xml`: مربع `#101010` + Pill `#5BC8FF` + Play `#101010`.
  - `ic_icon_pill.xml`: مربع `#F2F2F2` + Pill `#202020` + Play `#F2F2F2`.
- أيقونات Adaptive Launcher (108x108) وخلفياتها وأشكال Monochrome:
  - `ic_launcher_red_bg/fg/mono.xml` (الأساسية): خلفية `#101010` + Play `#5BC8FF`.
  - `ic_launcher_black_bg/fg/mono.xml`: خلفية `#F2F2F2` + Play `#101010`.
  - `ic_launcher_dark_pill_*`: خلفية `#101010` + Pill `#5BC8FF` + Play `#101010`.
  - `ic_launcher_pill_*`: خلفية `#F2F2F2` + Pill `#202020` + Play `#F2F2F2`.
  - ملاحظة: أسماء الملفات/xml ما زالت `red`/`black`/`pill` لأسباب توافق داخلية رغم تغيير الألوان؛ الـ `activity-alias` في `AndroidManifest.xml` بقي كما هو (`MainActivityRed`, `MainActivityBlack`, `MainActivityPill`, `MainActivityDarkPill`).
- أيقونة شريط الإشعارات:
  - `ic_stat_mytube.xml` → أُعيدت تسميته إلى `ic_stat_nbtube.xml`، واستُبدل المرجع في `Live.kt` و`LiveActivity.kt` و`NewVideos.kt`.
- ألوان ودجات الشاشة الرئيسية:
  - عُدّلت `values/colors_widget.xml` و`values-night/colors_widget.xml` و`values-v31/colors_widget.xml` و`values-night-v31/colors_widget.xml` إلى رمادي/أزرق سماوي بدلاً من الأحمر/ألوان النظام.
- أسماء أيقونات التطبيق في الإعدادات (نصوص `settings_icon_red` و`settings_icon_black`) أصبحت `nbtube 1` و`nbtube 2` (بسبب الاستبدال العام) و`Pill 1` و`Pill 2` كما هي.

### 3.6 الروابط والتحديث الذاتي والمصدر

- `app/src/main/java/com/nbtube/app/Settings.kt`:
  - `SourceUrl = "https://github.com/nadjmbo-pixel/Skipjack-Purple"` (رابط "Source code on GitHub" في الإعدادات).
- `app/src/main/java/com/nbtube/app/Updater.kt`:
  - `RELEASES_URL = "https://api.github.com/repos/nadjmbo-pixel/Skipjack-Purple/releases"`
  - `APK_ASSET = "nbtube.apk"`
  - أسماء الملفات المحلية المؤقتة أصبحت `nbtube-${version}.apk`.
- ملفات الاختبار:
  - `app/src/test/resources/release_latest.json`: عُدّلت أسماء/روابط الأصل فيه إلى `nbtube.apk` وروابط مستودع المالك (مع بقاء بيانات حجم/sha256 كما هي).
  - `app/src/test/java/com/nbtube/app/AppUpdateTest.kt`: التوقع المحدّث لرابط `nbtube.apk`.

### 3.7 إخفاء بطاقات المطور الأصلي

- `Settings.kt`: أُزيل استدعاء `ContactCard(player)` و`DonateCard(player)` من `FrontPage` (الشاشة الرئيسية للإعدادات). الدالتان ما زالتا موجودتان في الكود لكن غير مستدعاتين (dead code)، وكذلك `DonateUrl` يشير إلى Ko-fi الأصلي لكنه غير مستخدم.
- `Diagnostics.kt`: `DeveloperEmail = ""` (فارغ) حتى لا تُرسل تقارير المشكلة إلى بريد المطور الأصلي؛ عند الإبلاغ تظهر قائمة المشاركة (share sheet) بدلاً من تطبيق البريد.
- نصوص `settings_donate_*` و`settings_contact_*` بقيت في ملفات الموارد لكنها غير ظاهرة.

### 3.8 ملفات المشروع والتوثيق والأدوات

- `README.md`: أُعيد كتابته بالكامل لوصف nbtube، الفروقات عن Skipjack، البناء، والترخيص/الإسناد للمشروع الأصلي.
- `CLAUDE.md`: حُدّث العنوان إلى nbtube، اسم الحزمة `com.nbtube.app`، وروابط الإصدار/التحديث.
- `.github/ISSUE_TEMPLATE/bug.yml` و`feature.yml`: استُبدل `MyTube` بـ `nbtube`.
- `.github/workflows/build.yml`:
  - أُزيلت خطوة `uses: android-actions/setup-android@v3` لأنها فشلت في أول تشغيل.
  - بقي: `actions/checkout@v4` → `actions/setup-java@v4` (Temurin 21) → `./scripts/check-strings.sh` → `./gradlew testDebugUnitTest` → `./gradlew assembleDebug` → رفع artifact باسم **`nbtube-debug`**.
- `scripts/publish-apk.sh`: استُبدلت أسماء `Skipjack` فيه بـ `nbtube` (`nbtube.apk`، عنوان الإصدار، نص التثبيت) لكنه لم يُشغَّل ولم يُنشَر أي Release.
- `CHANGELOG.md` و`docs/features.md` و`docs/backlog-mytube.md`: تغيّر فيها فقط استبدال `com.mytube.app` بـ `com.nbtube.app` من الاستبدال العام؛ بقية محتوى upstream كما هو.

---

## 4. ما لم يُنفَّذ / حدود الحالة الحالية (مهم جداً)

1. **لم يُختبر التطبيق على جهاز أو محاكي.** لا يوجد Java/Android SDK في بيئة الهاتف التي تم العمل منها؛ التحقق الوحيد كان عبر GitHub Actions (نجح البناء والاختبارات). لا يوجد دليل تشغيل فعلي (launch test) أو اختبار تشغيل فيديو.
2. **لم تُنشأ Release APK موقّعة ولا نُشر أي GitHub Release.** سكربت `scripts/publish-apk.sh` يحتاج `gh` وسيُنتج APK بإعدادات debug signing الحالية؛ التوقيع للإصدارات العامة لم يُضبط.
3. **اسم المستودع على GitHub ما زال `Skipjack-Purple`.** كل الروابط في الكود تشير إليه. إذا أُعيدت تسمية المستودع إلى `nbtube` يجب تحديث:
   - `Settings.kt` → `SourceUrl`
   - `Updater.kt` → `RELEASES_URL`
   - `app/src/test/resources/release_latest.json` و`AppUpdateTest.kt` (إن لزم)
   - `README.md` و`CHANGELOG`/هذه الوثيقة عند الحاجة.
4. **الهوية البصرية ليست إعادة تصميم كاملة للشاشات.** لم تُطبَّق تصاميم Figma المذكورة في `OPENCODE_MASTER_BRIEF.md` ولا تغيير تخطيط الشاشات أو الخطوط أو الأشكال؛ التغيير الحالي: اسم + حزمة + ثيم ألوان افتراضي + أيقونات + نصوص.
5. **ميزات `OPENCODE_MASTER_BRIEF.md` المقترحة غير منفذة:** Scene Search، Video Memory، Focus Trails، Pulse Rooms، Personal Knowledge Vault، Adaptive Stream، وأي تغيير في ترتيب التبويبات أو إعادة هيكلة الشاشات.
6. **الاسم المعروض:** التطبيق يعرض `nbtube` بحروف صغيرة (حسب اختيار المالك في المحادثة)، بينما مرجع `OPENCODE_MASTER_BRIEF.md` يسمّي المنتج `NBTUBE` بحروف كبيرة. إذا أراد المالك الاسم الكبير يجب تعديل `app_name` في `strings.xml` وعناوين `ScreenHeader` إن لزم.
7. `ContactCard` و`DonateCard` و`DonateUrl` كود ميت غير مستخدم؛ يمكن حذفه لاحقاً إذا رغب المالك.
8. الثيمات الأصلية ذات الألوان البنفسجية/الملونة (Erica، Lilac Air، Iris...) ما زالت موجودة كخيارات في الإعدادات ضمن `BRAND_THEMES` / `THEME_CHOICES`؛ الافتراضي فقط هو Midnight الجديد. مرجع `OPENCODE_MASTER_BRIEF.md` يطلب إزالة أي بقايا بنفسجية من الهوية المعتمدة؛ لم أحذف خيارات الثيمات الأصلية حفاظاً على الوظائف، وهذا قرار يحتاج تأكيد المالك.
9. **الفروع القديمة:** `fix/startup-hardening` لم يُدمج ولم يُفحص؛ `legacy-patch-builder` أرشيف فقط.

---

## 5. التحقق والبناء (نتائج حقيقية)

### ما تم تشغيله فعلياً

1. `bash scripts/check-strings.sh` محلياً: `strings: every language matches` ✅
2. فحص XML لكل ملفات `app/src/**/*.xml` باستخدام Python: كلها صالحة ✅
3. GitHub Actions — تشغيل workflow `build` على commit `5973cff`:
   - Run ID: `50632981878`
   - الرابط: https://github.com/nadjmbo-pixel/Skipjack-Purple/actions/runs/50632981878
   - النتيجة: **completed / success** ✅
   - الخطوات: Set up job ✅، Checkout ✅، setup-java ✅، Translations (check-strings) ✅، Unit tests (`./gradlew testDebugUnitTest`) ✅، Assemble debug APK (`./gradlew assembleDebug`) ✅، Upload artifact ✅
   - الـ artifact: **`nbtube-debug`** بحجم ~39 MB (40,918,234 بايت) — متاح من صفحة التشغيل (يتطلب تسجيل الدخول إلى GitHub لتحميله).
4. محاولة أولى للـ CI على commit `52f244d` (Run `50632880910`) فشلت في خطوة `android-actions/setup-android@v3`؛ أُصلح ذلك في `5973cff` بإزالة الخطوة والاعتماد على Android SDK المثبّت مسبقاً في runner (كما كان يعمل سير العمل القديم).

### كيف تبني/تختبر محلياً

متطلبات: JDK 21، Android SDK (platform 36، build-tools 36).

```sh
./gradlew testDebugUnitTest --console=plain
./gradlew assembleDebug --console=plain
bash scripts/check-strings.sh
```

ملف APK الناتج: `app/build/outputs/apk/debug/app-debug.apk`.

> لا يوجد JDK/Android SDK في بيئة الهاتف الحالية؛ البناء المحلي غير ممكن هنا حالياً والاعتماد على GitHub Actions.

---

## 6. خريطة الملفات المهمة

```
/root/projects/Skipjack-Purple
├── OPENCODE_MASTER_BRIEF.md      # مرجع المنتج والهوية والأفكار المستقبلية (المرجع التنفيذي الحالي)
├── README.md                  # وصف nbtube الجديد
├── CLAUDE.md                  # ملاحظات العمل التقنية (محدّثة الاسم/الحزمة)
├── LICENSE                    # GPL-3.0 (باقٍ من upstream)
├── CHANGELOG.md               # سجل تغييرات upstream (تغيير نصي طفيف فقط)
├── .github/workflows/build.yml
├── scripts/check-strings.sh   # التحقق من تطابق مفاتيح/placeholders النصوص
├── scripts/publish-apk.sh     # لنشر Release (لم يُستخدم)
└── app/src/main/java/com/nbtube/app/
    ├── Theme.kt               # ثيم Midnight + nbTubeScheme + ThemeSettings
    ├── AppIcon.kt             # خيارات أيقونة التطبيق (تشير إلى ic_mark_nbtube)
    ├── Settings.kt            # SourceUrl، إزالة ContactCard/DonateCard من الواجهة
    ├── Updater.kt             # RELEASES_URL و APK_ASSET و ACTION_RESULT
    ├── Diagnostics.kt         # DeveloperEmail = ""
    ├── Screens.kt             # عنوان الهيدر nbtube
    └── ... (باقي ملفات Skipjack كما هي بعد نقل الحزمة)

app/src/main/res/
├── drawable/                  # أيقونات nbtube والأيقونات التكيفية
├── drawable-nodpi/ic_launcher_bg.png  # ملف قديم من upstream غير مستخدم
└── values*/                   # نصوص جميع اللغات + ألوان ودجات

app/src/test/
├── java/com/nbtube/app/       # اختبارات الوحدة (منقولة الحزمة)
└── resources/release_latest.json
```

### ملفات تمت إضافتها
- `OPENCODE_MASTER_BRIEF.md`
- `app/src/main/res/drawable/ic_mark_nbtube.xml`
- `app/src/main/res/drawable/ic_stat_nbtube.xml` (بعد إعادة تسمية `ic_stat_mytube.xml`)
- هذا الملف `CHATGPT_HANDOFF.md`

### ملفات/موارد أُعيدت تسميتها أو نُقلت
- مجلدات الحزمة الثلاثة: `com/mytube` → `com/nbtube`
- `ic_stat_mytube.xml` → `ic_stat_nbtube.xml`
- حذف `ic_mark_chevrons.xml` واستبداله بـ `ic_mark_nbtube.xml`

---

## 7. إرشادات لمن سيكمل العمل (ChatGPT)

1. **اقرأ `OPENCODE_MASTER_BRIEF.md` أولاً**؛ هو المرجع الوحيد المعتمد للمنتج والتصميم والميزات والأداء وخطة التنفيذ. لا تستخدم أي نسخة قديمة منه.
2. **لا تحذف وظائف Skipjack** (التشغيل، التحميل، SponsorBlock، Shorts، البث المباشر، الترجمة، الحسابات، التحديث الذاتي...) عند أي إعادة تصميم.
3. **حافظ على GPL-3.0 وإسناد upstream** في `README.md` و`LICENSE` وأي توزيع.
4. **راجع الثيم أولاً:** أي تعديل لوني يجب أن يحترم رمزية الهوية:
   - خلفية `#101010`، سطوح `#202020`/`#303030`، حدود `#777777`، نص ثانوي `#BDBDBD`، نص رئيسي `#F2F2F2`، واللمسة الوحيدة المسموحة حالياً أزرق سماوي `#5BC8FF` (فاتح: `#0369A1`).
   - تجنّب إعادة البنفسجي/Violet إلى الهوية الافتراضية.
5. **بعد أي تعديل نصوص/موارد:** شغّل `bash scripts/check-strings.sh` وتأكد من نجاحه (الفشل شائع عند إضافة `%s` أو عدم إغلاق الاقتباسات في إحدى اللغات). عند تعديل نصوص في اللغات الأخرى، النصوص دائماً تحتاج مفاتيح متطابقة في كل `values-*`.
6. **بعد أي تعديل كود:** اعتمد على GitHub Actions للتحقق؛ لا تفترض نجاح بناء لم تشغّله فعلياً. راقب:
   `https://github.com/nadjmbo-pixel/Skipjack-Purple/actions`
7. **قبل التعديل على remote:** قد يكون المالك أو وكيل آخر يدفع تغييرات على `main`؛ افعل `git fetch origin` و`git status` أولاً، ولا تستخدم force push إلا للضرورة ومع الحفاظ على الفروع القديمة.
8. **تغيير اسم المستودع إلى `nbtube`** إن قرر المالك ذلك يتطلب تحديث الروابط المذكورة في القسم 4.3 ثم إعادة تشغيل CI.
9. **إن أردت تطبيق تصاميم Figma أو الميزات المقترحة:** ابدأ بقراءة الشيفرة الحالية و`docs/features.md` و`CLAUDE.md`، ثم نفّذ على مراحل صغيرة مع اختبارات، ولا تدّعِ وجود ميزة قبل أن يثبت الكود والاختبار والتشغيل أنها تعمل.
10. **الملفات الداخلية المسماة `MyTube...`** ليست بقايا هوية ظاهرة؛ لا تُعد تسميتها إلا إن كان ذلك ضمن إعادة هيكلة مقصودة ومختبرة.

---

## 8. ملاحظات محادثة المالك (ملخص القرارات)

- المتصفح/البيئة: تطبيق OpenCode Mobile على أندرويد، مشروع داخل `/root/projects`.
- تم ربط GitHub عبر مفتاح SSH محلي:
  - المفتاح الخاص: `~/.ssh/id_ed25519`
  - المفتاح العام أضيف إلى حساب GitHub `nadjmbo-pixel`
  - إعدادات git: `user.name = nadjmbo-pixel`، `user.email = 239818347+nadjmbo-pixel@users.noreply.github.com`
  - `known_hosts` يحتوي `github.com` (تم التحقق `ssh -T git@github.com`).
  - ملاحظة: اتصال SSH يغطي git فقط (clone/push/pull) وليس GitHub API. لا يوجد `gh` CLI ولا توكن API في البيئة.
- اختيار المالك لاسم التطبيق: `nbtube`.
- اختيار المالك للحزمة: `com.nbtube.app`.
- اختيار المالك للهوية: داكن/أحادي مع لمسة لون واحدة؛ واختار لاحقاً **أزرق سماوي** للمسة الواحدة.
- مصدر المشروع: `git@github.com:arnauluengo/Skipjack.git` (عام).
- المستودع الهدف: `git@github.com:nadjmbo-pixel/Skipjack-Purple.git`.

---

## 9. خلاصة تنفيذية لـ ChatGPT

> المرجع المعتمد لـ OpenCode هو `OPENCODE_MASTER_BRIEF.md`. الملف القديم `OPENCODE_REFERENCE.md` حُذف من `main` واستُبدل بالوثيقة الجديدة. لا تُعد إنشاءه ولا تعتمد عليه.

المستودع اليوم هو تطبيق **nbtube** كامل وقابل للبناء (CI أخضر)، مبني على Skipjack 1.9.10، بحزمة مستقلة `com.nbtube.app`، وثيم افتراضي داكن/رمادي بأزرق سماوي، وأيقونات جديدة، هوية ونصوص وروابط محدثة. المتبقي هو عمل تصميم/ميزات مستقبلية اختيارية لم يُنفَّذ بعد، وأي خطوة تالية يجب أن تبدأ بفحص `OPENCODE_MASTER_BRIEF.md` وحالة `main` والـ CI قبل التعديل.
