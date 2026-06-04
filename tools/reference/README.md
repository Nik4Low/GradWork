# Reference artifacts (not used at runtime)

## data.json

Historical snapshot of the pre-PostgreSQL topology format (`main` level, flat JSON graph).
The live system stores topology in PostgreSQL (Flyway + `TopologySeedService` on dev/prod).

Use only as documentation or for one-off migration experiments — do not wire back into the app classpath.
