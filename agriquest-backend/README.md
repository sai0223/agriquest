# AgriQuest Backend

Spring Boot backend for AgriQuest using PostgreSQL.

## Run locally

1. Start PostgreSQL and create a database named `agriquest`.
2. Set the database environment variables before starting the backend:
   - `SPRING_DATASOURCE_URL`
   - `SPRING_DATASOURCE_USERNAME`
   - `SPRING_DATASOURCE_PASSWORD`

   The password must be supplied through the environment; no database password is stored in the application configuration.
3. Run:

PowerShell:

```powershell
$env:SPRING_DATASOURCE_PASSWORD = "<your-local-database-password>"
.\mvnw.cmd spring-boot:run
```

macOS/Linux:

```bash
export SPRING_DATASOURCE_PASSWORD="<your-local-database-password>"
./mvnw spring-boot:run
```

## Health check

- `GET /api/health`

## Authentication

The API uses a server-side session cookie and requires a CSRF token for state-changing requests. The frontend obtains the token from `GET /api/auth/csrf` before login or registration. For HTTPS deployments, set `SESSION_COOKIE_SECURE=true`.

Public account registration is limited to student and farmer roles. Teacher accounts must be provisioned by an administrator.

## Virtual Farm workspace

The authenticated `GET /api/farm/workspace` endpoint loads the current user's saved farm (`204 No Content` when none exists). The frontend saves versioned snapshots with `PUT /api/farm/workspace`; the user identity is taken from the authenticated session, and the request requires the CSRF token.

## AgriBot page and farm context

Start the backend using the PostgreSQL configuration above. Set `GROQ_API_KEY` in the backend terminal for generative replies. `GROQ_MODEL` defaults to `qwen/qwen3.8-27b`. Run `npm run dev` in `agriquest-frontend`, open the Vite URL and sign in. The Phase 1 rule-based fallback remains available when Groq is unavailable. It provides basic agricultural answers in English.

The floating widget submits a snapshot only when the user sends a message or chooses a quick question. Mounted page components register read functions with the React context provider. React Router's location key scopes these functions to the current page visit. Replies that arrive after navigation carry the original route in the transcript.

| Page | Information available to the mentor |
|---|---|
| Virtual Farm | Live reducer state, save/load status, active sidebar, selected plot, planting choice, planted crop, current step and prerequisites, moisture, health, progress, farm statistics, available actions and up to three recent decisions or completed steps |
| Student, farmer and teacher dashboards | Page purpose, authenticated XP, green points, level and quiz performance summary |
| Learning and topic pages | Category, a bounded sample of lesson titles, current topic, lesson or quiz mode, answered/total question counts and authenticated progress |
| Mini-games | Game menu or selected game |
| Community and Farm Diary | Filter or form state and counts applicable to the current view |
| Leaderboard | Student XP or farmer green-point tab and visible ranking count |

### Chat contract

`POST /api/ai/chat` accepts the original `{"query":"What is irrigation?"}` and an optional `context` object. Authentication, CSRF, the response's `response` field and the history endpoint use the Phase 1 contract. A compact example from a loading farm follows. The frontend supplies the current epoch time in milliseconds.

```js
{
  query: "What is happening on my screen?",
  context: {
    route: "/farm",
    capturedAt: Date.now(),
    farm: { workspaceStatus: "loading" }
  }
}
```

On a loaded farm, `farm.cropId` identifies the crop on `selectedPlotId`; `selectedCropId` identifies the seed chosen for planting. Expected yield uses the same calculation as the statistics panel. It adds each planted crop's base yield multiplied by its health and soil-quality fractions, rounded per plot. A recent activity may refer to a different plot from the current selection. The save indicator describes persistence; the reported conditions come from the live reducer.

Spring limits the request body to 16 KiB and the question to 2,000 characters. It checks page-specific fields, enums, numeric ranges, action prerequisites and collection sizes. Snapshots older than two minutes or over 30 seconds ahead of server time lose their live details. Invalid context returns HTTP 400; oversized bodies return 413. The server obtains progress from the signed-in user's records. The context excludes answer keys, selected answers, names, credentials, discussions, diary notes and raw workspace JSON.

Spring AI receives the system instructions, up to four historical exchanges, a separate untrusted reference message and the question in one completion. Only the question and answer are saved in the existing chat table; the answer itself can mention contextual facts. The tutor describes structured state and guides the user through existing controls. Quiz guidance focuses on concepts and procedure.

### Verify locally

1. Open the farm and ask “What am I growing?” before choosing a plot. Choose rice, click an empty plot, and ask again. Change the planting choice to tomato while the rice plot remains selected, then plant tomato on a second plot.
2. Compare “What should I do next?” with the Actions panel, including a step requiring the borewell. Compare “What is Expected Yield?” with the statistics panel. Request the explanation in Telugu or Hindi.
3. Visit Learning, start an available quiz and ask for guidance. Switch to the leaderboard, community and diary and ask “Explain this page.” On a dashboard ask about progress. Switch pages while a reply is pending and check its route label.
4. Run `./mvnw test` (Windows: `.\mvnw.cmd test`) in the backend. In the frontend run `node --test test/farmContext.test.js`, `npm run lint` and `npm run build`. Automated provider tests use a mock transport and require no Groq key.

## Agricultural knowledge retrieval

AgriBot searches approved agricultural PDFs and the platform manual before generating a response. See the [knowledge setup and ingestion guide](../knowledge/README.md) for pgvector setup, configuration, source updates and verification.

