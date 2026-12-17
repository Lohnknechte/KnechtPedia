## Pull request checklist

Write [ ] for unrelated/unknown/unfullfilled or [X] for fulfilled tasks.

* [ ] Branch is a topic branch, not `main`
* [ ] Change is small and focused
* [ ] Architecture boundaries respected (`app:* → shared:database → shared:core`)
* [ ] Tests added or updated (including error cases)
* [ ] `./gradlew check` passes locally (and macOS iOS tests pass in CI)
* [ ] Kover coverage is at least 60% for `:shared:core` and `:shared:database`
* [ ] Schema changes include numbered `.sqm` migrations and `databases/<n>.db` snapshots
* [ ] No secrets, keystores, or unrelated files included
* [ ] Docs updated if behavior, requirements, or setup changed