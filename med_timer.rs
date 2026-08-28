// med_timer.rs
use chrono::{DateTime, Duration, Local, Utc};
use clap::{App, Arg};
use serde::{Deserialize, Serialize};
use serde_json;
use std::fs;
use std::io::Write;
use colored::*;

const DATA_FILE: &str = "meds.json";

#[derive(Serialize, Deserialize, Clone)]
struct Medicine {
    name: String,
    dosage: String,
    interval_hours: i64,
    last_taken: String,
}

impl Medicine {
    fn next_take(&self) -> DateTime<Utc> {
        let last = DateTime::parse_from_rfc3339(&self.last_taken).unwrap().with_timezone(&Utc);
        last + Duration::hours(self.interval_hours)
    }

    fn status(&self) -> (String, &'static str) {
        let now = Utc::now();
        let next = self.next_take();
        let diff = next - now;
        let color = if diff <= Duration::zero() {
            if diff < Duration::hours(-2) {
                ("просрочено", "red")
            } else {
                ("пора", "yellow")
            }
        } else {
            if diff < Duration::hours(1) {
                ("скоро", "cyan")
            } else {
                ("ок", "green")
            }
        };
        (color.0.to_string(), color.1)
    }
}

struct MedTimer {
    meds: Vec<Medicine>,
}

impl MedTimer {
    fn new() -> Self {
        let mut t = MedTimer { meds: Vec::new() };
        t.load();
        t
    }

    fn load(&mut self) {
        if let Ok(data) = fs::read_to_string(DATA_FILE) {
            if let Ok(meds) = serde_json::from_str(&data) {
                self.meds = meds;
                return;
            }
        }
        self.meds = Vec::new();
    }

    fn save(&self) {
        let json = serde_json::to_string_pretty(&self.meds).unwrap();
        fs::write(DATA_FILE, json).unwrap();
    }

    fn add_med(&mut self, name: &str, dosage: &str, interval: i64) {
        if self.meds.iter().any(|m| m.name.to_lowercase() == name.to_lowercase()) {
            println!("{}", format!("Лекарство '{}' уже существует.", name).red());
            return;
        }
        let last_taken = Utc::now().to_rfc3339();
        self.meds.push(Medicine {
            name: name.to_string(),
            dosage: dosage.to_string(),
            interval_hours: interval,
            last_taken,
        });
        self.save();
        println!("{}", format!("Лекарство '{}' добавлено.", name).green());
    }

    fn take_med(&mut self, name: &str) {
        for med in &mut self.meds {
            if med.name.to_lowercase() == name.to_lowercase() {
                med.last_taken = Utc::now().to_rfc3339();
                self.save();
                println!("{}", format!("Приём '{}' отмечен.", name).green());
                return;
            }
        }
        println!("{}", format!("Лекарство '{}' не найдено.", name).red());
    }

    fn list_meds(&self) {
        if self.meds.is_empty() {
            println!("{}", "Нет лекарств.".yellow());
            return;
        }
        println!("{}", "💊 Список лекарств:".cyan());
        for med in &self.meds {
            let next = med.next_take();
            let (status, color) = med.status();
            let colored_name = match color {
                "red" => med.name.red(),
                "yellow" => med.name.yellow(),
                "cyan" => med.name.cyan(),
                _ => med.name.green(),
            };
            println!("  {} | {} | интервал {} ч | след. приём: {} | статус: {}",
                colored_name,
                med.dosage,
                med.interval_hours,
                next.format("%Y-%m-%d %H:%M"),
                status.color(color)
            );
        }
    }

    fn export_json(&self, filename: &str) {
        let json = serde_json::to_string_pretty(&self.meds).unwrap();
        fs::write(filename, json).unwrap();
        println!("{}", format!("Экспортировано в {} (JSON)", filename).green());
    }

    fn export_csv(&self, filename: &str) {
        let mut wtr = csv::Writer::from_path(filename).unwrap();
        wtr.write_record(&["name", "dosage", "interval_hours", "last_taken"]).unwrap();
        for med in &self.meds {
            wtr.write_record(&[&med.name, &med.dosage, &med.interval_hours.to_string(), &med.last_taken]).unwrap();
        }
        wtr.flush().unwrap();
        println!("{}", format!("Экспортировано в {} (CSV)", filename).green());
    }

    fn export_txt(&self, filename: &str) {
        let mut content = String::new();
        for med in &self.meds {
            let next = med.next_take();
            content.push_str(&format!(
                "{} | {} | интервал {} ч | последний приём: {} | следующий: {}\n",
                med.name, med.dosage, med.interval_hours, med.last_taken, next.to_rfc3339()
            ));
        }
        fs::write(filename, content).unwrap();
        println!("{}", format!("Экспортировано в {} (TXT)", filename).green());
    }
}

fn main() {
    let matches = App::new("Med Timer")
        .arg(Arg::with_name("add").long("add").takes_value(true).help("Добавить лекарство"))
        .arg(Arg::with_name("dosage").long("dosage").takes_value(true).help("Дозировка"))
        .arg(Arg::with_name("interval").long("interval").takes_value(true).help("Интервал (часы)"))
        .arg(Arg::with_name("take").long("take").takes_value(true).help("Отметить приём"))
        .arg(Arg::with_name("list").long("list").help("Показать список"))
        .arg(Arg::with_name("export-json").long("export-json").takes_value(true).help("Экспорт в JSON"))
        .arg(Arg::with_name("export-csv").long("export-csv").takes_value(true).help("Экспорт в CSV"))
        .arg(Arg::with_name("export-txt").long("export-txt").takes_value(true).help("Экспорт в TXT"))
        .get_matches();

    let mut timer = MedTimer::new();

    if let Some(name) = matches.value_of("add") {
        let dosage = matches.value_of("dosage").expect("--dosage required");
        let interval: i64 = matches.value_of("interval").expect("--interval required").parse().unwrap();
        timer.add_med(name, dosage, interval);
    } else if let Some(name) = matches.value_of("take") {
        timer.take_med(name);
    } else if matches.is_present("list") {
        timer.list_meds();
    } else if let Some(file) = matches.value_of("export-json") {
        timer.export_json(file);
    } else if let Some(file) = matches.value_of("export-csv") {
        timer.export_csv(file);
    } else if let Some(file) = matches.value_of("export-txt") {
        timer.export_txt(file);
    } else {
        println!("Используйте --help для справки.");
    }
}
