package com.sentilitycs.data;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class ReviewDataTest {
 @Test void actualSampleMatchesSource() throws Exception {
  try(var in=getClass().getResourceAsStream("/data/imdb-sample.json")) {
   var page=ReviewData.parse(new String(in.readAllBytes(),StandardCharsets.UTF_8));
   assertEquals(100,page.reviews().size());assertEquals(60459,page.total());
   assertEquals(1,page.reviews().getFirst().rating());assertEquals("Negative",page.reviews().getFirst().sentiment());
  }
 }
 @Test void groupsAndWordsHaveCorrectBoundaries() {
  assertEquals("Negative",new ReviewData.Review(0,"a b",3).sentiment());
  assertEquals("Mixed",new ReviewData.Review(0,"a b",4).sentiment());
  assertEquals("Mixed",new ReviewData.Review(0,"a b",6).sentiment());
  assertEquals("Positive",new ReviewData.Review(0,"a b",7).sentiment());
  assertEquals(3,new ReviewData.Review(0,"  one  two\nthree ",7).words());
 }
 @Test void csvEscapesQuotesAndMultilineText() {
  String csv=ReviewData.csv(List.of(new ReviewData.Review(0,"Good, \"really\"\nfun",8)));
  assertTrue(csv.contains("\"Good, \"\"really\"\"\nfun\",8,Positive"));
 }
 @Test void invalidResponseIsRejected() {assertThrows(java.io.IOException.class,()->ReviewData.parse("{}"));}
}
