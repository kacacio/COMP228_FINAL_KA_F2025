package application;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

public class Main extends Application {

    private TextField fullNameField;
    private TextField contactField;
    private ComboBox<String> educationCombo;
    private DatePicker datePicker;
    private TextField salaryField;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {

        ImageView logoView = new ImageView(new Image(
                getClass().getResourceAsStream("/resources/logo.png")));
        logoView.setFitHeight(80);
        logoView.setPreserveRatio(true);

        Label fullNameLabel = new Label("Full Name:");
        fullNameField = new TextField();

        Label contactLabel = new Label("Contact Number:");
        contactField = new TextField();

        Label educationLabel = new Label("Highest Education:");
        educationCombo = new ComboBox<>();
        educationCombo.getItems().addAll("Masters", "Bachelors", "College Diploma");

        Label dateLabel = new Label("Application Date:");
        datePicker = new DatePicker();

        Label salaryLabel = new Label("Salary:");
        salaryField = new TextField();

        Button submitButton = new Button("Submit Application");
        submitButton.setOnAction(e -> handleSubmit());

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.TOP_CENTER);
        grid.setPadding(new Insets(20));
        grid.setHgap(10);
        grid.setVgap(10);

        grid.add(logoView, 0, 0, 2, 1);

        grid.add(fullNameLabel, 0, 1);
        grid.add(fullNameField, 1, 1);

        grid.add(contactLabel, 0, 2);
        grid.add(contactField, 1, 2);

        grid.add(educationLabel, 0, 3);
        grid.add(educationCombo, 1, 3);

        grid.add(dateLabel, 0, 4);
        grid.add(datePicker, 1, 4);

        grid.add(salaryLabel, 0, 5);
        grid.add(salaryField, 1, 5);

        grid.add(submitButton, 0, 6, 2, 1);

        Scene scene = new Scene(grid, 500, 400);
        primaryStage.setTitle("Employment Application Form");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void handleSubmit() {

        String fullName = fullNameField.getText().trim();
        String contact = contactField.getText().trim();
        String education = educationCombo.getValue();
        LocalDate date = datePicker.getValue();
        String salaryText = salaryField.getText().trim();

        if (!validateFullName(fullName)) {
            showError("Full name must be letters and spaces only, up to 50 characters.");
            return;
        }

        if (!validateContact(contact)) {
            showError("Contact number must be exactly 10 digits.");
            return;
        }

        if (education == null || education.isEmpty()) {
            showError("Please select the highest education.");
            return;
        }

        if (date == null) {
            showError("Please select an application date.");
            return;
        }

        if (!validateSalary(salaryText)) {
            showError("Salary must be up to 8 digits before the decimal and 2 digits after, like 12345678.50");
            return;
        }

        double salaryValue = Double.parseDouble(salaryText);

        try (Connection conn = DBUtil.getConnection()) {

            String applicantSql = "INSERT INTO ApplicantTable(full_name, contact_number, highest_education) VALUES (?, ?, ?)";
            PreparedStatement applicantStmt = conn.prepareStatement(applicantSql, PreparedStatement.RETURN_GENERATED_KEYS);
            applicantStmt.setString(1, fullName);
            applicantStmt.setString(2, contact);
            applicantStmt.setString(3, education);
            applicantStmt.executeUpdate();

            ResultSet rs = applicantStmt.getGeneratedKeys();
            int applicantId = -1;
            if (rs.next()) {
                applicantId = rs.getInt(1);
            }

            rs.close();
            applicantStmt.close();

            if (applicantId == -1) {
                showError("Failed to retrieve applicant ID.");
                return;
            }

            String appSql = "INSERT INTO EmploymentApplication(applicant_id, application_date, expected_salary) VALUES (?, ?, ?)";
            PreparedStatement appStmt = conn.prepareStatement(appSql);
            appStmt.setInt(1, applicantId);
            appStmt.setDate(2, java.sql.Date.valueOf(date));
            appStmt.setDouble(3, salaryValue);
            appStmt.executeUpdate();
            appStmt.close();

            showInfo("Application submitted successfully!");

            fullNameField.clear();
            contactField.clear();
            educationCombo.setValue(null);
            datePicker.setValue(null);
            salaryField.clear();

        } catch (SQLException ex) {
            ex.printStackTrace();
            showError("Database error: " + ex.getMessage());
        }
    }

    private boolean validateFullName(String fullName) {
        if (fullName.isEmpty()) return false;
        if (fullName.length() > 50) return false;
        return fullName.matches("[A-Za-z ]+");
    }

    private boolean validateContact(String contact) {
        return contact.matches("\\d{10}");
    }

    private boolean validateSalary(String salary) {
        return salary.matches("\\d{1,8}\\.\\d{2}");
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Validation Error");
        alert.setHeaderText("Invalid Input");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText("Operation Successful");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
