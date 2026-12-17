import re
from difflib import SequenceMatcher
from email.utils import parseaddr


# Known organisations and their official domains
KNOWN_IDENTITIES = {
    "Google": {
        "domains": ["google.com"],
        "aliases": ["google", "gmail"]
    },

    "Microsoft": {
        "domains": ["microsoft.com"],
        "aliases": ["microsoft", "outlook"]
    },

    "Apple": {
        "domains": ["apple.com"],
        "aliases": ["apple"]
    },

    "Amazon": {
        "domains": ["amazon.com"],
        "aliases": ["amazon"]
    },

    "PayPal": {
        "domains": ["paypal.com"],
        "aliases": ["paypal"]
    },

    "Meta": {
        "domains": ["meta.com"],
        "aliases": ["meta", "facebook"]
    },

    "Instagram": {
        "domains": ["instagram.com"],
        "aliases": ["instagram"]
    },

    "LinkedIn": {
        "domains": ["linkedin.com"],
        "aliases": ["linkedin"]
    },

    "X": {
        "domains": ["x.com"],
        "aliases": ["twitter", "x"]
    },

    "Netflix": {
        "domains": ["netflix.com"],
        "aliases": ["netflix"]
    },

    "Spotify": {
        "domains": ["spotify.com"],
        "aliases": ["spotify"]
    },

    "Adobe": {
        "domains": ["adobe.com"],
        "aliases": ["adobe"]
    }
}


# Common free email providers
FREE_EMAIL_PROVIDERS = [
    "gmail.com",
    "outlook.com",
    "hotmail.com",
    "yahoo.com"
]


def clean_text(text):
    return re.sub(r"[^a-z0-9]", "", text.lower())


def analyse_sender(sender, message=""):

    sender = sender.strip()

    # Extract email address
    display_name, email_address = parseaddr(sender)

    if not email_address:
        email_address = sender

    email_address = email_address.lower()

    if "@" not in email_address:
        return {
            "identity_status": "INCONCLUSIVE",
            "sender": sender,
            "reason": "Sender is not a recognised email address."
        }

    username, domain = email_address.rsplit("@", 1)

    detected_identity = None
    identity_source = None

    combined_text = (sender + " " + message).lower()

    # Identify the organisation being represented
    for organisation, details in KNOWN_IDENTITIES.items():

        for alias in details["aliases"]:
            if alias == "x":
                identity_match = re.search(
                    r"\b(?:x\.com|x\s+(?:support|security|team|account|official))\b",
                    combined_text,
                )
            else:
                identity_match = re.search(
                    r"\b" + re.escape(alias) + r"\b", combined_text
                )

            if identity_match:

                detected_identity = organisation
                identity_source = "Message or sender context"
                break

        if detected_identity:
            break

    if not detected_identity:

        return {
            "identity_status": "UNKNOWN",
            "sender": email_address,
            "reason": "No recognised organisation could be identified."
        }

    official_domains = KNOWN_IDENTITIES[detected_identity]["domains"]

    # Check whether sender uses an official domain
    if any(
        domain == official_domain or domain.endswith("." + official_domain)
        for official_domain in official_domains
    ):

        return {
            "identity_status": "DOMAIN_MATCH",
            "sender": email_address,
            "claimed_identity": detected_identity,
            "official_domain": True,
            "reason": "Sender domain matches a known official domain."
        }

    # Check whether sender uses a free email provider
    is_free_provider = domain in FREE_EMAIL_PROVIDERS

    # Check username similarity against organisation name
    username_clean = clean_text(username)
    identity_clean = clean_text(detected_identity)

    similarity = SequenceMatcher(
        None,
        username_clean,
        identity_clean
    ).ratio()

    possible_impersonation = similarity >= 0.75

    if possible_impersonation:

        status = "SUSPICIOUS"

        reason = (
            "Sender username resembles the claimed organisation, "
            "but the email domain does not match its official domain."
        )

    elif is_free_provider:

        status = "UNVERIFIED"

        reason = (
            "Sender uses a free email provider rather than "
            "the organisation's known official domain."
        )

    else:

        status = "UNVERIFIED"

        reason = (
            "Sender domain does not match the known official domain."
        )

    return {
        "identity_status": status,
        "sender": email_address,
        "claimed_identity": detected_identity,
        "official_domain": False,
        "free_email_provider": is_free_provider,
        "username_similarity": round(similarity * 100, 2),
        "possible_impersonation": possible_impersonation,
        "reason": reason
    }


# Independent testing
if __name__ == "__main__":

    test_sender = "googIe@gmail.com"

    test_message = """
    Hello, this is Google.
    Your account requires immediate verification.
    """

    result = analyse_sender(test_sender, test_message)

    print("\n===== SENTINEL IDENTITY ANALYSIS =====")

    for key, value in result.items():
        print(f"{key}: {value}")
