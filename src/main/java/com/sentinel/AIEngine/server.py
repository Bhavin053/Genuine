"""Local HTTP bridge between the Genuine desktop app and Python analysis."""

from __future__ import annotations

import io
import hmac
import os
import re
import time
from collections import defaultdict, deque
from datetime import datetime, timezone
from email.utils import parseaddr
from threading import Lock

from fastapi import FastAPI, File, HTTPException, Request, UploadFile
from fastapi.responses import PlainTextResponse
from pydantic import BaseModel

from analyser import analyse_text
from domain_analyser import analyse_domain
from identity_analyser import KNOWN_IDENTITIES, analyse_sender
from internet_search import search_web


app = FastAPI(title="Genuine Analysis Engine")

MAX_ANALYSES_PER_CLIENT_PER_HOUR = 20
MAX_ANALYSES_PER_DAY = 100
MAX_SEARCHES_PER_DAY = 100
MAX_SCREENSHOTS_PER_REQUEST = 3
MAX_SCREENSHOT_BYTES = 8 * 1024 * 1024

_usage_lock = Lock()
_client_requests = defaultdict(deque)
_usage_day = datetime.now(timezone.utc).date()
_daily_analysis_count = 0
_daily_search_count = 0


class MessageRequest(BaseModel):
    sender: str = ""
    message: str


class IdentityRequest(BaseModel):
    first_username: str
    first_platform: str
    first_handle: str
    second_username: str
    second_platform: str
    second_handle: str


def compare_identity_profiles(body: IdentityRequest) -> str:
    profiles = [
        (body.first_username.strip(), body.first_platform.strip(), body.first_handle.strip()),
        (body.second_username.strip(), body.second_platform.strip(), body.second_handle.strip()),
    ]
    if any(not all(profile) for profile in profiles):
        raise HTTPException(status_code=422, detail="Complete the name, platform, and @handle for both profiles.")
    findings = []
    evidence = [[], []]
    if not os.getenv("TAVILY_API_KEY"):
        findings.append("Public web research unavailable: search is not configured.")
    else:
        for index, (name, platform, handle) in enumerate(profiles):
            query = f'"{handle.lstrip("@")}" {platform} {name} profile recent posts verified account created'
            try:
                results = search_with_daily_cap(query)
                findings.append(f"{platform} {handle}: {len(results)} public search result(s).")
                for item in results[:3]:
                    excerpt = (item.get("content") or "").replace("\n", " ").strip()
                    title = item.get("title") or "Search result"
                    findings.append(f"- {title}: {item.get('url', '')}")
                    if excerpt:
                        findings.append(f"  {excerpt[:350]}")
                    evidence[index].append((title + " " + excerpt).lower())
            except RuntimeError as error:
                findings.append(f"Search for {platform} {handle} unavailable: {error}")

    # A deliberately conservative heuristic: search snippets are not verified platform metadata.
    score = 50
    reasons = ["Starting estimate is 50% because public search snippets cannot establish account ownership."]
    for index, (name, platform, handle) in enumerate(profiles):
        joined = " ".join(evidence[index])
        if "verified" in joined or "✓" in joined or "✔" in joined:
            score += 5 if index == 0 else -5
            reasons.append(f"A search snippet mentions verification for profile {index + 1}; this is weak, unconfirmed evidence.")
        if "joined" in joined or "created" in joined:
            reasons.append(f"Search results mention account age for profile {index + 1}, but do not provide a reliable comparable creation date.")
    score = max(5, min(95, score))
    likely = "Profile 2 may be impersonating profile 1" if score >= 60 else "Profile 1 may be impersonating profile 2" if score <= 40 else "Available evidence does not distinguish the profiles"
    return "\n".join([
        f"Estimated impersonation likelihood: {score}% that profile 2 is impersonating profile 1.",
        f"Assessment: {likely}.",
        "This is a rough estimate, not a verified probability or identity claim.",
        "Evidence and limits:", *[f"- {line}" for line in findings],
        "Scoring notes:", *[f"- {reason}" for reason in reasons],
        "Genuine cannot reliably compare full recent post histories, posting-time patterns, or writing style from search snippets alone. Verify account creation dates and verification badges directly on each platform.",
    ])


