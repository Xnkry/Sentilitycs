package com.sentilitycs.controller;
import com.sentilitycs.auth.AuthService;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
public final class AuthController {
    private boolean register;
    private int failures;
    private long retryAfter;
    public Parent createView(Consumer<AuthService.User> onSuccess) {
        Label brand=new Label("◈  sentilytics"); brand.getStyleClass().add("brand");
        Label title=new Label("Welcome back"); title.getStyleClass().add("page-title");
        Label subtitle=new Label("Sign in to explore your review intelligence."); subtitle.getStyleClass().add("muted");
        TextField name=new TextField(); name.setPromptText("Full name"); name.setVisible(false); name.setManaged(false);
        TextField email=new TextField(); email.setPromptText("Email address");
        PasswordField password=new PasswordField(); password.setPromptText("Password");
        PasswordField confirmation=new PasswordField(); confirmation.setPromptText("Confirm password"); confirmation.setVisible(false); confirmation.setManaged(false);
        Label message=new Label(); message.setWrapText(true); message.getStyleClass().add("error");
        Button submit=new Button("Sign in"); submit.getStyleClass().add("primary"); submit.setMaxWidth(Double.MAX_VALUE); submit.setDefaultButton(true);
        Hyperlink toggle=new Hyperlink("New here? Create an account");
        toggle.setOnAction(e -> {register=!register; name.setVisible(register); name.setManaged(register); confirmation.setVisible(register); confirmation.setManaged(register); title.setText(register?"Create your account":"Welcome back"); subtitle.setText(register?"Use a password with at least 12 characters.":"Sign in to explore your review intelligence."); submit.setText(register?"Create account":"Sign in"); toggle.setText(register?"Already registered? Sign in":"New here? Create an account"); message.setText(""); password.clear(); confirmation.clear();});
        submit.setOnAction(e -> {
            if(System.currentTimeMillis()<retryAfter) {message.setText("Please wait a moment before trying again."); return;}
            if(register && !password.getText().equals(confirmation.getText())) {message.setText("Passwords do not match."); return;}
            boolean creating=register; String displayName=name.getText(),address=email.getText(),secret=password.getText();
            submit.setDisable(true); toggle.setDisable(true); message.setText("Connecting…");
            CompletableFuture.supplyAsync(() -> {
                try {return new AuthService().authenticate(creating,displayName,address,secret);}
                catch(Exception error) {throw new java.util.concurrent.CompletionException(error);}
            }).whenComplete((user,error) -> Platform.runLater(() -> {
                submit.setDisable(false); toggle.setDisable(false); password.clear(); confirmation.clear();
                if(error==null) {onSuccess.accept(user); return;}
                Throwable cause=error.getCause();
                message.setText(cause instanceof IllegalArgumentException?cause.getMessage():"Cannot connect to the account database. Check MariaDB and SENTILYTICS_DB_URL / USER / PASSWORD, then retry.");
                failures++; if(failures>=5) retryAfter=System.currentTimeMillis()+30_000;
            }));
        });
        VBox card=new VBox(18,brand,title,subtitle,name,email,password,confirmation,submit,toggle,message); card.getStyleClass().add("auth-card"); card.setMaxWidth(460); card.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane root=new StackPane(card); root.getStyleClass().add("root-shell"); root.setAlignment(Pos.CENTER); return root;
    }
}
