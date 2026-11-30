# Bug findings (BG-nnn)

Source of BG-001..009: RV-001 (2026-09-14). File:line refs predate the main merge of 2026-10-26; re-verify before fixing. `data-exposed` and `quarkus-hibernate` findings dropped with those modules.

## BG-001
`data-hibernate/.../film/entities/FilmView.java:23` columnDefinition `"varchar(10"` missing closing paren.
Status: WONT-DO 2026-10-26 (not present in current code)

## BG-002
`data-hibernate/.../seedworks/repositories/JPARepository.java:60-65` redundant duplicate override.
Status: WONT-DO 2026-10-26 (no duplicate found)

## BG-003
`data-hibernate/.../seedworks/query/JPAQueryParser.java` `getCount()` uses `cb.countDistinct(root)`; Ebean uses plain `findCount()`. Inconsistent semantics.
Status: WONT-DO 2026-10-26 (getCount already uses cb.count(root))

## BG-004
`quarkus-htmx/.../store/boundary/StoresResource.java:36,39-41` and `.../rental/boundary/RentalsResource.java:27,30-32` unused injected mapper field.
Status: FIXED 2026-10-26

## BG-005
`quarkus-htmx/.../film/boundary/FilmsResource.java:15,17,35` unused `Produces`/`MediaType` imports; `{film_id}` path param lacks `\d+` constraint, fragile route match.
Status: WONT-DO 2026-10-26 (boundary class has neither; app-layer resource already has `\d+`)

## BG-006
FIQL field names unvalidated (`FiqlQueryBean`, `EbeanQueryParser`, `JPAQueryParser`) and no `ExceptionMapper` in the Quarkus module: an unknown field gives an unhandled 500 instead of 400. Not SQL injection (bean property paths).
Status: FIXED 2026-10-26 (JPA path only; EbeanQueryParser not changed)

## BG-007
`database/schema.sql:63` `ALTER TABLE language ALTER COLUMN name TYPE varchar(20)` runs unconditionally on every reapply; needless rewrite once widened.
Status: FIXED 2026-10-26 (DO block; not applied to the local DB)

## BG-008
`genai-assistant/src/store_server.py:44` own `AsyncEngine` (`pool_size=1, max_overflow=4`) created lazily, never disposed. Low risk (short-lived MCP subprocess).
Status: WONT-DO 2026-10-26 (mcp.run owns the event loop; a clean dispose is fragile)

## BG-009
`ui-angular` components missing `ChangeDetectionStrategy.OnPush` (project convention): `chat/tool-confirm.component.ts` has real bindings (fix); `films`, `stores`, `actors`, `app` components are stateless shells.
Status: FIXED 2026-10-26 (all five components)

## BG-010
Remaining flagged behaviours from the data-ebean audit (RV-002). Fixed: `PagedList.totalPageCount`, QueryParser `=` in values, Actor/Address equals on null id. Parser silent drops: FIXED 2026-10-26 (unknown operator: Hibernate put a null predicate into cb.and, Ebean ignored; malformed segment threw IndexOutOfBounds; both now InvalidQueryException -> 400). StaffInfo.storeId: FIXED 2026-10-26 (it was unmapped; explicit staffToInfo with @Mapping store.storeId in both StoreMappers, tests added).
Status: FIXED 2026-10-26

## BG-011
genai-assistant `main.py` StaticFiles and `ui_routes.py` Jinja2Templates used cwd-relative `src/static` / `src/templates`; app only started from `genai-assistant/`. Now anchored to `Path(__file__).parent`. Not run: pytest unavailable on this machine.
Status: FIXED 2026-10-26

## BG-012
`npm audit` in ui-angular: transitive `undici` 7.0.0-7.30.0 (high, EventSource DoS) via direct devDependency `@angular/build` ^21.2.28 (moderate). Dev tooling only, not in the browser bundle. Only fix is `npm audit fix --force` -> `@angular/build@22` (breaking major).
Status: FIXED 2026-11-30 (Angular 22.3.0 upgrade, FE-001; `npm audit` reports 0 vulnerabilities)

## BG-013
(RV-003, high) Stored/reflected XSS in the HTMX chat UI. Server: `ui_routes.py:65` `mistune.html()` rendered with `| safe` in `message_list.html:12`, table cells at `ui_routes.py:45` unescaped (mistune default escape setting NOT verified). Client: `chat.js:102-115` `jsonBlockToTable` and `marked.parse` into innerHTML with no sanitiser; `chat.js:147` tool name and `chat.js:205-207` tool name/args unescaped (a prompt-injected tool call can forge the confirm dialog). Related bug: `message_list.html:9` matches role `ai` but `sessions.py` emits `assistant`, so AI messages vanish on history reload and the server XSS path is dead until that is fixed (fix escaping first).
Status: FIXED 2026-10-27

