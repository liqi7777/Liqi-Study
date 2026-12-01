package com.nav.calculate.config.datasources;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;


/**
 * @author liqi
 * create  2024/6/12 3:27 下午
 */
@Component
public class IoTDBHealthIndicator implements HealthIndicator {

    private final DataSource iotdbDataSource;

    public IoTDBHealthIndicator(@Qualifier("secondDataSource") DataSource iotdbDataSource) {
        this.iotdbDataSource = iotdbDataSource;
    }

    @Override
    public Health health() {
        try (Connection connection = iotdbDataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SHOW STORAGE GROUP")) {
            if (resultSet.next()) {
                return Health.up().build();
            } else {
                return Health.down().withDetail("Error", "No storage groups found").build();
            }
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}

