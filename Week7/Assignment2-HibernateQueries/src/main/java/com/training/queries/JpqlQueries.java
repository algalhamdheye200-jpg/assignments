package com.training.queries;

import java.util.List;

import com.training.queries.entity.Employee;

import jakarta.persistence.EntityManager;

/** Assignment 3 - JPQL with the JPA EntityManager and createQuery(). */
public class JpqlQueries {

    public static void run(EntityManager em) {
        Main.heading("Assignment 3 - JPQL");

        // 1. All employees
        List<Employee> all = em.createQuery("SELECT e FROM Employee e", Employee.class).getResultList();
        Main.print("1. All employees", all);

        // 2. Salary between 30,000 and 60,000
        List<Employee> range = em
                .createQuery("SELECT e FROM Employee e WHERE e.salary BETWEEN :low AND :high", Employee.class)
                .setParameter("low", 30000.0)
                .setParameter("high", 60000.0)
                .getResultList();
        Main.print("2. Salary between 30,000 and 60,000", range);

        // 3. First name starts with A
        List<Employee> startsWithA = em
                .createQuery("SELECT e FROM Employee e WHERE e.firstName LIKE :prefix", Employee.class)
                .setParameter("prefix", "A%")
                .getResultList();
        Main.print("3. First name starts with A", startsWithA);

        // 4. Count employees
        Long count = em.createQuery("SELECT COUNT(e) FROM Employee e", Long.class).getSingleResult();
        System.out.println("4. Total employees: " + count);

        // 5. Only first name and salary
        List<Object[]> nameAndSalary = em
                .createQuery("SELECT e.firstName, e.salary FROM Employee e", Object[].class)
                .getResultList();
        System.out.println("5. First name and salary only:");
        for (Object[] row : nameAndSalary) {
            System.out.println("   " + row[0] + " - " + row[1]);
        }
    }
}
