package com.training.student.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.training.student.exception.DuplicateEmailException;
import com.training.student.exception.StudentNotFoundException;
import com.training.student.model.Student;
import com.training.student.repository.StudentRepository;

@Service
public class StudentService {

    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    public Student addStudent(Student student) {
        // RULE-004: duplicate emails are rejected, case-insensitive
        if (repository.existsByEmailIgnoreCase(student.getEmail())) {
            throw new DuplicateEmailException(student.getEmail());
        }
        return repository.save(student);
    }

    public List<Student> getAllStudents() {
        return repository.findAll();
    }

    public Student getStudent(Long id) {
        // RULE-006
        return repository.findById(id).orElseThrow(() -> new StudentNotFoundException(id));
    }

    public void deleteStudent(Long id) {
        // RULE-006
        if (!repository.deleteById(id)) {
            throw new StudentNotFoundException(id);
        }
    }
}
