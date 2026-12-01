# Indexes and Query Optimization (Oracle, Java)

First assignment for the **Database Design** course (2025-2026), on the topic **"Indexes and Query Optimization"**. It has two parts: a theoretical exercise on file organization and B+ tree indexes, and a practical exercise where Java programs load data into an **Oracle** database and study how the query optimizer executes a join, before and after creating an index.

The code is written in **Java** and talks to Oracle through **JDBC**. The full answers and the analysis of the execution plans are in the report PDF.

---

## Table of contents

- [Repository contents](#repository-contents)
- [Exercise 1: File organization and B+ trees](#exercise-1-file-organization-and-b-trees)
- [Exercise 2: Execution plans in Oracle](#exercise-2-execution-plans-in-oracle)
- [Database schema](#database-schema)
- [The Java programs](#the-java-programs)
- [Requirements](#requirements)
- [Configuration (db.properties)](#configuration-dbproperties)
- [How to run](#how-to-run)
- [Results](#results)

---

## Repository contents

| File | What it is |
|---|---|
| `InsertEmployees.java` | Inserts 200,000 randomly generated employees into the `EMPLOYEE` table. |
| `PrintEmployeesDeptLocation.java` | Runs a 3-table join and prints every employee with the location of their department. |
| `PrintExecutionPlan.java` | Prints the Oracle execution plan of that join, creates an index on `EMPLOYEE(Dno)` and prints the plan again. |
| `ΕΡΓΑΣΙΑ 1.pdf` | The report (in Greek) with all the calculations and the analysis of the execution plans. |

---

## Exercise 1: File organization and B+ trees

A theoretical exercise on a file of **2,000,000 records** of 1,000 bytes each, stored in blocks of 4,096 bytes, with a block transfer time of 0.05 ms.

| Question | Result |
|---|---|
| Blocking factor (records per block) | 4 |
| Unused space per block | 96 bytes |
| Blocks needed for the whole file | 500,000 |
| Heap file, equality search (average, half the blocks) | 250,000 blocks, 12,500 ms |
| Heap file, range search (full scan) | 500,000 blocks |
| B+ tree: max entries per leaf | 131 |
| B+ tree: max keys per internal node | 113 |
| B+ tree: order *d* | 57 |
| B+ tree with internal nodes 2/3 full (fanout 76): levels | 4 |
| Index size | 15,473 blocks |
| Search cost (4 levels + 3 extra leaves) | 7 blocks, 0.35 ms |

---

## Exercise 2: Execution plans in Oracle

The practical part uses the classic company schema and this query:

```sql
SELECT E.Lname, E.Fname, DL.Dlocation
FROM EMPLOYEE E
JOIN DEPARTMENT D       ON E.Dno = D.Dnumber
JOIN DEPT_LOCATIONS DL  ON D.Dnumber = DL.Dnumber;
```

Steps:

1. Fill `EMPLOYEE` with **200,000** rows.
2. Run the query and print the results.
3. Print and explain the **execution plan** (`EXPLAIN PLAN` + `DBMS_XPLAN.DISPLAY`).
4. Create an index on `EMPLOYEE(Dno)` and compare the plan.

---

## Database schema

The programs expect these tables to already exist (they are not created by the code):

- **EMPLOYEE** (`Fname`, `Minit`, `Lname`, `SSN`, `Bdate`, `Address`, `Sex`, `Salary`, `SUPERSSN`, `Dno`)
- **DEPARTMENT** (`Dnumber`, ...), with at least one department
- **DEPT_LOCATIONS** (`Dnumber`, `Dlocation`)

Oracle also needs a `PLAN_TABLE` for `EXPLAIN PLAN` (it exists by default in recent versions).

---

## The Java programs

### InsertEmployees

- Reads all department numbers from `DEPARTMENT`.
- Generates 200,000 employees: names `FN1`/`LN1` ... `FN200000`/`LN200000`, unique sequential SSNs starting at 1,000,000,001, random birth date (1950-1999), random address, sex, salary (100,000 to 999,999) and a random existing department.
- Uses a `PreparedStatement` with **batch inserts**, executing and committing every 1,000 rows.

### PrintEmployeesDeptLocation

- Runs the join query above and prints `Lname | Fname | Department Location` for every row.

### PrintExecutionPlan

- Prints the execution plan of the join **before** the index.
- Runs `CREATE INDEX idx_employee_dno ON EMPLOYEE(Dno)` (if the index already exists, Oracle error ORA-00955 is caught and a message is printed).
- Prints the execution plan **after** the index.

---

## Requirements

- **Java** 8 or newer (JDK)
- An **Oracle Database** (for example Oracle XE, or a university Oracle account)
- The **Oracle JDBC driver** (`ojdbc8.jar` or `ojdbc11.jar`)
- The schema tables described above

---

## Configuration (db.properties)

All three programs read the connection details from a `db.properties` file on the **classpath** (for example `src/main/resources/db.properties` in a Maven project). This file is **not** included in the repository, so you have to create it:

```properties
db.url=jdbc:oracle:thin:@localhost:1521/XEPDB1
db.user=YOUR_USERNAME
db.password=YOUR_PASSWORD
```

> Do not commit your real `db.properties`. Add it to `.gitignore`.

---

## How to run

The files use the package `org.example`.

### Option 1: IntelliJ IDEA (Maven)

1. Create a Maven project and put the `.java` files in `src/main/java/org/example/`.
2. Add the Oracle JDBC driver to `pom.xml`:
   ```xml
   <dependency>
       <groupId>com.oracle.database.jdbc</groupId>
       <artifactId>ojdbc11</artifactId>
       <version>23.3.0.23.09</version>
   </dependency>
   ```
3. Create `src/main/resources/db.properties` as shown above.
4. Run the programs in this order:
   1. `InsertEmployees`
   2. `PrintEmployeesDeptLocation`
   3. `PrintExecutionPlan`

### Option 2: From the terminal

```bash
# folder layout: org/example/*.java, db.properties in the current folder
javac -cp ojdbc11.jar org/example/*.java

# Linux / macOS
java -cp .:ojdbc11.jar org.example.InsertEmployees
java -cp .:ojdbc11.jar org.example.PrintEmployeesDeptLocation
java -cp .:ojdbc11.jar org.example.PrintExecutionPlan

# Windows: use ; instead of :
java -cp .;ojdbc11.jar org.example.InsertEmployees
```

---

## Results

Execution plan of the join (before the index), read from the bottom up:

| Id | Operation | Rows | Cost |
|---|---|---|---|
| 0 | SELECT STATEMENT | 334K | 584 |
| 1 | HASH JOIN | 334K | 584 |
| 2 | INDEX FULL SCAN (primary key of DEPT_LOCATIONS) | 5 | 1 |
| 3 | TABLE ACCESS FULL (EMPLOYEE) | 200K | 582 |

- Oracle builds a hash table from the small input (5 department locations) and probes it with the 200,000 employees.
- The full scan of `EMPLOYEE` is by far the most expensive step.

**After creating the index on `EMPLOYEE(Dno)` the plan did not change.** The query has no `WHERE` clause, so it needs every row of `EMPLOYEE` anyway. With such low selectivity the optimizer decides a full table scan is cheaper than using the index.

The full analysis is in the report PDF.