## BG-014
(RV-003, high) Interrupt handling in main.py/agent.py. `human_review` interrupts on every tool call, but `/chat` and `/chat/stream` accept new input on a paused thread (dangling tool_calls -> provider 400, thread bricked); blocking `/chat` returns answer="" with the thread paused; `/chat/confirm` does not check an interrupt is pending (duplicate/unknown thread replays the last AI message). LangGraph behaviour on these is assumed, not run.
Status: FIXED 2026-10-27

## BG-015
(RV-003, high) `validate_input` (agent.py:319-333) classifies only the last HumanMessage, so replies to a clarification ("bob@x.com", "store 2") are refused as off-topic.
Status: FIXED 2026-10-27

## BG-016
(RV-003, high) `handle_tool_errors` (agent.py:354-383) scans all ToolMessages in history and re-appends a replacement without the original id at the end, producing orphan tool messages (provider 400) and wrongly setting tool_retry_count. It also replaces the real error text with a constant, so the cause is hidden; non-JSON errors and list content are not detected.
Status: FIXED 2026-10-27

## BG-017
(RV-003, med) No `recursion_limit` (default 25, about 4 tool rounds at 6 supersteps each); GraphRecursionError -> 500 / stream error; retry and reject loops uncapped. ToolNode `handle_tool_errors` not set and classifier LLM calls have no fail-open, so an MCP crash or classifier failure aborts the turn and can poison the thread. `reflection_retry_count` never resets (one-shot per thread).
Status: FIXED 2026-10-27

## BG-018
(RV-003, med) Untrusted tool output is trusted: `save_prefs` writes store_id/email from any ToolMessage in history (another customer's email becomes the user's preference); summarisation promotes tool text into a system-role summary; `ground_answer` uses all-turn tool text, truncated at the head, and its warning is never sent over SSE. `clarify_tool_args` checks only tool_calls[0].
Status: FIXED 2026-10-27

## BG-019
(RV-003, med, deployment context: local demo, no auth by design) CORS `*`, uvicorn binds 0.0.0.0, unauthenticated `/admin/reindex`, `/sessions` list/read/DELETE and `/chat/confirm` for any thread; `thread_id` default `default`, `user_id` client-asserted; thread_id/user_id/message have no validation or length cap; `str(exc)` leaked in SSE and reindex status; reindex task reference not stored; delete_session not transactional; analytics page shows customer emails. Becomes real if the port is exposed beyond localhost.
Status: FIXED 2026-10-27 (auth not added)

## BG-020
(RV-003, med) Query parsers: lt/gt non-numeric -> ParseException -> RuntimeException -> 500 (not InvalidQueryException); `eq` has no type coercion (numeric/date/enum paths likely 500). Hibernate parses numbers in the default locale, Ebean uses Locale.ROOT; parse is lenient ("5abc" = 5). Ebean has no field/sort validation (400 on Hibernate, 500 on Ebean). Hibernate `field()` accepts associations and collections (`sort=actors` -> 500). Not run: findings are from reading code, and the parser tests are mock-based.
Status: FIXED 2026-10-27

## BG-021
(RV-003, low) Minor: film_server ILIKE inputs not escaped (`email="%"` matches the first customer) and `limit` unbounded; engine never disposed and both asyncpg pool and engine open in film_server; `film.rating` selected without cast (use rating_txt); `page<=0` / unbounded `size` / unused `direction` in FiqlQueryBean; `;` cannot appear in filter values; InvalidQueryException(field, cause) always says "Unknown field" and echoes input untruncated; `user_preferences` has no FK on preferred_store_id, no owner statement, no column migration path; chat.js does not handle non-2xx or SSE `error` events (input stays disabled); `ui_history` `import main` fallback can create a second app; chat.html thread_id in JS/URL needs `tojson` and UUID validation.
Status: FIXED 2026-10-27 (rating cast, disposal, `;` in values, owner/migration left)

## BG-022
(RV-004 OR-003, high) `ui_routes.py:125` calls `history.get("messages")` on a `SessionHistory` pydantic model -> AttributeError, so `/ui/partials/history/{id}` returns 500 for every existing thread. The test mocks a dict.
Status: FIXED 2026-10-28

## BG-023
(RV-004 OR-002, high) `sessions.py` queries unqualified `checkpoints*` over the asyncpg pool (default search_path public) but the saver writes to schema `langgraph`: `list_sessions` always returns [] (UndefinedTableError swallowed) and `delete_session` 500s. Not seen at runtime because the local DB has no checkpoint tables yet.
Status: FIXED 2026-10-28

