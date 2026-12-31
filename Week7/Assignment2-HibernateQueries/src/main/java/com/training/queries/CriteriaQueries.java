package com.training.queries;

import java.util.List;

import com.training.queries.entity.Employee;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

/** Assignment 4 - Criteria API with CriteriaBuilder, CriteriaQuery and Root. */
public class CriteriaQueries {

    public static void run(EntityManager em) {
        Main.heading("Assignment 4 - Criteria API");
        CriteriaBuilder cb = em.getCriteriaBuilder();

        // 1. All employees
        CriteriaQuery<Employee> allQuery = cb.createQuery(Employee.class);
        Root<Employee> allRoot = allQuery.from(Employee.class);
        allQuery.select(allRoot);
        Main.print("1. All employees", em.createQuery(allQuery).getResultList());

        // 2. Salary greater than 50,000
        CriteriaQuery<Employee> highQuery = cb.createQuery(Employee.class);
        Root<Employee> highRoot = highQuery.from(Employee.class);
        highQuery.select(highRoot).where(cb.greaterThan(highRoot.get("salary"), 50000.0));
        Main.print("2. Salary > 50,000", em.createQuery(highQuery).getResultList());

        // 3. First name is Priya
        CriteriaQuery<Employee> nameQuery = cb.createQuery(Employee.class);
        Root<Employee> nameRoot = nameQuery.from(Employee.class);
        nameQuery.select(nameRoot).where(cb.equal(nameRoot.get("firstName"), "Priya"));
        Main.print("3. First name Priya", em.createQuery(nameQuery).getResultList());

        // 4. Ordered by salary, highest first
        CriteriaQuery<Employee> sortQuery = cb.createQuery(Employee.class);
        Root<Employee> sortRoot = sortQuery.from(Employee.class);
        sortQuery.select(sortRoot).orderBy(cb.desc(sortRoot.get("salary")));
        List<Employee> sorted = em.createQuery(sortQuery).getResultList();
        Main.print("4. Sorted by salary (descending)", sorted);

        // 5. Average salary
        CriteriaQuery<Double> avgQuery = cb.createQuery(Double.class);
        Root<Employee> avgRoot = avgQuery.from(Employee.class);
        avgQuery.select(cb.avg(avgRoot.get("salary")));
        System.out.println("5. Average salary: " + em.createQuery(avgQuery).getSingleResult());
    }
}
