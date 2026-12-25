# Kiến trúc pipeline

## Provenance và substitution

Nguồn: QuickBite `user-service`, upstream repository `https://github.com/ng-trng-phcc/md05_ss05_bai_04`, revision `5734a76ee28cc9a4fd164294fc3ac2b0080b2b9a`. Snapshot đã xác minh và harden ở SS09-01, `https://github.com/ng-trng-phcc/md05_ss09_bai_01`, commit `a4e2fe0d1aab76bc3faa1ee410da0daa7252ed97`; snapshot working tree sạch lúc copy. Không thấy HRM phù hợp trong checkout/backup được tìm. Substitution được khai báo minh bạch, không nhận/phỏng đoán phê duyệt giảng viên. Giữ identity, domain và logic thực của QuickBite; không tạo hệ thống HRM giả. Java 17, Spring Boot 4.1.0, Gradle Wrapper 9.5.1, PostgreSQL.

## Pipeline

`.gitlab-ci.yml` khai báo đúng hai stage theo thứ tự `test`, `build`. `test_job` dùng Gradle JDK17 và dịch vụ `postgres:14-alpine` alias `postgres`; đưa ba `POSTGRES_*` local disposable variables và datasource Spring tới `jdbc:postgresql://postgres:5432/quickbite_ss09_bai03_test`. Job chạy `./gradlew test`, xác thực test XML/counts, rồi upload JUnit/report artifact. Runner Docker/Kubernetes tự tạo network job/service; `postgres` resolve sang service container, còn `localhost` chỉ job container. Không expose host port. PostgreSQL lifecycle gắn với test job, không phải deployment bền vững.

`PostgreSqlReadiness` dùng chính JDBC driver và credentials để SQL-query DB/user; retries có giới hạn, xác minh product/version 14 trước khi Spring/Hibernate tạo schema. Profile test required env, không fallback DB. Hibernate `create-drop` chỉ ở test, `spring.test.database.replace=none`, seeder tắt.

`build_job` ở stage build chỉ đủ quyền truy cập repo và Java/Gradle; không có postgres service. Jobs có môi trường/filesystem riêng: không kế thừa DB container hoặc build outputs của job test. `dependencies: []` loại việc tải test artifacts; project cache `.gradle` chỉ nhằm dependencies. `./gradlew build -x test` tạo package sau khi test stage pass mà không chạy tests lần hai. Mặc định semantics stage đợi stage trước thành công; không `needs: []`, no `allow_failure`, no `when: always` ở build.

Build artifact là `build/libs/*.jar` cộng checksum, `expire_in: 1 day`, `when: on_success`. Wildcard có executable `user-service.jar` lẫn plain `user_service-0.0.1-SNAPSHOT-plain.jar`; chỉ Boot archive có `META-INF/MANIFEST.MF`, `BOOT-INF/classes`, `BOOT-INF/lib`. `keep_latest_artifact` GitLab có thể giữ artifact pipeline success mới nhất quá TTL cấu hình. Artifact không phải cache.

## Kết quả execution

CI Lint static được gọi bằng API project context `90740665` và trả `valid: true`, zero errors/warnings. Sau push, pipeline `3247471403` URL `https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03/-/pipelines/3247471403` fail trước khi bắt đầu; `started_at=null`, Jobs API rỗng. Dry-run CI Lint trả nguyên văn `Identity verification is required in order to run CI jobs`. Không có runner identity/executor, job logs, remote test/build, timestamps, artifact upload/download, remote checksum hoặc screenshot runtime. Local Docker execution là preflight riêng, không thay thế GitLab; account holder phải hoàn tất identity verification để tiếp tục.
