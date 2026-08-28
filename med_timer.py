
#!/usr/bin/env python3
# med_timer.py
import argparse
import json
import csv
import os
import sys
from datetime import datetime, timedelta
from colorama import init, Fore, Style

init(autoreset=True)

DATA_FILE = "meds.json"

class Medicine:
    def __init__(self, name, dosage, interval_hours, last_taken=None):
        self.name = name
        self.dosage = dosage
        self.interval_hours = interval_hours
        if last_taken:
            self.last_taken = last_taken
        else:
            self.last_taken = datetime.now().isoformat()

    def to_dict(self):
        return {
            "name": self.name,
            "dosage": self.dosage,
            "interval_hours": self.interval_hours,
            "last_taken": self.last_taken
        }

    @classmethod
    def from_dict(cls, data):
        return cls(data["name"], data["dosage"], data["interval_hours"], data["last_taken"])

    def next_take(self):
        last = datetime.fromisoformat(self.last_taken)
        return last + timedelta(hours=self.interval_hours)

    def status(self):
        now = datetime.now()
        next_time = self.next_take()
        if now >= next_time:
            delta = now - next_time
            if delta.total_seconds() > 3600 * 2:
                return "просрочено", Fore.RED
            else:
                return "пора", Fore.YELLOW
        else:
            delta = next_time - now
            if delta.total_seconds() < 3600:
                return "скоро", Fore.CYAN
            else:
                return "ок", Fore.GREEN

class MedTimer:
    def __init__(self):
        self.meds = []
        self.load()

    def load(self):
        if not os.path.exists(DATA_FILE):
            return
        try:
            with open(DATA_FILE, 'r') as f:
                data = json.load(f)
                self.meds = [Medicine.from_dict(item) for item in data]
        except:
            self.meds = []

    def save(self):
        with open(DATA_FILE, 'w') as f:
            json.dump([m.to_dict() for m in self.meds], f, indent=2)

    def add_med(self, name, dosage, interval):
        if any(m.name.lower() == name.lower() for m in self.meds):
            print(Fore.RED + f"Лекарство '{name}' уже существует.")
            return
        med = Medicine(name, dosage, interval)
        self.meds.append(med)
        self.save()
        print(Fore.GREEN + f"Лекарство '{name}' добавлено.")

    def take_med(self, name):
        for med in self.meds:
            if med.name.lower() == name.lower():
                med.last_taken = datetime.now().isoformat()
                self.save()
                print(Fore.GREEN + f"Приём '{name}' отмечен.")
                return
        print(Fore.RED + f"Лекарство '{name}' не найдено.")

    def list_meds(self):
        if not self.meds:
            print(Fore.YELLOW + "Нет лекарств.")
            return
        print(Fore.CYAN + "💊 Список лекарств:")
        for med in self.meds:
            next_time = med.next_take()
            status, color = med.status()
            print(f"  {color}{med.name}{Style.RESET_ALL} | {med.dosage} | интервал {med.interval_hours} ч | след. приём: {next_time.strftime('%Y-%m-%d %H:%M')} | статус: {color}{status}{Style.RESET_ALL}")

    def export_json(self, filename):
        with open(filename, 'w') as f:
            json.dump([m.to_dict() for m in self.meds], f, indent=2)
        print(Fore.GREEN + f"Экспортировано в {filename} (JSON)")

    def export_csv(self, filename):
        with open(filename, 'w', newline='') as f:
            writer = csv.writer(f)
            writer.writerow(["name", "dosage", "interval_hours", "last_taken"])
            for m in self.meds:
                writer.writerow([m.name, m.dosage, m.interval_hours, m.last_taken])
        print(Fore.GREEN + f"Экспортировано в {filename} (CSV)")

    def export_txt(self, filename):
        with open(filename, 'w') as f:
            for m in self.meds:
                next_time = m.next_take()
                f.write(f"{m.name} | {m.dosage} | интервал {m.interval_hours} ч | последний приём: {m.last_taken} | следующий: {next_time}\n")
        print(Fore.GREEN + f"Экспортировано в {filename} (TXT)")

def main():
    parser = argparse.ArgumentParser(description="Таймер лекарств")
    parser.add_argument("--add", help="Добавить лекарство")
    parser.add_argument("--dosage", help="Дозировка")
    parser.add_argument("--interval", type=int, help="Интервал (часы)")
    parser.add_argument("--take", help="Отметить приём")
    parser.add_argument("--list", action="store_true", help="Показать список")
    parser.add_argument("--export-json", help="Экспорт в JSON")
    parser.add_argument("--export-csv", help="Экспорт в CSV")
    parser.add_argument("--export-txt", help="Экспорт в TXT")
    args = parser.parse_args()

    timer = MedTimer()

    if args.add:
        if not args.dosage or not args.interval:
            print(Fore.RED + "Для добавления лекарства требуются --dosage и --interval")
            sys.exit(1)
        timer.add_med(args.add, args.dosage, args.interval)
    elif args.take:
        timer.take_med(args.take)
    elif args.list:
        timer.list_meds()
    elif args.export_json:
        timer.export_json(args.export_json)
    elif args.export_csv:
        timer.export_csv(args.export_csv)
    elif args.export_txt:
        timer.export_txt(args.export_txt)
    else:
        parser.print_help()

if __name__ == "__main__":
    main()