## BG-024
(RV-004 OR-001, high) Only `validate_input` fails open. clarify/reflect/ground/summarize classifier calls are unguarded, and a failure or client disconnect after the model emitted tool_calls leaves AIMessage.tool_calls with no ToolMessages and no pending interrupt, so the next turn is accepted and every provider call 400s (BG-014 failure mode via another path).
Status: FIXED 2026-10-28 (real-graph integration test added: tests/test_agent_graph.py)

## BG-025
(RV-004 OR-004/010/011/016, med) Interrupt UX and concurrency: confirm card is memory-only so reload/stream error leaves the thread at 409 forever; same-thread runs are not serialized (check-then-act race, double confirm runs tools twice); confirm card shows only tool_calls[0] but approval covers all; blocking `/chat` leaves the thread paused after its 409.
Status: FIXED 2026-10-28

## BG-026
(RV-004 OR-005/006, med) Streaming and reflection: every agent-node run streams into one bubble so a reflection retry shows both answers and defeats the `startswith` check that carries the grounding warning; the reflection critique is stored as a SystemMessage after an AIMessage (strict providers may 400) and the rejected draft stays in history.
Status: FIXED 2026-10-28

## BG-027
(RV-004 OR-007/008/009/018, med) MCP servers: store_server/analytics_server/semantic_search lack the ILIKE escape and limit clamp added to film_server; analytics `store_id` filters in Python after SQL LIMIT; `index_films` runs sync ONNX embedding and PGVector writes on the event loop and `get_vector_store()` builds a new engine per call; rag.py default DB password differs ('postgres' vs 'password').
Status: FIXED 2026-10-28

## BG-028
(RV-004 OR-012/013/014/015/017/019, low-med) tool-error detection and prefs parse JSON only for str content (adapter list blocks / ToolNode "Error:" text missed); prefs still inferred from tool output; 40-char topic-guard skip lets off-topic short messages through; tool_retry_count never caps; markdown images can exfiltrate via URL; UI routes lack ThreadId validation and delete is not guarded against in-flight runs.
Status: FIXED 2026-10-28

## BG-029
(RV-005 OR-101/102/103/104/106/107/113, high-med) approval flow integrity: /chat/confirm is not bound to a specific interrupt (stale or double approve can approve a different call); /chat auto-reject ignores a second interrupt from the resumed run and leaves the thread paused; card hidden before outcome is known and not re-shown on 409/stream error; disconnect mid-resume leaves the interrupt pending so a tool may run twice; thread locks are per-process, never evicted, and /chat/stream checks then locks non-atomically; input stays enabled while a card is pending (message lost, orphan bubble); only interrupts[0] handled. Fix: interrupt id in card + request, atomic lock+pending check, re-fetch /chat/pending after any confirm error, disable input while pending.
Status: FIXED 2026-10-28

