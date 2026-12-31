package com.training.queries;

import java.util.List;

import org.hibernate.Session;

import com.training.queries.entity.Employee;

/** Assignment 1 - HQL (Hibernate Query Language), run on a Hibernate Session. */
public class HqlQueries {

    public static void run(Session session) {
        Main.heading("Assignment 1 - HQL");

        // 1. Display all employees
        List<Employee> all = session.createQuery("from Employee", Employee.class).list();
        Main.print("1. All employees", all);

        // 2. Salary greater than 40,000
        List<Employee> above40k = session
                .createQuery("from Employee e where e.salary > :min", Employee.class)
                .setParameter("min", 40000.0)
                .list();
        Main.print("2. Salary > 40,000", above40k);

        // 3. First name is Rahul
        List<Employee> rahul = session
                .createQuery("from Employee e where e.firstName = :name", Employee.class)
                .setParameter("name", "Rahul")
                .list();
        Main.print("3. First name Rahul", rahul);

        // 4. Ordered by salary, highest first
        List<Employee> sorted = session
                .createQuery("from Employee e order by e.salary desc", Employee.class)
                .list();
        Main.print("4. Sorted by salary (descending)", sorted);

        // 5. Max, min and average salary
        Object[] stats = session
                .createQuery("select max(e.salary), min(e.salary), avg(e.salary) from Employee e", Object[].class)
                .getSingleResult();
        System.out.println("5. Salary aggregation: max=" + stats[0] + ", min=" + stats[1] + ", avg=" + stats[2]);
    }
}
