# CivicPulse | Local demonstration

CivicPulse tracks infrastructure complaints from a citizen's map pin to confirmation of a repair. This launcher runs the packaged Spring Boot API and a Vite preview of the compiled React app on your Mac. It uses your existing MySQL data and evidence storage. It is intended for a local academic demonstration.

## Launch

Use Java 21, Maven, Node 22 or newer, npm and the existing MySQL service. Keep the project root .env, backend configuration and uploaded evidence in their current locations. If frontend dependencies are missing, run npm ci inside frontend. Stop previous API and Vite terminals with Control+C first.

From ~/Desktop/CIVICPULSE run these commands individually as needed.

| Command | Purpose |
|---|---|
| node civicpulse.mjs | Package and test the backend, test and build the frontend, start both services and check readiness |
| node civicpulse.mjs start | Reuse the last builds after a restart |
| node civicpulse.mjs check | Check a running demo from a second terminal |

Open http://localhost:5173/login when the checks pass. Control+C stops both services. MySQL continues running. Rebuild after changing source code.

The checks request the login HTML, confirm API health through the preview proxy, obtain a CSRF token and expect HTTP 401 for anonymous access to admin analytics. Sign in separately to verify actual account access.

## Walkthrough

1. As a citizen, report an issue with a category, location, description and photo. Record its tracking ID. When an active report in the same category is within 100 metres, review the warning. Confirm a separate issue only if it is distinct.
2. As an administrator, find that ID, inspect the evidence, verify the report and assign an active worker from the correct department.
3. As the assigned worker, open the task, start work, upload a completion photo and describe the repair. Submit it for review.
4. As the citizen, review both photos and the timeline. Confirm closure or explain why another repair is needed. Mark a notification as read and refresh to verify persistence.
5. In the admin portal, compare markers and heatmap, then inspect analytics. Record the period and department when comparing exports to the dashboard.

## Interpreting results

The intake score combines severity, urgency and impact. Medium begins at 25, High at 50 and Critical at 75. The observed resolution windows are 72, 48, 24 and 6 hours respectively for Low through Critical. The launcher disables shortened demo deadlines for new reports. Existing deadlines remain in effect.

The heatmap weights active geolocated reports from 1 to 4 by priority. Nearby points can overlap. Analytics excludes synthetic and SLA demo reports and uses IST calendar dates. Resolution rate excludes rejected reports. On-time resolution requires both a deadline and a resolution timestamp, so check the denominator.

## Troubleshooting and rollback

- For an occupied port, identify the listener with lsof -nP -iTCP:5173 -sTCP:LISTEN or repeat for 8080. Stop only your own previous demo. The launcher will not switch to 5174.
- If health fails, inspect the Spring startup logs and check MySQL and the local configuration. The skipped admin bootstrap message during tests describes the test environment. It does not confirm the live account state.
- If login returns 403, check the browser origin and the CSRF request first. Keep credentials and cookies private.
- Before changing the application, back up the database, uploaded evidence and local configuration separately. Verify the backups in a separate environment. Never distribute those private files with the code.
- To return to the previous startup method, stop the launcher and use your original backend and frontend commands. This patch adds three files and makes no database changes itself. Normal application activity can still write to MySQL.
