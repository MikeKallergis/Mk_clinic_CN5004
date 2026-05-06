package com.mkclinic;

import com.mkclinic.repository.AppointmentRepository;
import com.mkclinic.repository.DoctorRepository;
import com.mkclinic.repository.PatientRepository;
import com.mkclinic.service.ClinicService;
import com.mkclinic.helpers.IconHelper;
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

        // ── Εικονίδιο ─────────────────────────────────────────────────────────
        IconHelper.applyIcon(stage);

        // ── Find data/ folder ─────────────────────────────────────────────────
        String baseDir = findBaseDir();
        System.out.println("Base directory: " + baseDir);

        // ── Bootstrap ─────────────────────────────────────────────────────────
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

        // ── UI ────────────────────────────────────────────────────────────────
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

    public static ClinicService getService() { return clinicService; }

    private String findBaseDir() {
        String workingDir = System.getProperty("user.dir");
        if (new File(workingDir + File.separator + "data").exists()) {
            return workingDir;
        }
        File dir = new File(workingDir);
        while (dir != null) {
            File dataDir = new File(dir, "data");
            if (dataDir.exists() && dataDir.isDirectory()) {
                return dir.getAbsolutePath();
            }
            dir = dir.getParentFile();
        }
        return "C:\\Users\\mixka\\IdeaProjects\\CN5004_Projectnew";
    }

    public static void main(String[] args) {
        launch(args);
    }
}