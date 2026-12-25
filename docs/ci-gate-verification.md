# Sequential CI gate verification

- GitLab execution project: `https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03` (namespace `ng-trng-phcc`, private).
- Project-scoped GitLab CI Lint static validation: `valid: true`, no errors/warnings (API result captured during implementation).
- Initial successful pipeline URL/ID and test/build job IDs/timestamps: not recorded yet; populate only from actual successful GitLab runner API responses.
- Negative verification: not yet performed. Do not state a job was skipped unless an actual pipeline includes a failed `test_job` and skipped `build_job`.
- Restoration commit/pipeline: not yet created/verified.

Expected stage dependency: only after `test_job` exits success does `build_job` become eligible. A failed JUnit test makes `./gradlew test` fail, aborts the remaining test script, and standard stage behavior prevents build. Pipeline YAML does not use `allow_failure`, build `when: always`, or bypass `needs`.

GitLab SS09-01 historically returned `Identity verification is required in order to run CI jobs` in pipeline simulations. Re-test this new project once initial implementation is pushed; if still present, record actual failed pipeline/API output and request account holder to finish official GitLab identity-verification flow. Do not spend money, bypass verification or install another runner.
