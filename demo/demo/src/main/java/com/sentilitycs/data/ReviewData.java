package com.sentilitycs.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class ReviewData {
    public record Review(int id, String text, int rating) {
        public String sentiment() { return rating >= 7 ? "Positive" : rating >= 4 ? "Mixed" : "Negative"; }
        public int words() { return text.isBlank() ? 0 : text.trim().split("\\s+").length; }
    }
    public record Page(List<Review> reviews, int total) {}
    public static Page parse(String json) throws IOException {
        JsonNode root = new ObjectMapper().readTree(json);
        if (!root.path("rows").isArray()) throw new IOException("The dataset response has no rows.");
        List<Review> reviews = new ArrayList<>();
        for (JsonNode item : root.get("rows")) {
            JsonNode row = item.path("row");
            if (!row.path("Review").isTextual() || !row.path("Rating").isIntegralNumber())
                throw new IOException("Unexpected dataset columns.");
            int rating = row.get("Rating").asInt();
            if (rating < 1 || rating > 10) throw new IOException("Rating outside 1–10.");
            reviews.add(new Review(item.path("row_idx").asInt(), row.get("Review").asText(), rating));
        }
        return new Page(List.copyOf(reviews), root.path("num_rows_total").asInt(reviews.size()));
    }
    public static String csv(List<Review> reviews) {
        StringBuilder csv = new StringBuilder("Row,Review,Rating,Rating-based sentiment\r\n");
        for (Review r : reviews) {
            String value = r.text();
            if (value.stripLeading().matches("^[=+@-].*")) value = "'" + value;
            csv.append(r.id()).append(",\"").append(value.replace("\"", "\"\"")).append("\",")
                .append(r.rating()).append(',').append(r.sentiment()).append("\r\n");
        }
        return csv.toString();
    }
}
