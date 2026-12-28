# Neonix 2.0 (Fabric, Minecraft 1.21.11)

Визуал-мод для PvP: неоновый HUD, Target HUD, меню с вкладками, поиском и темами.

## Управление
- Правый Shift: меню (вкладки HUD, Render, Combat, Themes, поиск)
- C (удерживать): зум
- Клавиши меняются в Настройки > Управление > Neonix

## Модули
HUD: Watermark, ArrayList, Info Panel (FPS, пинг, XYZ, скорость, направление), Keystrokes + CPS, **Target HUD**, Armor & Totems, Potion HUD
Render: Fullbright, Zoom, Low HP Vignette
Combat: Hit Markers (по реально засчитанному удару), Hit Particles, AutoSprint, Duel Tracker

Темы: Cyber Cyan, Royal Amethyst, Crimson Rose, Emerald Matrix, Neon Wave. Настройки и тема сохраняются в `config/neonix.properties`.

## Новое
Jump Circles, Trail, Crosshair (Render), Kill: Lightning / Souls / Shockwave (Render), Clock & Session, Durability Alert (HUD). Колесо мыши листает список модулей.

### World
Custom Sky (8 стилей), Sky Fog, Time Changer, Weather, Ambient Particles, Shooting Stars.

### Cosmetic (видно с видом от третьего лица, F5)
China Hat, Halo, Wings, Aura.

Правая кнопка мыши по модулю в меню меняет его стиль.

### GPS, меню и HUD
Вкладка GPS: введите X и Z, на экране появится компас со стрелкой. Кнопка «Двигать HUD» открывает редактор положения элементов.
Косметика (шляпа, нимб, крылья, кристаллы) нарисована 3D-моделями.

### 3D-эффекты
Круги при прыжке, молния и ударная волна стали 3D-моделями. Новое: Trail «Ribbon», Hit Burst, Block Outline, Aurora, Custom Hand (6 видов, правая кнопка в меню).

## Сборка
Запустите `build.bat` или:
Нужны Java 21 и Gradle 9.x. В папке проекта: `gradle build`. Готовый jar лежит в `build/libs/neonix-1.0.0.jar` (без `sources`).

## Установка
Положи jar в папку `mods` вместе с Fabric API для 1.21.11. Старый `neonix-1.0.0.jar` заменить новым.
