package com.workshop.studentmanagementsystem.service;

import com.workshop.studentmanagementsystem.model.Student;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory implementation used for Sessions 02-03. Session 04 replaces this
 * storage with a real Spring Data JPA repository backed by H2 - the
 * {@link StudentService} interface and {@link com.workshop.studentmanagementsystem.controller.StudentController}
 * won't need to change when that happens.
 */
@Service
public class StudentServiceImpl implements StudentService {

    private final Map<Long, Student> students = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong();

    public StudentServiceImpl() {
        addStudent(new Student(null, "Aditi Sharma", "aditi.sharma@example.com", "Computer Engineering"));
        addStudent(new Student(null, "Rohan Mehta", "rohan.mehta@example.com", "Information Technology"));
    }

    @Override
    public List<Student> getAllStudents() {
        return new ArrayList<>(students.values());
    }

    @Override
    public Student getStudentById(Long id) {
        return students.get(id);
    }

    @Override
    public Student addStudent(Student student) {
        long id = idGenerator.incrementAndGet();
        student.setId(id);
        students.put(id, student);
        return student;
    }

    @Override
    public Student updateStudent(Long id, Student student) {
        if (!students.containsKey(id)) {
            return null;
        }
        student.setId(id);
        students.put(id, student);
        return student;
    }

    @Override
    public boolean deleteStudent(Long id) {
        return students.remove(id) != null;
    }

}
