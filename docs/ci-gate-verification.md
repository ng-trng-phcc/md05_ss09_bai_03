# Sequential CI gate verification

- GitLab execution project: `https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03` (namespace `ng-trng-phcc`, private).
- Project-scoped GitLab CI Lint static validation: `valid: true`, no syntax/schema errors or warnings. Static validation merged the configuration into the expected two declared stages plus GitLab built-in `.pre`/`.post` stages.
- Actual first push pipeline: [3247471403](https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03/-/pipelines/3247471403), commit `de53ad1721b4dbfe75f13c958fc3f83f91cb9d22`. API says `failed`; `started_at=null`; `finished_at=2026-12-25T17:13:16.273Z`; Jobs API `[]`. This is a pre-run account restriction, not a test-stage failure or proof of the gate.
- CI Lint dry-run/simulation on `main`: rejected with actual error `Identity verification is required in order to run CI jobs`; returned `jobs: []`. No successful test/build job IDs or stage timestamps exist.
- Pipeline after implementation/evidence commit `5ac84179a33e59693c280270c562448e4f8fa6c0`: [3247493900](https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03/-/pipelines/3247493900), status `failed` before runner start, no jobs. Earlier pipeline [3247489982](https://gitlab.com/ng-trng-phcc/md05_ss09_bai_03/-/pipelines/3247489982), SHA `0dd37de93de37fc1c8572a0cb965325d0c1f3a84`, also had `started_at=null`, `finished_at=2026-12-25T17:23:47.329Z`, Jobs API `[]`. A final documentation-only commit follows; its pipeline is checked separately and does not imply runner execution.
- Negative verification: not yet performed. Do not state a job was skipped unless an actual pipeline includes a failed `test_job` and skipped `build_job`.
- Restoration commit/pipeline: not yet created/verified.

Expected stage dependency: only after `test_job` exits success does `build_job` become eligible. A failed JUnit test makes `./gradlew test` fail, aborts the remaining test script, and standard stage behavior prevents build. Pipeline YAML does not use `allow_failure`, build `when: always`, or bypass `needs`.

GitLab SS09-01 previously returned `Identity verification is required in order to run CI jobs` in pipeline simulations. The restriction is confirmed again on this new project after push. User/account-holder manual action is required: complete GitLab's official identity-verification requirement for CI job execution, then rerun CI Lint simulation and push/trigger the pipeline. Do not spend money, bypass verification or install another runner.

No controlled negative test commit was pushed: GitLab would reject any test job before execution, so a negative result could not demonstrate the test-stage gate. No restoration commit/pipeline, successful remote pipeline, real service-start screenshot, or JAR artifact download exists. The evidence directory has the actual command record only; no screenshots are claimed.
