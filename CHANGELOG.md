# WorldGuard: Region Borders

## 1.3.2

- **EN** Fixed live updates, removals and cache sync for changed or deleted regions. Removing a region (`/rg remove`/`/rg delete`), querying a missing region (`/rg info <id>`), or pressing **U** where a cuboid was removed now clears the stale outline immediately from memory and disk. Creating or redefining a region (`/rg claim`, `/rg define`, `/rg redefine`) automatically fetches its fresh bounds. Manual and nearby caches now stay in sync, `/wgb refresh` prunes deleted server regions instead of re-importing stale manual entries, and missing regions during a survey are skipped without aborting the pass.
- **RU** Улучшена работа с обновлением и удалением приватов и синхронизация кэша. Удаление региона (`/rg remove`/`/rg delete`), запрос пропавшего привата (`/rg info <имя>`) или нажатие **U** на месте удалённого кубоида сразу убирают устаревшую рамку из памяти и с диска. Создание и переприват (`/rg claim`, `/rg define`, `/rg redefine`) автоматически подтягивают новые границы. Ручной список и кэш **K** теперь синхронизируются между собой, `/wgb refresh` вычищает удалённые серверные приваты, а удалённый во время обхода приват пропускается без обрыва загрузки.

## 1.3.1

- **EN** Saved regions now persist on disk per server (or singleplayer world) and dimension under `config/regionlens/worlds/`. Manual selections, nearby survey results, active mode and visibility reload automatically when you rejoin, restart Minecraft, respawn or return from another dimension. Use `/wgb clear` to wipe saved borders for the current world.
- **RU** Сохранённые регионы теперь записываются на диск отдельно для каждого сервера (или одиночного мира) и измерения в `config/regionlens/worlds/`. Ручные регионы, результаты обхода **K**, активный режим и видимость автоматически восстанавливаются после перезахода, перезапуска клиента, возрождения и возврата из других измерений. Команда `/wgb clear` очищает сохранённые границы для текущего мира.

## 1.3.0

- **EN** Added an independent **Foot guide** switch, off by default for both new and existing installations. **Nearby focus** highlights the plot with the closest wall and keeps neighbours free of overlapping grids. Both options are saved locally.
- **RU** В меню появилась **Линия у ног**. При установке и обновлении она выключена. Режим **Фокус рядом** выделяет участок с ближайшей границей и убирает сетки соседних приватов. Оба переключателя запоминают ваш выбор.

## 1.2.1

- **EN** New title in Fabric, Mod Menu, the shortcut editor and Controls. A new shield icon, cover and gallery show the same border colours as the settings panel. Replace the previous JAR. Your shortcuts and display settings carry over.
- **RU** Обновлены название в Fabric, Mod Menu и настройках клавиш, иконка, обложка и галерея. При обновлении замените старый JAR. Назначения клавиш и настройки отображения сохранятся.

## 1.2.0

### English

- Open the new settings panel through **Mod Menu** or `/wgb settings`. Assign a key to open it directly.
- Rebind each action, clear it with **×** or **Esc**, or restore one default. Hover over an amber binding to see the conflict.
- Toggle the four-block grid and region names independently. Both preferences are saved locally.
- Fresh installs use **U** to inspect, **K** for nearby plots and **J** to hide borders. Existing assignments are preserved. Reset the first row to change **G** to **U**.

### Русский

- Новое окно доступно через **Mod Menu** и `/wgb settings`. Ему можно назначить свою клавишу.
- Клавиши можно менять, убирать через **×** или **Esc** и сбрасывать по одной. При конфликте наведите мышь на оранжевое назначение.
- Сетка и подписи включаются независимо и сохраняются между запусками.
- Для новой установки **U** запрашивает текущий приват, **K** показывает доступные участки рядом, **J** скрывает границы. Прежние назначения сохраняются. Чтобы сменить **G** на **U**, сбросьте первую строку.

## 1.1.0

- **EN** Added nearby region discovery through accessible WorldGuard list pages. The overlay follows loaded chunks and effective view distance.
- **RU** Добавлен режим всех доступных приватов. Границы обновляются по загруженным чанкам и дальности прорисовки.

## 1.0.0

- **EN** Initial Fabric release with WorldGuard chat parsing, regional outlines and manual boxes.
- **RU** Первый выпуск для Fabric с разбором ответов WorldGuard, рамками и ручным вводом координат.
