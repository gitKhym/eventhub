
# RMIT COSC2299 SEPT Major Project

# Group Information

## Group-P4-04

## Members
* Khayam Alpay   (S4018445)
* Saumya Anand   (S3931404)
* Mohammed Awad  (S3946625)
* Joy El-Hayek   (S3972828)
* William More   (S3968768)
* Zen Jet Yew    (S3928350)

## Codebase organisation
All documents for milestone 1 are included in the "docs" folder, under Milestone 1.
A new folder called "Meeting Minutes" is created within it, as well as a subfolder for Sprint 0.

All meeting minutes of meetings held during Sprint 0 are added to it.

We also have a separate folder for Sprint Planning notes called "SprintPlanning". At the moment it only contains sprint planning notes for sprint 1.
We also have a separate folder for Sprint Retro notes called "SprintRetro". At the moment it only contains sprint retro notes for sprint 0.

In addition to that, the docs folder contains the Definition of Done we have adopted for all stories on the board, as well as the SRS document.

## GitHub Projects Board
The board has been organised the following way:
1. Epics have been created for the major features of the application: Event Management, User Participation, Event Recommendations, Event Gallery, Admin Tools, Extension Features, and Online Payment. These epics have the label "Epic".
2. Stories have been created under each of these epics, with the label "Story".
3. Subtasks, with the type "Task" have been created under each story in Sprint 1. We have subtasks for developping the feature, as well as writing unit tests for it and testing it.
4. Tickets (stories and subtasks) that are included in Sprint 1 have been marked as To Do, while the rest of the tickets are kept in backlog for now.
5. A new "Priority" field has been created and added to the board, with the options: Highest, High, Medium, Low, Lowest. A priority has been assigned to each story in sprint 1.

# How to Run the Project

## 1) Install & Start Docker

* **Windows/Mac:** Download Docker Desktop: https://www.docker.com/products/docker-desktop/
* Launch Docker Desktop so the Docker engine is running.

## 2) Start the Database (Docker Compose)

From the **project root** in your terminal:

```bash
docker compose up -d
```

This starts the database container in the background.

**Verify it’s running:**

```bash
docker ps
```

**(Optional) Connect to MySQL inside the container:**

```bash
docker exec -it sept_mysql mysql -u sept -p
# when prompted, enter password: sept
```

## 3) Build the Project

In a (separate) terminal at the project root:

```bash
mvn clean install
```

## 4) Run the Website

### macOS / Linux

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

### Windows

```bash
mvn spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=mysql"
```

## 5) Stop the Database

When you’re done:

```bash
docker compose down

# Fix Flyway Migration Issues

If you hit Flyway checksum/validation errors, run **Flyway Repair** to reconcile the schema history.

## Windows (PowerShell)


mvn `
  "-Dflyway.url=jdbc:mysql://127.0.0.1:3307/webapp" `
  "-Dflyway.user=sept" `
  "-Dflyway.password=sept" `
  org.flywaydb:flyway-maven-plugin:10.10.0:repair



## macOS (zsh/bash)

If you have the Maven wrapper:

```bash
./mvnw -Dflyway.url=jdbc:mysql://127.0.0.1:3307/webapp \
       -Dflyway.user=sept \
       -Dflyway.password=sept \
       org.flywaydb:flyway-maven-plugin:10.10.0:repair
```

If you only have Maven (no `mvnw`):

```bash
mvn -Dflyway.url=jdbc:mysql://127.0.0.1:3307/webapp \
    -Dflyway.user=sept \
    -Dflyway.password=sept \
    org.flywaydb:flyway-maven-plugin:10.10.0:repair
```



## Records

* Github repository: https://github.com/cosc2299-2025/team-project-group-p04-04
* Github Project Board : https://github.com/orgs/cosc2299-2025/projects/29/views/1
* Teams Channel: https://teams.microsoft.com/l/team/19%3A5ygZBtUYhmXzaQJTXyQi9jtxzG6MwjTQpGH4POngSSQ1%40thread.tacv2/conversations?groupId=53264012-1001-4b43-8009-b09cbc47e86a&tenantId=d1323671-cdbe-4417-b4d4-bdb24b51316b

See [Instructions](INSTRUCTIONS.md)


