package com.sentilitycs.data;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class RatingStatisticsTest {
    @Test void calculatesPopulationStatisticsAndDensity() {
        var stats=RatingStatistics.of(List.of(new ReviewData.Review(0,"a",2),new ReviewData.Review(1,"b",4)));
        assertEquals(3,stats.mean()); assertEquals(1,stats.standardDeviation());
        assertEquals(1,stats.bins()[1]); assertEquals(1,stats.bins()[3]);
        assertEquals(1/Math.sqrt(2*Math.PI),stats.density(3),1e-10);
        assertEquals(stats.density(2),stats.density(4),1e-10);
    }
    @Test void handlesEmptyAndConstantSamples() {
        assertEquals(0,RatingStatistics.of(List.of()).density(0));
        var stats=RatingStatistics.of(List.of(new ReviewData.Review(0,"a",7)));
        assertEquals(7,stats.mean()); assertEquals(0,stats.standardDeviation()); assertEquals(0,stats.density(7));
    }
}
