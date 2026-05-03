package com.mkclinic;

import com.mkclinic.repository.AppointmentRepository;
import com.mkclinic.repository.DoctorRepository;
import com.mkclinic.repository.PatientRepository;
import com.mkclinic.service.ClinicService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.File;
import java.net.URL;

public class MainApp extends Application {

    private static ClinicService clinicService;

    @Override
    public void start(Stage stage) throws Exception {

        // ── Find the data/ folder reliably ───────────────────────────────
        String baseDir = findBaseDir();
        System.out.println("Base directory: " + baseDir);
        System.out.println("data/ exists: " +
                new File(baseDir + File.separator + "data").exists());

        // ── Bootstrap ─────────────────────────────────────────────────────
        DoctorRepository      doctorRepo      = new DoctorRepository(baseDir);
        PatientRepository     patientRepo     = new PatientRepository(baseDir);
        AppointmentRepository appointmentRepo = new AppointmentRepository(baseDir);

        clinicService = new ClinicService(doctorRepo, patientRepo, appointmentRepo);

        try {
            clinicService.loadAll();
            System.out.println("✅ Doctors: "      + clinicService.getAllDoctors().size());
            System.out.println("✅ Patients: "     + clinicService.getAllPatients().size());
            System.out.println("✅ Appointments: " + clinicService.getAllAppointments().size());
        } catch (Exception e) {
            System.err.println("❌ Load error: " + e.getMessage());
            e.printStackTrace();
        }

        // ── UI ────────────────────────────────────────────────────────────
        URL fxmlUrl = getClass().getResource("/com/mkclinic/fxml/main.fxml");
        if (fxmlUrl == null) {
            System.err.println("❌ Cannot find main.fxml!");
            return;
        }

        FXMLLoader loader = new FXMLLoader(fxmlUrl);
        Scene scene = new Scene(loader.load(), 960, 640);

        URL cssUrl = getClass().getResource("/com/mkclinic/css/clinic.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        stage.setTitle("MK Clinic — Σύστημα Διαχείρισης");
        stage.setMinWidth(800);
        stage.setMinHeight(560);
        stage.setScene(scene);
        stage.show();
    }

    /**
     * Tries multiple strategies to find the project root
     * where the data/ folder lives.
     */
    private String findBaseDir() {
        // Strategy 1: working directory (works when run from IntelliJ
        // with correct working dir set)
        String workingDir = System.getProperty("user.dir");
        if (new File(workingDir + File.separator + "data").exists()) {
            System.out.println("Found data/ via working directory.");
            return workingDir;
        }

        // Strategy 2: go up from working directory
        File dir = new File(workingDir);
        while (dir != null) {
            File dataDir = new File(dir, "data");
            if (dataDir.exists() && dataDir.isDirectory()) {
                System.out.println("Found data/ by traversing up: " + dir.getAbsolutePath());
                return dir.getAbsolutePath();
            }
            dir = dir.getParentFile();
        }

        // Strategy 3: hardcoded fallback — change this to your project path
        String fallback = "C:\\Users\\mixka\\IdeaProjects\\CN5004_Projectnew";
        System.out.println("Using hardcoded fallback: " + fallback);
        return fallback;
    }

    public static ClinicService getService() {
        return clinicService;
    }

    public static void main(String[] args) {
        launch(args);
    }
}