# ReMind | Android Development Kit
**الإصدار:** 1.0 — 2026-12-22 | **الحالة:** مواصفات جاهزة لبدء التنفيذ، وليست تطبيقًا مبنيًا.

منصة ألعاب عقلية Android أصلية، بدون إعلانات أو اشتراك أو إنترنت إلزامي. اسم اللعبة ReMind (ريمايند)، والواجهة العربية والإنجليزية، وLight هو الافتراضي دائمًا عند أول تشغيل.

## ابدأ في VS Code
1. نزّل المستودع (git clone)، وافتح مجلده باستخدام File → Open Folder.
2. راجع `docs/00_DECISIONS.md`، خصوصًا الألوان المؤقتة. لا يلزم حسمها قبل بناء المحرك.
3. افتح AI Agent في VS Code (مثل Codex أو Copilot في Agent Mode) مع صلاحية قراءة/كتابة المجلد وتشغيل Terminal. لا تمنحه صلاحيات خارج المشروع بلا داعٍ.
4. انسخ النص كاملًا من `START_HERE.md` إلى الـAgent. اطلب تنفيذ المرحلة M0 ثم M1 وفق الـgates؛ لا تطلب كل المشروع دفعة واحدة بلا اختبارات.
5. استمر في نفس المجلد، واستخدم `PROGRESS.md` لمعرفة المهمة التالية. كل مهمة تبدأ بحالة غير منفذة.
6. إذا أردت استخدام Terminal مباشرة، اقرأ `docs/12_WINDOWS_VSCODE_SETUP.md`. VS Code هو محرر الكود؛ Android SDK/JDK/Gradle مطلوبة، وAndroid Studio اختياري كأداة إدارة SDK ومحاكي موصى بها.

## خريطة المستندات
المسارات التالية تبدأ من جذر المشروع. صفحة التعريف باللعبة موجودة في `README.md`.

| الملف | دوره |
|---|---|
| `AGENTS.md` | عقد العمل لأي AI Agent |
| `START_HERE.md` | برومبت أول تشغيل |
| `TASKS.md` | سجل المهام، التبعيات، واختبارات القبول |
| `PROGRESS.md` | حالة التنفيذ والأدلة والاستئناف |
| `docs/00_DECISIONS.md` | الافتراضات والقرارات |
| `docs/01_PRD.md` | متطلبات المنتج والإصدارات |
| `docs/02_GAME_DESIGN.md` | القواعد والأنماط والمكافآت |
| `docs/03_ARCHITECTURE.md` | المعمارية والوحدات والعقود |
| `docs/04_SUDOKU_ENGINE.md` | المحرك والتوليد والتصنيف والتلميحات |
| `docs/05_SUDOKU_VARIANTS.md` | أنواع Sudoku الإضافية |
| `docs/06_GAME_CATALOG.md` | 30 تمرينًا وإصداراتها |
| `docs/07_ADAPTIVE_TRAINING.md` | التدريب الذكي والتقييم |
| `docs/08_UI_UX_DESIGN.md` | نظام التصميم والألوان والشاشات |
| `docs/09_NAVIGATION_LOCALIZATION.md` | الرحلات والتنقل وRTL |
| `docs/10_DATA_MODEL.md` | قاعدة البيانات والحفظ والتصدير |
| `docs/11_TESTING_QUALITY.md` | الاختبارات والأداء ومعايير النجاح |
| `docs/12_WINDOWS_VSCODE_SETUP.md` | إعداد Windows والبناء |
| `docs/13_PRIVACY_SECURITY_RELEASE.md` | الخصوصية والأمان والنشر |
| `docs/14_RELEASE_ROADMAP.md` | بوابات التسليم والإصدارات |
| `docs/15_SOURCES.md` | المصادر الرسمية وحدود الأدلة |
| `docs/16_CONTENT_COPY.md` | النصوص العربية والإنجليزية |
| `docs/17_IMPLEMENTATION_CONTRACTS.md` | عقود Kotlin وأمثلة اختبار |
| `docs/18_AGENT_WORKFLOWS.md` | برومبتات الاستمرار والمراجعة |
| `.agents/skills/` | خمس مهارات مخصصة قابلة للقراءة من الوكيل |
| `.github/copilot-instructions.md` | إرشادات GitHub Copilot |

**تنبيه:** لا يوجد APK أو Gradle project في هذه الحزمة؛ الـAgent سيبنيهما بداية من M0. لا توجد تبعيات مثبتة أو نتائج اختبارات فعلية. جميع الألوان وقياسات التدريب مقترحات تحتاج اختبارًا، ولا يجوز تسويق النتائج كزيادة IQ.
