package com.project.tracker.project;

import com.project.tracker.TestcontainersConfiguration;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ProjectRepositoryTest {

    @Autowired
    private ProjectRepository repository;

    @Test
    void save_populatesIdAndDatabaseGeneratedCreatedAt() {
        Project project = new Project();
        project.setName("Tracker");
        project.setDescription("API");

        Project saved = repository.saveAndFlush(project);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals("Tracker", saved.getName());
    }

    @Test
    void save_duplicateName_throwsConstraintViolationWithExpectedName() {
        Project first = new Project();
        first.setName("Duplicate");
        repository.saveAndFlush(first);

        Project second = new Project();
        second.setName("Duplicate");

        DataIntegrityViolationException ex = assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(second)
        );

        assertInstanceOf(ConstraintViolationException.class, ex.getCause());
        ConstraintViolationException cve = (ConstraintViolationException) ex.getCause();
        assertEquals("projects_name_key", cve.getConstraintName());
    }
}