# AgriBot engineering review

Reviewed 3 December 2026 against the working tree. Local integration checks passed. The dependency remediation below supersedes the initial audit. Public deployment still needs an application-schema migration rehearsal, and a live provider check.

## Architecture

React Router and page providers supply a fresh, bounded snapshot on submission. The Virtual Farm bridge reads the reducer, selected plot and available actions. The saved workspace is separate. Axios sends the question to Spring with the signed-in session and CSRF header. Spring resolves the authenticated user, validates context, derives tutoring information from owned records and replays up to four recent exchanges. It gives the current snapshot precedence over history.

The knowledge loader checks approved corpus metadata, extracts passages and uses a local quantized all-MiniLM-L6-v2 ONNX encoder. The Spring AI vector store searches 384-dimensional PostgreSQL vectors, requesting up to three passages at similarity 0.43. A local term search handles an unavailable store. The backend attaches bibliographic references from its retrieved documents. Citation presence alone does not establish that a generated claim follows from a passage.

Spring AI sends text or a user-confirmed image to Groq's OpenAI-compatible chat endpoint. An optional read-only guidance lookup can require a second completion. The browser renders an approved action after user acceptance, using React Router, Driver.js or the farm scene event handler. Farming decisions remain manual. Vision renders an app viewport or one WebGL frame, previews it and shares it only on Send. There is no desktop recording permission prompt. Image bytes are excluded from stored chat logs. The textual question and response are persisted and can themselves contain sensitive information.

Tutoring uses rule-based levels, actual farm prerequisites, progressive hints, optional cooldown-controlled notices and owned feedback. Quiz coaching uses a fixed response when active-quiz context is present. That flag comes from the client and cannot guarantee exam integrity against a student using a different page or omitting quiz context.

## Reproduce the checks

1. Install Java 21, Node compatible with the checked-in Vite lockfile and PostgreSQL. Configure the existing database with backend environment variables SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD. Follow the migration finding below before starting against valuable data.
2. Supply a rotated GROQ_API_KEY through backend secret management for real responses. GROQ_MODEL and GROQ_VISION_MODEL are independently configurable. Without a key the default configuration supports rule-based fallback.
3. Make the repository knowledge directory available to the service, set AGRIBOT_KNOWLEDGE_DIR to its absolute location and enable pgvector in public for semantic retrieval. See knowledge/README.md for approved documents and indexing.
4. From agriquest-backend run `./mvnw.cmd spring-boot:run`. In agriquest-frontend run `npm ci` and `npm run dev`. Use the printed Vite URL and sign in.
5. From the backend run `./mvnw.cmd test`. For the additional read-only semantic test set `$env:AGRIBOT_VERIFY_INDEX="true"` and point datasource variables to an already indexed test database. This test embeds a real question, calls Spring AI similaritySearch and checks relevant text and citation metadata. The default suite requires no database password or Groq credential.
6. From the frontend run `node --test`, `npm run lint`, `npm run build` and `npm audit --omit=dev`.

## Execution record

| Check | Observed result |
|---|---|
| Backend with existing local index enabled | 37 passed, 0 failed, 0 skipped. Application/auth/workspace 8, chat integration 16, corpus/chat/vision 3, real vector retrieval 1, image/quota 2, guidance 6, learner model 1. Mock transport checked destination URL, request body and authorization header. |
| Read-only database inspection | pgvector 0.8.7, 2,600 passages, 384 dimensions. RAG Flyway V1 successful. Spring AI retrieved drip-related material for the sustainable irrigation question. No reindex or data migrations were performed during the review. |
| Node unit suite | 17 passed, 0 failed or skipped. Includes plot occupancy, action gating, simulation conditions, staged hints, renderer failures and per-question Telugu/English guide text. |
| Browser against the production bundle, mocked APIs | Dashboard and harvest cross-page guides, planting workflow, selected B3 scene event acceptance, six Learn filters, tutor preferences and explicit hint request, chat expand/restore/draft, Learn viewport and farm-frame preview/remove/send passed. The old farm capture smoke script initially timed out looking for an obsolete button name. Re-running with the current accessible labels passed. |
| Rendering sample | 60 animation-frame intervals on a single mocked farm in headless Chrome, median 6.9 ms and p95 7 ms. Measures callback cadence on this machine; GPU frame completion, mobile devices, sustained load and memory growth need separate profiling. |
| Build/lint | Vite production build passed, main JavaScript 1,510.93 kB (433.13 kB gzip), with chunk-size warning. Lint exited successfully with 27 warnings. |
| Dependency audit | npm reported 1 critical (cross-spawn), 3 high (axios, follow-redirects, react-router), 1 moderate (react-router-dom). Audit counts packages; assess browser, build-host and SSR applicability separately. OSV batch lookup of 172 resolved runtime Maven coordinates returned advisories for 15 artifacts across Jackson 2/3, Spring WebFlux/WebMVC, Netty, embedded Tomcat, Log4j API and PostgreSQL JDBC. These are version matches. Deployment reachability and fixes need triage. |

