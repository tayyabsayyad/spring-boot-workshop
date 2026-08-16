package com.workshop.studentmanagementsystem.controller;

import com.workshop.studentmanagementsystem.model.Student;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StudentControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void listStudentsReturnsOk() {
        ResponseEntity<Student[]> response = restTemplate.getForEntity("/api/students", Student[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotEmpty();
    }

    @Test
    void creatingAndFetchingAStudentRoundTrips() {
        Student newStudent = new Student(null, "Test Student", "test.student@example.com", "Testing 101");

        ResponseEntity<Student> createResponse = restTemplate.postForEntity("/api/students", newStudent, Student.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createResponse.getHeaders().getLocation()).isNotNull();

        Student created = createResponse.getBody();
        assertThat(created).isNotNull();
        assertThat(created.getId()).isNotNull();

        ResponseEntity<Student> getResponse = restTemplate.getForEntity("/api/students/" + created.getId(), Student.class);
        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().getName()).isEqualTo("Test Student");
    }

    @Test
    void creatingStudentWithInvalidDataReturns400WithFieldErrors() {
        Student invalid = new Student(null, "", "not-an-email", "");

        ResponseEntity<String> response = restTemplate.postForEntity("/api/students", invalid, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Name is required");
        assertThat(response.getBody()).contains("Course is required");
        assertThat(response.getBody()).contains("valid email address");
    }

    @Test
    void gettingUnknownStudentReturns404() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/students/999999", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("999999");
    }

    @Test
    void updatingThenDeletingAStudentWorks() {
        Student newStudent = new Student(null, "Delete Me", "delete.me@example.com", "Temp Course");
        Student created = restTemplate.postForObject("/api/students", newStudent, Student.class);

        Student updatedPayload = new Student(null, "Updated Name", "updated@example.com", "Updated Course");
        restTemplate.put("/api/students/" + created.getId(), updatedPayload);

        ResponseEntity<Student> afterUpdate = restTemplate.getForEntity("/api/students/" + created.getId(), Student.class);
        assertThat(afterUpdate.getBody().getName()).isEqualTo("Updated Name");

        restTemplate.delete("/api/students/" + created.getId());

        ResponseEntity<String> afterDelete = restTemplate.getForEntity("/api/students/" + created.getId(), String.class);
        assertThat(afterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

}
