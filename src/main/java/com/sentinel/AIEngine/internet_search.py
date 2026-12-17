import os
import requests


# TAVILY CONFIGURATION

TAVILY_URL = "https://api.tavily.com/search"


# INTERNET SEARCH FUNCTION

def search_web(query):

    api_key = os.getenv("TAVILY_API_KEY")

    if not api_key:
        raise RuntimeError(
            "Tavily API key not configured."
        )

    payload = {
        "api_key": api_key,
        "query": query,
        "search_depth": "basic",
        "topic": "general",
        "max_results": 5,
        "include_answer": False
    }

    try:

        response = requests.post(
            TAVILY_URL,
            json=payload,
            timeout=20
        )

        response.raise_for_status()

        data = response.json()

        results = []

        for result in data.get("results", []):

            results.append({
                "title": result.get("title"),
                "url": result.get("url"),
                "content": result.get("content"),
                "score": result.get("score")
            })

        return results

    except requests.exceptions.RequestException as error:

        raise RuntimeError(
            f"Internet search failed: {error}"
        )


# TESTING

if __name__ == "__main__":

    print("\n===== SENTINEL INTERNET SEARCH =====")

    query = "What is the official website of PayPal?"

    results = search_web(query)

    for index, result in enumerate(results, 1):

        print(f"\nRESULT {index}")

        print("Title:", result["title"])
        print("URL:", result["url"])
        print("Content:", result["content"])
        print("Relevance:", result["score"])