## BG-030
(RV-005 OR-105/108/109/110/111/112/114, low-med) approval prompt UX and design: every tool gated with no read-only/mutating split and no per-call subset approval; no auth binding user↔thread (shared "default" thread); empty/non-dict interrupt renders a live Approve on `{}`; args box capped at 90px hides payload tail; card text does not say what approve/reject do; unused drifted partials/tool_confirm.html; history shows tool_calls without result after a cancelled run; clarify_tool_args false positive can hide the proposed call.
Status: FIXED 2026-10-28 (allowlist, partial removed; rest done in BG-029 or won't fix, see item)

## BG-031
(RV-006 status audit, med) CLAUDE.md drift: says ~95 e2e tests (77), genai test table and endpoint list miss newer files and routes, .env list omits HOST/CORS_ORIGINS/AUTO_APPROVE_TOOLS/WEB_CONCURRENCY, no mention of confirm_id/build_graph/single-worker rule, "Next options" partly done; genai_assistant_next_steps.md has stale counts (31/20/91) and done items listed as next.
Status: FIXED 2026-10-28

## BG-032
(RV-006, med) Repo-root MEMORY.md is stale and outside the memory index (Angular chat, ngx-markdown, MiniLM, 66 e2e, finished "pending work"); memory index line for next steps is stale.
Status: FIXED 2026-10-28

## BG-033
(RV-006, low) genai_assistant_architecture.md: cwd-relative paths (anchored to __file__ since BG-011), graph omits clarify/reflect/ground, no analytics server/query_utils/pagila_tables; project_overview.md omits data-loader.
Status: FIXED 2026-10-28

## BG-034
(RV-006, low) database/schema.sql changes (language ALTER in a DO block, user_preferences store FK NOT VALID) are not applied to the local DB; there is no migration tool, so nothing verifies them.
Status: FIXED 2026-11-30 (schema.sql applied to local sakila; language.name varchar(20), user_preferences FK present, no null rating_txt)

## BG-035
(RV-006, low) Tracking drift: BG-024 text said the integration test was open, todo.md "Other logs" ranges stale (RV-001..002, DC-001..002), decisions out of order, bugs DONE past the archive threshold.
Status: FIXED 2026-10-28

## BG-036
(RV-006, low) Skips recorded only in item text: film.rating cast, `;` in filter values, user_preferences owner/migration (BG-021); RV-004 OR-006/OR-012 (provider message-ordering strictness, plausible only, never verified) have no disposition.
Status: WONT-DO 2026-11-30 (low value, accepted risk: film.rating cast kept in film_server (rating_txt is only the Java entity column); `;` is the FIQL AND separator so it cannot appear in filter values, a documented limitation; no owner/migration tool in this demo repo; OR-006/OR-012 never verified, not attempted)

## BG-037
(RV-007 OR-301/304/308/310/313, med) Async lifecycle after the BG-029 redesign: shutdown does not cancel/await detached `_run_tasks` or `_reindex_task` before closing the MCP client and pools (an in-flight resume can fail mid-tool and the approval returns); `/admin/reindex` still imports `rag` (FastEmbed load) and builds PGVector on the event loop; a detached run has no overall timeout and holds the thread lock (409s until restart); `_thread_lock` entries created on 409 paths are never evicted (unauthenticated growth via random ids); the single-worker guard only reads `WEB_CONCURRENCY`, not `--workers`.
Status: FIXED 2026-10-28 (shutdown drains runs 10s then cancels, reindex import/store build in threads, `RUN_TIMEOUT_S` run cap, `_is_busy` probes without creating locks, guard also reads `UVICORN_WORKERS`)

## BG-038
(RV-007 OR-302/303/309, med) Agent logic: the `_is_question` guard is defeated by the refusal text itself (it ends with "?"), so the next short off-topic message skips the classifier; `tool_retry_count`/`reflection_retry_count` persist across turns (an error in one turn makes the next turn's first tool error give up immediately); streamed SSE drops final messages that were not token-streamed (give-up text, clarify question replacing a preamble) and non-str streamed content never triggers `reset`.
Status: FIXED 2026-10-28 (REFUSAL_MESSAGE excluded from `_is_question`, validate_input clears both retry counters each turn, mismatching final message streams reset+full text)

## BG-039
(RV-007 OR-305/314/315, med) Test quality: conftest autouse fixture connects asyncpg and imports film_server/rag (FastEmbed) for every test, so the "no DB" suites need a live Postgres and the model cache; several tests are vacuous (stream-reset warning path with empty final state, save_prefs invalid-email test, an `or sorted(...)` assertion); endpoint tests use a MagicMock agent so confirm/_resume_command with real Interrupt ids, the auto-reject loop, give-up routing, clarify→END, `_repair_dangling` across a cancelled turn, the `_is_question` bypass and cross-turn counters are never run against a compiled graph.
History: PARTIAL 2026-10-28. Done: OR-305 (conftest DB setup only for the 6 DB-backed modules), unit tests for refusal bypass, counter reset, delete 409, lock probe. 2026-11-30: OR-314 done (save_prefs invalid-email test uses real user statements, `or sorted` assertion exact, stream reset test asserts the warning suffix; genai api/graph/resilience 125 pass). OR-315 done: test_agent_graph.py (13 pass) now also covers give-up after two failing tool rounds, clarify→END dropping the tool-call draft, short-reply bypass, refusal-then-short-reply still classified, dangling tool_call repair; confirm/auto-reject covered by approve/reject/auto-approve tests and test_api.
Status: FIXED 2026-11-30

## BG-040
(RV-007 OR-306/307/311/316, low-med) Guards still soft: JSON `DELETE /sessions/{id}` has no in-flight guard and the UI delete guard is check-then-act; `confirm_id` is optional so a client without it approves whatever is pending; chat.js re-enables the input after a 409-with-card or a silently closed stream (and does not restore the card); `/chat` checks pending outside the lock, drops the model's answer after a successful auto-reject, and `tool_calls_made` spans the whole thread.
History: PARTIAL 2026-10-28. Done: OR-306 (JSON DELETE returns 409 while a run holds the thread), OR-311 (input stays disabled with the card after a 409; a silently closed stream restores the card). 2026-11-30: OR-307 done (confirm_id required, 422 if missing; genai api/graph/resilience tests 124 pass). OR-316 lock re-check done (genai api/graph/resilience tests 125 pass). Won't fix: /chat answer drop after auto-reject (documented 409 contract), tool_calls_made spanning the thread.
Status: FIXED 2026-11-30

## BG-041
(RV-007 OR-312/317/318/319/320, low) Misc: MCP tools may spawn a new stdio subprocess per call (adapter 0.2, unverified) and `mcp_client.aclose()` may not exist; MCP server commands are cwd-relative (`src/*_server.py`); table-token swap-back can splice markup into an attribute (`[x](PAGILATABLETOKEN0)`, layout only) and http(s) links still allow click exfiltration; `db.py` does not URL-quote credentials (rag.py does); dead code (`_has_pending_interrupt`, `get_psycopg_pool`, `_reindex_task`, conftest `analytics_server._engine`) and CLAUDE.md says two MCP servers each with its own pool.
Status: PARTIAL 2026-11-30. Done: `_has_pending_interrupt` removed; MCP servers launched with sys.executable + absolute paths (OR-317); db.py quotes credentials via urllib quote / psycopg make_conninfo (OR-319); dead `get_psycopg_pool` removed (genai api/graph/resilience 130 pass; live MCP startup not exercised). OR-318 done (literal token stripped from model text, only the standalone `<p>token</p>` is swapped, JS uses function replacement; genai ui/api/graph/resilience 148 pass). CLAUDE.md MCP wording (three servers) and go-web (Gin) wording fixed 2026-11-30. OR-318 link half done 2026-11-30: model links render as non-clickable `text (url)` in mistune and marked (genai ui/api/graph/resilience 150 pass; chat.js not browser-tested). Left: OR-312 MCP per-call subprocess/aclose check (genai .venv denied by permissions). conftest `analytics_server._engine` leftover removed 2026-11-30.

## BG-042
(RV-008, low) Literal-token strip in `render_ai_message` / `finalizeMessage` was single-pass: `PAGILATABLEPAGILATABLETOKENTOKEN0` re-formed a token after the strip and could place table 0 in the wrong paragraph.
Status: FIXED 2026-11-30 (strip loops until no token remains in ui_routes.py and chat.js; test_nested_token_does_not_reform_after_strip; genai ui/api/graph/resilience 150 pass)

## BG-043
(RV-008, low/info) Left from the review: `confirm_id` null (stale cached JS) gives a vague "Request failed (HTTP 422)" in chat.js then recovers via restorePendingCard; confirm tests in test_api.py only use `_confirm_id([])` and never cover a non-empty call list or a mismatch at the endpoint pre-check; `test_chat_rechecks_pending_under_lock` depends on aget_state being called exactly twice; data-loader `loader.load` exceptions surface as a stack trace not a return code, `--table --count 5` reads `--count` as the table; Rentals 404 test uses id 2147483647 (breaks only if such a customer exists); DB_* set only in the parent env (not `.env`) do not reach MCP child processes.
Status: PARTIAL 2026-11-30. Done: data-loader returns code 2 with a message on loader/DB failure and treats a flag followed by a flag as missing (DataLoaderAppTest 10 + ActorLoaderTest 7 pass); chat.js shows validation messages for 422 (not browser-tested). Review claim on confirm tests was partly wrong: test_stale_confirm_id_is_rejected / test_matching_confirm_id_is_accepted already cover a non-empty call list and endpoint mismatch. Lock-recheck test no longer depends on an exact aget_state call count (test_api 108 pass). Left: DB_* env into MCP children (needs adapter `env` check, venv denied); Rentals id fragility (accepted).

## BG-044
(RV-008, low) Tracking audit discrepancies: todo.md bugs DONE count (18 vs 17) and archive row (26 vs 38) wrong; BG-041 finding and item stale or overclaiming; BG-036 won't-do reasons off-target; BG-039 had two Status lines; items archived at 29 not 30; item lists newest-first not ID-sorted, items files lack some empty sections; commit message says BG-034..041 although BG-035/037/038 closed earlier.
Status: FIXED 2026-11-30 (counts, BG-041/036/039 text corrected). Not fixed: ID sort order, empty sections, early archive and commit wording (history, harmless).

## BG-045
(Angular 22 upgrade, low) Dart Sass warns that `@import` in ui-angular/src/styles.scss is deprecated (removed in Dart Sass 3.0). The imports compose Bootstrap 5.3's own partials, which Bootstrap still documents with `@import`.
Status: WONT-DO 2026-11-30 (warning only; the fix is upstream in Bootstrap 6, and an `@use` rewrite risks unverified visual changes; revisit when moving to Bootstrap 6 or Dart Sass 3)
