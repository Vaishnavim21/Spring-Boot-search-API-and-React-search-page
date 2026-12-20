# Catalog search

A small product search: a Spring Boot API backed by MongoDB, and a React (Vite + Bootstrap) search page.

Scope follows the brief: **search only**. There is no login, no admin or hide/unhide feature and no deployment.
The auth and admin parts of the spec were left out on purpose.

## Run it

Prerequisites: Java 17+, Maven, Node 18+, Docker (for MongoDB).

```bash
# 1. MongoDB
docker compose up -d

# 2. API on http://localhost:8080  (seeds 50,007 products on first start; takes a few seconds)
cd backend
mvn spring-boot:run

# 3. UI on http://localhost:5173  (proxies /api to the API)
cd frontend
npm install
npm run dev
```

Quick API check:

```bash
curl "http://localhost:8080/api/products/search?q=alpha&category=TOOLS&page=0&size=2"
```

## API

`GET /api/products/search?q=&category=&page=&size=`

| Param | Default | Rules |
|---|---|---|
| `q` | empty | trimmed, lowercased, literal **prefix** of the name; max 80 chars; blank matches all |
| `category` | all | `TOOLS`, `OFFICE` or `ELECTRONICS` (exact, case-sensitive) |
| `page` | 0 | integer 0-1000 |
| `size` | 20 | integer 1-100 |

Only active products are returned, sorted by name then id. The response is
`{ items: [{id, name, category, priceCents}], page, size, total, totalPages }`.
Invalid input returns `400` with a `detail` message.

## Tests

```bash
cd backend && mvn test     # unit + MockMvc tests; the Mongo integration test needs Docker and is skipped without it
cd frontend && npm test    # React page tests (debounce, stale responses, paging, errors)
```

## Design notes

- **Prefix search without regex.** `q` becomes a range query on `nameKey` (`>= prefix` and `< prefix + U+10FFFF`),
  so `.*` and `A+B` are plain text and the query can use an index.
- **Pagination, sorting and counting happen in MongoDB** (`skip`/`limit`, sort `nameKey, _id`, exact `count`).
  `_id` is the tie-breaker so duplicate names (the two "Alpha Drill" rows) page deterministically.
  If the requested page is past the end, the page query is skipped and only the count runs.
- **Indexes** (declared on `Product`): `{active, nameKey, _id}` and `{active, category, nameKey, _id}`: equality fields
  first, then the range/sort fields, so both query shapes are served in index order. To check the plan:
  `db.products.find({active:true, nameKey:{$gte:"alpha",$lt:"alpha\u{10ffff}"}}).sort({nameKey:1,_id:1}).limit(20).explain("executionStats")`
- **Validation lives in `SearchCriteria`**, a plain record with no Spring dependency, so it is unit tested directly.
  Parameters are read as strings so a non-numeric `size` is a 400 like every other bad input.
- **UI:** input is debounced (300 ms); each request has an `AbortController` and late responses are ignored, so the
  newest query always wins; changing the query or category resets to page 1; errors are shown with a retry button.
- **Trade-offs:** the exact `count` is an extra query per search (fine at 50k rows; at larger scale I'd consider
  an estimated count or cursor-style paging). Paging is capped at page 1001 by the API, and the UI stops there.
- **Seed data:** 7 fixtures from the spec plus 50,000 generated rows (every 20th hidden). Seeding runs only when the
  collection is empty; delete the `products` collection to reseed.

## AI use

Claude (Anthropic) was used to draft the initial code and tests from the spec. 
<!-- Replace this paragraph with what YOU did, for example: which parts you changed, and the results of the commands below. -->
How I checked it: `mvn test`, `npm test`, `npm run build`, and a manual run of the curl example and the UI
against the seeded data.
