# Dvizhyha

Мод для Mindustry на Java. Работает на ПК и Android.

## Сборка для теста на ПК

1. Установи JDK **17**.
2. Запусти `gradlew jar`.
3. Готовый мод будет в `build/libs`. Это версия только для теста на ПК — на Android она не заработает.

## Сборка через GitHub Actions

1. Запушь изменения в этот репозиторий.
2. Открой вкладку "Actions", выбери последний коммит.
3. Скачай артефакт из раздела "Artifacts" — это jar, который работает и на ПК, и на Android.

## Сборка локально под Android

1. Скачай Android SDK, распакуй и укажи путь в переменной `ANDROID_HOME`.
2. Установи API level 30 и build-tools (например, 30.0.1).
3. Добавь папку build-tools в `PATH`, например `$ANDROID_HOME/build-tools/30.0.1`.
4. Запусти `gradlew deploy` — jar появится в `build/libs` и будет работать и на Android, и на ПК.

## Зависимости

Все зависимости от Mindustry, Arc и его модулей должны объявляться как `compileOnly`, а не `implementation`.

- `implementation` кладёт всю зависимость в jar — для Mindustry API это не нужно и вредно.
- `compileOnly` нужен только на этапе компиляции и в jar не попадает.

Используй `implementation`, только если хочешь упаковать в мод стороннюю библиотеку, которой нет в Mindustry.
