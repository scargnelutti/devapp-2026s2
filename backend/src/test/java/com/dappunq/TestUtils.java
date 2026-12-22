package com.dappunq;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TestUtils {

    private final JdbcClient jdbcClient;

    public TestUtils(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void cleanDatabase() {
        List<String> tableNames = jdbcClient.sql(
                        "SELECT tablename FROM pg_tables WHERE schemaname = current_schema()")
                .query(String.class)
                .list();
        if (tableNames.isEmpty()) {
            return;
        }

        String tables = tableNames.stream()
                .map(tableName -> "\"" + tableName.replace("\"", "\"\"") + "\"")
                .reduce((first, second) -> first + ", " + second)
                .orElseThrow();
        jdbcClient.sql("TRUNCATE TABLE " + tables + " RESTART IDENTITY CASCADE").update();
    }

    public void deletePlayerData() {
        jdbcClient.sql("TRUNCATE TABLE players, leagues, teams RESTART IDENTITY CASCADE").update();
    }
}
