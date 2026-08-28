#!/usr/bin/env node
// med_timer.js
const { program } = require('commander');
const fs = require('fs');
const chalk = require('chalk');

const DATA_FILE = 'meds.json';

class Medicine {
    constructor(name, dosage, intervalHours, lastTaken) {
        this.name = name;
        this.dosage = dosage;
        this.intervalHours = intervalHours;
        this.lastTaken = lastTaken || new Date().toISOString();
    }

    nextTake() {
        return new Date(new Date(this.lastTaken).getTime() + this.intervalHours * 3600000);
    }

    status() {
        const now = new Date();
        const next = this.nextTake();
        const diff = next - now;
        if (diff <= 0) {
            if (Math.abs(diff) > 7200000) return { text: 'просрочено', color: chalk.red };
            return { text: 'пора', color: chalk.yellow };
        } else {
            if (diff < 3600000) return { text: 'скоро', color: chalk.cyan };
            return { text: 'ок', color: chalk.green };
        }
    }

    toJSON() {
        return { name: this.name, dosage: this.dosage, intervalHours: this.intervalHours, lastTaken: this.lastTaken };
    }
}

class MedTimer {
    constructor() {
        this.meds = [];
        this.load();
    }

    load() {
        try {
            if (fs.existsSync(DATA_FILE)) {
                const data = JSON.parse(fs.readFileSync(DATA_FILE, 'utf8'));
                this.meds = data.map(item => new Medicine(item.name, item.dosage, item.intervalHours, item.lastTaken));
            }
        } catch (e) {
            this.meds = [];
        }
    }

    save() {
        fs.writeFileSync(DATA_FILE, JSON.stringify(this.meds, null, 2));
    }

    addMed(name, dosage, interval) {
        if (this.meds.some(m => m.name.toLowerCase() === name.toLowerCase())) {
            console.log(chalk.red(`Лекарство '${name}' уже существует.`));
            return;
        }
        this.meds.push(new Medicine(name, dosage, interval));
        this.save();
        console.log(chalk.green(`Лекарство '${name}' добавлено.`));
    }

    takeMed(name) {
        const med = this.meds.find(m => m.name.toLowerCase() === name.toLowerCase());
        if (!med) {
            console.log(chalk.red(`Лекарство '${name}' не найдено.`));
            return;
        }
        med.lastTaken = new Date().toISOString();
        this.save();
        console.log(chalk.green(`Приём '${name}' отмечен.`));
    }

    listMeds() {
        if (this.meds.length === 0) {
            console.log(chalk.yellow('Нет лекарств.'));
            return;
        }
        console.log(chalk.cyan('💊 Список лекарств:'));
        for (const med of this.meds) {
            const next = med.nextTake();
            const status = med.status();
            console.log(`  ${status.color(med.name)} | ${med.dosage} | интервал ${med.intervalHours} ч | след. приём: ${next.toLocaleString()} | статус: ${status.color(status.text)}`);
        }
    }

    exportJson(filename) {
        fs.writeFileSync(filename, JSON.stringify(this.meds, null, 2));
        console.log(chalk.green(`Экспортировано в ${filename} (JSON)`));
    }

    exportCsv(filename) {
        const header = 'name,dosage,intervalHours,lastTaken\n';
        const rows = this.meds.map(m => `${m.name},${m.dosage},${m.intervalHours},${m.lastTaken}`).join('\n');
        fs.writeFileSync(filename, header + rows);
        console.log(chalk.green(`Экспортировано в ${filename} (CSV)`));
    }

    exportTxt(filename) {
        const lines = this.meds.map(m => {
            const next = m.nextTake();
            return `${m.name} | ${m.dosage} | интервал ${m.intervalHours} ч | последний приём: ${m.lastTaken} | следующий: ${next.toISOString()}`;
        });
        fs.writeFileSync(filename, lines.join('\n'));
        console.log(chalk.green(`Экспортировано в ${filename} (TXT)`));
    }
}

program
    .option('--add <name>', 'Добавить лекарство')
    .option('--dosage <dosage>', 'Дозировка')
    .option('--interval <hours>', 'Интервал (часы)', parseInt)
    .option('--take <name>', 'Отметить приём')
    .option('--list', 'Показать список')
    .option('--export-json <file>', 'Экспорт в JSON')
    .option('--export-csv <file>', 'Экспорт в CSV')
    .option('--export-txt <file>', 'Экспорт в TXT')
    .parse(process.argv);

const opts = program.opts();
const timer = new MedTimer();

if (opts.add) {
    if (!opts.dosage || opts.interval === undefined) {
        console.error(chalk.red('Для добавления лекарства требуются --dosage и --interval'));
        process.exit(1);
    }
    timer.addMed(opts.add, opts.dosage, opts.interval);
} else if (opts.take) {
    timer.takeMed(opts.take);
} else if (opts.list) {
    timer.listMeds();
} else if (opts.exportJson) {
    timer.exportJson(opts.exportJson);
} else if (opts.exportCsv) {
    timer.exportCsv(opts.exportCsv);
} else if (opts.exportTxt) {
    timer.exportTxt(opts.exportTxt);
} else {
    program.help();
}