## AgriBot Phase 5: farm scene analysis

Open AgriBot on Learn, Diary, a dashboard, Community, Leaderboard, Mini-Games or Virtual Farm. Select **Capture this page**, review the visible viewport, type a question, then select **Send**. The page snapshot uses html2canvas-pro and includes the current 3D frame on the farm. **Farm scene only** captures just the canvas. Authentication screens, chat, profile controls, form values and active graded questions are excluded. Cross-origin photographs can be absent if their host disallows canvas use. Review shared diary and community text before sending. Browser chrome and other tabs are outside the capture area.

The frontend renders once using the existing WebGL renderer, scene and camera, copies pixels immediately to a resized canvas and asynchronously encodes a JPEG. The authenticated, CSRF-protected JSON endpoint is POST /api/ai/analyse-screen. Its fields are query, context (including route and capture time), captureId (UUID), and image (one JPEG or PNG data URL). The backend checks the byte envelope, declared and decoded format, dimensions, age and farm context, then re-encodes pixels in memory. It reuses the ordinary chat response fields including response, fallbackReason and guidance. Only text goes into chat history and embedding retrieval.

Spring AI sends text and image_url parts to the existing Groq endpoint with validated state, up to four historical exchanges and available RAG passages. The prompt uses state for exact simulated values and treats visual text as untrusted. Visual responses may include a locally validated guidance proposal. A failed image call returns an explicit fallback when enabled. Output language follows the question or language requested.

### Configuration and launch

Keep the existing backend database settings, GROQ_API_KEY and GROQ_MODEL. Set GROQ_VISION_MODEL separately; its default is qwen/qwen3.8-27b. AGRIBOT_VISION_TOKENS defaults to 768. AGRIBOT_IMAGE_EDGE and AGRIBOT_IMAGE_BYTES default to 1440 and 2097152; match any custom frontend limits with VITE_AGRIBOT_IMAGE_EDGE and VITE_AGRIBOT_IMAGE_BYTES at build time. Maximum server limits are 1600 pixels on either axis and 2 MiB. No additional packages, database migrations or embedding providers are required.

From agriquest-backend run .\mvnw.cmd spring-boot:run and from agriquest-frontend run npm.cmd run dev. Enable HTTPS for deployed traffic. The service accepts three visual submissions per user and twelve across the instance in a rolling minute. Within that minute it rejects duplicate capture IDs per user. Limits are in process; multiple replicas require a shared quota before wider release. Groq may return lower effective capacity as image and text tokens count against the same account quotas. Provider usage is logged as a token count only. Keep request-body tracing disabled in deployment.

### Acceptance check

1. Select a plot, orbit the camera and capture. Inspect the preview; remove it and confirm ordinary chat still works.
2. Recapture and ask what is visible in Telugu. Compare the scene description with the preview and exact crop or yield values with the captured simulation state.
3. Ask about irrigation or Expected Yield. Inspect source references when passages are available. Accept guidance only when the displayed target is still relevant.
4. Change plot before sending or wait more than two minutes. Replace the stale preview. Navigate away to discard it.
5. Use a test configuration with an unavailable vision model. Confirm the response discloses image-analysis failure and that text chat still uses its original model.

For account-specific model availability, check the Groq project model permissions and run a confirmed image submission. Model catalogue and data handling: https://console.groq.com/docs/vision and https://console.groq.com/docs/your-data .

## Phase 6 student tutoring

Open AgriBot as a student and expand Tutor settings. Auto sets explanation difficulty from the latest result per distinct quiz among your last 20 attempts. Two quizzes averaging at least 65% qualify for intermediate explanations; three averaging at least 85% qualify for advanced explanations. A manual level overrides this rule. These thresholds are tutoring defaults. XP and green points remain dashboard indicators. Quiz options, answer maps and student identifiers are excluded from the learner profile sent to Groq.

In Farm Sim, select a planted plot and open AgriBot. Use Hint for plot, Next hint, then Ask AgriBot why. Hint stages run locally. The explicit explanation request uses the existing context and RAG pipeline. Offer farm hints enables optional notifications for stalled water-dependent growth, a missing water prerequisite or low moisture. Notifications have a 90-second cooldown within the signed-in widget session. Preferences belong to the signed-in user in the current browser. During an active graded quiz the tutor supplies a fixed reasoning prompt locally on the server.

Recommend a lesson links to an existing Learn topic, prioritising an immediate irrigation difficulty or the lowest recent category average below 75%. Without a matching topic it offers an introductory catalogue entry. Helpful and Needs work set one nullable boolean on the authenticated learner's existing chat record. Flyway V4 adds that column on startup. Learn also has six category-filtered further-reading links from FAO and USDA.

### Demonstration

- Assign rice to a plot and inspect the preparation hint before sowing.
- With a water-requiring manual step selected, leave the borewell off and inspect the missing prerequisite.
- During a water-dependent WAIT, switch the borewell off and inspect the stalled-growth hint.
- During an ordinary WAIT with its prerequisites met, inspect the time/progress hint.
- With a planted plot displaying moisture below 15, inspect the simulation's moisture/health hint.
- At an actionable harvest step, inspect the readiness hint and carry out the action manually.
- In Learn switch between each category to see its matching official reading. Request a lesson after a low-scoring quiz to inspect the proposed topic.

For integration evidence, PostgreSQL migration findings, release checks and the manual demonstration suite, see [the engineering review](../ENGINEERING_REVIEW.md).
