package com.mkclinic.controllers;

import com.mkclinic.MainApp;
import com.mkclinic.helpers.DialogHelper;
import com.mkclinic.helpers.IconHelper;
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
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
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

    // Preview pane
    @FXML private VBox              previewPane;
    @FXML private Label             previewTitle;
    @FXML private Label             previewCount;
    @FXML private ListView<String>  previewList;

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

    private Integer filterDoctorId  = null;
    private Integer filterPatientId = null;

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
        updatePreview();
        LocalDate picked = datePicker.getValue();
        if (picked != null) {
            selectedFilterDate = picked;
            clearAllTabs();
            applyCurrentFilter();
        }
    }

    // ── Preview ───────────────────────────────────────────────────────────────

    private void updatePreview() {
        Doctor  doctor  = doctorCombo.getValue();
        Patient patient = patientCombo.getValue();

        if (doctor == null && patient == null) {
            previewPane.setVisible(false);
            previewPane.setManaged(false);
            return;
        }

        List<Appointment> upcoming;
        String title;

        if (doctor != null && patient != null) {
            // Και οι δύο επιλεγμένοι — δείξε κοινά ραντεβού
            title = doctor.getName() + " & " + patient.getFullName();
            upcoming = service.getAllAppointments().stream()
                    .filter(a -> a.getDoctorId()  == doctor.getId()
                            && a.getPatientId() == patient.getId()
                            && (a.getStatus() == Appointment.Status.CONFIRMED
                            || a.getStatus() == Appointment.Status.PENDING))
                    .sorted(Comparator.comparing(Appointment::getDate)
                            .thenComparing(Appointment::getTime))
                    .toList();
        } else if (doctor != null) {
            title = "Ραντεβού: " + doctor.getName();
            upcoming = service.getAllAppointments().stream()
                    .filter(a -> a.getDoctorId() == doctor.getId()
                            && (a.getStatus() == Appointment.Status.CONFIRMED
                            || a.getStatus() == Appointment.Status.PENDING))
                    .sorted(Comparator.comparing(Appointment::getDate)
                            .thenComparing(Appointment::getTime))
                    .limit(8)
                    .toList();
        } else {
            title = "Ραντεβού: " + patient.getFullName();
            upcoming = service.getAllAppointments().stream()
                    .filter(a -> a.getPatientId() == patient.getId()
                            && (a.getStatus() == Appointment.Status.CONFIRMED
                            || a.getStatus() == Appointment.Status.PENDING))
                    .sorted(Comparator.comparing(Appointment::getDate)
                            .thenComparing(Appointment::getTime))
                    .limit(8)
                    .toList();
        }

        previewTitle.setText(title);
        previewCount.setText(upcoming.size() + " ραντεβού");

        // Φτιάξε τα items
        ObservableList<String> items = FXCollections.observableArrayList();
        if (upcoming.isEmpty()) {
            items.add("EMPTY");
        } else {
            for (Appointment a : upcoming) {
                String patName = service
                        .getPatientById(a.getPatientId())
                        .map(Patient::getFullName).orElse("—");
                String docName = service
                        .getDoctorById(a.getDoctorId())
                        .map(Doctor::getName).orElse("—");
                items.add(
                        a.getDate().format(DATE_FMT) + "  " +
                                a.getTime() + "|" + patName + "|" + docName +
                                "|" + a.getDoctorId());
            }
        }

        // Cell factory για preview
        previewList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null); setText(null);
                    setStyle("-fx-background-color: transparent;");
                    return;
                }
                if (item.equals("EMPTY")) {
                    Label lbl = new Label("Δεν υπάρχουν επερχόμενα ραντεβού");
                    lbl.setStyle(
                            "-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
                    setGraphic(lbl); setText(null);
                    setStyle("-fx-background-color: transparent;");
                    return;
                }

                String[] parts = item.split("\\|", -1);
                if (parts.length < 4) { setText(item); return; }

                String dateTime = parts[0];
                String patName  = parts[1];
                String docName  = parts[2];
                int    docId    = Integer.parseInt(parts[3]);

                String[] colors = colorsForDoctor(docId);

                Rectangle bar = new Rectangle(3, 20);
                bar.setFill(Color.web(colors[1]));
                bar.setArcWidth(3);
                bar.setArcHeight(3);

                Label dtLbl = new Label(dateTime);
                dtLbl.setStyle(
                        "-fx-font-size: 11px;" +
                                "-fx-text-fill: #1d4ed8;" +
                                "-fx-font-weight: bold;" +
                                "-fx-min-width: 130px;");

                Label patLbl = new Label(patName);
                patLbl.setStyle(
                        "-fx-font-size: 11px; -fx-text-fill: #0f172a;");

                Label docLbl = new Label(docName);
                docLbl.setStyle(
                        "-fx-font-size: 10px; -fx-text-fill: #64748b;");

                VBox textBox = new VBox(1, patLbl, docLbl);
                HBox.setHgrow(textBox, Priority.ALWAYS);

                HBox row = new HBox(6, bar, dtLbl, textBox);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(3, 6, 3, 4));
                row.setStyle(
                        "-fx-background-color: " + colors[0] + ";" +
                                "-fx-background-radius: 4;");

                setGraphic(row); setText(null);
                setStyle("-fx-background-color: transparent;" +
                        "-fx-padding: 1 4 1 4;");
            }
        });

        previewList.setItems(items);
        previewPane.setVisible(true);
        previewPane.setManaged(true);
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

        // Patient — κλικ για φιλτράρισμα
        colPatient.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null ||
                        getTableRow().getItem() == null) {
                    setGraphic(null); setText(null); return;
                }
                Appointment a = (Appointment) getTableRow().getItem();
                String name = service
                        .getPatientById(a.getPatientId())
                        .map(Patient::getFullName).orElse("—");

                Label lbl = new Label(name);
                lbl.setStyle(
                        "-fx-font-size: 12px; -fx-text-fill: #0f172a;" +
                                "-fx-cursor: hand;");
                lbl.setOnMouseClicked(e ->
                        filterByPatient(a.getPatientId(), name));
                Tooltip.install(lbl, new Tooltip(
                        "Κλικ: εμφάνιση ραντεβού του " + name));
                setGraphic(lbl); setText(null);
            }
        });
        colPatient.setCellValueFactory(data ->
                new SimpleStringProperty(service
                        .getPatientById(data.getValue().getPatientId())
                        .map(Patient::getFullName).orElse("—")));

        // Doctor — κλικ για φιλτράρισμα + χρώμα
        colDoctor.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null ||
                        getTableRow().getItem() == null) {
                    setGraphic(null); setText(null); return;
                }
                Appointment a = (Appointment) getTableRow().getItem();
                String name = service
                        .getDoctorById(a.getDoctorId())
                        .map(Doctor::getName).orElse("—");
                String[] colors = colorsForDoctor(a.getDoctorId());

                Rectangle bar = new Rectangle(4, 18);
                bar.setFill(Color.web(colors[1]));
                bar.setArcWidth(4); bar.setArcHeight(4);

                Label lbl = new Label(name);
                lbl.setStyle(
                        "-fx-font-size: 12px; -fx-text-fill: #0f172a;" +
                                "-fx-cursor: hand;");
                lbl.setOnMouseClicked(e ->
                        filterByDoctor(a.getDoctorId(), name));
                Tooltip.install(lbl, new Tooltip(
                        "Κλικ: εμφάνιση ραντεβού του " + name));

                HBox box = new HBox(6, bar, lbl);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box); setText(null);
            }
        });
        colDoctor.setCellValueFactory(data ->
                new SimpleStringProperty(service
                        .getDoctorById(data.getValue().getDoctorId())
                        .map(Doctor::getName).orElse("—")));

        // Status badge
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
                setGraphic(badge); setText(null);
            }
        });

        // Notes
        colNotes.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getNotes()));
        colNotes.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(null); setGraphic(null); return;
                }
                Label lbl = new Label(item);
                lbl.setStyle(
                        "-fx-text-fill: #64748b; -fx-font-size: 11px;");
                Tooltip tip = new Tooltip(item);
                tip.setWrapText(true);
                tip.setMaxWidth(300);
                Tooltip.install(lbl, tip);
                setGraphic(lbl); setText(null);
            }
        });

        // Double-click → edit notes
        appointmentTable.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                Appointment sel = appointmentTable
                        .getSelectionModel().getSelectedItem();
                if (sel != null) editNotes(sel);
            }
        });

        // Row colors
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

    // ── Filter by doctor/patient ──────────────────────────────────────────────

    private void filterByDoctor(int doctorId, String doctorName) {
        filterDoctorId  = doctorId;
        filterPatientId = null;
        selectedFilterDate = null;
        clearAllTabs();
        showForm(false);
        statToday.setText("📋 " + doctorName);
        statPending.setText("Κλικ 'Όλα' για επαναφορά");
        filteredAppointments.setPredicate(
                a -> a.getDoctorId() == doctorId
                        && (a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING));
    }

    private void filterByPatient(int patientId, String patientName) {
        filterPatientId = patientId;
        filterDoctorId  = null;
        selectedFilterDate = null;
        clearAllTabs();
        showForm(false);
        statToday.setText("👤 " + patientName);
        statPending.setText("Κλικ 'Όλα' για επαναφορά");
        filteredAppointments.setPredicate(
                a -> a.getPatientId() == patientId
                        && (a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING));
    }

    private void clearAllTabs() {
        tabAll.getStyleClass().remove("active");
        tabToday.getStyleClass().remove("active");
        tabWeek.getStyleClass().remove("active");
        tabCompleted.getStyleClass().remove("active");
        tabCancelled.getStyleClass().remove("active");
    }

    private void applyCurrentFilter() {
        if (filterDoctorId != null) {
            final int did = filterDoctorId;
            filteredAppointments.setPredicate(
                    a -> a.getDoctorId() == did
                            && (a.getStatus() == Appointment.Status.CONFIRMED
                            || a.getStatus() == Appointment.Status.PENDING));
        } else if (filterPatientId != null) {
            final int pid = filterPatientId;
            filteredAppointments.setPredicate(
                    a -> a.getPatientId() == pid
                            && (a.getStatus() == Appointment.Status.CONFIRMED
                            || a.getStatus() == Appointment.Status.PENDING));
        } else if (selectedFilterDate != null) {
            final LocalDate fd = selectedFilterDate;
            filteredAppointments.setPredicate(
                    a -> a.getDate().equals(fd)
                            && (a.getStatus() == Appointment.Status.CONFIRMED
                            || a.getStatus() == Appointment.Status.PENDING));
        }
    }

    // ── Form setup ────────────────────────────────────────────────────────────

    private void setupForm() {
        datePicker.setValue(LocalDate.now());
        doctorCombo.setItems(
                FXCollections.observableArrayList(service.getAllDoctors()));
        patientCombo.setItems(
                FXCollections.observableArrayList(service.getAllPatients()));

        // Listeners για preview
        doctorCombo.valueProperty().addListener(
                (obs, old, nv) -> {
                    refreshTimeSlots();
                    updatePreview();
                });
        patientCombo.valueProperty().addListener(
                (obs, old, nv) -> {
                    refreshTimeSlots();
                    updatePreview();
                });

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
        filteredAppointments = new FilteredList<>(allAppointments,
                a -> a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING);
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
        filterDoctorId  = null;
        filterPatientId = null;
        selectedFilterDate = null;
        showForm(true);
        updateTopBar();
        filteredAppointments.setPredicate(
                a -> a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING);
    }

    @FXML private void filterToday() {
        setActiveTab(tabToday);
        filterDoctorId = null; filterPatientId = null;
        selectedFilterDate = LocalDate.now();
        showForm(true);
        filteredAppointments.setPredicate(
                a -> a.getDate().equals(LocalDate.now())
                        && (a.getStatus() == Appointment.Status.CONFIRMED
                        || a.getStatus() == Appointment.Status.PENDING));
    }

    @FXML private void filterWeek() {
        setActiveTab(tabWeek);
        filterDoctorId = null; filterPatientId = null;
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
        filterDoctorId = null; filterPatientId = null;
        selectedFilterDate = null;
        showForm(false);
        filteredAppointments.setPredicate(
                a -> a.getStatus() == Appointment.Status.COMPLETED);
    }

    @FXML private void filterCancelled() {
        setActiveTab(tabCancelled);
        filterDoctorId = null; filterPatientId = null;
        selectedFilterDate = null;
        showForm(false);
        filteredAppointments.setPredicate(
                a -> a.getStatus() == Appointment.Status.CANCELLED);
    }

    private void showForm(boolean show) {
        formRow.setVisible(show);
        formRow.setManaged(show);
        if (!show) {
            previewPane.setVisible(false);
            previewPane.setManaged(false);
        }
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
            filterDoctorId  = null;
            filterPatientId = null;
            loadData();
            updateTopBar();
            refreshTimeSlots();
            clearForm();
            setActiveTab(tabAll);
            showForm(true);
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
                    "Σφάλμα", e.getMessage());
        }
    }

    // ── Cancel ────────────────────────────────────────────────────────────────

    @FXML
    private void cancelAppointment() {
        Appointment sel = appointmentTable
                .getSelectionModel().getSelectedItem();
        if (sel == null) {
            DialogHelper.showWarning("MK Clinic", "Καμία επιλογή",
                    "Παρακαλώ επιλέξτε ένα ραντεβού.");
            return;
        }
        String doctorName = service.getDoctorById(sel.getDoctorId())
                .map(Doctor::getName).orElse("—");
        String patientName = service.getPatientById(sel.getPatientId())
                .map(Patient::getFullName).orElse("—");

        DialogHelper.showConfirmation(
                "Ακύρωση Ραντεβού",
                "Ακύρωση ραντεβού\nΙατρός: " + doctorName +
                        "\nΑσθενής: " + patientName,
                "Ημερομηνία: " + sel.getDate().format(DATE_FMT) +
                        "  Ώρα: " + sel.getTime() + "\n\nΕίστε σίγουρος/η;"
        ).ifPresent(r -> {
            if (r == ButtonType.OK) {
                try {
                    service.cancelAppointment(sel.getId());
                    loadData(); updateTopBar(); refreshTimeSlots();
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
        Appointment sel = appointmentTable
                .getSelectionModel().getSelectedItem();
        if (sel == null) {
            DialogHelper.showWarning("MK Clinic", "Καμία επιλογή",
                    "Παρακαλώ επιλέξτε ένα ραντεβού.");
            return;
        }
        String doctorName = service.getDoctorById(sel.getDoctorId())
                .map(Doctor::getName).orElse("—");
        String patientName = service.getPatientById(sel.getPatientId())
                .map(Patient::getFullName).orElse("—");

        DialogHelper.showConfirmation(
                "Ολοκλήρωση Ραντεβού",
                "Ολοκλήρωση ραντεβού\nΙατρός: " + doctorName +
                        "\nΑσθενής: " + patientName,
                "Ημερομηνία: " + sel.getDate().format(DATE_FMT) +
                        "  Ώρα: " + sel.getTime() +
                        "\n\nΤο ραντεβού θα μεταφερθεί στο ιστορικό.\nΕίστε σίγουρος/η;"
        ).ifPresent(r -> {
            if (r == ButtonType.OK) {
                try {
                    service.completeAppointment(sel.getId());
                    loadData(); updateTopBar(); refreshTimeSlots();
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
        dialog.setHeaderText(patientName + "\n" +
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

        String prev = timeCombo.getValue();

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
        ALL_SLOTS.forEach(s -> items.add(s.toString()));
        timeCombo.setItems(items);

        if (prev != null && !blocked.contains(LocalTime.parse(prev)))
            timeCombo.setValue(prev);
    }

    private void clearForm() {
        datePicker.setValue(LocalDate.now());
        timeCombo.setValue(null);
        doctorCombo.setValue(null);
        patientCombo.setValue(null);
        previewPane.setVisible(false);
        previewPane.setManaged(false);
    }
}