def format_analysis(sender: str, message: str) -> str:
    text_result = analyse_text(message)
    sender_result = analyse_sender(sender, message) if sender else None
    risk_score = text_result["risk_score"]
    score_reasons = [f"message wording +{risk_score}"] if risk_score else []
    domain_result = None

    if sender_result and sender_result.get("claimed_identity"):
        claimed_identity = sender_result["claimed_identity"]
        parsed_sender = parseaddr(sender)[1] or sender
        sender_domain = parsed_sender.rsplit("@", 1)[-1].lower() if "@" in parsed_sender else ""
        official_domains = KNOWN_IDENTITIES[claimed_identity]["domains"]
        domain_results = [
            analyse_domain(sender_domain, official_domain)
            for official_domain in official_domains
        ]
        domain_result = max(
            domain_results,
            key=lambda result: (result["status"] == "Domain Match", result["similarity"]),
        )

        if domain_result["status"] != "Domain Match":
            risk_score += 35
            score_reasons.append("sender domain mismatch +35")
            findings = " ".join(domain_result["findings"]).lower()
            if "resembles the official domain" in findings or "may be replacing" in findings:
                risk_score += 10
                score_reasons.append("lookalike domain signal +10")
            if "suspicious keyword in domain" in findings:
                risk_score += 5
                score_reasons.append("suspicious domain keyword +5")

        if sender_result["identity_status"] == "SUSPICIOUS":
            risk_score += 15
            score_reasons.append("sender name resembles claimed identity +15")

    risk_score = min(risk_score, 100)
    if risk_score >= 70:
        risk_level = "HIGH"
    elif risk_score >= 40:
        risk_level = "MEDIUM"
    elif risk_score > 0:
        risk_level = "LOW"
    else:
        risk_level = "NO KNOWN SIGNALS"

    lines = [
        f"Overall rule-based risk: {risk_level} ({risk_score}/100)",
        "This is a heuristic score, not a probability; zero means these rules found no known warning signs.",
        "Score signals: " + (", ".join(score_reasons) if score_reasons else "no current rules matched"),
    ]

    threats = text_result["detected_threats"]
    lines.append("Message signals: " + (", ".join(threats) if threats else "no known scam phrases matched"))

    if sender_result:
        lines.append(f"Sender check: {sender_result['identity_status']}")
        if sender_result.get("claimed_identity"):
            claimed_identity = sender_result["claimed_identity"]
            lines.append(f"Claimed identity: {claimed_identity}")
        lines.append(f"Sender finding: {sender_result['reason']}")

        claimed_identity = sender_result.get("claimed_identity")
        if claimed_identity:
            lines.append(
                "Domain comparison: "
                f"{domain_result['status']} "
                f"(similarity {domain_result['similarity']}%; "
                f"official domain {domain_result['official_domain']})"
            )
            for finding in domain_result["findings"]:
                lines.append(f"Domain finding: {finding}")

            if not os.getenv("TAVILY_API_KEY"):
                lines.append("Web research: not run (TAVILY_API_KEY is not configured).")
            else:
                try:
                    query = f"{claimed_identity} official website official email domain account security messages"
                    results = search_with_daily_cap(query)
                    lines.append(f"Web research for {claimed_identity}: {len(results)} result(s)")
                    for result in results[:3]:
                        title = result.get("title") or "Untitled result"
                        url = result.get("url") or ""
                        excerpt = (result.get("content") or "").replace("\n", " ").strip()
                        lines.append(f"- {title}: {url}")
                        if excerpt:
                            lines.append(f"  {excerpt[:280]}")
                except RuntimeError as error:
                    lines.append(f"Web research unavailable: {error}")

    return "\n".join(lines)


def reserve_analysis_request(request: Request) -> None:
    """Apply basic beta quotas to limit accidental or automated use."""
    global _usage_day, _daily_analysis_count, _daily_search_count
    now = time.monotonic()
    today = datetime.now(timezone.utc).date()
    client_address = request.client.host if request.client else "unknown"

    with _usage_lock:
        if today != _usage_day:
            _usage_day = today
            _daily_analysis_count = 0
            _daily_search_count = 0
            _client_requests.clear()

        client_requests = _client_requests[client_address]
        while client_requests and now - client_requests[0] >= 3600:
            client_requests.popleft()

        if len(client_requests) >= MAX_ANALYSES_PER_CLIENT_PER_HOUR:
            raise HTTPException(status_code=429, detail="Hourly analysis limit reached for this network.")
        if _daily_analysis_count >= MAX_ANALYSES_PER_DAY:
            raise HTTPException(status_code=429, detail="Genuine's daily beta analysis limit has been reached.")

        client_requests.append(now)
        _daily_analysis_count += 1


