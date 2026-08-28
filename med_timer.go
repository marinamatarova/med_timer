// med_timer.go
package main

import (
	"encoding/csv"
	"encoding/json"
	"flag"
	"fmt"
	"os"
	"strconv"
	"strings"
	"time"
)

const dataFile = "meds.json"

type Medicine struct {
	Name         string  `json:"name"`
	Dosage       string  `json:"dosage"`
	IntervalHours int    `json:"interval_hours"`
	LastTaken    string  `json:"last_taken"`
}

func (m *Medicine) NextTake() time.Time {
	t, _ := time.Parse(time.RFC3339, m.LastTaken)
	return t.Add(time.Duration(m.IntervalHours) * time.Hour)
}

func (m *Medicine) Status() (string, string) {
	now := time.Now()
	next := m.NextTake()
	diff := next.Sub(now)
	if diff <= 0 {
		if -diff > 2*time.Hour {
			return "просрочено", "\033[31m"
		}
		return "пора", "\033[33m"
	} else {
		if diff < time.Hour {
			return "скоро", "\033[36m"
		}
		return "ок", "\033[32m"
	}
}

type MedTimer struct {
	Meds []Medicine `json:"meds"`
}

func (t *MedTimer) load() {
	data, err := os.ReadFile(dataFile)
	if err != nil {
		t.Meds = []Medicine{}
		return
	}
	if err := json.Unmarshal(data, t); err != nil {
		t.Meds = []Medicine{}
	}
}

func (t *MedTimer) save() {
	data, _ := json.MarshalIndent(t, "", "  ")
	os.WriteFile(dataFile, data, 0644)
}

func (t *MedTimer) addMed(name, dosage string, interval int) {
	for _, m := range t.Meds {
		if strings.EqualFold(m.Name, name) {
			fmt.Printf("\033[31mЛекарство '%s' уже существует.\033[0m\n", name)
			return
		}
	}
	t.Meds = append(t.Meds, Medicine{Name: name, Dosage: dosage, IntervalHours: interval, LastTaken: time.Now().Format(time.RFC3339)})
	t.save()
	fmt.Printf("\033[32mЛекарство '%s' добавлено.\033[0m\n", name)
}

func (t *MedTimer) takeMed(name string) {
	for i := range t.Meds {
		if strings.EqualFold(t.Meds[i].Name, name) {
			t.Meds[i].LastTaken = time.Now().Format(time.RFC3339)
			t.save()
			fmt.Printf("\033[32mПриём '%s' отмечен.\033[0m\n", name)
			return
		}
	}
	fmt.Printf("\033[31mЛекарство '%s' не найдено.\033[0m\n", name)
}

func (t *MedTimer) listMeds() {
	if len(t.Meds) == 0 {
		fmt.Println("\033[33mНет лекарств.\033[0m")
		return
	}
	fmt.Println("\033[36m💊 Список лекарств:\033[0m")
	for _, m := range t.Meds {
		next := m.NextTake()
		status, color := m.Status()
		fmt.Printf("  %s%s\033[0m | %s | интервал %d ч | след. приём: %s | статус: %s%s\033[0m\n",
			color, m.Name, m.Dosage, m.IntervalHours, next.Format("2006-01-02 15:04"), color, status)
	}
}

func (t *MedTimer) exportJSON(filename string) {
	data, _ := json.MarshalIndent(t.Meds, "", "  ")
	os.WriteFile(filename, data, 0644)
	fmt.Printf("\033[32mЭкспортировано в %s (JSON)\033[0m\n", filename)
}

func (t *MedTimer) exportCSV(filename string) {
	f, _ := os.Create(filename)
	defer f.Close()
	w := csv.NewWriter(f)
	defer w.Flush()
	w.Write([]string{"name", "dosage", "interval_hours", "last_taken"})
	for _, m := range t.Meds {
		w.Write([]string{m.Name, m.Dosage, strconv.Itoa(m.IntervalHours), m.LastTaken})
	}
	fmt.Printf("\033[32mЭкспортировано в %s (CSV)\033[0m\n", filename)
}

func (t *MedTimer) exportTXT(filename string) {
	f, _ := os.Create(filename)
	defer f.Close()
	for _, m := range t.Meds {
		next := m.NextTake()
		fmt.Fprintf(f, "%s | %s | интервал %d ч | последний приём: %s | следующий: %s\n",
			m.Name, m.Dosage, m.IntervalHours, m.LastTaken, next.Format(time.RFC3339))
	}
	fmt.Printf("\033[32mЭкспортировано в %s (TXT)\033[0m\n", filename)
}

func main() {
	var (
		add      string
		dosage   string
		interval int
		take     string
		list     bool
		expJson  string
		expCsv   string
		expTxt   string
	)
	flag.StringVar(&add, "add", "", "Добавить лекарство")
	flag.StringVar(&dosage, "dosage", "", "Дозировка")
	flag.IntVar(&interval, "interval", 0, "Интервал (часы)")
	flag.StringVar(&take, "take", "", "Отметить приём")
	flag.BoolVar(&list, "list", false, "Показать список")
	flag.StringVar(&expJson, "export-json", "", "Экспорт в JSON")
	flag.StringVar(&expCsv, "export-csv", "", "Экспорт в CSV")
	flag.StringVar(&expTxt, "export-txt", "", "Экспорт в TXT")
	flag.Parse()

	timer := &MedTimer{}
	timer.load()

	if add != "" {
		if dosage == "" || interval == 0 {
			fmt.Println("\033[31mДля добавления лекарства требуются --dosage и --interval\033[0m")
			os.Exit(1)
		}
		timer.addMed(add, dosage, interval)
	} else if take != "" {
		timer.takeMed(take)
	} else if list {
		timer.listMeds()
	} else if expJson != "" {
		timer.exportJSON(expJson)
	} else if expCsv != "" {
		timer.exportCSV(expCsv)
	} else if expTxt != "" {
		timer.exportTXT(expTxt)
	} else {
		fmt.Println("Используйте --help для справки.")
	}
}
