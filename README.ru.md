<p align="center"><img src="docs/images/social-preview.png" width="100%" alt="WorldGuard: Region Borders · Fabric · NeoForge · Forge"></p>

<p align="center"><a href="README.md">English</a> · <b>Русский</b></p>

<p align="center">
<a href="https://github.com/Shamanalle/worldguard-region-borders/releases/latest"><img alt="GitHub release" src="https://img.shields.io/github/v/release/Shamanalle/worldguard-region-borders?logo=github&color=35b39a"></a>
<a href="https://github.com/Shamanalle/worldguard-region-borders/actions/workflows/build.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/Shamanalle/worldguard-region-borders/build.yml?branch=main"></a>
<img alt="Minecraft 1.16.5–26.4.1" src="https://img.shields.io/badge/Minecraft-1.16.5%20%E2%80%93%2026.4.1-638dec">
<img alt="Fabric · NeoForge · Forge" src="https://img.shields.io/badge/Загрузчики-Fabric%20%C2%B7%20NeoForge%20%C2%B7%20Forge-8573d8">
<a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-dca84d" alt="MIT"></a>
</p>

# WorldGuard: Region Borders

Контур показывает, где заканчивается ваш участок. Ближайшая граница выделяется ярче, соседние приваты видны по тонким рамкам.

