package com.heroku.java;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.sql.DataSource;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Map;

@SpringBootApplication
@Controller
public class GettingStartedApplication {
    private static final String CREATE_TABLE =
            "CREATE TABLE IF NOT EXISTS table_timestamp_and_random_string (tick timestamp, random_string varchar(50))";
    private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int RANDOM_STRING_LENGTH = 10;
    private static final int MAX_INPUT_LENGTH = 50; // matches varchar(50)
    private static final SecureRandom RANDOM = new SecureRandom();

    private final DataSource dataSource;

    @Autowired
    public GettingStartedApplication(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/database")
    String database(Map<String, Object> model) throws SQLException {
        System.out.println("database() was called - Max Martinez");
        try (Connection connection = dataSource.getConnection()) {
            final var statement = connection.createStatement();
            statement.executeUpdate(CREATE_TABLE);
            statement.executeUpdate("INSERT INTO table_timestamp_and_random_string VALUES (now(), '" + getRandomString() + "')");

            final var resultSet = statement.executeQuery(
                    "SELECT tick, random_string FROM table_timestamp_and_random_string ORDER BY tick");
            final var output = new ArrayList<>();
            while (resultSet.next()) {
                output.add("Read from DB: " + resultSet.getTimestamp("tick") + " " + resultSet.getString("random_string"));
            }

            model.put("records", output);
            return "database";
        }
    }

    // Extra credit: HTML form for user input
    @GetMapping("/dbinput")
    String dbInputForm() {
        return "dbinput";
    }

    // Extra credit: store the submitted string in the random_string column, then show /database
    @PostMapping("/dbinput")
    String dbInputSubmit(@RequestParam("userInput") String userInput, Map<String, Object> model) throws SQLException {
        final var value = userInput.trim();
        if (value.isEmpty() || value.length() > MAX_INPUT_LENGTH) {
            model.put("message", "Please enter between 1 and " + MAX_INPUT_LENGTH + " characters.");
            return "dbinput";
        }
        try (Connection connection = dataSource.getConnection()) {
            connection.createStatement().executeUpdate(CREATE_TABLE);
            // User input is passed as a parameter to prevent SQL injection
            try (var insert = connection.prepareStatement(
                    "INSERT INTO table_timestamp_and_random_string VALUES (now(), ?)")) {
                insert.setString(1, value);
                insert.executeUpdate();
            }
        }
        return "redirect:/database";
    }

    private static String getRandomString() {
        final var sb = new StringBuilder(RANDOM_STRING_LENGTH);
        for (int i = 0; i < RANDOM_STRING_LENGTH; i++) {
            sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        SpringApplication.run(GettingStartedApplication.class, args);
    }
}
