package com.sentilitycs.data;
import java.util.List;
public record RatingStatistics(double mean, double standardDeviation, long[] bins) {
    public static RatingStatistics of(List<ReviewData.Review> reviews) {
        long[] bins=new long[10];
        reviews.forEach(r -> bins[r.rating()-1]++);
        double mean=reviews.stream().mapToInt(ReviewData.Review::rating).average().orElse(0);
        double variance=reviews.stream().mapToDouble(r -> Math.pow(r.rating()-mean,2)).average().orElse(0);
        return new RatingStatistics(mean,Math.sqrt(variance),bins);
    }
    public double density(double x) {
        if(standardDeviation==0) return 0;
        double z=(x-mean)/standardDeviation;
        return Math.exp(-0.5*z*z)/(standardDeviation*Math.sqrt(2*Math.PI));
    }
}
