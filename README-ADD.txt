Положи содержимое этого архива в папку OfflinePlayer (с сохранением папок).

Файлы в корне: settings.gradle.kts, build.gradle.kts, gradle.properties
Папка gradle/wrapper/ нужна для gradle wrapper.
Папка .github/ нужна только для сборки через GitHub Actions.

Вариант A (сборка в Termux):
  cd ~/projects/OfflinePlayer
  gradle wrapper --gradle-version 8.7
  ./gradlew assembleDebug

Вариант B (сборка на GitHub, рекомендую):
  1. Удали local.properties (он содержит пути к SDK твоего телефона и ломает сборку на сервере).
  2. Залей папку на GitHub.
  3. Вкладка Actions -> Build APK -> Run workflow.
  4. Через пару минут скачай OfflinePlayer-debug-apk из раздела Artifacts.
