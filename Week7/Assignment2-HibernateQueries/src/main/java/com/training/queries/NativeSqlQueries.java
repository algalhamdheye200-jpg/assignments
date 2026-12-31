package com.training.queries;

import java.util.List;

import org.hibernate.Session;

import com.training.queries.entity.Employee;

/** Assignment 2 - Native SQL with createNativeQuery(). Uses the real table and column names. */
public class NativeSqlQueries {

    public static void run(Session session) {
        Main.heading("Assignment 2 - Native SQL");

        // 1. All records from Employee_JPA1
        List<Employee> all = session
                .createNativeQuery("SELECT * FROM Employee_JPA1", Employee.class)
                .list();
        Main.print("1. All employees", all);

        // 2. Salary greater than 50,000
        List<Employee> above50k = session
                .createNativeQuery("SELECT * FROM Employee_JPA1 WHERE salary > :min", Employee.class)
                .setParameter("min", 50000.0)
                .list();
        Main.print("2. Salary > 50,000", above50k);

        // 3. Last name is Sharma
        List<Employee> sharma = session
                .createNativeQuery("SELECT * FROM Employee_JPA1 WHERE last_name = :name", Employee.class)
                .setParameter("name", "Sharma")
                .list();
        Main.print("3. Last name Sharma", sharma);

        // 4. Ordered by salary, lowest first
        List<Employee> sorted = session
                .createNativeQuery("SELECT * FROM Employee_JPA1 ORDER BY salary ASC", Employee.class)
                .list();
        Main.print("4. Sorted by salary (ascending)", sorted);

        // 5. Total and average salary
        Object[] stats = (Object[]) session
                .createNativeQuery("SELECT SUM(salary), AVG(salary) FROM Employee_JPA1", Object[].class)
                .getSingleResult();
        System.out.println("5. Salary aggregation: total=" + stats[0] + ", avg=" + stats[1]);
    }
}
