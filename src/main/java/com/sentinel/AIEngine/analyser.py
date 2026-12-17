import re


# Detection patterns
THREAT_PATTERNS = {
    "Phishing": [
        r"verify your account",
        r"account suspended",
        r"account blocked",
        r"confirm your password",
        r"login immediately",
        r"verify your identity",
        r"update your credentials"
    ],

    "Fake Job Offer": [
        r"job offer",
        r"work from home",
        r"registration fee",
        r"guaranteed salary",
        r"no experience required",
        r"pay to secure your job"
    ],

    "Payment Fraud": [
        r"send money",
        r"urgent payment",
        r"advance payment",
        r"payment pending",
        r"pay immediately",
        r"transfer the amount"
    ],

    "Impersonation": [
        r"we are from your bank",
        r"official bank representative",
        r"government department",
        r"customer support team",
        r"your account manager"
    ],

    "Social Engineering": [
        r"act immediately",
        r"limited time",
        r"account will be closed",
        r"do not tell anyone",
        r"share your otp",
        r"send your password"
    ],

    "Prize & Reward Scam": [
        r"you have won",
        r"claim your prize",
        r"congratulations.*winner",
        r"lottery winner",
        r"free reward"
    ]
}


def analyse_text(message):

    message_lower = message.lower()

    detected_threats = []
    matched_indicators = []

    # Check each threat category
    for category, patterns in THREAT_PATTERNS.items():

        for pattern in patterns:

            if re.search(pattern, message_lower):

                if category not in detected_threats:
                    detected_threats.append(category)

                matched_indicators.append(pattern)

    # Calculate basic risk score
    risk_score = min(len(matched_indicators) * 15, 100)

    if risk_score >= 60:
        risk_level = "HIGH"

    elif risk_score >= 30:
        risk_level = "MEDIUM"

    elif risk_score > 0:
        risk_level = "LOW"

    else:
        risk_level = "SAFE"

    return {
        "risk_score": risk_score,
        "risk_level": risk_level,
        "detected_threats": detected_threats,
        "matched_indicators": matched_indicators
    }
if __name__ == "__main__":

    test_message = """
    URGENT: Your bank account has been suspended.
    Verify your identity immediately to restore access.
    """

    result = analyse_text(test_message)

    print("\n===== SENTINEL ANALYSIS =====")
    print(result)