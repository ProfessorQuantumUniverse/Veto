"""Builds the website into docs/, which GitHub Pages serves.

    python website/build.py

Every file in website/pages/ is one page: a few "key: value" lines, a line with ---,
then plain HTML. The frame around it (navigation, footer, search engine data, sitemap)
lives here, so it only has to be changed once. Needs nothing but Python.
"""
import html
import json
import re
import subprocess
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PAGES = ROOT / "website" / "pages"
OUT = ROOT / "docs"
BASE = "https://professorquantumuniverse.github.io/Veto/"
REPO = "https://github.com/ProfessorQuantumUniverse/Veto"
FDROID = "https://f-droid.org/packages/com.quantum_prof.vtscansuite/"
PLAY = "https://play.google.com/store/apps/details?id=com.quantum_prof.vtscansuite"
FILM_DATE = "2026-12-26T12:00:00+01:00"
GUIDE = ["get-started", "check-an-apk", "read-a-report", "verify", "privacy"]

LOGO = ('<svg viewBox="0 0 48 48" aria-hidden="true"><rect width="48" height="48" rx="12" fill="#4D54D8"/>'
        '<path fill="#fff" fill-rule="evenodd" d="M24 7.5 38 12.8q1.5.6 1.5 2.2v10.6C39.5 34.5 33 40.5 24 44 15 40.5 8.5 34.5 8.5 25.6V15q0-1.6 1.5-2.2ZM20.8 31.9 14.4 25.5l2.300-2.300 4.100 4.100L31.700 16.400l2.300 2.300Z"/></svg>')


def version():
    text = (ROOT / "app" / "build.gradle.kts").read_text(encoding="utf-8")
    return re.search(r'versionName = "([^"]+)"', text).group(1)


def released():
    """The version people can install today. The working copy may already be ahead of it."""
    tags = subprocess.run(["git", "tag", "--sort=-creatordate"], cwd=ROOT, capture_output=True, text=True).stdout.split()
    return tags[0] if tags else version()


def load(path):
    head, body = path.read_text(encoding="utf-8").split("\n---\n", 1)
    meta = dict(line.split(": ", 1) for line in head.splitlines() if ": " in line)
    return meta, body


def ld(data):
    return '<script type="application/ld+json">' + json.dumps(data, ensure_ascii=False).replace("</", "<\\/") + "</script>"


def plain(fragment):
    return html.unescape(re.sub(r"\s+", " ", re.sub(r"<[^>]+>", "", fragment))).strip()


def frame(meta, body, url, up, extra="", kind="guide"):
    t, d = html.escape(meta["title"]), html.escape(meta["description"])
    guide = up + "guide/"
    here = ' aria-current="page"' if kind == "guide" else ""
    home = up or "./"
    robots = '<meta name="robots" content="noindex">' if url is None else f'<link rel="canonical" href="{url}">'
    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>{t}</title>
