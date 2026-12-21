<p align="center"><img src="docs/images/social-preview.png" width="100%" alt="WorldGuard: Region Borders · Fabric"></p>

<p align="center"><a href="README.md">English</a> · <b>Русский</b></p>

<p align="center">
<a href="https://github.com/Shamanalle/worldguard-region-borders/releases/latest"><img alt="GitHub release" src="https://img.shields.io/github/v/release/Shamanalle/worldguard-region-borders?logo=github&color=35b39a"></a>
<a href="https://github.com/Shamanalle/worldguard-region-borders/actions/workflows/build.yml"><img alt="Build" src="https://github.com/Shamanalle/worldguard-region-borders/actions/workflows/build.yml/badge.svg"></a>
<img alt="Minecraft 26.2–26.4.1" src="https://img.shields.io/badge/Minecraft-26.2%20%E2%80%93%2026.4.1-638dec">
<img alt="Fabric" src="https://img.shields.io/badge/Fabric-client-8573d8">
<a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-dca84d" alt="MIT"></a>
</p>

# WorldGuard: Region Borders

Видно, где заканчивается ваш участок и начинается соседний. Контур проходит по внешним граням крайних блоков, а линия у ног помогает поставить ограду прямо по границе.

**[Скачать WorldGuard: Region Borders 1.2.1](https://github.com/Shamanalle/worldguard-region-borders/releases/download/v1.2.1/worldguard-region-borders-fabric-1.2.1%2Bmc26.2-26.4.1.jar)** · [Fabric API](https://modrinth.com/mod/fabric-api/versions) · [Mod Menu](https://modrinth.com/mod/modmenu/versions) · [Изменения](CHANGELOG.md)

| Три привата в пределах прорисовки | Назначение клавиш и вид рамок |
| --- | --- |
| ![Nearby](docs/images/nearby.png) | ![Settings](docs/images/settings.png) |

## Установка

1. Установите [Fabric Loader](https://fabricmc.net/use/installer/) и Fabric API для вашей версии Minecraft Java. Положите JAR в папку `mods` профиля. Уберите предыдущую версию, в том числе файлы `region-lens-*.jar`. Клавиши и настройки отображения сохранятся. Mod Menu можно установить по желанию.
2. На сервере с WorldGuard встаньте внутри привата и нажмите **U**. Если участки пересекаются, введите `/rg info имя`.
3. Нажмите **K**, чтобы загрузить доступные приваты. Повторное нажатие остановит запросы и вернёт ручной режим. **J** скрывает и возвращает рамки.

**Обновляетесь с 1.1?** Minecraft сохраняет старые назначения. Если **G** открывает быстрые действия, введите `/wgb settings` и нажмите «Сброс» в первой строке. Проверка привата перейдёт на **U**.

## Настройки и управление

Откройте **Моды → WorldGuard: Region Borders → Настройки** через Mod Menu или введите `/wgb settings` в игре. Для самого меню можно назначить отдельную клавишу. Нажмите на текущее назначение и выберите новое. Чтобы убрать привязку, нажмите **×** или выберите клавишу и нажмите **Esc**. Наведите мышь на оранжевое назначение, чтобы увидеть конфликт. «Сброс» меняет только одну строку.

Видимость сетки и названий сохраняется в `config/regionlens.properties`. Клавиши хранятся в стандартных настройках Minecraft. Координаты приватов удаляются из памяти при смене мира или отключении.

| Клавиша | Команда | Действие |
| --- | --- | --- |
| U | `/wgb` | Запросить текущий приват через `/rg info` |
| K | `/wgb all` | Переключиться между всеми доступными регионами и ручным режимом |
| J | `/wgb toggle` | Скрыть или вернуть границы. Скрытие останавливает запросы |
| Не назначена | `/wgb settings` | Настроить клавиши, сетку, заливку и названия |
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

| Minecraft Java | Загрузчик | Скачать |
| --- | --- | --- |
| 26.2, 26.3, 26.4, 26.4.1 | Fabric + Fabric API, Java 25 | [`worldguard-region-borders-fabric-1.2.1+mc26.2-26.4.1.jar`](https://github.com/Shamanalle/worldguard-region-borders/releases/download/v1.2.1/worldguard-region-borders-fabric-1.2.1%2Bmc26.2-26.4.1.jar) |

Мод устанавливается только на клиент. На сервере достаточно WorldGuard. Версию Mod Menu подберите под свою версию игры.

## Сборка и тестирование

Нужен JDK 25. На Windows замените `./gradlew` на `.\gradlew.bat`.

```sh
./gradlew build
./gradlew -Pmc=26.4.1 runClientGameTest
./gradlew -Pmc=26.4 -PwithoutMenu runClientGameTest
```

Тестовый клиент создаёт отдельный мир, имитирует ответы WorldGuard, проверяет запросы, переназначение клавиш и сохраняет снимки экрана. [Как помочь](CONTRIBUTING.md) · [Лицензия MIT](LICENSE).
