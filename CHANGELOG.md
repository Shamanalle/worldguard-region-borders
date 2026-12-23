# WorldGuard: Region Borders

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
