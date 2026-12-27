# ReMind | ريمايند

A free Sudoku and brain games app for Android, in Arabic and English. No ads, no account and no internet permission.

**[Download the APK](../../releases/latest)** | [English](#english) | [العربية](#العربية)

<p>
  <img src="docs/screenshots/home.png" width="24%" alt="Home screen in Arabic with the Sudoku level picker">
  <img src="docs/screenshots/sudoku.png" width="24%" alt="Classic Sudoku board in Arabic">
  <img src="docs/screenshots/games.png" width="24%" alt="Library of 30 mind games">
  <img src="docs/screenshots/training.png" width="24%" alt="Training plan">
</p>

---

## English

> **Early release (0.1.2).** It has been tested on an Android emulator, not yet on a range of real phones or with TalkBack. If something breaks, please [open an issue](../../issues).

### What you get

- **Classic 9×9 Sudoku** in five levels: Fast, Easy, Medium, Hard and Expert. Fast and Easy puzzles are generated on your phone. The harder levels rearrange a built-in set of tested puzzles, so they open at once. Every puzzle has exactly one solution.
- **Hints that explain.** A hint shows where to look, marks the cells that rule a digit out, then explains the step. Each digit key shows how many are left.
- **Notes, undo, redo and automatic saving**, so you can stop and continue later.
- **Completion animations** for digits, rows and boxes, with a different victory animation for each difficulty. Turn on **Sudoku sound effects** in Settings for short completion and victory cues.
- **30 mind games** covering logic, numbers, memory, attention and spatial puzzles.
- **A training plan** built from your own results on the device.
- **Arabic and English**, light and dark themes, and a choice of digit style for Sudoku.

ReMind records how you do in its own games. It does not measure IQ and is not a medical tool.

### Install

1. Download the `.apk` file from the [latest release](../../releases/latest).
2. Open it on your phone. Android will ask you to allow installs from your browser or file manager.
3. Tap **Install**. You need Android 8.0 or later.

The app opens in Arabic. To use English, open the last tab, **الإعدادات** (Settings), and choose **English**.

### Known limits

- Chess Tactics, Sliding Cars, Sokoban, Route Planning, Tangram, Connect Paths and Futoshiki have one built-in puzzle each. Binary Puzzle, Kakuro and Target Number have only a few.
- The digit style setting does not apply to the mind games yet.
- There is no backup. Uninstalling the app deletes your progress.

### Build it yourself

You need JDK 17 and the Android SDK.

```
git clone https://github.com/reyad-dev/ReMind-Sudoku.git
cd ReMind-Sudoku
./gradlew test lintDebug assembleDebug
```

The app is written in Kotlin with Jetpack Compose. The puzzle engines are plain Kotlin modules with no Android code, so they can be tested on their own.

| Module | What it holds |
|---|---|
| `app` | Screens and navigation |
| `engine/sudoku` | Sudoku solver, generator, difficulty rating and hints |
| `engine/mindgames` | The other games and the training planner |
| `core/*` | Data storage, design system and shared types |

The engine also contains work that is not in the app yet, such as 16×16 boards and Sudoku variants. See the [architecture](docs/03_ARCHITECTURE.md), the [Sudoku engine](docs/04_SUDOKU_ENGINE.md) and the [progress log](PROGRESS.md).

### Contributing

Bug reports, new puzzles for the games with only one, and tests on real phones are the most useful help right now. Run the three Gradle tasks above before opening a pull request.

---

<div dir="rtl">

## العربية

لعبة سودوكو وألعاب ذكاء مجانية للأندرويد، بالعربية والإنجليزية، بلا إعلانات ولا حساب ولا إذن إنترنت.

> **إصدار مبكر (0.1.2).** جُرّب التطبيق على محاكي أندرويد، ولم يُجرّب بعد على هواتف حقيقية متنوعة أو مع قارئ الشاشة. إذا واجهت مشكلة [فأخبرنا بها هنا](../../issues).

### ما الذي ستجده

- **سودوكو كلاسيكي 9×9** بخمسة مستويات: سريع وسهل ومتوسط وصعب وخبير. تُولَّد ألغاز السريع والسهل على هاتفك، وتعيد المستويات الأصعب ترتيب مجموعة ألغاز مجرّبة داخل التطبيق فتفتح فورًا. ولكل لغز حل واحد.
- **تلميحات تشرح:** يحدد التلميح مكان النظر، ثم يضع علامات على الخلايا المستبعدة، ثم يشرح الخطوة. ويظهر تحت كل رقم عدد المتبقي منه.
- **ملاحظات وتراجع وإعادة وحفظ تلقائي** لتكمل من حيث توقفت.
- **حركات عند اكتمال الرقم والصف والمربع** واحتفال مختلف لكل مستوى. تقدر تفعّل **مؤثرات صوتية للسودوكو** من الإعدادات.
- **30 لعبة ذكاء** في المنطق والأرقام والذاكرة والانتباه والأشكال.
- **خطة تدريب** مبنية على نتائجك المحفوظة على جهازك.
- **العربية والإنجليزية**، ومظهر فاتح وداكن، واختيار شكل الأرقام في السودوكو.

يسجل التطبيق أداءك في ألعابه فقط، ولا يقيس معدل الذكاء وليس أداة طبية.

### التثبيت

1. نزّل ملف `.apk` من [آخر إصدار](../../releases/latest).
2. افتحه على هاتفك، وسيطلب أندرويد السماح بالتثبيت من المتصفح أو مدير الملفات.
3. اضغط **تثبيت**. تحتاج إلى أندرويد 8.0 أو أحدث.

### حدود معروفة

- في تكتيكات الشطرنج وانزلاق السيارات وسوكوبان وتخطيط المسار والتانجرام وتوصيل المسارات وفوتوشيكي لغز واحد لكل لعبة، وفي اللغز الثنائي وكاكورو والرقم المستهدف عدد قليل.
- لا يصل اختيار شكل الأرقام إلى ألعاب الذكاء بعد.
- لا يوجد نسخ احتياطي، وحذف التطبيق يحذف تقدمك.

### المساهمة

أكثر ما يفيد الآن: الإبلاغ عن الأخطاء، وإضافة ألغاز للألعاب ذات اللغز الواحد، والتجربة على هواتف حقيقية.

</div>

---

## License

ReMind is released under the [MIT License](LICENSE). The Tajawal font is licensed separately under the [SIL Open Font License](core/designsystem/src/main/assets/licenses/Tajawal-OFL.txt).
