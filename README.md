# Call2WA

[![Latest Release](https://img.shields.io/github/v/release/adirbar/call2wa?label=Release&color=25D366)](https://github.com/adirbar/call2wa/releases/latest)
[![Build APK](https://github.com/adirbar/call2wa/actions/workflows/build-apk.yml/badge.svg)](https://github.com/adirbar/call2wa/actions/workflows/build-apk.yml)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](#installation-github-releases)
[![License: MIT](https://img.shields.io/github/license/adirbar/call2wa?color=blue)](LICENSE)

[![Download Latest APK](https://img.shields.io/badge/Download_Latest_APK-128C7E?style=for-the-badge&logo=android&logoColor=white)](https://github.com/adirbar/call2wa/releases/latest)
**Quick-reject incoming phone calls directly to WhatsApp — native, offline, and open-source.**

[English](#english) | [עברית](#עברית)

---

<a id="english"></a>

## English

Android's built-in "Reject with message" menu is locked to SMS only. **Call2WA** is a lightweight native Kotlin app that lets you reject an incoming call and immediately jump into a WhatsApp chat with the caller using your custom message templates — without Root, Accessibility services, ads, or internet access.

### ✨ Features

* **Floating Reject Button (While Ringing):** Displays a small, draggable pill (`Reject via WA`) over the incoming call screen (including the lock screen). One tap automatically rejects the call and opens your message templates.
* **Smart Post-Reject Detection:** If you reject a call using your regular dialer, Call2WA distinguishes active rejections (`REJECTED_TYPE`) from ordinary missed calls (`MISSED_TYPE`) so you aren't spammed with popups.
* **Full Lock Screen Support:** Pops up cleanly over the lock screen and wakes the display. Auto-closes after 15 seconds if ignored. Selecting a message prompts unlock (`KeyguardManager`) and opens WhatsApp immediately.
* **Spam Filter (Saved Contacts Only):** Optional toggle to trigger only for callers saved in your contacts.
* **Direct WhatsApp Launch:** Opens **WhatsApp** or **WhatsApp Business** directly without bouncing through a browser.
* **Configurable Number Normalization:** Automatically converts local numbers starting with `0` to international format using your configurable country code (default `972`).
* **Bilingual UI (English & Hebrew):** Follows system language automatically with full LTR/RTL layout support and an in-app language switcher.
* **Zero Background Battery Drain & Offline-First:** No persistent background service (the floating button runs only while the phone is ringing) and **no `INTERNET` permission**. All templates and preferences stay locally on your device.

### 📥 Installation (GitHub Releases)

> **Requirements:** Android 8.0 (API 26) or higher.

1. Open the [**Latest Release**](https://github.com/adirbar/call2wa/releases/latest) page on your phone.
2. Under **Assets**, tap the `.apk` file to download and install it.
3. Open **Call2WA** and grant the required permissions until all three buttons turn green.

#### ⚠️ Note for Android 13+ ("Restricted Settings")
Because the app is installed directly via APK (sideloaded), Android may initially gray out sensitive permissions with a **"Restricted setting"** notice:
1. Open **Device Settings → Apps → Call2WA**.
2. Tap the **⋮ (three-dot menu)** in the top corner and select **Allow restricted settings**.
3. Authenticate with your fingerprint/PIN, then return to Call2WA and grant the permissions.

### 🔄 Automatic Updates via Obtainium

To receive updates automatically whenever a new version is released:

1. Install [**Obtainium**](https://github.com/ImranR98/Obtainium) on your Android device.
2. Tap **Add App**.
3. Paste the repository URL:
   ```text
   [https://github.com/adirbar/call2wa](https://github.com/adirbar/call2wa)
   ```
4. Tap **Add**. Obtainium will automatically track GitHub Releases and notify you when a new signed APK is available.

### 🔐 Permissions Explained

| Permission | Purpose |
| :--- | :--- |
| `READ_PHONE_STATE` & `READ_CALL_LOG` | Detect incoming/rejected calls and identify the caller's number. |
| `ANSWER_PHONE_CALLS` | Automatically end the incoming call when tapping the floating button. |
| `READ_CONTACTS` | Display caller name and power the optional "Saved contacts only" spam filter. |
| `SYSTEM_ALERT_WINDOW` | Show the floating pill and quick-reply menu over the dialer and lock screen. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevent aggressive OEM battery managers (Samsung, Xiaomi, etc.) from delaying call triggers. |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the floating button alive strictly during the few seconds the phone is ringing. |

* **No `INTERNET` permission:** Call2WA cannot send data anywhere.
* **No silent sending:** The app opens WhatsApp with your selected message pre-filled, leaving the final tap on **Send** to you.

### 🛠️ Building from Source

The repository builds automatically via GitHub Actions (`.github/workflows/build-apk.yml`):
* Pushing to `main` builds a Debug APK (or a signed Release APK if signing secrets are configured).
* Pushing a version tag (e.g., `v1.0.0`) builds a signed Release APK and publishes a GitHub Release automatically.
* Required secrets for signed releases: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

---

<a id="עברית"></a>

<div dir="rtl">

## עברית

תפריט ה"דחייה עם הודעה" המובנה בחייגן אנדרואיד נעול לשליחת SMS בלבד. **Call2WA** היא אפליקציית אנדרואיד נייטיב קלה בקוד פתוח (Kotlin) המאפשרת לדחות שיחה נכנסת ולפתוח מיד צ'אט בווטסאפ עם תבנית הודעה מוכנה — ללא Root, ללא שירותי נגישות, ללא פרסומות וללא חיבור לאינטרנט.

### ✨ תכונות עיקריות

* **כפתור צף בזמן הצלצול:** מציג קפסולה קטנה הניתנת לגרירה (`דחה ב-WA`) מעל מסך השיחה הנכנסת (כולל מעל מסך נעול). לחיצה אחת דוחה את השיחה אוטומטית ופותחת מיד את תפריט התבניות.
* **זיהוי דחייה חכם אחרי דחייה בחייגן:** מבחין בין דחייה יזומה (`REJECTED_TYPE`) לבין שיחה שסתם לא נענתה (`MISSED_TYPE`) כדי למנוע הקפצות מיותרות.
* **תמיכה מלאה במסך נעול:** תפריט ההודעות קופץ מעל המסך הנעול ומדליק את המסך, ונסגר אוטומטית תוך 15 שניות אם מתעלמים. בבחירת הודעה קופצת בקשת שחרור הנעילה (טביעת אצבע / פנים / קוד) ומיד נפתח הצ'אט בווטסאפ.
* **סינון ספאם (אנשי קשר שמורים בלבד):** מתג אופציונלי שמפעיל את הכפתור והתפריט רק עבור מספרים השמורים אצלך באנשי הקשר.
* **פתיחה ישירה של ווטסאפ:** מעביר ישירות ל-**WhatsApp** או ל-**WhatsApp Business** ללא מעבר בדפדפן.
* **נרמול מספרים אוטומטי:** ממיר מספרים מקומיים המתחילים ב-`0` לפורמט בינלאומי לפי קידומת מדינה הניתנת לשינוי בהגדרות (ברירת מחדל `972`).
* **ממשק דו-לשוני (עברית ואנגלית):** מותאם אוטומטית לשפת המכשיר עם בורר שפה פנימי בהגדרות.
* **פרטיות מלאה וללא זלילת סוללה:** אין שירות רקע קבוע (השירות רץ אך ורק בשניות הצלצול) ו**אין הרשאת אינטרנט (`INTERNET`)**. כל התבניות וההגדרות נשמרות מקומית במכשיר בלבד.

### 📥 התקנה (דרך GitHub Releases)

> **דרישות מערכת:** Android 8.0 (API 26) ומעלה.

1. היכנס מהטלפון לעמוד [**הגרסה האחרונה (Latest Release)**](https://github.com/adirbar/call2wa/releases/latest).
2. תחת **Assets**, לחץ על קובץ ה-`.apk` כדי להוריד ולהתקין אותו.
3. פתח את **Call2WA** ואשר את שלושת כפתורי ההרשאות עד שכולם יהפכו לירוקים.

#### ⚠️ הערה למשתמשי Android 13 ומעלה ("הגדרות מוגבלות")
מכיוון שהאפליקציה מותקנת ישירות מקובץ APK ולא מחנות Play, אנדרואיד עשוי לחסום תחילה חלק מההרשאות עם ההודעה **"הגדרה מוגבלת"** (*Restricted setting*):
1. פתח את **הגדרות המכשיר ← יישומים (Apps) ← Call2WA**.
2. לחץ על תפריט **3 הנקודות (⋮)** בפינה העליונה ובחר **אפשר הגדרות מוגבלות** (*Allow restricted settings*).
3. אמת עם טביעת אצבע או קוד, חזור ל-Call2WA ואשר את ההרשאות שנותרו.

### 🔄 עדכונים אוטומטיים דרך Obtainium

כדי שהאפליקציה תתעדכן אצלך אוטומטית בכל פעם שיוצאת גרסה חדשה:

1. התקן במכשיר את אפליקציית הקוד-פתוח [**Obtainium**](https://github.com/ImranR98/Obtainium).
2. לחץ על **הוסף אפליקציה (Add App)**.
3. הדבק את כתובת הרפוזיטורי:
   ```text
   [https://github.com/adirbar/call2wa](https://github.com/adirbar/call2wa)
   ```
4. לחץ על **הוסף (Add)**. מרגע זה Obtainium תעקוב אחר ה-Releases ותציע לך לעדכן ישירות מעל הגרסה הקיימת בלי לאבד הרשאות או תבניות.

### 🔐 פירוט ההרשאות

| הרשאה | מטרה |
| :--- | :--- |
| `READ_PHONE_STATE` ו-`READ_CALL_LOG` | זיהוי שיחה נכנסת / דחויה וקבלת מספר המתקשר. |
| `ANSWER_PHONE_CALLS` | ניתוק אוטומטי של השיחה בעת לחיצה על הכפתור הצף. |
| `READ_CONTACTS` | הצגת שם המתקשר והפעלת מתג סינון הספאם (אנשי קשר שמורים בלבד). |
| `SYSTEM_ALERT_WINDOW` | הצגת הכפתור הצף ותפריט התבניות מעל החייגן והמסך הנעול. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | מניעת חסימה או עיכוב של האירוע על ידי מנגנוני חיסכון סוללה (סמסונג, שיאומי וכו'). |
| `FOREGROUND_SERVICE_SPECIAL_USE` | הצגת הכפתור הצף אך ורק בשניות שבהן הטלפון מצלצל. |

* **ללא הרשאת אינטרנט:** האפליקציה אינה אוספת נתונים ואינה מתקשרת עם שום שרת.
* **ללא שליחה עיוורת:** האפליקציה פותחת את הצ'אט בווטסאפ עם ההודעה המוכנה ומשאירה לך את הלחיצה הסופית על **שלח**.

</div>
