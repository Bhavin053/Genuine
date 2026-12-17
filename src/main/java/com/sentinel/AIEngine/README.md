# Sentinel Python analysis service

The Java desktop app uses the hosted beta API by default. For local development,
it can be pointed at a local Python service at `http://127.0.0.1:8000`.

Install Python dependencies once from the project root:

```powershell
.\venv\Scripts\python.exe -m pip install -r src\main\java\com\sentinel\AIEngine\requirements.txt
```

After that, launch Sentinel normally. Beta builds use the shared Render service
and check that it is ready before sending analysis. To use the local service
during development, set the Java system property
`-Dsentinel.apiBaseUrl=http://127.0.0.1:8000`; Sentinel will start the local
Python service automatically.
Screenshot reading also requires the Tesseract OCR application to be installed.
If Tesseract is not on `PATH`, set `TESSERACT_CMD` to its executable path in
your environment.

Local service startup expects the project's `venv` and Python files to be
present. The beta client uses the hosted service, so other testers do not need
to install Python for text analysis.

Web research runs when the analyzer recognizes the claimed organization and
`TAVILY_API_KEY` is present in the environment. The key is not stored in source
files.

## Render beta deployment

The repository-root `render.yaml` describes a free Render web service. It
installs this folder's requirements, starts Uvicorn on Render's assigned port,
and prompts for `TAVILY_API_KEY` as a private environment value. When Render
creates the service, the beta client must use its HTTPS base URL. The current
Render URL is configured as the Java default; the environment variable
`SENTINEL_API_BASE_URL` and Java system property `sentinel.apiBaseUrl` can
override it during development.

The hosted analysis routes require a beta access code. Set a random code of at
least 24 characters in Render's `SENTINEL_BETA_CODE` environment value and
share it only with invited testers; they enter it in Sentinel's Settings. This
code is separate from the Tavily key. The service also has per-network hourly
and global daily quotas, plus a daily search cap. These counters live in memory
and reset when Render restarts the free service, so treat them as beta guardrails
rather than permanent billing protection.
