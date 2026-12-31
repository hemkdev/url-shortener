<div align="center">

[![CI](https://img.shields.io/github/actions/workflow/status/hemkdev/url-shortener/ci.yml?branch=main&style=flat&logo=githubactions&logoColor=white&label=CI)](https://github.com/hemkdev/url-shortener/actions)
[![License](https://img.shields.io/github/license/hemkdev/url-shortener?style=flat)](LICENSE)

![Java](https://img.shields.io/badge/Java-25-ED8B00?style=flat&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?style=flat&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?style=flat&logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-8-FF4438?style=flat&logo=redis&logoColor=white)

</div>

# url-shortener

A URL shortener in Java 25 and Spring Boot, with PostgreSQL and a Redis cache. I'm using it to study Spring Boot in more
depth, one feature at a time.

## Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/links` | Shorten a URL. Answers `201 Created` with the code and the short URL |
| `GET` | `/{code}` | Redirect to the original URL with `302 Found` |

```bash
curl -i -H 'Content-Type: application/json' \
     -d '{"url":"https://example.com"}' http://localhost:8080/links
```

A link expires 30 days after it is created and is deleted by a daily job 30 days after that.

An invalid URL gets `400` and an unknown or expired code gets `404`, both as `application/problem+json`. A valid URL is
`http` or `https`, has a dot in the host and is at most 2048 characters long.

## Running locally

Requires JDK 25 and Docker.

```bash
cp .env.example .env        # set DB_PASSWORD before the first start
docker compose up -d --wait
./mvnw spring-boot:run
```

Postgres stores the password in its volume on the first start, so editing `.env` later is not enough to change it.

The tests start their own database with Testcontainers:

```bash
./mvnw verify
```

## Decisions

- Codes are 7 random base62 characters. If one is already taken, the unique constraint rejects it and a new one is drawn.
- The primary key is a generated `id`. With the code as the key, `save()` would treat a collision as an update and
  silently replace someone else's URL.
- The redirect is `302` rather than `301`, so browsers keep asking the server. Click counting and expiration will need that.
- Redis caches the redirect for up to one hour, never past the expiration. If Redis is down, the database answers.
- Flyway owns the schema and Hibernate only validates it.
- The tests run against PostgreSQL instead of H2, because rejecting a duplicate code is the database's job.
- The server never fetches the submitted URL. It only checks its shape, so a link can point to a site that doesn't exist.

## What's next

- A QR code for each short link