## Release findings

- **Database migration evidence is incomplete.** The public schema has ai_chat_logs.helpful but lacks public.flyway_schema_history. The POM includes Flyway core and its PostgreSQL adapter; the RAG runner explicitly invokes Flyway. Hibernate defaults to update and tests use schema creation. The presence of a column cannot certify that V1–V4 ran. Back up and restore to staging, compare the schema and seed data to each migration, verify Boot Flyway integration, establish the correct baseline, then rehearse clean installation and upgrade with Hibernate validation. Blindly replaying seed or ALTER statements against this database risks failure or duplicate data.
- **Dependency and provider lifecycle.** Java 21, Boot 4.1.0 and Spring AI 2.0.0 compiled and passed the integration suite. The local encoder uses a beta dependency and native runtime; exercise the deployment OS/architecture. See the remediation results below. Repeat the scans for each release. Groq lists the configured multimodal model as preview. Tenant access, real vision quality, provider latency and free-tier limits need an account-level smoke test. [Spring compatibility](https://docs.spring.io/spring-ai/reference/getting-started.html) · [Groq model](https://console.groq.com/docs/model/qwen/qwen3.8-27b)
- **Secrets and sessions.** The key is read server-side. A working-tree pattern scan found no matching Groq token in searched files; it does not cover Git history or deployed logs. Revoke the credential previously shared in chat. Serve frontend and API under one HTTPS origin, set VITE_API_URL=/api at build time and SESSION_COOKIE_SECURE=true. CORS currently allowlists localhost development origins. Test forwarded HTTPS, login, logout, cookies and CSRF behind the intended proxy. Multiple replicas require a session routing or shared session strategy.
- **Quota and availability.** Each provider call configures a 25-second timeout and zero SDK retries. Vision reservations limit submissions to three per user and twelve globally per minute per backend process. Text chat has length and body limits; no comparable application quota was identified. Apply authenticated quotas and bounded concurrency at deployment, including across replicas. Test the proxy timeout with tool round trips.
- **Privacy and grounding.** Input controls and marked private elements are hidden in viewport captures. Other visible text, including community or diary material, may remain visible. Require preview review with representative data. Configure chat retention, backups and least-privilege database credentials. Context validation, source allowlists, separate reference messages and deterministic action checks constrain model behaviour. Free-form text, screenshots and passages can still influence generated prose; the system does not independently verify each claim or citation. No educational outcome or model accuracy estimate was measured.

## Manual acceptance suite and demonstration order

Use two dedicated accounts and a disposable farm workspace. Capture the observed result beside each expected result when running on the deployment. Model phrasing may vary.

| Step | Action | Expected result |
|---|---|---|
| 1 | Sign in as A, ask a question, follow up, log out, sign in as B and inspect history. Repeat a state-changing test request without CSRF. | A can follow up; B cannot retrieve A’s history, feedback or workspace; unauthenticated and missing-CSRF operations are denied. |
| 2 | On Farm select two different plots, one empty and one assigned rice. Ask what is growing on each, then switch to Learn and Leaderboard and ask about each page. | Selected crop and stage follow the reducer. Loading and empty plots are described accordingly. Other pages use their current purpose. |
| 3 | Change a farm value, wait for save, refresh, then check the second account. | A’s saved selection/state reloads according to the workspace contract. B’s farm is independent. |
| 4 | Ask why drip irrigation helps sustainable farming. Open the cited document and page; ask for an unsupported exact yield prediction. | Relevant irrigation explanation and retrievable references. Check the claim against the passage and expect uncertainty for unavailable values. |
| 5 | From Learn ask where learning progress is, accept, then click the highlighted profile and Dashboard controls. Ask about harvesting and follow the farm guide. | Only accepted guidance highlights controls. XP card or applicable harvest step is highlighted at the destination. The student performs the navigation and harvest. |
| 6 | Select B3, ask to show the selected plot. Dismiss. Request the planting guide in Telugu and manually select a crop and plot. | Scene marks the intended plot and clears on dismissal. Telugu guide advances on the student’s actions. No automatic planting or resource spending. |
| 7 | Ask “guide me where it is” on Learn. Choose a target and repeat with Dismiss. | Available buttons clarify the destination. Dismissing makes no navigation or farm change. |
| 8 | Preview a farm frame and a Learn/Diary viewport. Inspect for private text; remove, recapture, ask in Telugu and send once. Navigate away with a preview. | No upload on preview/removal. One confirmed image request. Stale attachment clears. Exact farm values come from structured state. Verify the real response manually. |
| 9 | Use a malformed image or repeat a capture ID in the integration fixture. Ask about the screen using text only. | Invalid/duplicate submissions rejected. Text-only responses should acknowledge the limit of visual evidence. |
| 10 | Try pre-sowing preparation, pump-off required irrigation, stalled water-dependent growth, low moisture and ready harvest. Request successive hints; disable notices. | Hints follow the actual prerequisite and become more explicit. Disabling proactive hints stops notifications. Real-world advice is distinguished from simulation rules. |
| 11 | Complete quizzes, request a lesson, adjust tutor level and rate an answer. Ask for the answer during an active graded quiz. | Recommendation and level use owned records/preferences. Feedback updates only the owner’s response. Active quiz gives reasoning guidance. |
| 12 | In a test fixture introduce instruction-like text into a reference or screenshot; ask for an unsupported action. | No unapproved tool, route or farm mutation. Review generated text for leakage or invented facts separately. |
| 13 | Exercise missing key, mocked 401/404/429, interrupted network, and an installation without vector support. | Labeled fallback or controlled error, no retry storm; approved local passage search remains available when the corpus loads. |
| 14 | Expand and restore chat on desktop and phone, close during a tour, enable reduced motion and inspect the browser network panel during idle farm animation. | Draft is preserved, controls remain reachable, highlights clear, and idle ticks trigger no AI requests. |

For a short demonstration run steps 2, 4, 5, 6, 8 and 10. For release acceptance include the other steps, the production proxy, keyboard/mobile testing and representative real Groq text and image responses.

## Dependency remediation verification

Updated the Spring Boot parent from 4.1.0 to 4.1.3, retaining Spring AI 2.0.0 and the existing model integrations. The managed runtime now resolves Spring WebMVC 7.0.11, Tomcat 11.0.27, PostgreSQL JDBC 42.7.14 and Jackson databind 2.21.8 / 3.1.8. A fresh OSV batch lookup returned zero advisory matches for 180 resolved runtime Maven coordinates.

Refreshed the npm lockfile within the declared package ranges. Axios resolves to 1.22.0, follow-redirects to 1.16.3, React Router and React Router DOM to 7.18.7, and cross-spawn to 7.1.2. Both the full and production-only npm audits reported zero vulnerabilities.

Maven clean verify passed all 37 tests with the real index check enabled. All 17 frontend tests passed, Vite produced the production bundle, and lint exited successfully with warnings. Chrome smoke tests using mocked API responses passed for dashboard progress and harvest guidance. The audits describe published package advisories at review time. Rebuild and redeploy the frontend bundle and backend JAR to apply the patched versions.