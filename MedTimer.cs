// MedTimer.cs
using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace MedTimer
{
    class Program
    {
        static void Main(string[] args)
        {
            var opts = ParseArgs(args);
            var timer = new MedTimer();
            if (opts.Add != null)
            {
                if (opts.Dosage == null || opts.Interval == null)
                {
                    Console.Error.WriteLine("\u001B[31mДля добавления лекарства требуются --dosage и --interval\u001B[0m");
                    return;
                }
                timer.AddMed(opts.Add, opts.Dosage, opts.Interval.Value);
            }
            else if (opts.Take != null)
            {
                timer.TakeMed(opts.Take);
            }
            else if (opts.List)
            {
                timer.ListMeds();
            }
            else if (opts.ExportJson != null)
            {
                timer.ExportJson(opts.ExportJson);
            }
            else if (opts.ExportCsv != null)
            {
                timer.ExportCsv(opts.ExportCsv);
            }
            else if (opts.ExportTxt != null)
            {
                timer.ExportTxt(opts.ExportTxt);
            }
            else
            {
                Console.WriteLine("Используйте --help для справки.");
            }
        }

        static Options ParseArgs(string[] args)
        {
            var opts = new Options();
            for (int i = 0; i < args.Length; i++)
            {
                switch (args[i])
                {
                    case "--add": opts.Add = args[++i]; break;
                    case "--dosage": opts.Dosage = args[++i]; break;
                    case "--interval": opts.Interval = int.Parse(args[++i]); break;
                    case "--take": opts.Take = args[++i]; break;
                    case "--list": opts.List = true; break;
                    case "--export-json": opts.ExportJson = args[++i]; break;
                    case "--export-csv": opts.ExportCsv = args[++i]; break;
                    case "--export-txt": opts.ExportTxt = args[++i]; break;
                }
            }
            return opts;
        }

        class Options
        {
            public string Add { get; set; }
            public string Dosage { get; set; }
            public int? Interval { get; set; }
            public string Take { get; set; }
            public bool List { get; set; }
            public string ExportJson { get; set; }
            public string ExportCsv { get; set; }
            public string ExportTxt { get; set; }
        }

        class Medicine
        {
            public string Name { get; set; }
            public string Dosage { get; set; }
            public int IntervalHours { get; set; }
            public string LastTaken { get; set; }
        }

        class MedTimer
        {
            private const string DataFile = "meds.json";
            private List<Medicine> meds = new List<Medicine>();

            public MedTimer() => Load();

            private void Load()
            {
                try
                {
                    if (File.Exists(DataFile))
                    {
                        string json = File.ReadAllText(DataFile);
                        meds = JsonSerializer.Deserialize<List<Medicine>>(json) ?? new List<Medicine>();
                    }
                }
                catch { meds = new List<Medicine>(); }
            }

            private void Save()
            {
                string json = JsonSerializer.Serialize(meds, new JsonSerializerOptions { WriteIndented = true });
                File.WriteAllText(DataFile, json);
            }

            public void AddMed(string name, string dosage, int interval)
            {
                if (meds.Any(m => m.Name.Equals(name, StringComparison.OrdinalIgnoreCase)))
                {
                    Console.ForegroundColor = ConsoleColor.Red;
                    Console.WriteLine($"Лекарство '{name}' уже существует.");
                    Console.ResetColor();
                    return;
                }
                meds.Add(new Medicine { Name = name, Dosage = dosage, IntervalHours = interval, LastTaken = DateTime.UtcNow.ToString("o") });
                Save();
                Console.ForegroundColor = ConsoleColor.Green;
                Console.WriteLine($"Лекарство '{name}' добавлено.");
                Console.ResetColor();
            }

            public void TakeMed(string name)
            {
                var med = meds.FirstOrDefault(m => m.Name.Equals(name, StringComparison.OrdinalIgnoreCase));
                if (med == null)
                {
                    Console.ForegroundColor = ConsoleColor.Red;
                    Console.WriteLine($"Лекарство '{name}' не найдено.");
                    Console.ResetColor();
                    return;
                }
                med.LastTaken = DateTime.UtcNow.ToString("o");
                Save();
                Console.ForegroundColor = ConsoleColor.Green;
                Console.WriteLine($"Приём '{name}' отмечен.");
                Console.ResetColor();
            }

            private DateTime NextTake(Medicine m)
            {
                return DateTime.Parse(m.LastTaken).AddHours(m.IntervalHours);
            }

            private (string status, ConsoleColor color) GetStatus(Medicine m)
            {
                var now = DateTime.UtcNow;
                var next = NextTake(m);
                var diff = next - now;
                if (diff <= TimeSpan.Zero)
                {
                    if (diff < TimeSpan.FromHours(-2)) return ("просрочено", ConsoleColor.Red);
                    return ("пора", ConsoleColor.Yellow);
                }
                else
                {
                    if (diff < TimeSpan.FromHours(1)) return ("скоро", ConsoleColor.Cyan);
                    return ("ок", ConsoleColor.Green);
                }
            }

            public void ListMeds()
            {
                if (meds.Count == 0)
                {
                    Console.ForegroundColor = ConsoleColor.Yellow;
                    Console.WriteLine("Нет лекарств.");
                    Console.ResetColor();
                    return;
                }
                Console.ForegroundColor = ConsoleColor.Cyan;
                Console.WriteLine("💊 Список лекарств:");
                Console.ResetColor();
                foreach (var m in meds)
                {
                    var next = NextTake(m);
                    var (status, color) = GetStatus(m);
                    Console.ForegroundColor = color;
                    Console.Write($"  {m.Name}");
                    Console.ResetColor();
                    Console.Write($" | {m.Dosage} | интервал {m.IntervalHours} ч | след. приём: {next:yyyy-MM-dd HH:mm} | статус: ");
                    Console.ForegroundColor = color;
                    Console.WriteLine(status);
                    Console.ResetColor();
                }
            }

            public void ExportJson(string filename)
            {
                string json = JsonSerializer.Serialize(meds, new JsonSerializerOptions { WriteIndented = true });
                File.WriteAllText(filename, json);
                Console.ForegroundColor = ConsoleColor.Green;
                Console.WriteLine($"Экспортировано в {filename} (JSON)");
                Console.ResetColor();
            }

            public void ExportCsv(string filename)
            {
                using var sw = new StreamWriter(filename);
                sw.WriteLine("name,dosage,interval_hours,last_taken");
                foreach (var m in meds)
                    sw.WriteLine($"{m.Name},{m.Dosage},{m.IntervalHours},{m.LastTaken}");
                Console.ForegroundColor = ConsoleColor.Green;
                Console.WriteLine($"Экспортировано в {filename} (CSV)");
                Console.ResetColor();
            }

            public void ExportTxt(string filename)
            {
                using var sw = new StreamWriter(filename);
                foreach (var m in meds)
                {
                    var next = NextTake(m);
                    sw.WriteLine($"{m.Name} | {m.Dosage} | интервал {m.IntervalHours} ч | последний приём: {m.LastTaken} | следующий: {next:yyyy-MM-dd HH:mm}");
                }
                Console.ForegroundColor = ConsoleColor.Green;
                Console.WriteLine($"Экспортировано в {filename} (TXT)");
                Console.ResetColor();
            }
        }
    }
}
