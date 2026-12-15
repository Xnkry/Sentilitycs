package com.sentilitycs.controller;

import com.sentilitycs.data.ReviewData;
import com.sentilitycs.data.ReviewData.Review;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DashboardController {
    private final List<Review> all = new ArrayList<>();
    private List<Review> visible = List.of();
    private int total;
    private final Label status = label("", "muted");
    private final Label count = label("", "muted");
    private final TextField search = new TextField();
    private final ComboBox<String> sentiment = new ComboBox<>();
    private final ComboBox<String> rating = new ComboBox<>();
    private final TableView<Review> table = new TableView<>();
    private final HBox metrics = new HBox(16);
    private final VBox distribution = new VBox(7);
    private final VBox breakdown = new VBox(15);
    private final VBox normal = new VBox(10);
    private final VBox scatter = new VBox(10);
    private final String userName;
    private final Runnable signOut;
    public DashboardController(String userName, Runnable signOut) { this.userName=userName; this.signOut=signOut; }
    private final Button more = new Button("Load next 100");
    private final Label scope = label("", "eyebrow");

    public Parent createView() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-shell");
        VBox rail = new VBox(28);
        rail.getStyleClass().add("rail"); rail.setPrefWidth(190);
        Label logo = label("◈  sentilytics", "brand");
        Label nav = label("▦   Overview", "nav-active"); nav.setMaxWidth(Double.MAX_VALUE);
        VBox source = new VBox(10, label("DATA SOURCE", "eyebrow"), label("IMDb Collection", "source-title"), label("Hugging Face\ngetGO007", "muted"));
        Region spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS);
        rail.getChildren().addAll(logo, label("WORKSPACE", "eyebrow"), nav, spacer, source, label("REVIEW INTELLIGENCE\nv1.0", "eyebrow"));
        Button logout = new Button("Sign out"); logout.getStyleClass().add("secondary"); logout.setOnAction(e -> signOut.run());
        Label account=label(userName,"muted"); account.setWrapText(true); rail.getChildren().addAll(account,logout);
        root.setLeft(rail);
        VBox content = new VBox(23); content.setPadding(new Insets(30,32,30,32));
        HBox heading = new HBox(20); heading.setAlignment(Pos.CENTER_LEFT);
        VBox titles = new VBox(7, label("COLLECTION / ANALYTICS", "eyebrow"), label("Every review tells a story.", "page-title"), label("Explore audience opinions through the lens of data.", "muted"));
        Region gap = new Region(); HBox.setHgrow(gap, Priority.ALWAYS);
        Button export = new Button("Export CSV"); export.getStyleClass().add("secondary"); export.setOnAction(e -> export());
        heading.getChildren().addAll(titles,gap,export);
        HBox banner = new HBox(14, label("IMDb", "imdb"), new VBox(5,label("Audience review overview", "section-title"),scope));
        banner.getStyleClass().add("banner"); banner.setAlignment(Pos.CENTER_LEFT);
        HBox charts = new HBox(18);
        VBox left = panel("Rating distribution", "How viewers scored their experience", distribution);
        VBox right = panel("Audience sentiment", "Grouped by review rating", breakdown);
        HBox.setHgrow(left,Priority.ALWAYS); HBox.setHgrow(right,Priority.ALWAYS); left.setPrefWidth(600); right.setPrefWidth(330); left.setMinWidth(0); right.setMinWidth(0);
        charts.getChildren().addAll(left,right);
        VBox normalPanel=panel("Normal distribution model", "Fitted to ratings · a comparison, not a normality claim", normal);
        VBox scatterPanel=panel("Rating vs. review length", "Each point represents a review", scatter);
        HBox statistics=new HBox(18,normalPanel,scatterPanel);
        for(VBox box:List.of(normalPanel,scatterPanel)) { box.setPrefWidth(480); box.setMinWidth(0); HBox.setHgrow(box,Priority.ALWAYS); }
        search.setPromptText("Search review text…"); search.setPrefWidth(320);
        sentiment.getItems().addAll("All sentiments","Positive","Mixed","Negative"); sentiment.setValue("All sentiments");
        rating.getItems().add("All ratings"); for(int i=1;i<=10;i++) rating.getItems().add(i+" / 10"); rating.setValue("All ratings");
        Button reset = new Button("Reset"); reset.getStyleClass().add("secondary"); reset.setOnAction(e->{search.clear(); sentiment.getSelectionModel().selectFirst(); rating.getSelectionModel().selectFirst();});
        HBox filters = new HBox(12,search,sentiment,rating,reset); HBox.setHgrow(search,Priority.ALWAYS);
        search.textProperty().addListener((o,a,b)->update()); sentiment.valueProperty().addListener((o,a,b)->update()); rating.valueProperty().addListener((o,a,b)->update());
        setupTable();
        HBox tableTitle = new HBox(label("Review explorer", "section-title"),new Label("  /  "), count); tableTitle.setAlignment(Pos.CENTER_LEFT);
        VBox explorer = new VBox(16,tableTitle,filters,table); explorer.getStyleClass().add("panel");
        more.getStyleClass().add("primary"); more.setOnAction(e->loadMore());
        Region footerGap = new Region(); HBox.setHgrow(footerGap,Priority.ALWAYS);
        HBox footer = new HBox(15,status,footerGap,more); footer.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().addAll(heading,banner,metrics,charts,statistics,explorer,footer);
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true); root.setCenter(scroll);
        try(var input = getClass().getResourceAsStream("/data/imdb-sample.json")) {
            var page = ReviewData.parse(new String(Objects.requireNonNull(input).readAllBytes(), StandardCharsets.UTF_8));
            all.addAll(page.reviews()); total=page.total(); status.setText("Bundled source snapshot · first 100 rows");
        } catch(Exception e) { status.setText("Sample unavailable. Use Load next 100 to retry."); }
        update(); return root;
    }
    private void setupTable() {
        TableColumn<Review,String> id = column("ROW",r->String.format("#%04d",r.id()+1)); id.setPrefWidth(85);
        TableColumn<Review,String> text = column("REVIEW",Review::text); text.setPrefWidth(610);
        TableColumn<Review,String> score = column("RATING",r->"★  "+r.rating()+" / 10"); score.setPrefWidth(110);
        TableColumn<Review,String> mood = column("SENTIMENT",Review::sentiment); mood.setPrefWidth(120);
        mood.setCellFactory(c->new TableCell<>() { @Override protected void updateItem(String value,boolean empty) {super.updateItem(value,empty);setText(empty?null:value);getStyleClass().removeAll("positive","mixed","negative");if(!empty)getStyleClass().add(value.toLowerCase(Locale.ROOT));} });
        table.getColumns().addAll(List.of(id,text,score,mood)); table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(310); table.setFixedCellSize(48); table.setPlaceholder(label("No matching reviews. Try another search or reset the filters.","muted"));
        table.setRowFactory(t->{TableRow<Review> row=new TableRow<>();row.setOnMouseClicked(e->{if(e.getClickCount()==2&&!row.isEmpty())showReview(row.getItem());});return row;});
        table.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER&&table.getSelectionModel().getSelectedItem()!=null)showReview(table.getSelectionModel().getSelectedItem());});
    }
    private TableColumn<Review,String> column(String name,java.util.function.Function<Review,String> fn) {TableColumn<Review,String> c=new TableColumn<>(name);c.setCellValueFactory(v->new ReadOnlyStringWrapper(fn.apply(v.getValue())));return c;}
    private void update() {
        String query=search.getText().toLowerCase(Locale.ROOT).trim();
        visible=all.stream().filter(r->r.text().toLowerCase(Locale.ROOT).contains(query))
            .filter(r->sentiment.getSelectionModel().getSelectedIndex()==0||r.sentiment().equals(sentiment.getValue()))
            .filter(r->rating.getSelectionModel().getSelectedIndex()==0||r.rating()==rating.getSelectionModel().getSelectedIndex()).toList();
        table.setItems(FXCollections.observableArrayList(visible)); table.sort();
        count.setText(visible.size()+" reviews · double-click to read");
        scope.setText(String.format("%,d loaded of %,d source rows · charts reflect current filters",all.size(),total));
        int n=visible.size(); long positive=visible.stream().filter(r->r.rating()>=7).count();
        metrics.getChildren().setAll(metric("REVIEWS IN VIEW",String.format("%,d",n),"From "+all.size()+" loaded reviews"),metric("AVERAGE RATING",n==0?"—":String.format(Locale.US,"%.1f / 10",visible.stream().mapToInt(Review::rating).average().orElse(0)),"IMDb audience scores"),metric("POSITIVE REVIEWS",n==0?"—":String.format(Locale.US,"%.0f%%",positive*100.0/n),"Ratings of 7–10"),metric("AVERAGE LENGTH",n==0?"—":String.format(Locale.US,"%.0f words",visible.stream().mapToInt(Review::words).average().orElse(0)),"Words per review"));
        updateCharts();
        more.setDisable(all.size()>=total&&total>0);
    }
    private void updateCharts() {
        var stats = com.sentilitycs.data.RatingStatistics.of(visible);
        CategoryAxis categories=new CategoryAxis(); categories.setLabel("Rating / 10");
        NumberAxis frequency=new NumberAxis(); frequency.setLabel("Reviews"); frequency.setMinorTickVisible(false);
        BarChart<String,Number> histogram=new BarChart<>(categories,frequency);
        histogram.setLegendVisible(false); histogram.setCategoryGap(10); histogram.setBarGap(0);
        XYChart.Series<String,Number> bars=new XYChart.Series<>();
        for(int i=1;i<=10;i++) bars.getData().add(new XYChart.Data<>(String.valueOf(i),stats.bins()[i-1]));
        histogram.getData().add(bars); configure(histogram); distribution.getChildren().setAll(histogram);
        for(var point:bars.getData()) Tooltip.install(point.getNode(),new Tooltip(point.getXValue()+" / 10: "+point.getYValue()+" reviews"));
        PieChart pie=new PieChart(); pie.setAnimated(false); pie.setLabelsVisible(false); pie.setLegendVisible(true); pie.setPrefHeight(260);
        for(String mood:List.of("Positive","Mixed","Negative")) {
            long amount=visible.stream().filter(r->r.sentiment().equals(mood)).count();
            PieChart.Data slice=new PieChart.Data(mood+" · "+amount,amount); pie.getData().add(slice);
            Tooltip.install(slice.getNode(),new Tooltip(mood+": "+amount+" reviews"+(visible.isEmpty()?"":String.format(Locale.US," (%.1f%%)",100.0*amount/visible.size()))));
        }
        breakdown.getChildren().setAll(visible.isEmpty()?label("No reviews match these filters.","muted"):pie,label("Rating groups: positive 7–10 · mixed 4–6 · negative 1–3", "eyebrow"));
        NumberAxis x=new NumberAxis(0,11,1); x.setLabel("Rating (continuous model)");
        NumberAxis y=new NumberAxis(); y.setLabel("Probability density");
        LineChart<Number,Number> curve=new LineChart<>(x,y); curve.setCreateSymbols(false); curve.setLegendVisible(false); configure(curve);
        if(stats.standardDeviation()>0) {
            XYChart.Series<Number,Number> series=new XYChart.Series<>();
            for(int i=0;i<=220;i++) {double value=i/20.0; series.getData().add(new XYChart.Data<>(value,stats.density(value)));}
            curve.getData().add(series);
            normal.getChildren().setAll(curve,label(String.format(Locale.US,"Mean %.2f · population SD %.2f · n = %d",stats.mean(),stats.standardDeviation(),visible.size()),"muted"));
        } else normal.getChildren().setAll(label(visible.isEmpty()?"No data to fit. Adjust the filters.":"All ratings are identical; a normal curve requires variation.","muted"));
        NumberAxis score=new NumberAxis(0,11,1); score.setLabel("Rating / 10");
        NumberAxis words=new NumberAxis(); words.setLabel("Review length (words)");
        ScatterChart<Number,Number> points=new ScatterChart<>(score,words); points.setLegendVisible(false); configure(points);
        XYChart.Series<Number,Number> sample=new XYChart.Series<>();
        for(Review r:visible) sample.getData().add(new XYChart.Data<>(r.rating(),r.words()));
        points.getData().add(sample); scatter.getChildren().setAll(points);
        for(int i=0;i<sample.getData().size();i++) {Review r=visible.get(i); Tooltip.install(sample.getData().get(i).getNode(),new Tooltip("Review #"+(r.id()+1)+" · "+r.rating()+"/10 · "+r.words()+" words"));}
    }
    private void configure(XYChart<?,?> chart) { chart.setAnimated(false); chart.setPrefHeight(260); chart.setMinWidth(0); }
    private void loadMore() {
        more.setDisable(true);status.setText("Fetching the next 100 reviews…");int offset=all.size();
        CompletableFuture.supplyAsync(()->{try {var request=HttpRequest.newBuilder(URI.create("https://datasets-server.huggingface.co/rows?dataset=getGO007%2FIMDbCollection&config=default&split=train&offset="+offset+"&length=100")).timeout(Duration.ofSeconds(30)).GET().build();var response=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build().send(request,HttpResponse.BodyHandlers.ofString());if(response.statusCode()!=200)throw new Exception("HTTP "+response.statusCode());return ReviewData.parse(response.body());}catch(Exception e){throw new RuntimeException(e);}}).whenComplete((page,error)->Platform.runLater(()->{if(error!=null){status.setText("Could not reach Hugging Face. Your loaded reviews are safe; retry.");more.setDisable(false);}else{Set<Integer> ids=new HashSet<>();all.forEach(r->ids.add(r.id()));page.reviews().stream().filter(r->ids.add(r.id())).forEach(all::add);total=page.total();update();status.setText("Live source · "+all.size()+" reviews loaded");}}));
    }
    private void showReview(Review r){Dialog<Void> dialog=new Dialog<>();dialog.initOwner(table.getScene().getWindow());dialog.setTitle("Review #"+(r.id()+1)+" · "+r.rating()+"/10 · "+r.sentiment());TextArea text=new TextArea(r.text());text.setWrapText(true);text.setEditable(false);text.setPrefSize(680,420);dialog.getDialogPane().setContent(text);dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());dialog.showAndWait();}
    private void export(){FileChooser chooser=new FileChooser();chooser.setTitle("Export filtered reviews");chooser.setInitialFileName("imdb-reviews.csv");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files","*.csv"));var file=chooser.showSaveDialog(table.getScene().getWindow());if(file!=null)try{Files.writeString(file.toPath(),ReviewData.csv(visible),StandardCharsets.UTF_8);status.setText("Exported "+visible.size()+" reviews to "+file.getName());}catch(Exception e){status.setText("Export failed. Choose a writable location and retry.");}}
    private static VBox metric(String title,String value,String note){VBox box=new VBox(10,label(title,"eyebrow"),label(value,"metric-value"),label(note,"muted"));box.getStyleClass().add("metric");box.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(box,Priority.ALWAYS);return box;}
    private static VBox panel(String title,String subtitle,Parent body){VBox box=new VBox(10,label(title,"section-title"),label(subtitle,"muted"),body);box.getStyleClass().add("panel");VBox.setMargin(body,new Insets(10,0,0,0));return box;}
    private static Label label(String text,String style){Label l=new Label(text);l.getStyleClass().add(style);l.setWrapText(true);return l;}
}