def search_with_daily_cap(query: str) -> list[dict]:
    global _usage_day, _daily_analysis_count, _daily_search_count
    today = datetime.now(timezone.utc).date()
    with _usage_lock:
        if today != _usage_day:
            _usage_day = today
            _daily_analysis_count = 0
            _daily_search_count = 0
            _client_requests.clear()
        if _daily_search_count >= MAX_SEARCHES_PER_DAY:
            raise RuntimeError("Genuine's daily web research limit has been reached.")
        _daily_search_count += 1
    return search_web(query)


def require_beta_access(request: Request) -> None:
    if os.getenv("SENTINEL_REQUIRE_BETA_CODE", "false").lower() != "true":
        return

    expected_code = os.getenv("SENTINEL_BETA_CODE", "")
    supplied_code = request.headers.get("authorization", "")
    if len(expected_code) < 24:
        raise HTTPException(status_code=503, detail="Beta access has not been configured.")
    if not supplied_code.startswith("Bearer ") or not hmac.compare_digest(
        supplied_code[7:], expected_code
    ):
        raise HTTPException(status_code=401, detail="A valid Genuine beta access code is required. Set it in Genuine Settings.")


@app.get("/java-test", response_class=PlainTextResponse)
def java_test() -> str:
    return "Genuine Python analysis engine is running."


@app.post("/analyse-message", response_class=PlainTextResponse)
def analyse_message(body: MessageRequest, request: Request) -> str:
    require_beta_access(request)
    reserve_analysis_request(request)
    if len(body.message) > 25_000 or len(body.sender) > 500:
        raise HTTPException(status_code=413, detail="Message input is too large.")
    if not body.message.strip():
        raise HTTPException(status_code=422, detail="Message cannot be empty.")
    return format_analysis(body.sender.strip(), body.message.strip())


@app.post("/compare-identity", response_class=PlainTextResponse)
def compare_identity(body: IdentityRequest, request: Request) -> str:
    require_beta_access(request)
    reserve_analysis_request(request)
    if any(len(value) > 500 for value in body.model_dump().values()):
        raise HTTPException(status_code=413, detail="Profile information is too long.")
    return compare_identity_profiles(body)


@app.post("/analyse-screenshots", response_class=PlainTextResponse)
async def analyse_screenshots(request: Request, files: list[UploadFile] = File(...)) -> str:
    require_beta_access(request)
    reserve_analysis_request(request)
    if len(files) > MAX_SCREENSHOTS_PER_REQUEST:
        raise HTTPException(status_code=413, detail="Upload at most three screenshots per analysis.")
    try:
        from PIL import Image
        import pytesseract
    except ImportError as error:
        raise HTTPException(
            status_code=503,
            detail="Screenshot text reading requires Pillow and pytesseract. Install the AIEngine requirements.",
        ) from error

    tesseract_path = os.getenv("TESSERACT_CMD")
    if tesseract_path:
        pytesseract.pytesseract.tesseract_cmd = tesseract_path

    results = []
    for upload in files:
        data = await upload.read(MAX_SCREENSHOT_BYTES + 1)
        if len(data) > MAX_SCREENSHOT_BYTES:
            raise HTTPException(status_code=413, detail="Each screenshot must be 8 MB or smaller.")
        try:
            with Image.open(io.BytesIO(data)) as image:
                extracted_text = pytesseract.image_to_string(image).strip()
        except pytesseract.TesseractNotFoundError as error:
            raise HTTPException(
                status_code=503,
                detail="Tesseract OCR was not found. Install Tesseract or set the TESSERACT_CMD environment variable.",
            ) from error
        except Exception as error:
            raise HTTPException(
                status_code=422,
                detail=f"Could not read {upload.filename or 'uploaded image'}: {error}",
            ) from error

        if not extracted_text:
            results.append(f"{upload.filename or 'Image'}: no readable text found.")
        else:
            email_match = re.search(
                r"[\w.+-]+@[\w.-]+\.[A-Za-z]{2,}", extracted_text
            )
            extracted_sender = email_match.group(0) if email_match else ""
            results.append(
                f"{upload.filename or 'Image'}:\n"
                f"{format_analysis(extracted_sender, extracted_text)}\n"
                f"Extracted sender: {extracted_sender or 'not detected'}\n"
                f"Extracted text:\n{extracted_text}"
            )

    return "\n\n".join(results)


if __name__ == "__main__":
    import uvicorn

    uvicorn.run("server:app", host="127.0.0.1", port=8000, reload=False)
