#!/usr/bin/env python3
"""Second-line audit: flag claims that state a number, amount or percentage that does not appear on the page they cite.

A verified QUOTE proves a page says something; it does not prove the one-sentence CLAIM says no more than the quote.
Claims that add figures (ages, dollar amounts, member counts) are the usual way a claim overreaches its source.

Usage: python3 curation/check_claims.py        # checks app/src/main/assets/catalog/real_catalog.json
Exit code 1 if anything is flagged. Fix by narrowing the claim to what the quote supports (never by editing the page text).
Honest user agent, no browser tricks; unreachable pages are skipped and reported.
"""
import concurrent.futures as cf
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import verify_quotes as v  # noqa: E402

CATALOG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app/src/main/assets/catalog/real_catalog.json")
TOKEN = re.compile(r"(?:[$€£]\s?\d[\d,.]*\s?(?:million|billion|m|bn)?|\b\d[\d,]*(?:\.\d+)?\s?(?:%|million|billion|percent)?)", re.I)


def fetch(url):
    try:
        return url, v.page_text(url)
    except Exception:
        return url, None


def main() -> int:
    cat = json.load(open(CATALOG))
    items = [(a["identity"]["displayName"], e) for a in cat["apps"] for e in a["evidence"]]
    urls = sorted({e["sourceUrl"] for _, e in items})
    with cf.ThreadPoolExecutor(4) as pool:
        pages = dict(pool.map(fetch, urls))
    flagged = 0
    for _, e in items:
        text = pages.get(e["sourceUrl"])
        if text is None or len(text) < 1500:  # unreachable, or a JavaScript shell with no readable text
            continue
        for m in TOKEN.findall(e["claim"]):
            raw = m.strip().lower()
            digits = re.sub(r"[^0-9.]", "", raw)
            if len(digits) < 2:
                continue
            if digits not in text.replace(",", "") and raw not in text:
                print(f"{e['id']:<18} '{m.strip()}' not on page | {e['claim'][:140]}")
                flagged += 1
    skipped = sum(1 for u in urls if pages.get(u) is None or len(pages[u]) < 1500)
    print(f"pages skipped (unreachable or JS-only): {skipped} | claims flagged: {flagged}")
    return 1 if flagged else 0


if __name__ == "__main__":
    sys.exit(main())
