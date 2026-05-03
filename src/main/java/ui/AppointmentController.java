package com.mkclinic.ui;

import com.mkclinic.MainApp;
import com.mkclinic.model.Appointment;
import com.mkclinic.model.Doctor;
import com.mkclinic.model.Patient;
import com.mkclinic.service.ClinicService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class AppointmentController implements Initializable {

    @FXML private TableView<Appointment>            appointmentTable;
    @FXML private TableColumn<Appointment, Integer> colId;
    @FXML private TableColumn<Appointment, String>  colDate;
    @FXML private TableColumn<Appointment, String>  colTime;
    @FXML private TableColumn<Appointment, String>  colPatient;
    @FXML private TableColumn<Appointment, String>  colDoctor;
    @FXML private TableColumn<Appointment, String>  colStatus;
    @FXML private TableColumn<Appointment, String>  colNotes;

    @FXML private DatePicker        datePicker;
    @FXML private ComboBox<String>  timeCombo;
    @FXML private ComboBox<Doctor>  doctorCombo;
    @FXML private ComboBox<Patient> patientCombo;
    @FXML private HBox              formRow;

    @FXML private Label  statToday;
    @FXML private Label  statPending;
    @FXML private Label  dateLabel;
    @FXML private Button tabAll;
    @FXML private Button tabToday;
    @FXML private Button tabWeek;
    @FXML private Button tabCompleted;
    @FXML private Button tabCancelled;
    @FXML private Label  tablePlaceholder;

    private ClinicService service;
    private ObservableList<Appointment> allAppointments;
    private FilteredList<Appointment>   filteredAppointments;
    private LocalDate selectedFilterDate = null;

    private static final String[][] DOCTOR_COLORS = {
            {"#dbeafe", "#1e40af"},
            {"#d1fae5", "#065f46"},
            {"#fef3c7", "#92400e"},
            {"#fce7f3", "#9d174d"},
            {"#ede9fe", "#4c1d95"},
            {"#cffafe", "#164e63"},
            {"#ffedd5", "#9a3412"},
            {"#fce7f3", "#831843"},
            {"#ccfbf1", "#134e4a"},
            {"#e0e7ff", "#3730a3"},
    };

    private final Map<Integer, Integer> doctorColorIndex = new HashMap<>();
    private static final List<LocalTime> ALL_SLOTS = generateSlots();
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        service = MainApp.getService();
        buildDoctorColorMap();
        setupTable();
        setupForm();
        loadData();
        updateTopBar();
    }

    // ── Color map ─────────────────────────────────────────────────────────────

    private void buildDoctorColorMap() {
        List<Doctor> doctors = service.getAllDoctors();
        for (int i = 0; i < doctors.size(); i++) {
            doctorColorIndex.put(doctors.get(i).getId(), i);
        }
    }

    private String[] colorsForDoctor(int doctorId) {
        int idx = doctorColorIndex.getOrDefault(doctorId, 0);
        return DOCTOR_COLORS[idx % DOCTOR_COLORS.length];
    }

    // ── Time slots ────────────────────────────────────────────────────────────

    private static List<LocalTime> generateSlots() {
        List<LocalTime> slots = new ArrayList<>();
        LocalTime t = LocalTime.of(8, 0);
        while (!t.isAfter(LocalTime.of(20, 0))) {
            slots.add(t);
            t = t.plusMinutes(30);
        }
        return slots;
    }

    @FXML
    private void onDateOrDoctorChanged() {
        refreshTimeSlots();
        LocalDate picked = datePicker.getValue();
        if (picked != null) {
            selectedFilterDate = picked;
            tabAll.getStyleClass().remove("active");
            tabToday.getStyleClass().remove("active");
            tabWeek.getStyleClass().remove("active");
            tabCompleted.getStyleClass().remove("active");
            tabCancelled.getStyleClass().remove("active");
            filteredAppointments.setPredicate(
                    a -> a.getDate().equals(picked)
                            && a.getStatus() == Appointment.Status.CONFIRMED);
        }
    }

    private void refreshTimeSlots() {
        LocalDate date    = datePicker.getValue();
        Doctor    doctor  = doctorCombo.getValue();
        Patient   patient = patientCombo.getValue();

        Set<LocalTime> blocked = new HashSet<>();
        if (date != null && doctor != null)
            blocked.addAll(
                    service.getBookedTimesForDoctor(doctor.getId(), date));
        if (date != null && patient != null)
            blocked.addAll(
                    service.getBookedTimesForPatient(patient.getId(), date));

        String previousValue = timeCombo.getValue();

        timeCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null); setDisable(false); setOpacity(1.0);
                    return;
                }
                setText(item);
                boolean isBlocked = blocked.contains(LocalTime.parse(item));
                setDisable(isBlocked);
                setOpacity(isBlocked ? 0.35 : 1.0);
                setStyle(isBlocked
                        ? "-fx-text-fill: #94a3b8;"
                        : "-fx-text-fill: #0f172a;");
            }
        });

        timeCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Επιλέξτε" : item);
            }
        });

        ObservableList<String> items = FXCollections.observableArrayList();
        ALL_SLOTS.forEach(slot -> items.add(slot.toString()));
        timeCombo.setItems(items);

        if (previousValue != null &&
                !blocked.contains(LocalTime.parse(previousValue))) {
            timeCombo.setValue(previousValue);
        }
    }

    // ── Table setup ───────────────────────────────────────────────────────────

    private void setupTable() {
        appointmentTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        colId.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
            }
        });

        colDate.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getDate().format(DATE_FMT)));

        colTime.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getTime().toString()));

        colPatient.setCellValueFactory(data -> {
            String name = service
                    .getPatientById(data.getValue().getPatientId())
                    .map(Patient::getFullName).orElse("—");
            return new SimpleStringProperty(name);
        });

        colDoctor.setCellValueFactory(data -> {
            String name = service
                    .getDoctorById(data.getValue().getDoctorId())
                    .map(Doctor::getName).orElse("—");
            return new SimpleStringProperty(name);
        });

        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null ||
                        getTableRow().getItem() == null) {
                    setGraphic(null); return;
                }
                Appointment a = (Appointment) getTableRow().getItem();
                Label badge = new Label();
                badge.getStyleClass().add("badge");
                switch (a.getStatus()) {
                    case CONFIRMED -> {
                        badge.setText("Επιβεβαιωμένο");
                        badge.getStyleClass().add("badge-confirmed");
                    }
                    case PENDING -> {
                        badge.setText("Εκκρεμεί");
                        badge.getStyleClass().add("badge-pending");
                    }
                    case CANCELLED -> {
                        badge.setText("Ακυρωμένο");
                        badge.getStyleClass().add("badge-cancelled");
                    }
                    case COMPLETED -> {
                        badge.setText("Ολοκληρώθηκε");
                        badge.getStyleClass().add("badge-completed");
                    }
                }
                setGraphic(badge);
                setText(null);
            }
        });

        // ── Notes column ──────────────────────────────────────────────────────
        colNotes.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getNotes()));

        colNotes.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label lbl = new Label(item);
                lbl.setStyle(
                        "-fx-text-fill: #64748b; -fx-font-size: 11px;");
                Tooltip tooltip = new Tooltip(item);
                tooltip.setWrapText(true);
                tooltip.setMaxWidth(300);
                Tooltip.install(lbl, tooltip);
                setGraphic(lbl);
                setText(null);
            }
        });

        // ── Double-click για σημειώσεις ───────────────────────────────────────
        appointmentTable.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                Appointment selected = appointmentTable
                        .getSelectionModel().getSelectedItem();
                if (selected != null) editNotes(selected);
            }
        });

        // ── Row colors ────────────────────────────────────────────────────────
        appointmentTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Appointment item, boolean empty) {
                super.updateItem(item, empty);
                setStyle("");
                getStyleClass().remove("row-conflict");

                if (item == null || empty) return;

                switch (item.getStatus()) {
                    case COMPLETED ->
                            setStyle("-fx-background-color: #f0fdf4;");
                    case CANCELLED ->
                            setStyle("-fx-background-color: #fef2f2;" +
                                    "-fx-opacity: 0.8;");
                    case CONFIRMED, PENDING -> {
                        String[] colors = colorsForDoctor(item.getDoctorId());
                        setStyle("-fx-background-color: " + colors[0] + ";");
                        if (allAppointments != null) {
                            boolean conflict = allAppointments.stream()
                                    .filter(a ->
                                            a.getDoctorId() == item.getDoctorId()
                                                    && a.getDate().equals(item.getDate())
                                                    && a.getTime().equals(item.getTime())
                                                    && a.getId() != item.getId()
                                                    && a.getStatus() ==
                                                    Appointment.Status.CONFIRMED)
                                    .findAny().isPresent();
                            if (conflict) {
                                getStyleClass().add("row-conflict");
                                setStyle("");
                            }
                        }
                    }
                }
            }
        });
    }

    // ── Form setup ────────────────────────────────────────────────────────────

    private void setupForm() {
        datePicker.setValue(LocalDate.now());
        doctorCombo.setItems(
                FXCollections.observableArrayList(service.getAllDoctors()));
        patientCombo.setItems(
                FXCollections.observableArrayList(service.getAllPatients()));
        refreshTimeSlots();
    }

    // ── Load ──────────────────────────────────────────────────────────────────

    private void loadData() {
        List<Appointment> sorted = service.getAllAppointments().stream()
                .sorted(Comparator
                        .comparing(Appointment::getDate)
                        .thenComparing(Appointment::getTime))
                .toList();

        allAppointments = FXCollections.observableArrayList(sorted);

        if (selectedFilterDate != null) {
            final LocalDate fd = selectedFilterDate;
            filteredAppointments = new FilteredList<>(allAppointments,
                    a -> a.getDate().equals(fd)
                            && a.getStatus() == Appointment.Status.CONFIRMED);
        } else {
            filteredAppointments = new FilteredList<>(allAppointments,
                    a -> a.getStatus() == Appointment.Status.CONFIRMED
                            || a.getStatus() == Appointment.Status.PENDING);
        }

        appointmentTable.setItems(filteredAppointments);
    }

    private void updateTopBar() {
        long todayCount = service.getAllAppointments().stream()
                .filter(a -> a.getDate().equals(LocalDate.now()))
                .filter(a -> a.getStatus() == Appointment.Status.CONFIRMED)
                .count();
        long pendingCount = service.getAllAppointments().stream()
                .filter(a -> a.getStatus() == Appointment.Status.PENDING)
                .count();
        statToday.setText(todayCount + " σήμερα");
        statPending.setText(pendingCount + " εκκρεμεί");
        dateLabel.setText(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE d MMMM yyyy",
                        new Locale("el", "GR"))));
    }

    // ── Filter tabs ───────────────────────────────────────────────────────────

    @FXML private void filterAll() {
        setActiveTab(tabAll);
        selectedFilterDate = null;
        showForm(true);
        filteredAppointments.setPredicate(
                a -> a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING);
    }

    @FXML private void filterToday() {
        setActiveTab(tabToday);
        selectedFilterDate = LocalDate.now();
        showForm(true);
        filteredAppointments.setPredicate(
                a -> a.getDate().equals(LocalDate.now())
                        && (a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING));
    }

    @FXML private void filterWeek() {
        setActiveTab(tabWeek);
        selectedFilterDate = null;
        showForm(true);
        LocalDate start = LocalDate.now();
        LocalDate end   = start.plusDays(7);
        filteredAppointments.setPredicate(
                a -> !a.getDate().isBefore(start)
                        && !a.getDate().isAfter(end)
                        && (a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING));
    }

    @FXML private void filterCompleted() {
        setActiveTab(tabCompleted);
        selectedFilterDate = null;
        showForm(false);
        filteredAppointments.setPredicate(
                a -> a.getStatus() == Appointment.Status.COMPLETED);
    }

    @FXML private void filterCancelled() {
        setActiveTab(tabCancelled);
        selectedFilterDate = null;
        showForm(false);
        filteredAppointments.setPredicate(
                a -> a.getStatus() == Appointment.Status.CANCELLED);
    }

    private void showForm(boolean show) {
        formRow.setVisible(show);
        formRow.setManaged(show);
    }

    private void setActiveTab(Button active) {
        tabAll.getStyleClass().remove("active");
        tabToday.getStyleClass().remove("active");
        tabWeek.getStyleClass().remove("active");
        tabCompleted.getStyleClass().remove("active");
        tabCancelled.getStyleClass().remove("active");
        if (!active.getStyleClass().contains("active"))
            active.getStyleClass().add("active");
    }

    // ── Book ──────────────────────────────────────────────────────────────────

    @FXML
    private void bookAppointment() {
        LocalDate date    = datePicker.getValue();
        String    timeStr = timeCombo.getValue();
        Doctor    doctor  = doctorCombo.getValue();
        Patient   patient = patientCombo.getValue();

        if (date == null || timeStr == null ||
                doctor == null || patient == null) {
            DialogHelper.showWarning("MK Clinic",
                    "Ελλιπή στοιχεία",
                    "Παρακαλώ συμπληρώστε όλα τα πεδία.");
            return;
        }

        try {
            LocalTime time = LocalTime.parse(timeStr);
            service.bookAppointment(
                    patient.getId(), doctor.getId(), date, time);
            loadData();
            updateTopBar();
            refreshTimeSlots();
            clearForm();
            java.awt.Toolkit.getDefaultToolkit().beep();
            DialogHelper.showAutoClose(
                    "Ραντεβού Κλείστηκε ✓",
                    patient.getFullName() + "\n" +
                            doctor.getName() + "\n" +
                            date.format(DATE_FMT) + "  " + time, 3);
        } catch (IllegalStateException e) {
            DialogHelper.showError("MK Clinic",
                    "Σύγκρουση Ραντεβού", e.getMessage());
        } catch (Exception e) {
            DialogHelper.showError("MK Clinic",
                    "Σφάλμα", "Αδυναμία αποθήκευσης: " + e.getMessage());
        }
    }

    // ── Cancel ────────────────────────────────────────────────────────────────

    @FXML
    private void cancelAppointment() {
        Appointment selected = appointmentTable
                .getSelectionModel().getSelectedItem();
        if (selected == null) {
            DialogHelper.showWarning("MK Clinic", "Καμία επιλογή",
                    "Παρακαλώ επιλέξτε ένα ραντεβού από τον πίνακα.");
            return;
        }

        String doctorName = service.getDoctorById(selected.getDoctorId())
                .map(Doctor::getName).orElse("—");
        String patientName = service.getPatientById(selected.getPatientId())
                .map(Patient::getFullName).orElse("—");

        DialogHelper.showConfirmation(
                "Ακύρωση Ραντεβού",
                "Ακύρωση ραντεβού\n" +
                        "Ιατρός:   " + doctorName + "\n" +
                        "Ασθενής:  " + patientName,
                "Ημερομηνία: " + selected.getDate().format(DATE_FMT) +
                        "   Ώρα: " + selected.getTime() + "\n\nΕίστε σίγουρος/η;"
        ).ifPresent(r -> {
            if (r == ButtonType.OK) {
                try {
                    service.cancelAppointment(selected.getId());
                    loadData();
                    updateTopBar();
                    refreshTimeSlots();
                } catch (Exception e) {
                    DialogHelper.showError("MK Clinic",
                            "Σφάλμα", e.getMessage());
                }
            }
        });
    }

    // ── Complete ──────────────────────────────────────────────────────────────

    @FXML
    private void completeAppointment() {
        Appointment selected = appointmentTable
                .getSelectionModel().getSelectedItem();
        if (selected == null) {
            DialogHelper.showWarning("MK Clinic", "Καμία επιλογή",
                    "Παρακαλώ επιλέξτε ένα ραντεβού από τον πίνακα.");
            return;
        }

        String doctorName = service.getDoctorById(selected.getDoctorId())
                .map(Doctor::getName).orElse("—");
        String patientName = service.getPatientById(selected.getPatientId())
                .map(Patient::getFullName).orElse("—");

        DialogHelper.showConfirmation(
                "Ολοκλήρωση Ραντεβού",
                "Ολοκλήρωση ραντεβού\n" +
                        "Ιατρός:   " + doctorName + "\n" +
                        "Ασθενής:  " + patientName,
                "Ημερομηνία: " + selected.getDate().format(DATE_FMT) +
                        "   Ώρα: " + selected.getTime() +
                        "\n\nΤο ραντεβού θα μεταφερθεί στο ιστορικό.\nΕίστε σίγουρος/η;"
        ).ifPresent(r -> {
            if (r == ButtonType.OK) {
                try {
                    service.completeAppointment(selected.getId());
                    loadData();
                    updateTopBar();
                    refreshTimeSlots();
                } catch (Exception e) {
                    DialogHelper.showError("MK Clinic",
                            "Σφάλμα", e.getMessage());
                }
            }
        });
    }

    // ── Edit notes ────────────────────────────────────────────────────────────

    private void editNotes(Appointment appointment) {
        String patientName = service
                .getPatientById(appointment.getPatientId())
                .map(Patient::getFullName).orElse("—");

        TextInputDialog dialog = new TextInputDialog(
                appointment.getNotes());
        dialog.setTitle("Σημειώσεις Ραντεβού");
        dialog.setHeaderText(
                patientName + "\n" +
                        appointment.getDate().format(DATE_FMT) +
                        "  " + appointment.getTime());
        dialog.setContentText("Σημείωση:");

        Stage stage = (Stage) dialog.getDialogPane()
                .getScene().getWindow();
        IconHelper.applyIcon(stage);

        dialog.showAndWait().ifPresent(notes -> {
            try {
                service.updateAppointmentNotes(
                        appointment.getId(), notes);
                loadData();
            } catch (Exception e) {
                DialogHelper.showError("MK Clinic",
                        "Σφάλμα", e.getMessage());
            }
        });
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void clearForm() {
        datePicker.setValue(LocalDate.now());
        timeCombo.setValue(null);
        doctorCombo.setValue(null);
        patientCombo.setValue(null);
    }
}