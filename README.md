# Rikkei DevOps — Module 05 / Session 09 / Exercise 03

## Mục tiêu

Thực hành GitLab CI/CD tuần tự với đúng hai stage `test` → `build`, PostgreSQL ephemeral trong test job, database integration tests thật qua Gradle, và JAR artifacts cấu hình retention một ngày.

## Nguồn và phạm vi

QuickBite `user-service` từ `https://github.com/ng-trng-phcc/md05_ss05_bai_04`, upstream commit `5734a76ee28cc9a4fd164294fc3ac2b0080b2b9a`; dùng sanitized snapshot SS09-01 commit `a4e2fe0d1aab76bc3faa1ee410da0daa7252ed97`. Không tìm thấy HRM Spring Boot/Gradle tương thích trong các coursework/backup đã khảo sát. Đây là substitution kỹ thuật; không tuyên bố giảng viên phê duyệt. Giữ domain và business logic user-service.

Java 17, Spring Boot 4.1.0, Gradle Wrapper 9.5.1. Hardening: database/JWT/bootstrap credentials required from environment, không fallback secret mặc định; demo seeder password lấy từ `QUICKBITE_BOOTSTRAP_PASSWORD`; integration-test profile tắt seeder. Không sửa upstream repository.

## CI configuration

```yaml
default:
  image: gradle:9.5.1-jdk17@sha256:1d769ab80e82b12346e106ad8536a8f659d02167089bebef44448311ee6fb16f
  tags:
    - saas-linux-small-amd64
  before_script:
    - java -version
    - chmod +x ./gradlew
    - export GRADLE_USER_HOME="$CI_PROJECT_DIR/.gradle"

stages:
  - test
  - build

test_job:
  stage: test
  timeout: 15 minutes
  services:
    - name: postgres:14-alpine
      alias: postgres
  variables:
    # Disposable fixtures only. No host port is published; never reuse elsewhere.
    POSTGRES_DB: "quickbite_ss09_bai03_test"
    POSTGRES_USER: "ci_ss09_bai03"
    POSTGRES_PASSWORD: "ss09-bai03-disposable-only"
    SPRING_DATASOURCE_URL: "jdbc:postgresql://postgres:5432/quickbite_ss09_bai03_test"
    SPRING_DATASOURCE_USERNAME: "ci_ss09_bai03"
    SPRING_DATASOURCE_PASSWORD: "$POSTGRES_PASSWORD"
    SPRING_PROFILES_ACTIVE: "ci-test"
  script:
    - export JWT_SECRET_KEY="$(head -c 48 /dev/urandom | base64 | tr -d '\n')"
    - ./gradlew test
    - bash scripts/verify-test-results.sh
  artifacts:
    when: always
    reports:
      junit:
        - build/test-results/test/*.xml
    paths:
      - build/reports/tests/test/
      - build/test-results/test/*.xml
    expire_in: 1 day

build_job:
  stage: build
  timeout: 15 minutes
  dependencies: []
  script:
    - ./gradlew build -x test
    - ls -lh build/libs/
    - sha256sum build/libs/*.jar | tee build/libs/SHA256SUMS
    - bash scripts/verify-artifact.sh build/libs/user-service.jar "$(sha256sum build/libs/user-service.jar | cut -d ' ' -f 1)"
  artifacts:
    paths:
      - build/libs/*.jar
      - build/libs/SHA256SUMS
    expire_in: 1 day
    when: on_success
```

`stages` là thứ tự pipeline: test trước build. GitLab chờ stage trước thành công; test fail ngăn build. Không có `allow_failure`, `when: always` ở build hay `needs: []`. Jobs chạy trong môi trường/filesystem riêng; build không thừa hưởng DB/test filesystem, không có PostgreSQL service. `dependencies: []` tránh truyền test-report artifacts.

Test job dùng verified official `gradle:9.5.1-jdk17` (index digest pinned) với Gradle Wrapper 9.5.1, và service `postgres:14-alpine` alias `postgres`. GitLab Runner đặt service trên job network; `postgres` resolve tới service container. `localhost` là chính Gradle job container, nên không đúng. Không publish host port. GitLab quản lý PostgreSQL service tạm thời trong job, sau đó lifecycle job kết thúc; không tạo DB deployment bền vững.

`POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` là disposable per-job PostgreSQL init fixture, không credentials thật/production. Pipeline ánh xạ `SPRING_DATASOURCE_*` qua `jdbc:postgresql://postgres:5432/...`; không dựa vào UI var tự forward sang service. Profile datasource không có fallback. Readiness initializer thực hiện SQL qua JDBC với retry giới hạn và xác nhận product/version/db/user trước Hibernate.

## Tests và ý nghĩa build

Unit Tests có thể dùng mock, nhưng snapshot này không có suite mock-based đáng kể. `UserServiceApplicationTests.contextLoads` là smoke/context test, không được tính là database integration assertion; Integration Tests trong `PostgreSqlRepositoryIntegrationTest` thật sự ghi/flush/đọc/query/update/check unique constraint và kiểm tra PostgreSQL 14 identity. Suite yêu cầu tối thiểu năm integration assertions/cases cùng context test; validator từ chối test absent/skip/fail. Test-only schema `create-drop`, seeder disabled. Đây không chứng minh toàn bộ service đúng.

`./gradlew test`: standard JUnit Platform Gradle test task, XML dưới `build/test-results/test/`, HTML dưới `build/reports/tests/test/`; CI kiểm tra kết quả sau lệnh. `./gradlew build -x test`: compile/package ở stage sau, bỏ chạy test lần nữa vì test đã chạy trước; không phải deployment và không chứng minh triển khai ứng dụng. Build sinh executable `build/libs/user-service.jar` và có thể thêm `*-plain.jar`.

## CI/artifact state

GitLab project namespace `ng-trng-phcc`: https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03 . Project-scoped static CI Lint trả `valid: true`, không lỗi/cảnh báo. Pipeline đầu [3247471403](https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03/-/pipelines/3247471403) và pipeline final commit [3247493900](https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03/-/pipelines/3247493900) đều bị từ chối trước runner execution; `started_at=null`, Jobs API rỗng. CI Lint simulation trả `Identity verification is required in order to run CI jobs`. Vì vậy remote test/build/one-day artifact và negative gate chưa được thực thi; account owner phải hoàn tất GitLab identity verification. Local Docker tests/build pass không phải remote CI proof. Không có runtime screenshot/artifact/Release giả lập.

`artifacts.paths: build/libs/*.jar` chọn JAR files; `expire_in: 1 day` là retention configuration, không nhất thiết xóa đúng sau 24h do keep-latest successful artifact setting. Artifact phục vụ phân phối outputs, khác cache dependencies. Chỉ biết local JAR preflight hash `6e213710bc5b7eab74e5d5f3977a2ac23380c5bfbe00225a90f21685e131b596`; không phải remote. Remote JAR/checksum và Release yêu cầu chạy được GitLab job trước.

## Local reproduction

Cần Java 17, Docker rootless/local engine, và riêng network cho bài này. Tạo PostgreSQL 14 container không publish port, alias `postgres`; nối Gradle container vào đúng network và cung cấp `SPRING_DATASOURCE_*`, `SPRING_PROFILES_ACTIVE=ci-test`, test-only random `JWT_SECRET_KEY`, rồi chạy:

```bash
./gradlew test
bash scripts/verify-test-results.sh
./gradlew build -x test
```

No H2 fallback; không dùng database thật. Sau preflight xóa đúng container/network bài này. Local pass không phải remote CI proof.

## Tài liệu/evidence

- [Research](docs/research-notes.md)
- [Architecture](docs/pipeline-architecture.md)
- [Integration tests](docs/integration-test-report.md)
- [Gate verification](docs/ci-gate-verification.md)
- [Artifact verification](docs/artifact-verification.md)
- [Executed command record](homework/session_09/exercise_03/linux_commands.txt)
- Screenshot status: the requested GitLab runtime/job/artifact screenshots are not applicable/available because no runner job could be created. No screenshots were fabricated.
- See the verified local PostgreSQL 14.25 preflight and the actual GitLab identity-verification blocker in the reports.
