package com.sentilitycs.controller;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="SENTILYTICS_TEST_UI",matches="true")
class DashboardViewTest {
    @Test void rendersChartsFiltersAndLogin() throws Exception {
        CompletableFuture<Void> result=new CompletableFuture<>();
        Platform.startup(()->{
            try {
                Stage stage=new Stage(); Scene scene=new Scene(new DashboardController("Test User",()->{}).createView(),1380,1000);
                scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm()); stage.setScene(scene); stage.show();
                scene.getRoot().applyCss(); scene.getRoot().layout();
                assertEquals(4,scene.getRoot().lookupAll(".chart").size());
                snapshot(scene,"target/dashboard-preview.png");
                ComboBox<?> ratings=(ComboBox<?>)scene.getRoot().lookupAll(".combo-box").stream().filter(node->((ComboBox<?>)node).getItems().size()==11).findFirst().orElseThrow();
                ratings.getSelectionModel().select(10);
                assertEquals(3,scene.getRoot().lookupAll(".chart").size());
                ratings.getSelectionModel().selectFirst();
                TextField search=(TextField)scene.getRoot().lookup(".text-field"); search.setText("no-such-review-xyz-123");
                scene.getRoot().applyCss(); scene.getRoot().layout();
                assertEquals(0,((TableView<?>)scene.getRoot().lookup(".table-view")).getItems().size());
                search.clear();
                scene.setRoot(new AuthController().createView(user->{})); scene.getRoot().applyCss(); scene.getRoot().layout();
                snapshot(scene,"target/login-preview.png");
                ((Hyperlink)scene.getRoot().lookup(".hyperlink")).fire();
                assertEquals(2,scene.getRoot().lookupAll(".password-field").size());
                stage.close(); result.complete(null);
            } catch(Throwable error) {result.completeExceptionally(error);}
        });
        result.get(30,TimeUnit.SECONDS); Platform.exit();
    }
    private void snapshot(Scene scene,String path) throws Exception {
        var image=scene.snapshot(null); int width=(int)image.getWidth(),height=(int)image.getHeight();
        var buffered=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<height;y++) for(int x=0;x<width;x++) buffered.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        javax.imageio.ImageIO.write(buffered,"png",new java.io.File(path));
    }
}
