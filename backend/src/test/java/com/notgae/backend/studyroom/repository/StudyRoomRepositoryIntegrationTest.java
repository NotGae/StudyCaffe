package com.notgae.backend.studyroom.repository;

import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class StudyRoomRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("studyroom_test")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    StudyRoomRepository studyRoomRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void flywayCreatesStudyRoomTable() {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from study_rooms", Integer.class);
        assertThat(count).isZero();
    }

    @Test
    void flywayMigrationRecorded() {
        Integer applied = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where success = true",
                Integer.class);
        assertThat(applied).isPositive();
    }

    @Test
    void activeStudyRoomQueryWorksAgainstPostgres() {
        var result = studyRoomRepository.findByStatus(
                StudyRoomStatus.ACTIVE, PageRequest.of(0, 10));
        assertThat(result.getContent()).isEmpty();
    }
    
}
