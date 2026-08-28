// MedTimer.java
import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MedTimer {
    private static final String DATA_FILE = "meds.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Medicine>>(){}.getType();

    @Parameter(names = "--add")
    private String addName;
    @Parameter(names = "--dosage")
    private String dosage;
    @Parameter(names = "--interval")
    private Integer interval;
    @Parameter(names = "--take")
    private String takeName;
    @Parameter(names = "--list")
    private boolean list;
    @Parameter(names = "--export-json")
    private String exportJson;
    @Parameter(names = "--export-csv")
    private String exportCsv;
    @Parameter(names = "--export-txt")
    private String exportTxt;

    static class Medicine {
        String name, dosage, last_taken;
        int interval_hours;
        Medicine(String name, String dosage, int interval, String lastTaken) {
            this.name = name; this.dosage = dosage; this.interval_hours = interval; this.last_taken = lastTaken;
        }
    }

    private List<Medicine> meds = new ArrayList<>();

    private void load() {
        try {
            String json = new String(Files.readAllBytes(Paths.get(DATA_FILE)));
            meds = GSON.fromJson(json, LIST_TYPE);
        } catch (Exception e) {
            meds = new ArrayList<>();
        }
    }

    private void save() {
        try {
            Files.write(Paths.get(DATA_FILE), GSON.toJson(meds).getBytes());
        } catch (IOException e) {
            System.err.println("Ошибка сохранения: " + e.getMessage());
        }
    }

    private void addMed(String name, String dosage, int interval) {
        for (Medicine m : meds) {
            if (m.name.equalsIgnoreCase(name)) {
                System.out.println("\u001B[31mЛекарство '" + name + "' уже существует.\u001B[0m");
                return;
            }
        }
        meds.add(new Medicine(name, dosage, interval, Instant.now().toString()));
        save();
        System.out.println("\u001B[32mЛекарство '" + name + "' добавлено.\u001B[0m");
    }

    private void takeMed(String name) {
        for (Medicine m : meds) {
            if (m.name.equalsIgnoreCase(name)) {
                m.last_taken = Instant.now().toString();
                save();
                System.out.println("\u001B[32mПриём '" + name + "' отмечен.\u001B[0m");
                return;
            }
        }
        System.out.println("\u001B[31mЛекарство '" + name + "' не найдено.\u001B[0m");
    }

    private String nextTake(Medicine m) {
        Instant last = Instant.parse(m.last_taken);
        LocalDateTime dt = LocalDateTime.ofInstant(last, ZoneId.systemDefault());
        dt = dt.plusHours(m.interval_hours);
        return dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private String[] status(Medicine m) {
        Instant now = Instant.now();
        Instant last = Instant.parse(m.last_taken);
        Instant next = last.plusSeconds(m.interval_hours * 3600L);
        long diff = next.getEpochSecond() - now.getEpochSecond();
        if (diff <= 0) {
            if (diff < -7200) return new String[]{"просрочено", "\u001B[31m"};
            return new String[]{"пора", "\u001B[33m"};
        } else {
            if (diff < 3600) return new String[]{"скоро", "\u001B[36m"};
            return new String[]{"ок", "\u001B[32m"};
        }
    }

    private void listMeds() {
        if (meds.isEmpty()) {
            System.out.println("\u001B[33mНет лекарств.\u001B[0m");
            return;
        }
        System.out.println("\u001B[36m💊 Список лекарств:\u001B[0m");
        for (Medicine m : meds) {
            String[] st = status(m);
            System.out.printf("  %s%s\u001B[0m | %s | интервал %d ч | след. приём: %s | статус: %s%s\u001B[0m%n",
                st[1], m.name, m.dosage, m.interval_hours, nextTake(m), st[1], st[0]);
        }
    }

    private void exportJson(String filename) throws IOException {
        Files.write(Paths.get(filename), GSON.toJson(meds).getBytes());
        System.out.println("\u001B[32mЭкспортировано в " + filename + " (JSON)\u001B[0m");
    }

    private void exportCsv(String filename) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            pw.println("name,dosage,interval_hours,last_taken");
            for (Medicine m : meds) {
                pw.printf("%s,%s,%d,%s%n", m.name, m.dosage, m.interval_hours, m.last_taken);
            }
        }
        System.out.println("\u001B[32mЭкспортировано в " + filename + " (CSV)\u001B[0m");
    }

    private void exportTxt(String filename) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            for (Medicine m : meds) {
                pw.printf("%s | %s | интервал %d ч | последний приём: %s | следующий: %s%n",
                    m.name, m.dosage, m.interval_hours, m.last_taken, nextTake(m));
            }
        }
        System.out.println("\u001B[32mЭкспортировано в " + filename + " (TXT)\u001B[0m");
    }

    public void run() throws Exception {
        load();
        if (addName != null) {
            if (dosage == null || interval == null) {
                System.err.println("\u001B[31mДля добавления лекарства требуются --dosage и --interval\u001B[0m");
                System.exit(1);
            }
            addMed(addName, dosage, interval);
        } else if (takeName != null) {
            takeMed(takeName);
        } else if (list) {
            listMeds();
        } else if (exportJson != null) {
            exportJson(exportJson);
        } else if (exportCsv != null) {
            exportCsv(exportCsv);
        } else if (exportTxt != null) {
            exportTxt(exportTxt);
        } else {
            System.out.println("Используйте --help для справки.");
        }
    }

    public static void main(String[] args) throws Exception {
        MedTimer timer = new MedTimer();
        JCommander.newBuilder().addObject(timer).build().parse(args);
        timer.run();
    }
}
