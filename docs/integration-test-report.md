# PostgreSQL integration-test report

## Thiết kế suite

Spring Boot `@SpringBootTest`, JUnit Jupiter/AssertJ, actual Spring Data repositories, `DataSource` và `JdbcTemplate` kết nối từ profile `ci-test` tới PostgreSQL 14 service. `PostgreSqlReadiness` là bounded authenticated-JDBC check trước context; test JDBC identity thêm independent assertions trên connection + SQL. Mỗi method transactional; Hibernate test-only `create-drop`; fixture usernames riêng, không production data/seed.

`PostgreSqlRepositoryIntegrationTest`:

1. `persistsAndRetrievesUserAfterClearingPersistenceContext` — `UserRepository.saveAndFlush`, ID, clear `EntityManager`, `findById`, verify persisted fields/role.
2. `findsOnlyTheRequestedUsername` — writes two rows, calls actual `findByUsername`, excludes missing/unrelated username, verifies count.
3. `enforcesExistingUniqueUsernameConstraint` — duplicate existing `@Column(unique=true)` username; real flush must throw `DataIntegrityViolationException` caused by SQL exception.
4. `updatesWalletAndQueriesByActualUserRelationship` — inserts two Users, persists/updates/flushes wallet, clears persistence context, queries actual `findByUserId`, verifies amount and ownership isolation.
5. `verifiesRealPostgreSql14AndDedicatedDatabase` — metadata product/major version, SQL current_database/current_user/server_version_num and assignment-scoped identity.

Pre-existing `UserServiceApplicationTests.contextLoads` is retained and runs against the same isolated PostgreSQL profile. A test context itself is not counted as a meaningful DB assertion. `scripts/verify-test-results.sh` requires all five integration test methods present/passing, no failures/errors/skips, >=6 total, and PostgreSQL SQL identity evidence in integration test report.

## Result record

- PostgreSQL image: `postgres:14-alpine`; actual server major and database must be reported from `POSTGRES_VERIFIED` test output.
- Expected test database: `quickbite_ss09_bai03_test`.
- Profile: `ci-test`; datasource via mandatory `SPRING_DATASOURCE_*` env; no embedded replacement/fallback.
- XML: `build/test-results/test/TEST-*.xml`; HTML: `build/reports/tests/test/`.
- Test class names: `PostgreSqlRepositoryIntegrationTest`, plus preserved `UserServiceApplicationTests`.
- Physical-workstation disposable-container preflight: 6 total, 6 passed, 0 failures, 0 errors, 0 skipped. JUnit XML suites: `PostgreSqlRepositoryIntegrationTest` 5/5 and `UserServiceApplicationTests` 1/1; all five required DB tests plus the retained context test executed. This is local evidence only, not GitLab runner evidence.
- Verified test report evidence: PostgreSqlRepositoryIntegrationTest.xml (5/5); UserServiceApplicationTests.xml (1/1). Actual JDBC identity `POSTGRES_VERIFIED product=PostgreSQL major=14 server_version_num=140025 database=quickbite_ss09_bai03_test`. Job logs were not captured from GitLab.
- GitLab remote test execution: BLOCKED before runner allocation. Pipeline `3247471403` has no jobs; the CI-Lint dry-run returns the account identity-verification error. Do not infer remote test success from the local preflight.

Limitations: this focused suite tests selected persistence, derived queries, existing uniqueness and wallet behavior; it does not establish complete business correctness, concurrency, REST/API behavior, migration compatibility (application uses Hibernate schema generation, no Flyway/Liquibase found), performance or full deployment correctness.
