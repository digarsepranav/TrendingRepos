package com.trending;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trending.entity.GitHubSearchResponse;
import com.trending.entity.Repository;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class Main {
    public static void main(String[] args) throws Exception{

        String duration = args[1];
        int limit;
        try {
            limit = Integer.parseInt(args[3]);
        }catch (NumberFormatException e) {
            throw new IllegalArgumentException("Limit must be a valid number.");
        }
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be greater than 0");
        }
        if (limit > 100) {
            throw new IllegalArgumentException("Limit cannot exceed 100");
        }

        HttpClient client = HttpClient.newHttpClient();

        String query = "language:Python " + buildQuery(getStartDate(duration));
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.github.com/search/repositories?q="+encodedQuery+"&sort=stars&order=desc&per_page=" + limit))
                .header("Accept", "application/vnd.github+json")
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(
                    request, HttpResponse.BodyHandlers.ofString()
            );
        }
        catch (IOException e){

            throw new RuntimeException("Failed to connect to GitHub API", e);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("GitHub API request was interrupted");
        }

        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "Github API request failed. Status: "
                            + response.statusCode()
                            + ", Body: " + response.body()
            );
        }

        String remaining = response.headers()
                .firstValue("X-RateLimit-Remaining")
                .orElse("-1");

        String reset = response.headers().firstValue("X-RateLimit-Reset")
                .orElse(null);
        long resetTimestamp = Long.parseLong(reset);
        Instant instant = Instant.ofEpochSecond(resetTimestamp);
        LocalDateTime  resetTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
        System.out.println("Rate limit resets at: " + resetTime);

        int remainingRequest = Integer.parseInt(remaining);
        if (remainingRequest == 0) {
            throw new IllegalStateException("GitHub API rate limit is exceeded");
        }

        String json = response.body();



        ObjectMapper objectMapper = new ObjectMapper();
        GitHubSearchResponse result = objectMapper.readValue(json, GitHubSearchResponse.class);

        List<Repository> repositories = result.getItems();
        if (repositories.isEmpty()) {
            System.out.println("No repositories found for the selected duration.");
            return;
        }
        repositories.sort(
                Comparator.comparingInt(Repository::getStargazersCount).reversed()
        );

        System.out.println();
        System.out.println("===============================");
        System.out.println("GitHub Trending Repositories");
        System.out.println("===============================");
        System.out.println();
        System.out.println();

        for (Repository repo : repositories) {
            System.out.println("Repository: " + repo.getName());
            System.out.println("Full Name: " + repo.getFullName());
            System.out.println("Stars: " + repo.getStargazersCount());
            System.out.println("Created: " + repo.getCreated_at());
            System.out.println("Description: " + repo.getDescription());
            System.out.println("URL: " + repo.getUrl());
            System.out.println("--------------------");
        }
        System.out.println("===============================");
        System.out.println("Total repositories found: " + repositories.size());
        System.out.println("Duration: " + duration);
        System.out.println("Sorted by: Stars (Descending)");
        System.out.println("===============================");
        System.out.println();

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
    public static String buildQuery(LocalDate startDate) {
        return "created:>"+startDate.toString();
    }
}