**[Скачать последний релиз (Fabric, Quilt, NeoForge, Forge)](https://github.com/Shamanalle/worldguard-region-borders/releases/latest)** · [Fabric API](https://modrinth.com/mod/fabric-api/versions) · [Mod Menu](https://modrinth.com/mod/modmenu/versions) · [Изменения](CHANGELOG.md)

| Три привата в пределах прорисовки | Назначение клавиш и вид рамок |
| --- | --- |
| ![Nearby](docs/images/nearby.png) | ![Settings](docs/images/settings-ru.png) |

**В 1.3.2** границы автоматически обновляются при создании и перепривате (`/rg claim`, `/rg define`, `/rg redefine`), мгновенно исчезают при удалении (`/rg remove`/`delete`) и очистке устаревших записей через `/wgb refresh`, а ручной список и кэш **K** синхронизируются между собой.

[Скачать универсальный JAR для 26.x](https://github.com/Shamanalle/worldguard-region-borders/releases/download/v1.3.2/worldguard-region-borders-fabric-1.3.2%2Bmc26.x.jar) · Для других версий выберите файл в таблице ниже.

## Установка

1. Установите **Fabric / Quilt** (с Fabric API; Mod Menu по желанию), **NeoForge** или **Forge** для вашей версии Minecraft Java. Положите подходящий JAR в папку `mods` профиля. Уберите предыдущую версию, в том числе файлы `region-lens-*.jar`. Клавиши и настройки отображения сохранятся.
2. На сервере с WorldGuard встаньте внутри привата и нажмите **U**. Если участки пересекаются, введите `/rg info имя`.
3. Нажмите **K**, чтобы загрузить доступные приваты. Повторное нажатие остановит запросы и вернёт ручной режим. **J** скрывает и возвращает рамки.

**Обновляетесь с 1.1?** Minecraft сохраняет старые назначения. Если **G** открывает быстрые действия, введите `/wgb settings` и нажмите «Сброс» в первой строке. Проверка привата перейдёт на **U**.

## Настройки и управление

Откройте **Моды → WorldGuard: Region Borders → Настройки** (через Mod Menu на Fabric, либо встроенную кнопку **Config** в списке модов на Forge и NeoForge) или введите `/wgb settings` в игре. Для самого меню можно назначить отдельную клавишу. Нажмите на текущее назначение и выберите новое. Чтобы убрать привязку, нажмите **×** или выберите клавишу и нажмите **Esc**. Наведите мышь на оранжевое назначение, чтобы увидеть конфликт. «Сброс» меняет только одну строку.

- **Линия у ног** по умолчанию выключена. Включите её, чтобы видеть горизонтальную отметку на своей высоте даже без сетки.
- **Фокус рядом** по умолчанию включён. Сетка и заливка видны только на участке с ближайшей боковой границей. Выключите фокус, чтобы снова видеть одинаково яркие рамки и сетки всех ближайших участков.
- **Сетка и заливка** и **Названия** работают независимо от линии. Настройки отображения сохраняются в `config/regionlens.properties`. Клавиши хранятся в стандартных настройках Minecraft. Сохранённые регионы кэшируются по серверу (или одиночному миру) и измерению в `config/regionlens/worlds/` и очищаются командой `/wgb clear`.

| Клавиша | Команда | Действие |
| --- | --- | --- |
| U | `/wgb` | Запросить текущий приват через `/rg info` |
| K | `/wgb all` | Переключиться между всеми доступными регионами и ручным режимом |
| J | `/wgb toggle` | Скрыть или вернуть границы. Скрытие останавливает запросы |
| Не назначена | `/wgb settings` | Настроить клавиши, контуры, линию у ног и подписи |
| | `/wgb refresh` | Заново загрузить список приватов |
| | `/wgb show имя` | Запросить приват по имени |
| | `/wgb grid` | Переключить сетку с шагом в четыре блока и заливку |
| | `/wgb list` | Показать до 20 названий и координат |
| | `/wgb remove имя` · `/wgb clear` | Убрать одну или все рамки на клиенте |
| | `/wgb box -10 64 20 5 80 35` | Задать рамку по двум крайним блокам, в том числе в одиночной игре |

## Какие приваты видны

После нажатия **K** мод один раз просматривает страницы [списка WorldGuard](https://worldguard.enginehub.org/en/latest/regions/commands/#list) командой `/rg list` и запрашивает `/rg info` для строк с кнопкой **[Info]**. Интервал между командами составляет минимум две секунды. Большие списки загружаются постепенно. Используйте этот режим там, где правила сервера разрешают автоматические запросы.

При движении видимые рамки обновляются по загруженным чанкам и дальности прорисовки без дополнительных команд. Ручной режим хранит восемь последних рамок. В режиме **K** этого ограничения нет.

- Сервер может показывать только ваши регионы. Без доступа к координатам моду нечего рисовать. Отказ сервера, тайм-аут или нестандартный формат чата могут прервать загрузку.
- У прямоугольных регионов границы точные. **Оранжевая** рамка охватывает многоугольник целиком и может включать блоки вне него. Глобальные регионы не имеют границ. Право на строительство определяет сервер.
- Поддерживаются русские и английские ответы. Если у вас другой формат, [пришлите пример без личных данных](https://github.com/Shamanalle/worldguard-region-borders/issues/new) или задайте рамку вручную.

![Один приват с сеткой и подписью](docs/images/single.png)

## Версии и файлы

Мод устанавливается только на клиент. На сервере достаточно WorldGuard. На Minecraft **1.20.1** NeoForge загружает JAR от Forge (`mc1.20.1`). На Minecraft **26.1 – 26.4.1** универсальный файл `mc26.x` работает сразу на Fabric, Quilt, NeoForge и Forge (выкладывается под именами всех трёх загрузчиков).

| Minecraft Java | Java | Fabric / Quilt | NeoForge | Forge |
| --- | --- | --- | --- | --- |
| 26.1 – 26.4.1 | 25 | `fabric-1.3.2+mc26.x.jar` | `neoforge-1.3.2+mc26.x.jar` | `forge-1.3.2+mc26.x.jar` |
| 1.21.11 | 21 | `fabric-1.3.2+mc1.21.11.jar` | `neoforge-1.3.2+mc1.21.11.jar` | `forge-1.3.2+mc1.21.11.jar` |
| 1.21.9 – 1.21.10 | 21 | `fabric-1.3.2+mc1.21.9-1.21.10.jar` | `neoforge-1.3.2+mc1.21.9-1.21.10.jar` | `forge-1.3.2+mc1.21.9-1.21.10.jar` |
| 1.21.6 – 1.21.8 | 21 | `fabric-1.3.2+mc1.21.6-1.21.8.jar` | `neoforge-1.3.2+mc1.21.6-1.21.8.jar` | `forge-1.3.2+mc1.21.6-1.21.8.jar` |
| 1.21.2 – 1.21.5 | 21 | `fabric-1.3.2+mc1.21.2-1.21.5.jar` | `neoforge-1.3.2+mc1.21.2-1.21.5.jar` | `forge-1.3.2+mc1.21.3-1.21.5.jar` (1.21.3–1.21.5) |
| 1.21 – 1.21.1 | 21 | `fabric-1.3.2+mc1.21-1.21.1.jar` | `neoforge-1.3.2+mc1.21-1.21.1.jar` | `forge-1.3.2+mc1.21-1.21.1.jar` |
| 1.20.5 – 1.20.6 | 21 | `fabric-1.3.2+mc1.20.5-1.20.6.jar` | `neoforge-1.3.2+mc1.20.5-1.20.6.jar` | `forge-1.3.2+mc1.20.6.jar` (1.20.6) |
| 1.20.2 – 1.20.4 | 17 | `fabric-1.3.2+mc1.20.2-1.20.4.jar` | `neoforge-1.3.2+mc1.20.4.jar` · `mc1.20.2-1.20.3.jar` | `forge-1.3.2+mc1.20.2-1.20.4.jar` |
| 1.20 – 1.20.1 | 17 | `fabric-1.3.2+mc1.20.1.jar` | Использует Forge `mc1.20.1.jar` | `forge-1.3.2+mc1.20.1.jar` |
| 1.19.4 | 17 | `fabric-1.3.2+mc1.19.4.jar` | — | `forge-1.3.2+mc1.19.4.jar` |
| 1.19 – 1.19.2 | 17 | `fabric-1.3.2+mc1.19.2.jar` | — | `forge-1.3.2+mc1.19.2.jar` (1.19.2) |
| 1.18.2 | 17 | `fabric-1.3.2+mc1.18.2.jar` | — | `forge-1.3.2+mc1.18.2.jar` |
| 1.17.1 | 16 | `fabric-1.3.2+mc1.17.1.jar` | — | `forge-1.3.2+mc1.17.1.jar` |
| 1.16.5 | 8 | `fabric-1.3.2+mc1.16.5.jar` | — | `forge-1.3.2+mc1.16.5.jar` |

Все файлы релизов имеют префикс `worldguard-region-borders-`.

## Сборка и тестирование

Для основной сборки нужен JDK 25 (также нужен JDK 17 для сборок под Java 8 через Jabel и `legacy/forge-1.16.5`, и JDK 17/21 для остальных проектов в `legacy/`). На Windows замените `./gradlew` на `.\gradlew.bat`.

```sh
./gradlew :common:test
./gradlew build
./gradlew :fabric-26:runClientGameTest
./gradlew :fabric-26:runClientGameTest -PwithoutMenu
```

`./gradlew build` прогоняет юнит-тесты и собирает все 37 релизных JAR-файлов в `build/libs/`. Тестовый клиент для 26.x создаёт отдельный мир, имитирует ответы WorldGuard, проверяет запросы, переназначение клавиш и сохраняет снимки экрана. [Как помочь](CONTRIBUTING.md) · [Лицензия MIT](LICENSE).