<meta name="description" content="{d}">
{robots}
<meta name="theme-color" content="#171A45">
<meta property="og:site_name" content="Veto">
<meta property="og:type" content="{'website' if kind == 'home' else 'article'}">
<meta name="color-scheme" content="dark">
<meta property="og:title" content="{t}">
<meta property="og:description" content="{d}">
<meta property="og:url" content="{url or BASE}">
<meta property="og:image" content="{BASE}assets/share.png">
<meta property="og:image:width" content="1200"><meta property="og:image:height" content="630">
<meta property="og:image:alt" content="A ring of blocks, one per antivirus engine. One red block stands out: a veto.">
<meta name="twitter:card" content="summary_large_image">
<link rel="icon" href="{up}assets/icon.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="{up}logo.png">
<link rel="preload" href="{up}assets/work-sans.woff2" as="font" type="font/woff2" crossorigin>
<link rel="stylesheet" href="{up}assets/site.css">
<link rel="modulepreload" href="{up}assets/ring.js">
<script type="module" src="{up}assets/site.js"></script>
{extra}</head>
<body data-page="{kind}">
<a class="skip" href="#main">Skip to content</a>
<header><nav class="nav" aria-label="Main">
<a class="brand" href="{home}">{LOGO}Veto</a>
<a class="opt" href="{home}#submit">How it works</a>
<a href="{guide}"{here}>Guide</a>
<a class="mid" href="{REPO}">GitHub</a>
<a class="go" href="{home}#get">Get Veto</a>
</nav></header>
<main id="main">
{body.strip()}
</main>
<footer>
<nav aria-label="Footer">
<a href="{guide}get-started/">Get started</a><a href="{guide}check-an-apk/">Check an APK</a><a href="{guide}read-a-report/">Read a report</a><a href="{guide}verify/">Verify your copy</a><a href="{guide}privacy/">Privacy</a>
<a href="{REPO}">Source code</a><a href="{REPO}/releases">Releases</a><a href="{REPO}/issues">Issues</a><a href="https://ko-fi.com/professorquantumuniverse">Support on Ko-fi</a>
</nav>
<p>Veto is an open source VirusTotal client for Android, licensed under the GPL-3.0. It is an independent project, not affiliated with or endorsed by VirusTotal. Scans are carried out by the VirusTotal service with your own API key. This website sets no cookies and loads nothing from other servers.</p>
</footer>
</body>
</html>
"""


def cards(metas, up):
    return '<div class="cards">' + "".join(
        f'<a href="{up}{slug}/"><h3>{m["short"]}</h3><p>{m["teaser"]}</p></a>' for slug, m in metas) + "</div>"


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")
    print("wrote", path.relative_to(ROOT).as_posix())


def main():
    metas = [(s, load(PAGES / f"{s}.html")[0]) for s in GUIDE]
    values = {"FDROID": FDROID, "PLAY": PLAY, "REPO": REPO, "VERSION": released()}

    def fill(text):
        for k, v in values.items():
            text = text.replace("{{" + k + "}}", v)
        return text

    urls = [BASE]

    # Home
    meta, body = load(PAGES / "home.html")
    body = fill(body).replace("{{CARDS}}", cards(metas, "guide/"))
    app = {
        "@context": "https://schema.org", "@type": "MobileApplication", "name": "Veto",
        "alternateName": "Veto, VirusTotal client for Android", "description": meta["description"], "url": BASE,
        "image": BASE + "assets/share.png", "screenshot": [BASE + f"assets/screens/{n}.webp" for n in ("dashboard", "detailed", "settings")],
        "applicationCategory": "SecurityApplication", "operatingSystem": "Android 11 or newer",
        "softwareVersion": released(), "isAccessibleForFree": True, "license": "https://www.gnu.org/licenses/gpl-3.0.html",
        "offers": {"@type": "Offer", "price": "0", "priceCurrency": "EUR"},
        "downloadUrl": FDROID, "installUrl": PLAY, "sameAs": [REPO, FDROID, PLAY],
        "author": {"@type": "Person", "name": "ProfessorQuantumUniverse", "url": "https://github.com/ProfessorQuantumUniverse"},
    }
    film = {"@context": "https://schema.org", "@type": "VideoObject", "name": "Veto: open source VirusTotal client for Android",
            "description": "A short film about Veto, the open source VirusTotal client for Android.",
            "thumbnailUrl": BASE + "launch/poster.jpg", "contentUrl": BASE + "launch/veto-launch.mp4",
            "uploadDate": FILM_DATE, "duration": "PT42S"}
    faq = [{"@type": "Question", "name": plain(q), "acceptedAnswer": {"@type": "Answer", "text": plain(a)}}
           for q, a in re.findall(r"<summary>(.*?)</summary>(.*?)</details>", body, re.S)]
    write(OUT / "index.html", frame(meta, body, BASE, "", ld(app) + "\n" + ld(film) + "\n" + ld({"@context": "https://schema.org", "@type": "FAQPage", "mainEntity": faq}) + "\n", "home"))

    def head(meta, crumb):
        return (f'<header class="head" data-scene="{meta["ring"]}"><canvas id="ring" aria-hidden="true"></canvas><div class="in">'
                f'<div class="words">{crumb}<h1>{meta["h1"]}</h1><p class="lead">{meta["lead"]}</p></div><div data-stage></div></div></header>')

    # Guide overview
    meta, body = load(PAGES / "guide.html")
    urls.append(BASE + "guide/")
    write(OUT / "guide" / "index.html", frame(meta, head(meta, "") + '<div class="hub">' + cards(metas, "") + fill(body) + "</div>", urls[-1], "../"))

    # Guide pages
    for n, (slug, _) in enumerate(metas):
        meta, body = load(PAGES / f"{slug}.html")
        body = fill(body)
        toc = "".join(f'<a href="#{i}">{t}</a>' for i, t in re.findall(r'<h2 id="([^"]+)">(.*?)</h2>', body))
        nxt = metas[(n + 1) % len(metas)]
        url = f"{BASE}guide/{slug}/"
        urls.append(url)
        trail = {"@context": "https://schema.org", "@type": "BreadcrumbList", "itemListElement": [
            {"@type": "ListItem", "position": i + 1, "name": name, "item": link}
            for i, (name, link) in enumerate([("Veto", BASE), ("Guide", BASE + "guide/"), (meta["short"], url)])]}
        art = {"@context": "https://schema.org", "@type": "TechArticle", "headline": plain(meta["h1"]), "description": meta["description"],
               "url": url, "image": BASE + "assets/share.png", "inLanguage": "en", "about": {"@type": "MobileApplication", "name": "Veto"},
               "author": {"@type": "Person", "name": "ProfessorQuantumUniverse", "url": "https://github.com/ProfessorQuantumUniverse"}}
        doc = (head(meta, '<p class="crumb"><a href="../">Guide</a></p>') +
               f'<div class="doc"><aside><svg id="progress" viewBox="-110 -110 220 220" aria-hidden="true"></svg><nav id="toc" aria-label="On this page">{toc}</nav></aside>'
               f'<article>{body}<a class="next" href="../{nxt[0]}/"><span>{nxt[1]["short"]}</span><span aria-hidden="true">→</span></a></article></div>')
        write(OUT / "guide" / slug / "index.html", frame(meta, doc, url, "../../", ld(trail) + "\n" + ld(art) + "\n"))

    # Not found. Can appear at any depth, so its links have to be absolute.
    meta, body = load(PAGES / "404.html")
    write(OUT / "404.html", frame(meta, head(meta, "") + body, None, "/Veto/"))

    today = date.today().isoformat()
    write(OUT / "sitemap.xml", '<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n' +
          "".join(f"<url><loc>{u}</loc><lastmod>{today}</lastmod></url>\n" for u in urls) + "</urlset>\n")
    write(OUT / "assets" / "icon.svg", LOGO.replace("<svg ", '<svg xmlns="http://www.w3.org/2000/svg" ').replace(' aria-hidden="true"', "") + "\n")


if __name__ == "__main__":
    main()
