package com.workshop.studentmanagementsystem.service;

import com.workshop.studentmanagementsystem.model.Student;

import java.util.List;

public interface StudentService {

    List<Student> getAllStudents();

    /**
     * @throws com.workshop.studentmanagementsystem.exception.StudentNotFoundException if no student has the given id
     */
    Student getStudentById(Long id);

    Student addStudent(Student student);

    /**
     * @throws com.workshop.studentmanagementsystem.exception.StudentNotFoundException if no student has the given id
     */
    Student updateStudent(Long id, Student student);

    /**
     * @throws com.workshop.studentmanagementsystem.exception.StudentNotFoundException if no student has the given id
     */
    void deleteStudent(Long id);

}
