# Test items

## PARTIAL

## BACKLOG

## DONE
- DONE: go-web tests (3) + README + NewRouter extracted + CLAUDE.md Gin wording; tests unrun (no Go installed, install declined) (see findings/tests.md#TS-006) | logged: 2026-10-28 | started: 2026-11-30 | closed: 2026-11-30
- DONE: ui-angular rerun: typecheck + 31 unit specs pass, Playwright e2e 77/77 pass (see findings/tests.md#TS-004) | logged: 2026-10-28 | started: 2026-11-30 | closed: 2026-11-30
- DONE: facet views rewritten to skip film_list (schema.sql, applied locally); FilmsResourceTest 9/9 pass on the 500k-film DB (see findings/tests.md#TS-007) | logged: 2026-11-30 | started: 2026-11-30 | closed: 2026-11-30
- DONE: quarkus-htmx -Pintegration run recorded: 25 REST tests, 24 pass, 1 facets timeout (TS-007); Rentals 404 test no longer assumes id 99999 is missing (see findings/tests.md#TS-002) | logged: 2026-10-28 | started: 2026-11-30 | closed: 2026-11-30
- DONE: data-loader tests: DataLoaderAppTest 8 + ActorLoaderTest 7 pass; CLI refactored to run(...) with clean errors (see findings/tests.md#TS-005) | logged: 2026-10-28 | started: 2026-11-30 | closed: 2026-11-30
- DONE: DB-backed genai tool tests rerun after the BG-027 change: 102 passed (film, store, actor, rental, analytics, mcp) (see findings/tests.md#TS-003) | logged: 2026-10-28 | started: 2026-10-28 | closed: 2026-10-28
- DONE: confirm quarkus-htmx review on JDK 25: mvn and java are Temurin 25.0.3, enforcer requireJavaVersion=25 (see findings/tests.md#TS-001) | logged: 2026-10-26 | started: 2026-10-26 | closed: 2026-10-26

## Notes
2026-10-26: Playwright e2e 77/77 pass (incl. assistant-link.spec.ts); playwright.config.ts no longer hardcodes a chromium revision path (it broke on Playwright upgrades). genai-assistant pytest 83/83 pass (test_api, test_ui_render, test_analytics_queries), run from repo root. conftest sets a dummy OPENROUTER_API_KEY (agent.py builds ChatOpenAI at import).
Not run: genai MCP tool tests (test_film_tools etc., need live PG), full uv sync on Intel Mac (onnxruntime 1.26 has no x86_64 mac wheel; venv installed with `uv pip install --only-binary :all:` + mcp==1.27.0 pinned, since unpinned `mcp` resolves to 2.x which breaks `mcp.server.fastmcp`).
