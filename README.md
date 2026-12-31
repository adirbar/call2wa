# Call2WA

[![Latest Release](https://img.shields.io/github/v/release/adirbar/call2wa?label=Release&color=25D366)](https://github.com/adirbar/call2wa/releases/latest)
[![Build APK](https://img.shields.io/github/actions/workflow/status/adirbar/call2wa/build-apk.yml?label=Build)](https://github.com/adirbar/call2wa/actions/workflows/build-apk.yml)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](#installation)
[![License: MIT](https://img.shields.io/github/license/adirbar/call2wa?color=blue)](LICENSE)
[![GitHub Stars](https://img.shields.io/github/stars/adirbar/call2wa?style=social)](https://github.com/adirbar/call2wa)

[![Download Latest APK](https://img.shields.io/badge/Download_Latest_APK-128C7E?style=for-the-badge&logo=android&logoColor=white)](https://github.com/adirbar/call2wa/releases/latest)

[![Download Latest APK](https://img.shields.io/badge/Download_Latest_APK-128C7E?style=for-the-badge&logo=android&logoColor=white)](https://github.com/adirbar/call2wa/releases/latest)

![Call2WA Preview](banner.jpeg)

**Reject incoming phone calls directly to WhatsApp and reply to missed calls in one tap — native Kotlin, 100% offline, and open-source.**

[English](#english) | [עברית](#עברית)

---

<a id="english"></a>

## English

Android's built-in "Reject with message" menu is locked to SMS only. **Call2WA** is a lightweight native Kotlin app that lets you reject an incoming call — or follow up on missed/rejected calls — directly on WhatsApp using your custom templates, without Root, Accessibility services, ads, or internet access.

### ✨ Features

* **Customizable Floating Reject Button (While Ringing):**
  * Appears strictly during the seconds your phone is ringing (including over the lock screen). One tap automatically rejects the call and opens your WhatsApp templates.
  * **Two styles:** Compact Circle (default, minimal screen coverage) or Labeled Pill.
  * **Three sizes:** Small (`48dp`), Regular (`58dp`), and Large (`72dp`) — with live preview in Test mode.
  * **Free 2D Drag & Edge-Snap:** Drag to any height on the left or right edge; automatically snaps cleanly to the nearest side and adapts proportionally to any screen size.
* **Thumb-Zone Quick-Reply Bottom Sheet:** Opens at the bottom of the screen for comfortable one-handed use, works over the lock screen (prompts unlock via `KeyguardManager` on selection), auto-closes after 15 seconds if ignored, and lets you open an empty chat too.
* **Missed & Rejected Calls Home Tab:** Once permissions are granted, opening Call2WA lands straight on your last 25 missed/rejected calls with a bottom navigation bar (`Calls` | `Settings`), a Saved Contacts filter, and one-tap **Templates** or **Direct Chat** buttons.
* **Smart Post-Reject Detection (Optional, OFF by default):** Can also trigger when you reject a call from your regular dialer (`REJECTED_TYPE`) while ignoring ordinary missed calls (`MISSED_TYPE`).
* **Master Switch & Spam Filter:** One-tap master pause/resume toggle (with a status banner in the Calls tab when paused) and an optional **Saved Contacts Only** spam filter.
* **Direct WhatsApp Launch & Number Normalization:** Opens **WhatsApp** or **WhatsApp Business** directly (Auto / Regular / Business) and converts local numbers starting with `0` using your configurable country code (default `972`).
* **Polished Material 3 UI:** Full Light & Dark mode, custom vector Adaptive Icon (with Android 13+ Themed Icon support), collapsible permissions banner, bilingual English & Hebrew UI with full LTR/RTL support, and a built-in Info, Privacy & Guide screen (`ⓘ`).
* **Offline-First & Zero Background Drain:** No persistent background service and **zero `INTERNET` permission**.

<a id="installation"></a>

### 📥 Installation & Handling Security Blocks

> **Requirements:** Android 8.0 (API 26) or higher.

Because Call2WA is distributed directly as a signed APK outside Google Play (Google Play restricts `READ_CALL_LOG` to full default dialers) and uses call-management permissions, Android and device security suites may flag it as an expected **heuristic false positive**. The source code is 100% open, compiled transparently via GitHub Actions, and declares **no internet permission**.

1. **Download the APK:** Open the [**Latest Release**](https://github.com/adirbar/call2wa/releases/latest) page on your phone and download `Call2WA-vX.Y.Z.apk` under **Assets**.
2. **If Samsung Auto Blocker blocks installation:**
   * Go to **Settings → Security and privacy → Auto Blocker** and turn it **OFF** temporarily.
3. **If Chrome / Browser blocks installing apps:**
   * Tap **Settings** when prompted and allow **Install unknown apps** for Chrome (or your file manager).
4. **If Google Play Protect warns or blocks installation:**
   * Tap **More details → Install anyway**.
   * *If "Install anyway" is not shown:* open **Google Play Store → Profile icon → Play Protect → Settings (⚙️)**, temporarily turn **OFF** *"Scan apps with Play Protect"*, install the APK, and **turn it right back ON**.
5. **Android 13+ "Restricted Settings" (when granting permissions inside Call2WA):**
   * Go to **Device Settings → Apps → Call2WA → ⋮ (top corner) → Allow restricted settings**, authenticate, then return to Call2WA and grant permissions.
6. **Re-harden your device immediately after installing (Recommended):**
   * Turn **Samsung Auto Blocker** back **ON**.
   * Turn **Google Play Protect** back **ON** (if disabled).
   * Turn **OFF** *"Install unknown apps"* for Chrome (**Settings → Apps → Chrome → Install unknown apps**).

*Power-user alternative:* Installing via USB using `adb install Call2WA-vX.Y.Z.apk` bypasses browser install permissions and Android 13+ Restricted Settings cleanly.

### 🔄 Automatic Updates via Obtainium

1. Install [**Obtainium**](https://github.com/ImranR98/Obtainium) on your Android device.
2. Tap **Add App**, paste `https://github.com/adirbar/call2wa`, and tap **Add**.
3. Future signed releases will update cleanly in-place without uninstalling or losing your templates and permissions.

### 🔐 Permissions Explained

| Permission | Purpose |
| :--- | :--- |
| `READ_PHONE_STATE` & `READ_CALL_LOG` | Detect incoming/rejected calls, read the caller's number, and populate the Missed & Rejected Calls tab. |
| `ANSWER_PHONE_CALLS` | Automatically end the incoming call when tapping the floating reject button. |
| `READ_CONTACTS` | Display caller names and power the optional "Saved contacts only" spam filter. |
| `SYSTEM_ALERT_WINDOW` | Show the floating button and quick-reply bottom sheet over the dialer and lock screen. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevent OEM battery managers (Samsung, Xiaomi, etc.) from delaying call triggers. |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the floating button visible strictly during the few seconds a call is ringing. |

### 🛡️ Privacy Policy

* **Zero Data Collection:** Call2WA does not collect, store externally, transmit, or share any personal data, call logs, contacts, analytics, or crash reports.
* **No Internet Permission:** The app does not declare `android.permission.INTERNET` — it is technically incapable of communicating with any external server.
* **Local-Only Processing:** Caller numbers and contact lookups are processed strictly in-memory on your device to identify the caller and launch the WhatsApp chat intent.
* **Local Storage:** Your message templates and preferences stay exclusively in your device's private local storage (`SharedPreferences`) and are permanently deleted if you uninstall the app.
* **No Silent Sending:** Call2WA pre-fills the message in WhatsApp and always leaves the final tap on **Send** to you.

### ⭐ Support the Project

Call2WA is completely free, open-source, and ad-free. If you find it useful:
* **Leave a ⭐ Star** on this GitHub repository — it helps others discover the project.
* **Share it** with a friend or colleague who's tired of SMS-only call rejections.
* **Report bugs or suggest ideas** by opening an [Issue](https://github.com/adirbar/call2wa/issues).
* Read more tech guides and tools at [adirbartov.com](https://adirbartov.com) or connect on [LinkedIn](https://www.linkedin.com/in/adir-bartov).

### ⚖️ Legal & Trademark Disclaimers

* **Trademark Notice:** WhatsApp® is a registered trademark of **WhatsApp LLC** (a subsidiary of Meta Platforms, Inc.). Android™ and Google Play are trademarks of **Google LLC**. Call2WA is an independent open-source project and is **not** affiliated with, endorsed by, sponsored by, or officially connected to WhatsApp LLC, Meta Platforms, Inc., or Google LLC.
* **No Warranty ("AS IS"):** Licensed under the [MIT License](LICENSE) and provided "as is", without warranty of any kind. The author is not liable for missed calls, failed rejections, carrier/OEM incompatibilities, or unintended messages.
* **Safe Usage:** Users are solely responsible for complying with local laws and road-safety regulations (never interact with your phone while driving).
* **Copyright:** © 2026 Adir Bartov (`adirbar`).

---

<a id="עברית"></a>

<div dir="rtl">

## עברית

תפריט ה"דחייה עם הודעה" המובנה בחייגן אנדרואיד נעול לשליחת SMS בלבד. **Call2WA** היא אפליקציית אנדרואיד נייטיב קלה בקוד פתוח (Kotlin) המאפשרת לדחות שיחה נכנסת — או לחזור לשיחות שלא נענו ונדחו — ישירות בווטסאפ עם תבניות הודעה מוכנות, ללא Root, ללא שירותי נגישות, ללא פרסומות וללא גישה לאינטרנט.

### ✨ תכונות עיקריות

* **כפתור צף חכם ומותאם אישית בזמן הצלצול:**
  * מופיע אך ורק בשניות שהטלפון מצלצל (כולל מעל מסך נעול). לחיצה אחת דוחה את השיחה אוטומטית ופותחת מיד את תפריט התבניות.
  * **שני סגנונות:** כפתור עגול קומפקטי (ברירת מחדל, מסתיר מינימום מהמסך) או קפסולה עם טקסט.
  * **שלושה גדלים:** קטן (`48dp`), רגיל (`58dp`) וגדול (`72dp`) — עם תצוגה חיה במצב הבדיקה (שנעלמת אוטומטית במיזעור האפליקציה).
  * **גרירה חופשית והצמדה לקצה:** גרור לכל גובה בצד ימין או שמאל של המסך; הכפתור נצמד אוטומטית לקצה הקרוב ומתאים את המיקום היחסי לכל גודל מסך.
* **תפריט תבניות תחתון (Bottom Sheet) באזור האגודל:** נפתח בתחתית המסך לנוחות ביד אחת, פועל מעל מסך נעול (מבקש שחרור נעילה דרך `KeyguardManager` בבחירת תבנית), נסגר אוטומטית אחרי 15 שניות אם מתעלמים, וכולל גם כפתור לצ'אט ריק.
* **מסך בית של שיחות שלא נענו ונדחו:** מרגע שההרשאות מאושרות, כל פתיחה של האפליקציה נוחתת ישירות בטאב 25 השיחות האחרונות שלא נענו או נדחו, עם סרגל ניווט תחתון (`שיחות` | `הגדרות`), סינון לאנשי קשר בלבד, וכפתורי **תבניות** או **צ'אט ישיר** בלחיצה אחת.
* **זיהוי דחייה חכם אחרי דחייה בחייגן (אופציונלי, כבוי כברירת מחדל):** מבחין בין דחייה יזומה (`REJECTED_TYPE`) לבין שיחה שסתם לא נענתה (`MISSED_TYPE`) למניעת הקפצות מיותרות.
* **מתג ראשי וסינון ספאם:** מתג הפעלה/השהיה ראשי (עם פס חיווי בטאב השיחות כשהאפליקציה מושהית) ומתג אופציונלי להפעלה רק עבור **אנשי קשר שמורים בלבד**.
* **פתיחה ישירה של ווטסאפ ונרמול מספרים:** פותח ישירות את **WhatsApp** או **WhatsApp Business** (אוטומטי / רגיל / עסקי) וממיר מספרים מקומיים המתחילים ב-`0` לפי קידומת מדינה לבחירה (ברירת מחדל `972`).
* **ממשק Material 3 מלוטש:** תמיכה מלאה במצב בהיר וכהה, אייקון וקטורי מותאם (Adaptive Icon כולל Themed Icons באנדרואיד 13+), כרטיס הרשאות מתקפל, ממשק דו-לשוני (עברית ואנגלית) בהתאמת RTL מלאה ומסך מידע, פרטיות ועדכונים (`ⓘ`).
* **פרטיות מלאה וללא זלילת סוללה:** אין שירות רקע קבוע ו**אין כלל הרשאת אינטרנט (`INTERNET`)**.

### 📥 התקנה והתמודדות עם חסימות אבטחה

> **דרישות מערכת:** Android 8.0 (API 26) ומעלה.

מכיוון שהאפליקציה מופצת ישירות כקובץ APK חתום מחוץ לחנות Play (מדיניות גוגל מגבילה את הרשאת `READ_CALL_LOG` לחייגנים מלאים בלבד) ומשתמשת בהרשאות שיחה ושכבת-על, מנגנוני האבטחה של אנדרואיד והיצרן עשויים להציג **זיהוי שווא היוריסטי**. כל קוד המקור פתוח לעיון, ה-APK נבנה אוטומטית ב-GitHub Actions, ולאפליקציה **אין הרשאת אינטרנט**.

1. **הורדת ה-APK:** היכנס מהטלפון לעמוד [**הגרסה האחרונה (Latest Release)**](https://github.com/adirbar/call2wa/releases/latest) והורד את קובץ `Call2WA-vX.Y.Z.apk` תחת **Assets**.
2. **אם "חסימה אוטומטית" (Samsung Auto Blocker) חוסמת את ההתקנה:**
   * היכנס ל**הגדרות ← אבטחה ופרטיות ← חסימה אוטומטית** וכבה אותה זמנית למשך ההתקנה.
3. **אם Chrome / הדפדפן חוסם התקנת קבצים שהורדו:**
   * לחץ בחלונית על **הגדרות** ואשר זמנית **התקנת יישומים לא מוכרים** עבור Chrome (או מנהל הקבצים).
4. **אם Google Play Protect מתריע או חוסם את ההתקנה:**
   * לחץ על **פרטים נוספים ← התקן בכל זאת**.
   * *אם לא מופיע כפתור "התקן בכל זאת":* פתח את **חנות Play ← תמונת הפרופיל ← Play Protect ← גלגל השיניים (⚙️)**, כבה זמנית את **סריקת אפליקציות עם Play Protect**, התקן את ה-APK, ו**הדלק מיד בחזרה**.
5. **אנדרואיד 13+ — "הגדרות מוגבלות" (בעת אישור ההרשאות בתוך Call2WA):**
   * פתח **הגדרות המכשיר ← יישומים ← Call2WA ← תפריט 3 הנקודות (⋮) למעלה ← אפשר הגדרות מוגבלות**, אמת טביעת אצבע/קוד, וחזור לאפליקציה לאשר.
6. **החזרת ההגנות מיד בסיום ההתקנה (מומלץ מאוד):**
   * הדלק מחדש את **החסימה האוטומטית (Auto Blocker)**.
   * ודא ש-**Google Play Protect** דלוק מחדש.
   * בטל חזרה את הרשאת ההתקנה ל-Chrome (**הגדרות ← יישומים ← Chrome ← התקנת יישומים לא מוכרים ← כבוי**).

*חלופה נקייה למתקדמים:* התקנה מהמחשב בכבל USB עם `adb install Call2WA-vX.Y.Z.apk` עוקפת את חסימות הדפדפן ואת "הגדרות מוגבלות" בלי לשנות הגדרות בדפדפן.

### 🔄 עדכונים אוטומטיים דרך Obtainium

1. התקן במכשיר את אפליקציית הקוד-פתוח [**Obtainium**](https://github.com/ImranR98/Obtainium).
2. לחץ על **הוסף אפליקציה (Add App)**, הדבק את הכתובת `https://github.com/adirbar/call2wa` ולחץ **הוסף**.
3. כל גרסה חתומה עתידית תתעדכן ישירות מעל הגרסה הקיימת בלי להסיר את האפליקציה ובלי לאבד הרשאות או תבניות.

### 🔐 פירוט ההרשאות

| הרשאה | מטרה |
| :--- | :--- |
| `READ_PHONE_STATE` ו-`READ_CALL_LOG` | זיהוי שיחה נכנסת/דחויה, קבלת מספר המתקשר והצגת טאב השיחות שלא נענו ונדחו. |
| `ANSWER_PHONE_CALLS` | ניתוק אוטומטי של השיחה בעת לחיצה על הכפתור הצף. |
| `READ_CONTACTS` | הצגת שם המתקשר והפעלת מתג סינון הספאם (אנשי קשר שמורים בלבד). |
| `SYSTEM_ALERT_WINDOW` | הצגת הכפתור הצף ותפריט התבניות מעל החייגן והמסך הנעול. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | מניעת עיכוב או חסימה של זיהוי השיחות על ידי מנגנוני חיסכון סוללה (סמסונג, שיאומי וכו'). |
| `FOREGROUND_SERVICE_SPECIAL_USE` | הצגת הכפתור הצף אך ורק בשניות שבהן הטלפון מצלצל. |

### 🛡️ הצהרת פרטיות

* **אפס איסוף מידע:** האפליקציה אינה אוספת, אינה שומרת בענן, אינה משדרת ואינה משתפת שום מידע אישי, יומני שיחות, אנשי קשר, נתוני שימוש או דוחות קריסה.
* **ללא הרשאת אינטרנט:** האפליקציה אינה מצהירה על הרשאת `android.permission.INTERNET` — ולכן מנועה טכנית מליצור קשר עם שום שרת חיצוני.
* **עיבוד מקומי בלבד:** קריאת מספר המתקשר ובדיקת אנשי הקשר מתבצעות בזיכרון המכשיר בלבד לצורך זיהוי המתקשר ופתיחת הצ'אט בווטסאפ.
* **אחסון מקומי:** התבניות וההגדרות נשמרות אך ורק באחסון הפרטי המקומי של המכשיר (`SharedPreferences`) ונמחקות לצמיתות עם הסרת האפליקציה.
* **ללא שליחה עיוורת:** האפליקציה אינה שולחת הודעות מאחורי הגב; היא ממלאת את הטקסט בווטסאפ ומשאירה לך את הלחיצה הסופית על **שלח**.

### ⭐ אהבתם את Call2WA? כך תוכלו לפרגן

האפליקציה חינמית לחלוטין, בקוד פתוח וללא פרסומות. אם היא חוסכת לכם זמן:
* **סמנו ⭐ Star** בראש העמוד הזה ב-GitHub — זה עוזר לעוד אנשים למצוא את הפרויקט.
* **שתפו** עם חברים או קולגות שנמאס להם מדחיית שיחות ב-SMS.
* **יש רעיון לשיפור או נתקלתם בבאג?** פתחו [Issue](https://github.com/adirbar/call2wa/issues) במאגר.
* מדריכים וכלים נוספים מחכים בבלוג [adirbartov.com](https://adirbartov.com) או ב-[LinkedIn](https://www.linkedin.com/in/adir-bartov).

### ⚖️ הצהרות משפטיות וסימנים מסחריים

* **סימן מסחרי:** **WhatsApp®** הוא סימן מסחרי רשום של **WhatsApp LLC** (חברת בת של Meta Platforms, Inc.). **Android™** ו-**Google Play** הם סימנים מסחריים של **Google LLC**. אפליקציית **Call2WA** היא פרויקט קוד פתוח עצמאי ו**אינה** קשורה, מאושרת, ממומנת או נתמכת על ידי WhatsApp LLC, Meta Platforms, Inc. או Google LLC.
* **היעדר אחריות ("AS IS"):** התוכנה מופצת תחת [רישיון MIT](LICENSE) "כמות שהיא" (AS IS) ללא אחריות מכל סוג. המפתח אינו אחראי לשיחות שפוספסו, כשלי ניתוק, מגבלות יצרן/רשת או הודעות שנשלחו בטעות.
* **שימוש אחראי:** האחריות לציות לחוקי התעבורה והבטיחות בדרכים (ובפרט אי-שימוש בטלפון בזמן נהיגה) חלה על המשתמש בלבד.
* **זכויות יוצרים:** © 2026 אדיר ברטוב (`adirbar`).

</div>
