#!/usr/bin/env python3
"""Machine-checks research evidence: fetch each sourceUrl and confirm the quote appears on the page.

Usage:  python3 curation/verify_quotes.py curation/research/<app>.json
Output: curation/research/<app>.verified.json (each item gets verification = VERIFIED | QUOTE_NOT_FOUND | UNREACHABLE)

Rules (do not weaken):
  * Honest user agent only. Never spoof a browser, rotate agents, use proxies, or drive a headless browser
    to get past a site that refuses automated access. A refusing site means UNREACHABLE: the claim is NOT used.
  * The quote must be an exact substring of the page text after whitespace / curly-quote / entity normalization.
  * Pages that need JavaScript to show their text come back empty here, so their quotes stay unverified.
    Ask the human to verify those manually; do not work around it.
"""
import concurrent.futures as cf
import html
import json
import re
import subprocess
import sys
from collections import Counter

UA = "FamilyAppCheck-evidence-verifier/0.1 (read-only quote check)"


def norm(s: str) -> str:
    s = html.unescape(s)
    s = (s.replace("’", "'").replace("‘", "'").replace("“", '"').replace("”", '"')
          .replace("–", "-").replace("—", "-").replace(" ", " "))
    return re.sub(r"\s+", " ", s).strip().lower()


def page_text(url: str) -> str:
    p = subprocess.run(["curl", "-sL", "--proto", "=https", "--proto-redir", "=https", "--max-filesize", "5000000", "--max-time", "30", "-A", UA, "-H", "Accept-Language: en", "-w", "\n%{http_code}", "--", url],
                       capture_output=True)
    body, _, code = p.stdout.rpartition(b"\n")
    if code.strip() != b"200":
        raise RuntimeError("HTTP " + code.decode().strip())
    raw = body.decode("utf-8", "replace")
    raw = re.sub(r"(?is)<(script|style|noscript)[^>]*>.*?</\1>", " ", raw)
    raw = re.sub(r"(?s)<[^>]+>", " ", raw)
    return norm(raw)


_cache: dict = {}


def check(e: dict):
    url = e["sourceUrl"]
    if not url.startswith("https://"):
        return "UNREACHABLE", "not https"
    try:
        if url not in _cache:
            _cache[url] = page_text(url)
        q = norm(e["quote"])
        return ("VERIFIED" if len(q) >= 25 and q in _cache[url] else "QUOTE_NOT_FOUND"), ""
    except Exception as ex:  # unreachable, blocked, TLS, etc.
        return "UNREACHABLE", f"{type(ex).__name__}: {ex}"[:120]


def main(path: str) -> None:
    d = json.load(open(path))
    with cf.ThreadPoolExecutor(3) as pool:
        results = list(pool.map(check, d["evidence"]))
    for e, (status, why) in zip(d["evidence"], results):
        e["verification"], e["verifyNote"] = status, why
    out = path.replace(".json", ".verified.json")
    json.dump(d, open(out, "w"), indent=1, ensure_ascii=False)
    print(d["app"], dict(Counter(e["verification"] for e in d["evidence"])))
    for e in d["evidence"]:
        if e["verification"] != "VERIFIED":
            print("  ", e["verification"], e["dimension"], e["sourceUrl"][:90], e["verifyNote"])


if __name__ == "__main__":
    main(sys.argv[1])
