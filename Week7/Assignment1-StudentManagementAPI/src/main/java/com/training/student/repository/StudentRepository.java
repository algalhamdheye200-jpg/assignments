package com.training.student.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

import com.training.student.model.Student;

@Repository
public class StudentRepository {

    private final List<Student> students = new ArrayList<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public synchronized Student save(Student student) {
        // RULE-005: the repository assigns a new unique id
        Student stored = new Student(nextId.getAndIncrement(),
                student.getName(), student.getAge(), student.getEmail());
        students.add(stored);
        return stored;
    }

    public synchronized List<Student> findAll() {
        return new ArrayList<>(students);
    }

    public synchronized Optional<Student> findById(Long id) {
        return students.stream().filter(s -> s.getId().equals(id)).findFirst();
    }

    public synchronized boolean existsByEmailIgnoreCase(String email) {
        return students.stream().anyMatch(s -> s.getEmail().equalsIgnoreCase(email));
    }

    public synchronized boolean deleteById(Long id) {
        return students.removeIf(s -> s.getId().equals(id));
    }

    public synchronized void deleteAll() {
        students.clear();
    }
}
