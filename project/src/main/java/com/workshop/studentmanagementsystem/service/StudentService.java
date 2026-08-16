package com.workshop.studentmanagementsystem.service;

import com.workshop.studentmanagementsystem.model.Student;

import java.util.List;

public interface StudentService {

    List<Student> getAllStudents();

    Student getStudentById(Long id);

    Student addStudent(Student student);

    Student updateStudent(Long id, Student student);

    boolean deleteStudent(Long id);

}
