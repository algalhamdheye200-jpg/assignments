# MongoDB Setup and Student Database Lab 1

Database: `college` with `students` (schema validated), `courses`, `enrollments`.

## Run

1. Install and start MongoDB 9.0 Community (Part A on macOS, Part B on Windows in the lab doc).
2. From this folder run:

```
mongosh --file college-lab.js
```

`college-lab.js` drops and rebuilds `college` each time, so it can be re-run. It covers:

- **Lab 1**: create the database, the validated `students` collection, `courses`, `enrollments`, and prove the validator rejects `year: 6`.
- **Lab 2**: insert 8 students, 6 courses, 12 enrollments, then CRUD on a ninth student (`$set`, `$inc`, `$push`, `$addToSet`, `$unset`, `$rename`, `updateMany`, upsert, delete).
- **Lab 3**: comparison, logical, element, array and regex operators, plus projection, sort, limit, skip, count, distinct.
- **Lab 4**: unique and compound indexes with `explain`, the E11000 duplicate test, and the three aggregation pipelines.
- **Practice exercises 1 to 8**.

## Expected results (from the lab sheet)

| Check | Result |
|---|---|
| Counts after Lab 2 | 8 students, 6 courses, 12 enrollments |
| `$eq` CSE | S101, S103, S105 |
| `$gt` gpa 8.5 | S101, S103, S108 |
| `$or` year 1 or gpa > 9 | S103, S104, S108 |
| `$nor` CSE or scholarship | S102, S104, S107 |
| `$exists` scholarship false | S104 |
| `$all` Java and MongoDB | S101, S103 |
| Avg GPA by department | IT 8.80, CSE 7.93, ECE 7.55, MECH 6.80 |
| Avg marks per course | Web Technologies 92.5, Database Systems 91.0, Digital Electronics 76.5, Engineering Mathematics 74.3, Data Structures 67.0, Engineering Mechanics 67.0 |
| Grades | A 4, A+ 3, B 2, C 1, D 1, F 1 |

## Notes

- In a script file `use college` is not valid, so the script uses `db.getSiblingDB("college")`.
- Pasting the commands one by one into an interactive `mongosh` session works too. Start with `use college`.
- The filters and aggregation pipelines were checked against the lab sheet's expected results with a JavaScript implementation of MongoDB queries (all 21 filters and the three result tables matched). The script itself has not been run against a real `mongod` yet, so paste your own `mongosh` output into `LabLog.md` when you run it.
