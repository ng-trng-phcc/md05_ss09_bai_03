# Ghi chú nghiên cứu chính thức — Session 09 Exercise 03

Ngày kiểm tra: 26-12-2026. Ứng dụng là QuickBite `user-service`; không tìm thấy HRM Spring Boot/Gradle phù hợp trong các checkout DevOps-Lab và backup đã khảo sát. Đây là source substitution kỹ thuật, không hàm ý giảng viên phê duyệt. Snapshot sanitized hiện có được sao chép, không chỉnh upstream: `ng-trng-phcc/md05_ss09_bai_01`, commit `a4e2fe0d1aab76bc3faa1ee410da0daa7252ed97`; source lineage gốc `md05_ss05_bai_04` commit `5734a76ee28cc9a4fd164294fc3ac2b0080b2b9a`. Java 17, Spring Boot 4.1.0, Wrapper Gradle 9.5.1.

## Phát hiện và quyết định

- GitLab `stages` là danh sách có thứ tự. Các job cùng stage có thể song song; stage kế tiếp đợi mọi job stage trước thành công. Hai stage thực khai báo là `test`, `build`; không khai báo `needs` nên không bypass gate. Không dùng `allow_failure`, `when: always` cho build, hoặc `|| true`.
- `services` tạo container phụ trợ trên mạng job do Runner quản lý; alias `postgres` trỏ sang service PostgreSQL. `localhost` trong job container là chính job container, không phải PostgreSQL. Không publish port; service lifecycle gắn với job và bị Runner dọn sau job.
- PostgreSQL image entrypoint dùng `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` khởi tạo database/user; đây là disposable fixture credentials chỉ trong YAML/job isolated, không phải secrets production. GitLab docs cảnh báo việc forward UI vars vào service container có semantics cần thiết lập riêng; pipeline này dùng rõ biến job-local assignment-specific và không giả định UI variable tự forward.
- Job service startup không đảm bảo SQL readiness. Spring `ApplicationContextInitializer` thử kết nối JDBC đã xác thực với timeout 2 s, tối đa 30 lượt/~90 s; xác nhận product, major 14, database và role, rồi Hibernate mới tạo schema. Không chỉ TCP hoặc sleep.
- `application-ci-test.yml` dùng các required env datasource variables không có fallback, PostgreSQL driver bắt buộc, `spring.test.database.replace=none`, test-only `ddl-auto=create-drop` và tắt seeder. Production `ddl-auto:update` không đổi. Giới hạn URL/identity ngăn silent switch về H2/production DB.
- `./gradlew test` chạy JUnit Platform theo project; XML `build/test-results/test/*.xml` ghi thật. Validator bổ sung bắt zero/missing/skipped/failed integration tests và cần evidence line từ JDBC SQL query test.
- `./gradlew build -x test` đóng gói sau test stage, không lặp lại test. Hai job có filesystem/container độc lập; build không có PostgreSQL service. `dependencies: []` ngăn fetch test report artifacts sang job build.
- `artifacts.paths` chọn output workspace; `build/libs/*.jar` bao gồm executable JAR và plain JAR. `expire_in: 1 day` cấu hình TTL (không đảm bảo xóa đúng 24h nếu project `keep_latest_artifact` giữ artifact pipeline thành công mới nhất). Artifacts phân phối output; caches chỉ tái dùng dependencies/intermediate data.
- Docker Registry manifest API ngày kiểm tra trả HTTP 200: `gradle:9.5.1-jdk17` index `sha256:1d769ab80e82b12346e106ad8536a8f659d02167089bebef44448311ee6fb16f`; `postgres:14-alpine` index `sha256:e7d9e6aac7fe3232f7661da103aebc0ce38b04105b46af5e9edd5ef6bc343f20`. CI image Gradle pin theo digest; Wrapper vẫn chọn Gradle distribution 9.5.1.
- Hosted Linux shared runner APIs cho thấy instance `k8s.saas-linux-small-amd64` online và project `shared_runners_enabled=true`; runner runtime chỉ được khẳng định nếu có log job thật. Namespace free báo monthly/purchased minutes hiện 0 vào preflight; một số pipelines trước của SS09-01 cho thấy GitLab đã fail trước khi tạo jobs với `Identity verification is required in order to run CI jobs`. Lint syntax/static vẫn chạy; dry-run hoặc real pipeline cần xác minh lại project này.

## Tài liệu chính thức

1. GitLab YAML/stages: https://docs.gitlab.com/ci/yaml/
2. GitLab job service/network/alias: https://docs.gitlab.com/ci/services/
3. GitLab PostgreSQL service/env: https://docs.gitlab.com/ci/services/postgres/
4. Job artifacts/expiry/keep-latest: https://docs.gitlab.com/ci/jobs/job_artifacts/
5. CI Lint and simulation: https://docs.gitlab.com/ci/yaml/lint/
6. CI variables and service forwarding/security: https://docs.gitlab.com/ci/variables/
7. Project lint API: https://docs.gitlab.com/api/lint/
8. GitLab CLI: https://docs.gitlab.com/cli/
9. Hosted Linux shared runners: https://docs.gitlab.com/ci/runners/hosted_runners/linux/
10. Gradle 9.5.1 Java compatibility: https://docs.gradle.org/9.5.1/userguide/compatibility.html
11. Gradle testing/JUnit Platform: https://docs.gradle.org/9.5.1/userguide/java_testing.html
12. Gradle Wrapper: https://docs.gradle.org/9.5.1/userguide/gradle_wrapper.html
13. Docker Official PostgreSQL image: https://hub.docker.com/_/postgres
14. Spring Boot 4.1 testing: https://docs.spring.io/spring-boot/4.1/reference/testing/
15. Spring Boot 4.1 test slices/@DataJpaTest: https://docs.spring.io/spring-boot/4.1/appendix/test-auto-configuration/slices.html
16. Spring Boot 4.1 SQL and datasource: https://docs.spring.io/spring-boot/4.1/reference/data/sql.html


## Actual runner gate at final verification

After project creation and push, static `glab ci lint` succeeded, but the GitLab CI Lint simulation rejected job creation with `Identity verification is required in order to run CI jobs`. Actual push pipeline `3247471403` failed with `started_at=null` and no jobs. Hosted shared runner inventory being online does not override the account-level restriction. Manual identity verification by the GitLab account owner is required; no purchase or workaround was used.
