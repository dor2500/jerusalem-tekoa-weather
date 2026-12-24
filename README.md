# מה ללבוש? — ירושלים ותקוע (Jerusalem & Tekoa Weather)

![Banner](docs/images/app-banner.jpg)

אפליקציית אנדרואיד (Jetpack Compose + AGSL Shaders) הממליצה מה ללבוש בכל רגע בירושלים ובתקוע, עם נתונים חיים מתחנת **02ws (ירושמיים)** ומ-**Open-Meteo**.

---

## תכונות עיקריות

- **נתונים חיים משני מקורות אמינים:**
  - **ירושלים:** שליפת נתונים חיים מ-`02ws.co.il` (`02wsjson.txt` + ניקוי ופענוח HTML עם `Jsoup`).
  - **תקוע (גוש עציון):** נתוני אמת מ-Open-Meteo (`31.6514, 35.2286`, גובה ~672 מ׳).
- **מנוע המלצות לבוש חכם בעברית (`ClothingRuleEngine`):** מתחשב בטמפרטורה בפועל, עומס קור/רוח (`feelsLike`), משבי רוח, סיכוי למשקעים וצניחת טמפרטורה בערב.
- **רקע אטמוספרי ב-AGSL (`RuntimeShader`):** שיידר מותאם אישית לאנדרואיד 13+ המגיב למצב מזג האוויר, שעת היום, גשם והטיית המכשיר (Gyroscope Parallax), עם Fallback חלק לגרסאות ישנות יותר.
- **אנימציות ופיזיקה:**
  - אייקוני לבוש מונפשים (`Canvas`)
  - `SharedTransitionLayout` למעבר חלק בין כרטיס ההמלצה לפירוט השכבות המלא
  - `PullToRefreshBox` עם משוב רטט (Haptics)
- **מצב לא מקוון ו-Widget:** שמירת מטמון מקומית אוטומטית (`SharedPreferences`) ו-Home Screen Widget (`WeatherSummaryWidgetProvider`).

<p align="center">
  <img src="docs/images/app-preview-main.jpg" alt="App Preview" width="320" />
</p>

---

## התקנה על מכשיר Pixel

הורידו את קובץ ה-APK המוכן מעמוד ה-[Releases](../../releases) והתקינו באחת משתי הדרכים:

### 1. העברה ישירה למכשיר (Direct Transfer)
1. הורידו את `jerusalem-tekoa-weather-v1.0.0.apk` ישירות בדפדפן של ה-Pixel (או העבירו מהמחשב ב-USB).
2. פתחו את הקובץ מאפליקציית **Files** ואשרו **Install from unknown sources** לדפדפן/Files.
3. לחצו **Install**.

### 2. התקנה דרך ADB
```bash
adb install -r jerusalem-tekoa-weather-v1.0.0.apk
```

---

## בנייה והרצת בדיקות מקומית

```bash
# הרצת בדיקות יחידה (Scraper, Open-Meteo, Rule Engine)
./gradlew testDebugUnitTest

# בניית APK להתקנה
./gradlew assembleDebug
```

## תנאי שימוש ופרטיות | Terms and Privacy

[תנאי שימוש | Terms of Use](TERMS.md) · [מדיניות פרטיות | Privacy Policy](PRIVACY.md)
