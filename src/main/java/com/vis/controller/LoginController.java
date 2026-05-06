package com.vis.controller;

import com.vis.model.Session;
import com.vis.model.User;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;


public class LoginController implements Initializable {

    @FXML private TextField        txtUsername;
    @FXML private PasswordField    txtPassword;
    @FXML private ComboBox<String> cmbRole;
    @FXML private Label            lblError;
    @FXML private Button           btnLogin;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cmbRole.getItems().addAll(
                "🛡  Admin",
                "🚔  Officer",
                "🔧  Technician",
                "👤  Receptionist"
        );
        cmbRole.getSelectionModel().selectFirst();

        txtUsername.setOnAction(e -> cmbRole.requestFocus());
        txtPassword.setOnAction(e -> onLogin());
        lblError.setVisible(false);
    }

    @FXML
    private void onLogin() {
        String username     = txtUsername.getText().trim();
        String selectedRole = cmbRole.getValue();

        if (username.isEmpty()) {
            showError("Please enter your name or username.");
            shake(txtUsername);
            return;
        }

        if (selectedRole == null || selectedRole.isBlank()) {
            showError("Please select a role.");
            shake(cmbRole);
            return;
        }

        // Password optional
        String password = txtPassword.getText().trim();
        if (password.isEmpty()) password = username;

        String role     = mapRole(selectedRole);
        String fullName = toTitleCase(username);


        User user = new User(0, username.toLowerCase(), password, role, fullName);
        Session.getInstance().login(user);

        openMainWindow();
    }

    private String mapRole(String display) {
        if (display.contains("Admin"))        return "ADMIN";
        if (display.contains("Officer"))      return "OFFICER";
        if (display.contains("Technician"))   return "TECHNICIAN";
        if (display.contains("Receptionist")) return "RECEPTIONIST";
        return "ADMIN";
    }

    private String toTitleCase(String input) {
        String[] words = input.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty())
                sb.append(Character.toUpperCase(w.charAt(0)))
                        .append(w.substring(1).toLowerCase())
                        .append(" ");
        }
        return sb.toString().trim();
    }

    private void openMainWindow() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/vis/view/HelloView.fxml"));
            Scene scene = new Scene(loader.load(), 1100, 720);
            scene.getStylesheets().add(
                    getClass().getResource("/com/vis/view/styles.css").toExternalForm());

            Stage stage = (Stage) btnLogin.getScene().getWindow();
            stage.setTitle("Vehicle Identification System — "
                    + Session.getInstance().getCurrentUser().getFullName()
                    + "  [" + Session.getInstance().getCurrentUser().getRole() + "]");
            stage.setResizable(true);
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            showError("Failed to load: " + e.getMessage());
            btnLogin.setDisable(false);
            btnLogin.setText("Sign In");
        }
    }

    private void showError(String msg) {
        lblError.setText(msg);
        lblError.setVisible(true);
        FadeTransition ft = new FadeTransition(Duration.millis(300), lblError);
        ft.setFromValue(0); ft.setToValue(1); ft.play();
    }

    private void shake(javafx.scene.Node node) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(60), node);
        tt.setFromX(0); tt.setByX(10); tt.setCycleCount(4);
        tt.setAutoReverse(true); tt.play();
    }
}