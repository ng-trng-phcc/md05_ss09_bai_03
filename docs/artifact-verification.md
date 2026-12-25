# GitLab artifact verification

Configured build job paths: `build/libs/*.jar` and `build/libs/SHA256SUMS`; exact retention declaration: `expire_in: 1 day`, uploaded on success. `user-service.jar` is the expected executable Spring Boot archive; `*-plain.jar` is the non-executable archive. `verify-artifact.sh` checks executable structure, nonzero size and SHA-256.

Physical-workstation Gradle-container preflight only: `./gradlew build -x test` succeeded; executable `build/libs/user-service.jar` is 66,720,413 bytes (63.63 MiB); local-only SHA-256 `6e213710bc5b7eab74e5d5f3977a2ac23380c5bfbe00225a90f21685e131b596`. ZIP structure/manifest and application class were verified. This is NOT a GitLab artifact and cannot satisfy remote integrity evidence.

Physical-workstation Gradle-container preflight only: `./gradlew build -x test` succeeded; executable `build/libs/user-service.jar` is 64 MiB; local-only SHA-256 `6e213710bc5b7eab74e5d5f3977a2ac23380c5bfbe00225a90f21685e131b596`. This is NOT a GitLab artifact and cannot satisfy remote integrity evidence.

Actual remote pipeline ID/job ID/artifact URL/archive size/JAR size/same-job hash/downloaded hash: BLOCKED. The only pushed pipeline (`3247471403`) failed before runner startup (identity verification), and has zero jobs. Do not present the local JAR as a GitLab artifact. GitLab project currently has `keep_latest_artifact=true`; latest successful pipeline artifacts may be retained despite one-day `expire_in`. No GitHub Release was published because the requested authentic remote JAR and its matching remote checksum do not exist yet.
