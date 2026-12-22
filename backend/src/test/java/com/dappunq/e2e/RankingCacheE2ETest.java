package com.dappunq.e2e;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
class RankingCacheE2ETest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(POSTGRES_IMAGE);

    @Test
    void datosPersistidosCambianDespuesDeLaPurga() throws Exception {
        Cache cache = new ConcurrentMapCache("playersRankingCache");
        try (Connection connection = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            var jdbc = JdbcClient.create(new SingleConnectionDataSource(connection, true));
            jdbc.sql("create temporary table ranking_fixture (valor integer)").update();
            jdbc.sql("insert into ranking_fixture values (10)").update();

            cache.put("ranking", jdbc.sql("select valor from ranking_fixture")
                    .query(Integer.class).single());
            jdbc.sql("update ranking_fixture set valor = 20").update();

            assertEquals(10, cache.get("ranking").get());

            cache.clear();
            var actualizado = jdbc.sql("select valor from ranking_fixture")
                    .query(Integer.class).single();
            cache.put("ranking", actualizado);

            assertEquals(20, cache.get("ranking").get());
        }
    }
}
