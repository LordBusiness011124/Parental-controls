"""Fetch each evidence sourceUrl and confirm the quoted text really appears on the page.
Usage: verify.py research/<app>.json  -> writes research/<app>.verified.json
Rules: the quote must be an exact substring (after whitespace/quote/entity normalization) of the
fetched page text. Unreachable or JS-only pages are marked UNVERIFIED and are NOT shipped."""
import json, re, sys, html, urllib.request, urllib.error, concurrent.futures as cf
UA = "FamilyAppCheck-evidence-verifier/0.1 (read-only quote check)"
def norm(s):
    s = html.unescape(s)
    s = s.replace("’","'").replace("‘","'").replace("“",'"').replace("”",'"').replace("–","-").replace("—","-").replace(" "," ")
    return re.sub(r"\s+"," ",s).strip().lower()
def page_text(url):
    import subprocess
    p = subprocess.run(["curl","-sL","--max-time","30","-A",UA,"-H","Accept-Language: en","-w","\n%{http_code}",url],capture_output=True)
    body, _, code = p.stdout.rpartition(b"\n")
    if code.strip() != b"200": raise RuntimeError("HTTP "+code.decode().strip())
    raw = body.decode("utf-8","replace")
    raw = re.sub(r"(?is)<(script|style|noscript)[^>]*>.*?</\1>", " ", raw)
    raw = re.sub(r"(?s)<[^>]+>", " ", raw)
    return norm(raw)
cache = {}
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
rendered = {}
def rendered_text(url):
    """JS-rendered fallback: headless Chrome DOM dump."""
    import subprocess, tempfile
    if url in rendered: return rendered[url]
    with tempfile.TemporaryDirectory() as d:
        p = subprocess.run([CHROME,"--headless=new","--disable-gpu",f"--user-data-dir={d}","--virtual-time-budget=15000","--dump-dom",url],capture_output=True,timeout=60)
    raw = p.stdout.decode("utf-8","replace")
    raw = re.sub(r"(?is)<(script|style|noscript)[^>]*>.*?</\1>", " ", raw); raw = re.sub(r"(?s)<[^>]+>", " ", raw)
    rendered[url] = norm(raw); return rendered[url]
def check(e):
    url = e["sourceUrl"]
    try:
        if url not in cache: cache[url] = page_text(url)
        ok = norm(e["quote"]) in cache[url]
        if not ok and False:
            ok = norm(e["quote"]) in rendered_text(url)
        return ("VERIFIED" if ok else "QUOTE_NOT_FOUND"), ""
    except Exception as ex:
        return "UNREACHABLE", f"{type(ex).__name__}: {ex}"[:120]
def main(path):
    d = json.load(open(path))
    with cf.ThreadPoolExecutor(3) as pool:
        res = list(pool.map(check, d["evidence"]))
    for e,(st,why) in zip(d["evidence"],res): e["verification"]=st; e["verifyNote"]=why
    out = path.replace(".json",".verified.json"); json.dump(d, open(out,"w"), indent=1)
    from collections import Counter
    print(d["app"], dict(Counter(e["verification"] for e in d["evidence"])))
    for e in d["evidence"]:
        if e["verification"]!="VERIFIED": print("  ", e["verification"], e["dimension"], e["sourceUrl"][:90], e["verifyNote"])
main([a for a in sys.argv[1:] if not a.startswith('--')][0])
