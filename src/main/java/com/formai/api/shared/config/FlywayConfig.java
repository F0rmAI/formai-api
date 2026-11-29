package com.formai.api.shared.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class FlywayConfig {

    @Bean
    public FlywayMigrationInitializer iamFlywayMigrationInitializer(DataSource dataSource) {
        var flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas("iam")
                .table("flyway_iam_users")
                .locations("classpath:db/migration/iam")
                .load();
        return new FlywayMigrationInitializer(flyway, null);
    }

    @Bean
    public FlywayMigrationInitializer clientsFlywayMigrationInitializer(DataSource dataSource) {
        var flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas("clients")
                .table("flyway_clients_clients")
                .locations("classpath:db/migration/clients")
                .load();
        return new FlywayMigrationInitializer(flyway, null);
    }

    @Bean
    public FlywayMigrationInitializer planningFlywayMigrationInitializer(DataSource dataSource) {
        var flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas("planning")
                .table("flyway_planning_routines")
                .locations("classpath:db/migration/planning")
                .load();
        return new FlywayMigrationInitializer(flyway, null);
    }

    @Bean
    public FlywayMigrationInitializer trackingFlywayMigrationInitializer(DataSource dataSource) {
        var flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas("tracking")
                .table("flyway_tracking_workout_sessions")
                .locations("classpath:db/migration/tracking")
                .load();
        return new FlywayMigrationInitializer(flyway, null);
    }

    @Bean
    public FlywayMigrationInitializer notificationsFlywayMigrationInitializer(DataSource dataSource) {
        var flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas("notifications")
                .table("flyway_notifications_notifications")
                .locations("classpath:db/migration/notifications")
                .load();
        return new FlywayMigrationInitializer(flyway, null);
    }
    @Bean
    public FlywayMigrationInitializer catalogFlywayMigrationInitializer(DataSource dataSource) {
        var flyway = Flyway.configure().dataSource(dataSource).schemas("catalog")
                .table("flyway_catalog_machines").locations("classpath:db/migration/catalog").load();
        return new FlywayMigrationInitializer(flyway, null);
    }

    @Bean
    public FlywayMigrationInitializer recognitionFlywayMigrationInitializer(DataSource dataSource) {
        var flyway = Flyway.configure().dataSource(dataSource).schemas("recognition")
                .table("flyway_recognition_recognition_models").locations("classpath:db/migration/recognition").load();
        return new FlywayMigrationInitializer(flyway, null);
    }

}
