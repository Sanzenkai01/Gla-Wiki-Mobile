#!/usr/bin/env python3
import argparse
import hashlib
import html
import json
import os
import sys
import time
import urllib.parse
import urllib.request
import zipfile
from datetime import datetime, timezone
from pathlib import Path
from html.parser import HTMLParser

API = "https://wiki.gla.com.br/api.php"
USER_AGENT = "WikiGLA-Sync/1.0 (public read-only sync)"


def api(params):
    query = urllib.parse.urlencode(params)
    request = urllib.request.Request(
        f"{API}?{query}",
        headers={"User-Agent": USER_AGENT},
    )
    with urllib.request.urlopen(request, timeout=30) as response:
        if response.status != 200:
            raise RuntimeError(f"HTTP {response.status}")
        return json.load(response)


def all_page_titles():
    titles = []
    params = {"action": "query", "list": "allpages", "apnamespace": "0", "aplimit": "500", "format": "json"}
    while True:
        data = api(params)
        titles.extend(page["title"] for page in data["query"]["allpages"])
        if "continue" not in data:
            return titles
        params.update(data["continue"])


def all_categories():
    categories = []
    params = {"action": "query", "list": "allcategories", "aclimit": "500", "format": "json"}
    while True:
        data = api(params)
        categories.extend(category["*"] for category in data["query"]["allcategories"])
        if "continue" not in data:
            return categories
        params.update(data["continue"])


def category_members(category):
    members = []
    params = {
        "action": "query",
        "list": "categorymembers",
        "cmtitle": f"Categoria:{category}",
        "cmnamespace": "0|14|6",
        "cmprop": "ids|title|sortkey",
        "cmlimit": "500",
        "format": "json",
    }
    while True:
        data = api(params)
        members.extend(
            {
                "pageid": item.get("pageid"),
                "title": item.get("title"),
                "ns": item.get("ns"),
            }
            for item in data["query"]["categorymembers"]
        )
        if "continue" not in data:
            return members
        params.update(data["continue"])


def changed_titles(state):
    since = state.get("last_sync")
    if not since:
        return None
    changed = set()
    params = {
        "action": "query",
        "list": "recentchanges",
        "rcstart": datetime.now(timezone.utc).isoformat(),
        "rcend": since,
        "rcnamespace": "0",
        "rctype": "edit|new",
        "rclimit": "500",
        "format": "json",
    }
    while True:
        data = api(params)
        changed.update(item["title"] for item in data["query"]["recentchanges"])
        if "continue" not in data:
            return changed
        params.update(data["continue"])


def parse_page(title):
    data = api({
        "action": "parse",
        "page": title,
        "prop": "text",
        "format": "json",
    })
    return data["parse"]["text"]["*"]


def sidebar_content():
    data = api({
        "action": "query",
        "prop": "revisions",
        "rvprop": "content",
        "rvslots": "main",
        "titles": "MediaWiki:Sidebar",
        "format": "json",
    })
    page = next(iter(data["query"]["pages"].values()))
    return page["revisions"][0]["slots"]["main"]["*"]


def parse_sidebar(content):
    groups = []
    title = ""
    items = []
    for raw in content.splitlines():
        line = raw.strip()
        if line.startswith("* ") and not line.startswith("** "):
            if title:
                groups.append({"title": title, "items": items})
            title = line[2:].strip()
            items = []
        elif line.startswith("** "):
            value = line[3:].strip()
            parts = value.split("|", 1)
            target = parts[0].strip()
            label = parts[1].strip() if len(parts) > 1 else target
            if target not in {"SEARCH", "TOOLBOX", "LANGUAGES"}:
                items.append({"label": label, "target": target})
    if title:
        groups.append({"title": title, "items": items})
    return [group for group in groups if group["title"] not in {"SEARCH", "TOOLBOX", "LANGUAGES"}]


def download_asset(src, destination):
    request = urllib.request.Request(src, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=30) as response:
        if response.status != 200:
            raise RuntimeError(f"HTTP {response.status}")
        destination.write_bytes(response.read())


class ImageCollector(HTMLParser):
    def __init__(self):
        super().__init__()
        self.urls = []

    def handle_starttag(self, tag, attrs):
        if tag.lower() != "img":
            return
        values = dict(attrs)
        src = values.get("src")
        if src:
            self.urls.append(src)


def download_image(src, destination):
    url = src if src.startswith("http") else f"https://wiki.gla.com.br{src}"
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=30) as response:
        if response.status != 200:
            raise RuntimeError(f"HTTP {response.status}")
        destination.write_bytes(response.read())


