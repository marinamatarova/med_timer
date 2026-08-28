# Таймер лекарств (экспорт)

Многоязычное консольное приложение для отслеживания приёма лекарств с напоминаниями и экспортом истории.  
Позволяет добавлять лекарства с дозировкой и интервалом, отмечать приём, просматривать расписание и экспортировать данные в различные форматы.

## Особенности
- Добавление лекарств с названием, дозировкой, интервалом (в часах).
- Автоматический расчёт следующего времени приёма на основе последнего принятого.
- Отметка о приёме с обновлением времени последнего приёма.
- Просмотр списка всех лекарств с информацией о следующем приёме.
- Цветная индикация статуса (пора, скоро, просрочено).
- Экспорт данных в JSON, CSV и TXT.
- Хранение данных в локальном JSON-файле.
- Поддержка аргументов командной строки для автоматизации.

## Установка и запуск
Для каждого языка требуются соответствующие инструменты и зависимости (указаны ниже).

### Запуск на разных языках

1. **Python**  
   Запуск: `python med_timer.py --add "Аспирин" --dosage "500 мг" --interval 8`

2. **JavaScript (Node.js)**  
   Установка: `npm install commander chalk`  
   Запуск: `node med_timer.js --add "Аспирин" --dosage "500 мг" --interval 8`

3. **Go**  
   Запуск: `go run med_timer.go --add "Аспирин" --dosage "500 мг" --interval 8`

4. **Rust**  
   Сборка: `cargo build --release`  
   Запуск: `cargo run -- --add "Аспирин" --dosage "500 мг" --interval 8`

5. **Java**  
   Сборка: `javac -cp gson.jar MedTimer.java`  
   Запуск: `java -cp .;gson.jar MedTimer --add "Аспирин" --dosage "500 мг" --interval 8`

6. **C# (.NET Core)**  
   Установка: `dotnet add package Newtonsoft.Json`  
   Запуск: `dotnet run -- --add "Аспирин" --dosage "500 мг" --interval 8`

7. **C++ (Linux)**  
   Сборка: `g++ -std=c++11 -o med_timer med_timer.cpp -ljsoncpp`  
   Запуск: `./med_timer --add "Аспирин" --dosage "500 мг" --interval 8`

8. **Kotlin (JVM)**  
   Сборка: `kotlinc -cp gson.jar MedTimer.kt`  
   Запуск: `kotlin -cp .;gson.jar MedTimerKt --add "Аспирин" --dosage "500 мг" --interval 8`

## Использование

Общие аргументы командной строки (везде, где поддерживается):

- `--add <название>` – добавить лекарство (требует `--dosage` и `--interval`).
- `--dosage <доза>` – дозировка (обязательно с `--add`).
- `--interval <часы>` – интервал приёма в часах (обязательно с `--add`).
- `--take <название>` – отметить приём лекарства (обновить время последнего приёма на текущее).
- `--list` – показать список всех лекарств с информацией о следующем приёме.
- `--export-json <файл>` – экспорт данных в JSON.
- `--export-csv <файл>` – экспорт данных в CSV.
- `--export-txt <файл>` – экспорт данных в TXT.
- `--help` – справка.

Пример (Python):
```bash
python med_timer.py --add "Аспирин" --dosage "500 мг" --interval 8
python med_timer.py --list
python med_timer.py --take "Аспирин"
python med_timer.py --export-json backup.json
Структура репозитория
text
/
├── README.md
├── med_timer.py
├── med_timer.js
├── med_timer.go
├── med_timer.rs
├── MedTimer.java
├── MedTimer.cs
├── med_timer.cpp
└── MedTimer.kt
Лицензия
MIT
