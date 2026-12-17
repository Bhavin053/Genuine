import re
import traceback

from internet_search import search_web


def extract_domain(sender):

    if not sender or "@" not in sender:
        return None

    return sender.rsplit("@", 1)[1].lower().strip()


def discover_claimed_identity(sender, message):

    print("[1] Examining sender and message...")

    text = f"{sender} {message}".lower()

    domain = extract_domain(sender)

    if domain:

        domain_name = domain.split(".")[0]

        domain_name = re.sub(
            r"(support|security|service|official|help|account|verify)",
            "",
            domain_name
        )

        domain_name = re.sub(r"[-_.0-9]", " ", domain_name)

    else:
        domain_name = ""

    print("[2] Extracted domain name:", domain_name)

    patterns = [
        r"we are from ([a-zA-Z0-9 .&-]+)",
        r"this is ([a-zA-Z0-9 .&-]+) support",
        r"your ([a-zA-Z0-9 .&-]+) account",
        r"([a-zA-Z0-9 .&-]+) customer support"
    ]

    claimed_identity = None

    for pattern in patterns:

        match = re.search(pattern, text)

        if match:

            claimed_identity = match.group(1).strip()

            break

    if claimed_identity:

        print("[3] Identity found in message:", claimed_identity)

        return claimed_identity

    if domain_name.strip():

        print("[3] Using sender domain as identity.")

        return domain_name.strip()

    return None


def investigate_identity(sender, message):

    print("\n===== SENTINEL INVESTIGATION =====")

    claimed_identity = discover_claimed_identity(
        sender,
        message
    )

    if not claimed_identity:

        print("[ERROR] No identity discovered.")

        return None

    print("[4] Searching internet for:", claimed_identity)

    search_query = (
        f"{claimed_identity} official website official email domain"
    )

    results = search_web(search_query)

    print("[5] Search completed.")
    print("[6] Results received:", len(results))

    for index, result in enumerate(results, 1):

        print(f"\nRESULT {index}")

        print("Title:", result.get("title"))
        print("URL:", result.get("url"))
        print("Content:", result.get("content"))

    return results


if __name__ == "__main__":

    try:

        sender = "support@paypaI-security.com"

        message = """
        Your PayPal account has been restricted.
        Verify your identity immediately.
        """

        investigate_identity(sender, message)

        print("\n===== INVESTIGATION FINISHED =====")

    except Exception:

        print("\n===== INVESTIGATION ERROR =====")

        traceback.print_exc()