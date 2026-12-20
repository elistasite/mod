# Курсовая или смерть — мод для Minecraft Java 1.20.1 (Fabric)

## 1. Что нужно
- Minecraft **Java Edition** 1.20.1 на ПК (Windows/macOS/Linux). Bedrock и «карманное» издание не подходят.
- **Java 17 или новее** (https://adoptium.net, выбрать Temurin 17).
- Интернет (при первой сборке скачиваются Gradle, Minecraft и библиотеки; ~1-2 ГБ, 5-15 минут).

## 2. Собрать мод
Распакуйте архив, откройте папку в терминале (в Windows: Shift + ПКМ в папке -> «Открыть окно PowerShell здесь»).

Windows:  `.\gradlew.bat build`
macOS/Linux:  `./gradlew build`

Готовый файл: `build/libs/kursovaya-1.0.0.jar` (файл с `-sources` не нужен).

Если сборка упала: пришлите последние ~30 строк вывода, поправлю код.

## 3. Установить Fabric
1. Скачайте установщик: https://fabricmc.net/use/installer/
2. Выберите Minecraft **1.20.1**, загрузчик Fabric (0.14.21 или новее), нажмите «Установить».
3. В лаунчере Minecraft появится профиль **fabric-loader-1.20.1**.

## 4. Положить моды
Откройте папку `mods` (Win+R -> `%appdata%\.minecraft\mods`; если папки нет, создайте) и положите туда:
1. **Fabric API 0.92.2+1.20.1** (Modrinth: modrinth.com/mod/fabric-api -> Versions -> 1.20.1)
2. `kursovaya-1.0.0.jar` из шага 2

## 5. Играть
Запустите профиль fabric-loader-1.20.1 и создайте мир (режим выживания).
- Таймер и прогресс — в боссбаре сверху. Курсовая: ПКМ тетрадью.
- Каталог маркетплейса: `/ozon`. Заказ забирают в блоке «Пункт выдачи Ozon» (ПКМ).
- Статус: `/kursovaya status`, смена темы: `/kursovaya tema`.
- Мод также ставится на сервер Fabric 1.20.1 (папка `mods`, нужен Fabric API).
