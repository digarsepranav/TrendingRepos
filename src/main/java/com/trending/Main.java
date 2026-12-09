package com.trending;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trending.entity.GitHubSearchResponse;
import com.trending.entity.Repository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception{
        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.github.com/search/repositories?q=language%3APython&sort=stars&order=desc&per_page=5"))
                .header("Accept", "application/vnd.github+json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString()
        );

        String json = response.body();

        ObjectMapper objectMapper = new ObjectMapper();

        GitHubSearchResponse result = objectMapper.readValue(json, GitHubSearchResponse.class);

        System.out.println(result.getTotal_count());
        List<Repository> repositories = result.getItems();

        System.out.println(repositories.get(3).getName());

        repositories.sort(
                Comparator.comparingInt(Repository::getStargazersCount).reversed()
        );

        System.out.println(getStartDate("day"));
        System.out.println(getStartDate("week").toString());
        System.out.println(getStartDate("month"));
        System.out.println(getStartDate("year"));
        String date = getStartDate("day").toString();

    }

    public static LocalDate getStartDate(String duration) {
        LocalDate today = LocalDate.now();
        LocalDate dayAgo = LocalDate.now().minusDays(1);
        LocalDate weeksAgo = today.minusWeeks(1);
        LocalDate monthAgo = today.minusMonths(1);
        LocalDate yearsAgo = today.minusYears(1);


        switch(duration.toLowerCase()) {
            case "day" -> {
                return dayAgo;
            }
            case "month" -> {
                return monthAgo;
            }
            case "year" -> {
                return yearsAgo;
            }
            case "week" -> {
                return weeksAgo;
            }
            default -> throw new IllegalArgumentException("The duration given is incorrect");
        }
    }
}