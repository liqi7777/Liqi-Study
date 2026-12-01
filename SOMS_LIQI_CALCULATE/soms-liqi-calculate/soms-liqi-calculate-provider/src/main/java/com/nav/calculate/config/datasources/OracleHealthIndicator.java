package com.nav.calculate.config.datasources;


import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * @author liqi
 * create  2024/6/12 8:24 下午
 */
@Component
public class OracleHealthIndicator implements HealthIndicator {

    private final DataSource oracleDataSource;

    public OracleHealthIndicator(@Qualifier("firstDataSource") DataSource oracleDataSource) {
        this.oracleDataSource = oracleDataSource;
    }

    @Override
    public Health health() {
        try (Connection connection = oracleDataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("SELECT 1 FROM DUAL");
            return Health.up().build();
        } catch (SQLException e) {
            return Health.down(e).build();
        }
    }
}

