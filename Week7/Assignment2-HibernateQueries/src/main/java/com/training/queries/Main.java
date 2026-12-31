package com.training.queries;

import java.util.List;

import org.hibernate.Session;

import com.training.queries.entity.Employee;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class Main {

    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("employeePU");
        EntityManager em = emf.createEntityManager();

        insertSampleData(em);

        // HQL and native SQL run on the Hibernate Session; JPQL and Criteria on the EntityManager
        Session session = em.unwrap(Session.class);
        HqlQueries.run(session);
        NativeSqlQueries.run(session);
        JpqlQueries.run(em);
        CriteriaQueries.run(em);

        em.close();
        emf.close();
    }

    private static void insertSampleData(EntityManager em) {
        em.getTransaction().begin();
        em.persist(new Employee("Rahul", "Verma", 45000));
        em.persist(new Employee("Priya", "Sharma", 62000));
        em.persist(new Employee("Amit", "Sharma", 38000));
        em.persist(new Employee("Anita", "Kapoor", 55000));
        em.persist(new Employee("Vikram", "Singh", 28000));
        em.persist(new Employee("Sneha", "Iyer", 71000));
        em.getTransaction().commit();
        em.clear();
    }

    static void heading(String title) {
        System.out.println();
        System.out.println("===== " + title + " =====");
    }

    static void print(String label, List<Employee> employees) {
        System.out.println(label + ":");
        employees.forEach(e -> System.out.println("   " + e));
    }
}
