# RMIT COSC2299 SEPT Major Project

# Group Information

## Group-P4-04

## Members

- Khayam Alpay (S4018445)
- Saumya Anand (S3931404)
- Mohammed Awad (S3946625)
- Joy El-Hayek (S3972828)
- William More (S3968768)
- Zen Jet Yew (S3928350)

## Codebase organisation

All documents for milestone 3 are included in the "docs" folder, under Milestone 3.
This includes:

- Meeting minutes for all meetings conducted in Sprint 2.
- Tutor Agreement on the webapp's architecture and the deployment of the docker image.
- Results of tests executed
- Final version of the SRS document

Under the main file, we have structured the codebase as follows:
Under the java folder:

- [Controllers](https://github.com/cosc2299-2025/team-project-group-p04-04/tree/main/src/main/java/au/edu/rmit/sept/webapp/controllers): Each controller is added under this folder.
- [Services](https://github.com/cosc2299-2025/team-project-group-p04-04/tree/main/src/main/java/au/edu/rmit/sept/webapp/services): Each service is added under this folder. We have a service interface as well as an implementation, in 2 separate files.
- [Repositories](https://github.com/cosc2299-2025/team-project-group-p04-04/tree/main/src/main/java/au/edu/rmit/sept/webapp/repositories): Each repository is added under this folder. We have a repository interface as well as an implementation, in 2 separate files.
- [Models](https://github.com/cosc2299-2025/team-project-group-p04-04/tree/main/src/main/java/au/edu/rmit/sept/webapp/models): Each model is added under this folder.

Under the test folder, the same structure used in the java folder is used, but for tests. We have folders for the controller tests, model tests, services tests, and repositories tests.
The controller tests also include tests for UI verification.

We also have a separate resources folder, which is organised as follows:

1. [DB Migration](https://github.com/cosc2299-2025/team-project-group-p04-04/tree/main/src/main/resources/db/migration): contains files for db migration purposes using flyway.
2. [Static](https://github.com/cosc2299-2025/team-project-group-p04-04/tree/main/src/main/resources/static): contains all css and js files used throughout the codebase.
3. [Templates](https://github.com/cosc2299-2025/team-project-group-p04-04/tree/main/src/main/resources/templates): contains all html pages used in the application, organised based on the feature it displays.

In addition to that, a License.md file has been created to declare all licenses being used in this project, as well as a docker compose file for the docker containerisation.

## CI/CD Implementation
We have created the file [project-ci.yml](.github\workflows\project-ci.yml), which does the following:
1. Trigger: Runs on pushes to `dev` or `main` branches.
2. Build & Test (build-backend):
- Checks out code and sets up JDK 17.
- Builds project and runs tests with Maven.
- Uploads JAR artifact and JaCoCo coverage report.
3. Deploy to Docker Hub (deploy-to-dockerhub):
- Runs only on main.
- Logs into Docker Hub using GitHub secrets.
- Builds Docker image with latest and commit-specific tag.
- Pushes images to Docker Hub and confirms deployment.
- Uses Environment variables: (set up in the `.env` file and ignored through a `.dockerignore` file)
`DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`, `DOCKERHUB_REPO`.

## Docker Image
**Dockerfile**
- Multi-stage build: keeps final image small.
- Builder stage: uses JDK 17, downloads dependencies, builds the app JAR.
- Runner stage: uses JRE 17, copies the JAR, exposes port 8080, and runs the app.
- Purpose: Produces a lightweight, production-ready Docker image for the Spring Boot application.

**docker-compose.yml**
- web: Runs the Spring Boot app, connects to MySQL, exposes port 8080.
- db: MySQL database, persistent data volume, health-checked, exposes port 3307.
- adminer: Web UI for database management, exposes port 9000.
- Volume: mysql_data persists database data.
- Purpose: Orchestrates app, database, and admin tool for development or testing.

## Deployment
We have deployed the docker image to Docker Hub.

## GitHub Projects Board

The board has been organised the following way at the beginning of the sprint.

1. Epics have been created for the major features of the application: Event Management, User Participation, Event Recommendations, Event Gallery, Admin Tools, Extension Features, and Online Payment. These epics have the label "Epic".
2. Stories have been created under each of these epics, with the label "Story".
3. Subtasks, with the type "Task" have been created under each story in Sprint 2. We have subtasks for developping the feature, as well as writing unit tests for it and testing it.
4. Tickets (stories and subtasks) that are included in Sprint 2 have been marked as To Do.
5. A priority has been assigned to each story in sprint 2.

At this point in time, all tickets have been closed.

# How to Run the Project

## 1) Install & Start Docker

- **Windows/Mac:** Download Docker Desktop: https://www.docker.com/products/docker-desktop/
- Launch Docker Desktop so the Docker engine is running.

## 2) Log in to Docker through the terminal
If you don't have a docker account, create one at https://app.docker.com/signup?state=hKFo2SBtdlZQYTlDUmFjNVktdXp1cGE2U1RWdWVrOVJ2ZEMwWaFur3VuaXZlcnNhbC1sb2dpbqN0aWTZIHJCeGF5QXRIaG00RGxtT2hlU281bWNSci1FRlZqWmZio2NpZNkgRmkyQ0VleDZtMzhkS1lxdnZaWVljSms5SUN0cGc3ZzQ

From the **project root** in your terminal, log in to docker by running: 
```bash
docker login
```

## 3) Pull the latest Docker image:
From the **project root** in your terminal, run command:
```bash
docker compose pull
```

## 4) Run the Wesbite:
From the **project root** in your terminal, run command:
```bash
docker compose up
```

**(Optional) Connect to MySQL inside the container:**

```bash
docker exec -it sept_mysql mysql -u sept -p
# when prompted, enter password: sept
```

## Notes
Project can be built by running the following command in the **project root**:
```bash
mvn clean install
```

## 5) Stop the Database

When you’re done, click ctrl + C, and then run:
````bash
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
````

If you only have Maven (no `mvnw`):

```bash
mvn -Dflyway.url=jdbc:mysql://127.0.0.1:3307/webapp \
    -Dflyway.user=sept \
    -Dflyway.password=sept \
    org.flywaydb:flyway-maven-plugin:10.10.0:repair
```

If that still does not work, you can install the mvn wrapper by running: 
```bash
mvn wrapper:wrapper
```

## Records

- Github repository: https://github.com/cosc2299-2025/team-project-group-p04-04
- Github Project Board : https://github.com/orgs/cosc2299-2025/projects/29/views/1
- Teams Channel: https://teams.microsoft.com/l/team/19%3A5ygZBtUYhmXzaQJTXyQi9jtxzG6MwjTQpGH4POngSSQ1%40thread.tacv2/conversations?groupId=53264012-1001-4b43-8009-b09cbc47e86a&tenantId=d1323671-cdbe-4417-b4d4-bdb24b51316b

See [Instructions](INSTRUCTIONS.md)
