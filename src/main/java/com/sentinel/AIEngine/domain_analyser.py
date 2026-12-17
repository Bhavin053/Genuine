import re
from urllib.parse import urlparse

from rapidfuzz import fuzz


# COMMON SUSPICIOUS DOMAIN WORDS

SUSPICIOUS_WORDS = [
    "security",
    "support",
    "verify",
    "verification",
    "account",
    "login",
    "official",
    "secure",
    "update",
    "service"
]


# NORMALIZE DOMAIN

def normalize_domain(domain):

    if not domain:
        return ""

    domain = domain.lower().strip()

    if "://" in domain:
        domain = urlparse(domain).hostname or ""

    domain = domain.split("/")[0].split(":")[0]

    if domain.startswith("www."):
        domain = domain[4:]

    return domain


# EXTRACT ROOT DOMAIN

def get_root_domain(domain):

    domain = normalize_domain(domain)

    parts = domain.split(".")

    if len(parts) >= 2:
        return ".".join(parts[-2:])

    return domain


# DETECT CHARACTER SUBSTITUTIONS

def detect_homoglyphs(domain):

    substitutions = {
        "0": "o",
        "1": "l",
        "3": "e",
        "5": "s",
        "8": "b"
    }

    detected = []

    for character, replacement in substitutions.items():

        if character in domain:

            detected.append(
                f"{character} may be replacing {replacement}"
            )

    return detected


# DOMAIN ANALYSIS

def analyse_domain(sender_domain, official_domain):

    sender_domain = normalize_domain(sender_domain)

    official_domain = normalize_domain(official_domain)

    sender_root = get_root_domain(sender_domain)

    official_root = get_root_domain(official_domain)

    findings = []

    if not sender_domain or not official_domain:

        return {
            "status": "Unknown",
            "similarity": 0,
            "findings": ["Insufficient domain information."]
        }

    # DOMAIN SIMILARITY

    similarity = fuzz.ratio(
        sender_root,
        official_root
    )

    # EXACT DOMAIN MATCH

    if (
        sender_domain == official_domain
        or sender_domain.endswith("." + official_domain)
    ):

        status = "Domain Match"

    else:

        status = "Domain Mismatch"

        findings.append(
            "Sender domain differs from official domain."
        )

    # CHARACTER SUBSTITUTIONS

    homoglyphs = detect_homoglyphs(sender_domain)

    if homoglyphs:

        findings.extend(homoglyphs)

    # SUSPICIOUS WORDS

    for word in SUSPICIOUS_WORDS:

        if word in sender_root and word not in official_root:

            findings.append(
                f"Suspicious keyword in domain: {word}"
            )

    # SIMILARITY ASSESSMENT

    if similarity >= 90 and sender_root != official_root:

        findings.append(
            "Domain resembles the official domain."
        )

    elif similarity < 60:

        findings.append(
            "Sender domain has low similarity to official domain."
        )

    return {

        "sender_domain": sender_domain,

        "official_domain": official_domain,

        "similarity": similarity,

        "status": status,

        "findings": findings

    }


# TESTING

if __name__ == "__main__":

    result = analyse_domain(
        "paypai-security.com",
        "paypal.com"
    )

    print("\n===== SENTINEL DOMAIN ANALYSIS =====")

    for key, value in result.items():

        print(f"{key}: {value}")
