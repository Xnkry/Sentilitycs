package com.sentilitycs;
import com.sentilitycs.controller.*;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
public class Main extends Application {
    private Scene scene;
    @Override public void start(Stage stage) {
        scene=new Scene(new javafx.scene.layout.StackPane(),1380,900);
        scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
        showLogin(); stage.setTitle("Sentilytics · IMDb Review Intelligence");
        stage.setMinWidth(1000); stage.setMinHeight(720); stage.setScene(scene); stage.show();
    }
    private void showLogin() {
        scene.setRoot(new AuthController().createView(user -> scene.setRoot(new DashboardController(user.name(),this::showLogin).createView())));
    }
    public static void main(String[] args) { launch(args); }
}
