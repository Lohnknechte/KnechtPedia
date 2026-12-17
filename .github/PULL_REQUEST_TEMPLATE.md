## Pull request checklist

Write [ ] for unrelated/unknown/unfullfilled or [X] for fulfilled tasks.

* [ ] Branch is a topic branch derived from `dev`
* [ ] Change is small and focused
* [ ] Architecture boundaries respected (`app:* → shared:database → shared:core`)
* [ ] Tests added or updated, including error cases
* [ ] `./gradlew check` passes locally
* [ ] Kover coverage is at least 60% for `:shared:core` and `:shared:database`
* [ ] Schema changes include numbered `.sql` migrations
* [ ] No secrets, keystores, or unrelated files included, or excempt in `.gitignore`
* [ ] Docs updated if behavior, requirements, or setup changed