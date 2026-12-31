package com.training.student.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class Student {

    private Long id;

    // RULE-001
    @NotBlank(message = "name is mandatory")
    @Size(min = 3, max = 30, message = "name must contain 3-30 characters")
    private String name;

    // RULE-002
    @NotNull(message = "age is mandatory")
    @Min(value = 18, message = "age must be between 18 and 60")
    @Max(value = 60, message = "age must be between 18 and 60")
    private Integer age;

    // RULE-003
    @NotBlank(message = "email is mandatory")
    @Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "email must be a valid email address")
    private String email;

    public Student() {
    }

    public Student(Long id, String name, Integer age, String email) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.email = email;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
