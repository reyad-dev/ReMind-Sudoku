# ReMind: Offline Sudoku & Brain Puzzle Games for Android

**A free, ad-free, offline Sudoku and logic puzzle game for Android, in English and Arabic.** Built natively with Kotlin and Jetpack Compose. No account, no tracking, no internet needed to play.

**[English](#english) | [العربية](#العربية)**

> **Status: early development.** The full design is written and the Android app is being built now. **There is no playable version or APK yet.** Everything below describes the planned game; the [roadmap](#roadmap) shows what is finished. When a build is ready, it will appear on the [Releases](../../releases) page.

---

## English

### What is ReMind?

ReMind is a Sudoku game first, and a collection of brain games second. It starts with classic 9×9 Sudoku, then grows to include Giant 16×16 boards, Sudoku variants such as Killer Sudoku and Jigsaw Sudoku, and 30 other logic, memory, math and attention games.

| | |
|---|---|
| **Type** | Sudoku, logic puzzle, number puzzle, brain training game |
| **Platform** | Android 8.0 or later (proposed minimum) |
| **Languages** | English and Arabic, with right-to-left support |
| **Price** | Free: no ads, no subscription, no in-app purchases |
| **Internet** | Not required; the release app will not request internet permission |
| **Technology** | Kotlin, Jetpack Compose, Material 3, Room, Coroutines |
| **Privacy** | Progress stays on the device; no account and no analytics |

### How to play Sudoku

A classic Sudoku board is a 9×9 grid divided into nine 3×3 boxes. Some cells already contain numbers, called *givens*. Fill in the empty cells so that:

1. Every **row** contains the numbers 1 to 9 exactly once.
2. Every **column** contains the numbers 1 to 9 exactly once.
3. Every **3×3 box** contains the numbers 1 to 9 exactly once.

Every puzzle has exactly one solution. You never need arithmetic, only logic.

**In the app:** tap an empty cell, then tap a number. Turn on **Notes** to write small candidate numbers in a cell. Use **Undo**, **Redo** and **Erase** to change your mind, and **Hint** when you are stuck.

**Beginner tips**

- Start with the row, column or box that has the most numbers filled in.
- Look for a cell where only one number can fit (a *naked single*).
- Look for a number that can go in only one place in a row, column or box (a *hidden single*).
- Add notes when no simple move is left.

### Planned features

- **Eight difficulty levels**, from Fast to Grandmaster.
- **Puzzles generated on the device**, each checked to have one unique solution.
- **Smart hints that teach.** A hint first shows where to look, then names the technique, then explains the step. It reveals a number only if you ask.
- **Notes (pencil marks)** with optional automatic cleanup.
- **Undo and redo** for every move.
- **Mistake checking your way:** compare with the solution, flag rule conflicts only, or turn it off. The limit can be 1, 3, 5 or unlimited.
- **Automatic save.** Close the app and continue exactly where you stopped.
- **Daily challenge** with a calendar of past puzzles.
- **Statistics** for completed puzzles, accuracy, time and hints.
- **Light and dark themes.** Light is the default; dark and system modes are optional.
- **Accessibility:** TalkBack labels, large text, keyboard input, and no information shown by color alone.
- **Backup:** export and import your progress as a file.

### Difficulty levels and solving techniques

Difficulty depends on the logic needed to solve a puzzle, not on how many numbers are given.

| Level | Hardest techniques needed |
|---|---|
| Fast | Naked single, hidden single; a short solve |
| Easy | Naked single, hidden single |
| Medium | Locked candidates, naked pairs, hidden pairs |
| Hard | Naked and hidden triples and quads, X-Wing |
| Expert | Swordfish, XY-Wing, XYZ-Wing |
| Extreme | Jellyfish, simple coloring, W-Wing |
| Master | Alternating inference chains (AIC), grouped chains |
| Grandmaster | Advanced forcing chains |

### Game modes

| Mode | What it is |
|---|---|
| Classic | Standard Sudoku with a mistake limit |
| Zen | Relaxed play with no visible clock and no way to lose |
| Daily | One shared puzzle for each date |
| Academy | Step-by-step lessons on Sudoku strategies |
| No Hint | Solve without any help |
| Blind | Highlighting is turned off |
| Ghost | Compare with your own best time |
| Survival | Solve puzzles in a row as they get harder |
| Adventure | A map of varied levels |
| Boss | Special multi-step puzzles |
| Custom | Choose your own rules |

### Sudoku variants

| Variant | Extra rule |
|---|---|
| Giant Sudoku 16×16 | Uses 16 symbols and 4×4 boxes |
| Diagonal Sudoku (X-Sudoku) | Both main diagonals also contain each number once |
| Killer Sudoku | Cells in each cage add up to a target, with no repeats |
| Jigsaw Sudoku | Irregular regions replace the square boxes |
| Thermo Sudoku | Numbers increase along each thermometer from the bulb |
| Arrow Sudoku | Numbers along an arrow add up to the number in its circle |
| Samurai Sudoku | Five overlapping 9×9 boards |
| Mini Sudoku | 4×4, 6×6 and 12×12 boards |

### More brain games

| Category | Planned games |
|---|---|
| Logic | Code Breaker, Logic Grid, Nonogram, Binary Puzzle, Futoshiki, Shape Reasoning, Mixed Logic Challenge |
| Numbers and math | Arithmetic Cages, Kakuro, Number Sequences, Mental Math, Target Number |
| Memory | Memory Matrix, Number Recall, Pattern Recall, N-Back, Sequence Memory |
| Attention | Color-Word Interference, Visual Search, Number Hunt, Find the Difference, Selective Attention |
| Planning and strategy | Tower of Hanoi, Sliding Cars, Sokoban-style, Route Planning, Chess Tactics |
| Spatial | Mental Rotation, Tangram-style, Connect Paths |

An optional training plan will suggest 15, 30 or 60 minute sessions and adjust the level to your results. ReMind measures how you do in its own exercises. It is not an IQ test or a medical tool.

### Roadmap

| Milestone | Contents | Status |
|---|---|---|
| M0 | Project setup and first app shell | **In progress** |
| M1 | Classic 9×9 Sudoku, Fast to Expert | Planned |
| M2 | Higher levels, 16×16, daily challenge, statistics, backup | Planned |
| M3 | Academy and Sudoku variants | Planned |
| M4 | First six brain games | Planned |
| M5 | Adaptive training | Planned |
| M6 | More modes and the remaining games | Planned |
| M7 | Final testing and store release | Planned |

[TASKS.md](TASKS.md) lists every task, and [PROGRESS.md](PROGRESS.md) records what has been done.

### FAQ

**Can I download the game now?** Not yet. Watch the repository to hear about the first release.

**Will it work offline?** Yes. Puzzles are created on the device, so no connection is needed.

**Will it have ads?** No ads, subscriptions or in-app purchases are planned.

**Is there an iPhone or web version?** No. ReMind is for Android only.

**Is it suitable for beginners?** Yes. It is designed with easy levels, hints that explain each step, and Sudoku lessons.

### For developers and AI assistants

ReMind is a native Android project with a pure Kotlin puzzle engine kept separate from the interface. Useful starting points:

- [Product requirements](docs/01_PRD.md)
- [Architecture](docs/03_ARCHITECTURE.md)
- [Sudoku engine: solver, generator, difficulty and hints](docs/04_SUDOKU_ENGINE.md)
- [Sudoku variants](docs/05_SUDOKU_VARIANTS.md)
- [Brain game catalog](docs/06_GAME_CATALOG.md)
- [Development guide and document map](docs/DEVELOPMENT_KIT.md)
- [Rules for coding agents](AGENTS.md)

---

<div dir="rtl">

## العربية

### ما هي ReMind؟

**ReMind (ريمايند) لعبة سودوكو وألغاز ذكاء مجانية للأندرويد، تعمل بدون إنترنت وبدون إعلانات، بالعربية والإنجليزية.**

تبدأ اللعبة بالسودوكو الكلاسيكي 9×9، ثم تتوسع لتشمل السودوكو العملاق 16×16، وأنواعًا أخرى مثل كيلر سودوكو وجيجسو سودوكو، و30 لعبة إضافية في المنطق والذاكرة والحساب والتركيز.

> **الحالة: في بداية التطوير.** التصميم الكامل مكتوب، والتطبيق قيد البناء الآن. **لا توجد نسخة قابلة للعب أو ملف APK حتى الآن.** كل ما يلي يصف اللعبة كما هو مخطط لها، وعند جاهزية أول نسخة ستجدها في صفحة [Releases](../../releases).

| | |
|---|---|
| **النوع** | سودوكو، ألغاز منطقية، ألغاز أرقام، ألعاب ذكاء وتدريب العقل |
| **المنصة** | أندرويد 8.0 أو أحدث (الحد الأدنى المقترح) |
| **اللغات** | العربية والإنجليزية، مع دعم الكتابة من اليمين إلى اليسار |
| **السعر** | مجانية: بلا إعلانات أو اشتراكات أو مشتريات داخلية |
| **الإنترنت** | غير مطلوب، ولن تطلب النسخة النهائية إذن الإنترنت |
| **الخصوصية** | يبقى تقدّمك على جهازك، بلا حساب وبلا تتبع |

### طريقة لعب السودوكو

لوحة السودوكو الكلاسيكية شبكة من 9×9 خانات، مقسمة إلى تسعة مربعات 3×3. بعض الخانات فيها أرقام جاهزة لا تتغير. املأ الخانات الفارغة بحيث:

1. يحتوي كل **صف** على الأرقام من 1 إلى 9 مرة واحدة لكل رقم.
2. يحتوي كل **عمود** على الأرقام من 1 إلى 9 مرة واحدة لكل رقم.
3. يحتوي كل **مربع 3×3** على الأرقام من 1 إلى 9 مرة واحدة لكل رقم.

لكل لغز حل واحد فقط، ولا تحتاج إلى أي عمليات حسابية، بل إلى المنطق وحده.

**داخل التطبيق:** اضغط على خانة فارغة ثم على الرقم. فعّل **الملاحظات** لكتابة الأرقام المحتملة بحجم صغير داخل الخانة. استخدم **تراجع** و**إعادة** و**مسح** لتعديل خطواتك، و**تلميح** عندما تتوقف.

**نصائح للمبتدئين**

- ابدأ بالصف أو العمود أو المربع الذي يحتوي على أكبر عدد من الأرقام.
- ابحث عن خانة لا يصلح لها إلا رقم واحد.
- ابحث عن رقم ليس له إلا مكان واحد في صف أو عمود أو مربع.
- استخدم الملاحظات عندما تنتهي الخطوات السهلة.

### المميزات المخطط لها

- **ثمانية مستويات صعوبة** من السريع إلى أستاذ الألغاز.
- **ألغاز يتم توليدها على جهازك**، مع التأكد من أن لكل لغز حلًا واحدًا.
- **تلميحات ذكية تعلّمك:** يحدد التلميح مكان النظر أولًا، ثم اسم الاستراتيجية، ثم يشرح الخطوة، ولا يكشف الرقم إلا إذا طلبت.
- **ملاحظات** داخل الخانات مع تنظيف تلقائي اختياري.
- **تراجع وإعادة** لكل خطوة.
- **التحكم في الأخطاء:** مقارنة بالحل، أو التنبيه عند مخالفة القواعد فقط، أو إيقاف التنبيه. ويمكن أن يكون الحد 1 أو 3 أو 5 أو بلا حد.
- **حفظ تلقائي** لتكمل من حيث توقفت.
- **تحدي اليوم** مع تقويم للألغاز السابقة.
- **إحصائيات** للألغاز المكتملة والدقة والوقت والتلميحات.
- **وضع فاتح ووضع داكن:** الفاتح هو الافتراضي، والداكن أو حسب الجهاز اختياري.
- **سهولة الوصول:** دعم قارئ الشاشة والخط الكبير ولوحة المفاتيح.
- **نسخ احتياطي** بتصدير تقدّمك واستيراده في ملف.

### مستويات الصعوبة

تعتمد الصعوبة على المنطق المطلوب للحل، وليس على عدد الأرقام الظاهرة.

| المستوى | أصعب الاستراتيجيات المطلوبة |
|---|---|
| سريع | المرشح الوحيد الظاهر أو المخفي، وحل قصير |
| سهل | المرشح الوحيد الظاهر أو المخفي |
| متوسط | المرشحات المقيدة والأزواج الظاهرة والمخفية |
| صعب | الثلاثيات والرباعيات و X-Wing |
| خبير | Swordfish و XY-Wing و XYZ-Wing |
| شديد الصعوبة | Jellyfish والتلوين البسيط و W-Wing |
| محترف | سلاسل الاستدلال المتناوبة AIC والسلاسل المجمعة |
| أستاذ الألغاز | سلاسل الإجبار المتقدمة |

### أوضاع اللعب

| الوضع | الشرح |
|---|---|
| كلاسيكي | السودوكو المعتاد مع حد للأخطاء |
| هادئ (Zen) | بلا وقت ظاهر وبلا خسارة |
| تحدي اليوم | لغز واحد مشترك لكل تاريخ |
| الأكاديمية | دروس خطوة بخطوة لاستراتيجيات السودوكو |
| بدون تلميحات | الحل بلا أي مساعدة |
| بدون تظليل (Blind) | إيقاف تمييز الخانات المرتبطة |
| الشبح (Ghost) | المقارنة بأفضل وقت لك |
| البقاء (Survival) | ألغاز متتالية تزداد صعوبة |
| المغامرة | خريطة مراحل متنوعة |
| الزعيم (Boss) | ألغاز خاصة متعددة الخطوات |
| مخصص | اختر القواعد بنفسك |

### أنواع السودوكو

| النوع | القاعدة الإضافية |
|---|---|
| السودوكو العملاق 16×16 | يستخدم 16 رمزًا ومربعات 4×4 |
| السودوكو القطري | كل قطر رئيسي يحتوي على كل رقم مرة واحدة |
| كيلر سودوكو | مجموع كل قفص يساوي رقمًا محددًا بلا تكرار |
| جيجسو سودوكو | مناطق غير منتظمة بدل المربعات |
| ثيرمو سودوكو | تزداد الأرقام على طول الترمومتر بدءًا من قاعدته |
| سودوكو الأسهم | مجموع أرقام السهم يساوي الرقم الموجود في الدائرة |
| ساموراي سودوكو | خمس لوحات 9×9 متداخلة |
| السودوكو المصغر | لوحات 4×4 و6×6 و12×12 |

### ألعاب ذكاء إضافية

| الفئة | الألعاب المخطط لها |
|---|---|
| المنطق | كسر الشفرة، شبكة المنطق، نونوغرام، اللغز الثنائي، فوتوشيكي، استدلال الأشكال، تحدي المنطق المتنوع |
| الأرقام والحساب | أقفاص الحساب، كاكورو، متتاليات الأرقام، الحساب الذهني، الرقم المستهدف |
| الذاكرة | مصفوفة الذاكرة، تذكر الأرقام، تذكر الأنماط، N-Back، ذاكرة التسلسل |
| الانتباه | تداخل اللون والكلمة، البحث البصري، صيد الأرقام، أوجد الاختلافات، الانتباه الانتقائي |
| التخطيط | برج هانوي، السيارات المنزلقة، دفع الصناديق، تخطيط الطريق، تكتيكات الشطرنج |
| الأشكال والمكان | الدوران الذهني، التانغرام، توصيل المسارات |

سيقترح التدريب الاختياري جلسات مدتها 15 أو 30 أو 60 دقيقة، ويضبط المستوى حسب نتائجك. تعكس النتائج أداءك في التمارين فقط، وليست قياسًا لمعدل الذكاء أو أداة طبية.

### مراحل العمل

| المرحلة | المحتوى | الحالة |
|---|---|---|
| M0 | تجهيز المشروع وأول هيكل للتطبيق | **قيد التنفيذ** |
| M1 | السودوكو الكلاسيكي 9×9 من السريع إلى الخبير | مخطط لها |
| M2 | المستويات الأعلى و16×16 وتحدي اليوم والإحصائيات والنسخ الاحتياطي | مخطط لها |
| M3 | الأكاديمية وأنواع السودوكو | مخطط لها |
| M4 | أول ست ألعاب ذكاء | مخطط لها |
| M5 | التدريب المتكيف | مخطط لها |
| M6 | باقي الأوضاع والألعاب | مخطط لها |
| M7 | الاختبار النهائي والنشر | مخطط لها |

### أسئلة شائعة

**هل يمكنني تحميل اللعبة الآن؟** ليس بعد. تابع المستودع ليصلك خبر أول إصدار.

**هل ستعمل بدون إنترنت؟** نعم، يتم توليد الألغاز على الجهاز نفسه.

**هل ستحتوي على إعلانات؟** لا توجد خطة لأي إعلانات أو اشتراكات أو مشتريات داخلية.

**هل توجد نسخة للآيفون أو الويب؟** لا، اللعبة للأندرويد فقط.

**هل تناسب المبتدئين؟** نعم، فهي مصممة بمستويات سهلة وتلميحات تشرح كل خطوة ودروس للسودوكو.

</div>

---

**Keywords:** sudoku, sudoku game, sudoku android, offline sudoku, free sudoku, sudoku no ads, sudoku solver, sudoku generator, sudoku hints, daily sudoku, killer sudoku, jigsaw sudoku, samurai sudoku, 16x16 sudoku, Arabic sudoku, logic puzzles, number puzzle, brain games, brain training, memory games, math games, nonogram, kakuro, Kotlin, Jetpack Compose

**كلمات مفتاحية:** سودوكو، سودوكو عربي، لعبة سودوكو، سودوكو بدون نت، سودوكو بدون إعلانات، سودوكو للأندرويد، تحميل سودوكو، حل سودوكو، سودوكو صعب، سودوكو سهل، كيلر سودوكو، ألعاب ذكاء، ألغاز ذكاء، ألعاب عقلية، تدريب العقل، ألعاب ذاكرة، ألعاب بدون نت، ألغاز أرقام
