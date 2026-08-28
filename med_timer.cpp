// med_timer.cpp
#include <iostream>
#include <fstream>
#include <string>
#include <vector>
#include <algorithm>
#include <ctime>
#include <iomanip>
#include <sstream>
#include <json/json.h> // using jsoncpp

using namespace std;

const string DATA_FILE = "meds.json";

struct Medicine {
    string name, dosage;
    int interval_hours;
    string last_taken;
};

string currentTimeISO() {
    time_t t = time(nullptr);
    char buf[64];
    strftime(buf, sizeof(buf), "%Y-%m-%dT%H:%M:%SZ", gmtime(&t));
    return string(buf);
}

time_t parseISO(const string& s) {
    tm tm = {};
    strptime(s.c_str(), "%Y-%m-%dT%H:%M:%SZ", &tm);
    return timegm(&tm);
}

string formatTime(time_t t) {
    char buf[20];
    strftime(buf, sizeof(buf), "%Y-%m-%d %H:%M", gmtime(&t));
    return string(buf);
}

time_t nextTake(const Medicine& m) {
    return parseISO(m.last_taken) + m.interval_hours * 3600;
}

pair<string, string> status(const Medicine& m) {
    time_t now = time(nullptr);
    time_t next = nextTake(m);
    double diff = difftime(next, now);
    if (diff <= 0) {
        if (diff < -7200) return {"просрочено", "\033[31m"};
        return {"пора", "\033[33m"};
    } else {
        if (diff < 3600) return {"скоро", "\033[36m"};
        return {"ок", "\033[32m"};
    }
}

class MedTimer {
private:
    vector<Medicine> meds;

    void load() {
        ifstream ifs(DATA_FILE);
        if (!ifs) return;
        Json::Value root;
        ifs >> root;
        for (const auto& item : root) {
            Medicine m;
            m.name = item["name"].asString();
            m.dosage = item["dosage"].asString();
            m.interval_hours = item["interval_hours"].asInt();
            m.last_taken = item["last_taken"].asString();
            meds.push_back(m);
        }
    }

    void save() {
        Json::Value root(Json::arrayValue);
        for (const auto& m : meds) {
            Json::Value item;
            item["name"] = m.name;
            item["dosage"] = m.dosage;
            item["interval_hours"] = m.interval_hours;
            item["last_taken"] = m.last_taken;
            root.append(item);
        }
        ofstream ofs(DATA_FILE);
        ofs << root.toStyledString();
    }

public:
    MedTimer() { load(); }

    void addMed(const string& name, const string& dosage, int interval) {
        for (const auto& m : meds) {
            if (m.name == name) {
                cout << "\033[31mЛекарство '" << name << "' уже существует.\033[0m" << endl;
                return;
            }
        }
        Medicine m{name, dosage, interval, currentTimeISO()};
        meds.push_back(m);
        save();
        cout << "\033[32mЛекарство '" << name << "' добавлено.\033[0m" << endl;
    }

    void takeMed(const string& name) {
        for (auto& m : meds) {
            if (m.name == name) {
                m.last_taken = currentTimeISO();
                save();
                cout << "\033[32mПриём '" << name << "' отмечен.\033[0m" << endl;
                return;
            }
        }
        cout << "\033[31mЛекарство '" << name << "' не найдено.\033[0m" << endl;
    }

    void listMeds() {
        if (meds.empty()) {
            cout << "\033[33mНет лекарств.\033[0m" << endl;
            return;
        }
        cout << "\033[36m💊 Список лекарств:\033[0m" << endl;
        for (const auto& m : meds) {
            time_t next = nextTake(m);
            auto st = status(m);
            cout << "  " << st.second << m.name << "\033[0m | " << m.dosage << " | интервал " << m.interval_hours
                 << " ч | след. приём: " << formatTime(next) << " | статус: " << st.second << st.first << "\033[0m" << endl;
        }
    }

    void exportJSON(const string& filename) {
        Json::Value root(Json::arrayValue);
        for (const auto& m : meds) {
            Json::Value item;
            item["name"] = m.name;
            item["dosage"] = m.dosage;
            item["interval_hours"] = m.interval_hours;
            item["last_taken"] = m.last_taken;
            root.append(item);
        }
        ofstream ofs(filename);
        ofs << root.toStyledString();
        cout << "\033[32mЭкспортировано в " << filename << " (JSON)\033[0m" << endl;
    }

    void exportCSV(const string& filename) {
        ofstream ofs(filename);
        ofs << "name,dosage,interval_hours,last_taken\n";
        for (const auto& m : meds) {
            ofs << m.name << "," << m.dosage << "," << m.interval_hours << "," << m.last_taken << "\n";
        }
        cout << "\033[32mЭкспортировано в " << filename << " (CSV)\033[0m" << endl;
    }

    void exportTXT(const string& filename) {
        ofstream ofs(filename);
        for (const auto& m : meds) {
            time_t next = nextTake(m);
            ofs << m.name << " | " << m.dosage << " | интервал " << m.interval_hours
                << " ч | последний приём: " << m.last_taken << " | следующий: " << formatTime(next) << "\n";
        }
        cout << "\033[32mЭкспортировано в " << filename << " (TXT)\033[0m" << endl;
    }
};

int main(int argc, char* argv[]) {
    string add, dosage, take, json, csv, txt;
    int interval = 0;
    bool list = false;

    for (int i = 1; i < argc; ++i) {
        string arg = argv[i];
        if (arg == "--add" && i+1 < argc) add = argv[++i];
        else if (arg == "--dosage" && i+1 < argc) dosage = argv[++i];
        else if (arg == "--interval" && i+1 < argc) interval = stoi(argv[++i]);
        else if (arg == "--take" && i+1 < argc) take = argv[++i];
        else if (arg == "--list") list = true;
        else if (arg == "--export-json" && i+1 < argc) json = argv[++i];
        else if (arg == "--export-csv" && i+1 < argc) csv = argv[++i];
        else if (arg == "--export-txt" && i+1 < argc) txt = argv[++i];
    }

    MedTimer timer;
    if (!add.empty()) {
        if (dosage.empty() || interval == 0) {
            cerr << "\033[31mДля добавления лекарства требуются --dosage и --interval\033[0m" << endl;
            return 1;
        }
        timer.addMed(add, dosage, interval);
    } else if (!take.empty()) {
        timer.takeMed(take);
    } else if (list) {
        timer.listMeds();
    } else if (!json.empty()) {
        timer.exportJSON(json);
    } else if (!csv.empty()) {
        timer.exportCSV(csv);
    } else if (!txt.empty()) {
        timer.exportTXT(txt);
    } else {
        cout << "Используйте --help для справки." << endl;
    }
    return 0;
}
