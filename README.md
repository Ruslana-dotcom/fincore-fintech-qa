# FinCore QA

API tests for money transfers in a made-up digital bank.

The expensive failures here are charging a client twice and letting a balance go wrong. So the tests check the balance after each operation, not only the status code.

**Stack:** Java 17, TestNG, RestAssured, Allure, Selenium, PostgreSQL, Postman

## What is tested

| Scenario | Expected result |
|---|---|
| Successful transfer | 201, sender is debited by the exact amount |
| Retry with the same idempotency key | Same transfer ID, money moves once |
| Not enough funds | 409, balance unchanged |
| Zero or negative amount | 400 |
| UI: sign in | Accounts page opens |

## Run

You need JDK 17+ and Maven 3.9+.

```bash
mvn clean test
```

There is no real product behind this project. The tests start a small in-memory fake of the API (`FakeBankApi`), so they work right after cloning. A green run shows how the tests are built, not the quality of a real system.

To run the same tests against another environment with the same API and test data:

```bash
mvn clean test -DbaseUrl=https://your-test-env
```

The UI test needs Chrome installed:

```bash
mvn test -Dsuite=testng-ui.xml
```

To open the Allure report:

```bash
mvn allure:serve
```

## Project layout

```
src/test/java/portfolio/
  api/    tests and shared request setup
  stub/   fake API
  ui/     page object and one browser test
db/       schema and seed data for the local database
sql/      queries for investigating data issues
postman/  manual smoke requests
```

## Database and Postman

The SQL part is a separate sandbox: the fake API does not write to it.

```bash
docker compose up -d
docker compose exec -T postgres psql -U qa_runner -d qa_sandbox < sql/checks.sql
```

For Postman, start the fake API and import `postman/collection.json`:

```bash
java src/test/java/portfolio/stub/FakeBankApi.java
```

## Not covered yet

- Concurrent transfers from one account
- Reusing an idempotency key with a different body
- Currency conversion and fees
