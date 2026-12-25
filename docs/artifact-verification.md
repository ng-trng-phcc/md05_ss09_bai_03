# GitLab artifact verification

Configured build job paths: `build/libs/*.jar` and `build/libs/SHA256SUMS`; exact retention declaration: `expire_in: 1 day`, uploaded on success. `user-service.jar` is the expected executable Spring Boot archive; `*-plain.jar` is the non-executable archive. `verify-artifact.sh` checks executable structure, nonzero size and SHA-256.

Actual remote pipeline ID, job ID, artifact URL/archive size, JAR size, same-job hash and downloaded hash: pending a real successful GitLab build job and artifact API download. Local output must not be substituted. GitLab project currently has `keep_latest_artifact=true`; latest successful pipeline artifacts may be retained despite the configured one-day expiration. A separately published GitHub Release can preserve a verified remote artifact after expiry, but has not yet been published.