def build_package(state, output):
    current_titles = all_page_titles()
    previous_titles = set(state.get("titles", []))
    changed = changed_titles(state)
    if changed is None:
        changed = set(current_titles)

    pages = state.get("pages", {}).copy()
    for title in previous_titles - set(current_titles):
        pages.pop(title, None)

    errors = []
    for title in sorted(changed & set(current_titles)):
        try:
            pages[title] = parse_page(title)
        except Exception as error:
            errors.append(f"{title}: {error}")

    if errors:
        raise RuntimeError("Falha ao sincronizar páginas: " + "; ".join(errors))
    if not current_titles:
        raise RuntimeError("Sincronização vazia recusada")

    pages = {title: html for title, html in pages.items() if title in current_titles}
    if not pages:
        raise RuntimeError("Pacote sem páginas recusado")

    build_dir = output / "build"
    if build_dir.exists():
        import shutil
        shutil.rmtree(build_dir)
    (build_dir / "pages").mkdir(parents=True)
    (build_dir / "assets").mkdir()

    categories = all_categories()
    category_map = {}
    for index, category in enumerate(categories):
        try:
            category_map[category] = {"members": category_members(category)}
            time.sleep(0.05)
        except Exception as error:
            print(f"Aviso: categoria ignorada {category}: {error}", file=sys.stderr)
    (build_dir / "categories.json").write_text(
        json.dumps({"categories": categories}, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    (build_dir / "category-members.json").write_text(
        json.dumps(category_map, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    (build_dir / "sidebar.json").write_text(
        json.dumps({"groups": parse_sidebar(sidebar_content())}, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )

    background_url = "https://wiki.gla.com.br/images/c/c5/GLA_Background.png"
    decoration_url = "https://wiki.gla.com.br/images/0/03/Vivi_Natal_Santa_Urouge.webp"
    sprite_url = "https://wiki.gla.com.br/images/e/ec/Neve_Natal_Enfeites.png"
    download_asset(background_url, build_dir / "assets" / "background.png")
    download_asset(decoration_url, build_dir / "assets" / "seasonal-decoration.webp")
    download_asset(sprite_url, build_dir / "assets" / "seasonal-sprite.png")

    page_files = {}
    assets = {}
    for index, (title, source) in enumerate(sorted(pages.items())):
        collector = ImageCollector()
        collector.feed(source)
        rewritten = source
        for image_index, src in enumerate(collector.urls):
            try:
                suffix = Path(urllib.parse.urlparse(src).path).suffix or ".img"
                asset_name = f"{index}-{image_index}{suffix}"
                download_image(src, build_dir / "assets" / asset_name)
                rewritten = rewritten.replace(src, f"../assets/{asset_name}", 1)
                assets[src] = asset_name
            except Exception as error:
                print(f"Aviso: imagem ignorada {src}: {error}", file=sys.stderr)
        page_name = f"{index}.html"
        (build_dir / "pages" / page_name).write_text(rewritten, encoding="utf-8")
        page_files[title] = page_name

    package_manifest = {
        "format": 1,
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "page_count": len(page_files),
        "pages": page_files,
        "assets": {
            "background": "assets/background.png",
            "seasonal_decoration": "assets/seasonal-decoration.webp",
            "seasonal_sprite": "assets/seasonal-sprite.png",
        },
        "seasonal": {
            "enabled": True,
            "snow": True,
            "decoration": "assets/seasonal-decoration.webp",
            "sprite": "assets/seasonal-sprite.png",
        },
    }
    (build_dir / "manifest.json").write_text(
        json.dumps(package_manifest, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )

    version = datetime.now(timezone.utc).strftime("%Y%m%d%H%M%S")
    packages_dir = output / "packages"
    packages_dir.mkdir(parents=True, exist_ok=True)
    package = packages_dir / f"wiki-data-{version}.zip"
    with zipfile.ZipFile(package, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        for path in sorted(build_dir.rglob("*")):
            if path.is_file():
                archive.write(path, path.relative_to(build_dir))

    digest = hashlib.sha256(package.read_bytes()).hexdigest()
    latest = {
        "version": version,
        "generated_at": package_manifest["generated_at"],
        "page_count": len(page_files),
        "package": package.name,
        "sha256": digest,
        "size": package.stat().st_size,
    }
    (output / "latest.json").write_text(
        json.dumps(latest, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    (output / "state.json").write_text(
        json.dumps({"last_sync": latest["generated_at"], "titles": current_titles, "pages": pages},
                   ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    return latest


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--state", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    state = json.loads(args.state.read_text(encoding="utf-8")) if args.state.exists() else {}
    args.output.mkdir(parents=True, exist_ok=True)
    latest = build_package(state, args.output)
    print(json.dumps(latest, ensure_ascii=False))


if __name__ == "__main__":
    main()
