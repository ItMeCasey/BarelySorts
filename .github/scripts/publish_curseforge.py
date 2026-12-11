#!/usr/bin/env python3
"""Uploads the combined BarelySorts jars (one per Minecraft version) to CurseForge.

Usage:
  publish_curseforge.py --jars DIR --version 2026.11.1 --changelog-file notes.md [--release-type beta] [--dry-run]
  publish_curseforge.py --list-versions

DIR holds barelysorts-mc<minecraft>-<version>.jar files, as made by scripts/combine_jars.py. Only the Minecraft versions whose modules carry --version are uploaded. Each jar carries the Forge,
NeoForge and Fabric layers, so it is uploaded once per Minecraft version with all three loaders ticked. The upload token
is read from the CURSEFORGE_TOKEN environment variable and is never printed. Only the Python standard library is used.
"""
import argparse
import json
import os
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

PROJECT_ID = 1784568
API = "https://minecraft.curseforge.com/api"

# Minecraft version -> Java version name on CurseForge
MINECRAFT = {
    "1.20.1": "Java 17",
    "1.21.1": "Java 21",
    "26.1.2": "Java 25",
    "26.2": "Java 25",
    "26.3": "Java 25",
}
LOADERS = ("Forge", "NeoForge", "Fabric")
RELEASE_TYPES = ("alpha", "beta", "release")
ROOT = Path(__file__).resolve().parents[2]


def module_versions(minecraft):
    """mod_version of each loader's module for one Minecraft version: {"Forge": "2026.12.2", ...}."""
    found = {}
    for props in ROOT.glob(f"*-{minecraft}/gradle.properties"):
        loader = {"forge": "Forge", "neoforge": "NeoForge", "fabric": "Fabric"}.get(props.parent.name.split("-", 1)[0])
        for line in props.read_text(encoding="utf-8").splitlines():
            if line.startswith("mod_version="):
                found[loader] = line.split("=", 1)[1].strip()
    # NeoForge 1.20.1 runs the Forge layer of the combined jar (neoforge-1.20.1 is never built), so it follows Forge.
    if minecraft == "1.20.1" and "Forge" in found:
        found["NeoForge"] = found["Forge"]
    return found


def minecraft_version_of(minecraft, wanted=None):
    """The release version of one Minecraft version: `wanted` when any of its modules carries it (a layer left at an
    older version is simply not in that release), else the one version they share, or None."""
    found = set(module_versions(minecraft).values())
    if wanted in found:
        return wanted
    if len(found) > 1 and wanted is None:
        sys.exit(f"Modules of Minecraft {minecraft} disagree on mod_version: {sorted(found)}")
    return max(found) if found else None  # without `wanted` in it, the caller skips this Minecraft version


def token():
    value = os.environ.get("CURSEFORGE_TOKEN", "")
    if not value:
        sys.exit("CURSEFORGE_TOKEN is not set")
    return value


def request(url, data=None, headers=None):
    req = urllib.request.Request(url, data=data, headers={"X-Api-Token": token(), **(headers or {})})
    try:
        with urllib.request.urlopen(req, timeout=120) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as error:
        body = error.read().decode("utf-8", "replace")[:500]
        sys.exit(f"CurseForge answered {error.code} for {url}: {body}")


def resolve(versions, name):
    matches = [v for v in versions if v["name"] == name]
    if not matches:
        close = sorted({v["name"] for v in versions if name.split(".")[0] in v["name"]})[:15]
        sys.exit(f"CurseForge has no game version named '{name}'. Similar names: {close}")
    return matches[0]["id"]


def multipart(fields, file_field, path, name):
    boundary = uuid.uuid4().hex
    parts = []
    for field, value in fields.items():
        parts.append((f"--{boundary}\r\nContent-Disposition: form-data; name=\"{field}\"\r\n"
                      f"Content-Type: application/json\r\n\r\n{value}\r\n").encode("utf-8"))
    parts.append((f"--{boundary}\r\nContent-Disposition: form-data; name=\"{file_field}\"; filename=\"{name}\"\r\n"
                  "Content-Type: application/java-archive\r\n\r\n").encode("utf-8"))
    parts.append(path.read_bytes())
    parts.append(f"\r\n--{boundary}--\r\n".encode("utf-8"))
    return b"".join(parts), f"multipart/form-data; boundary={boundary}"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--jars", type=Path)
    parser.add_argument("--version")
    parser.add_argument("--changelog-file", type=Path)
    parser.add_argument("--release-type", default="beta", choices=RELEASE_TYPES)
    parser.add_argument("--dry-run", action="store_true", help="resolve everything and show the plan without uploading")
    parser.add_argument("--list-versions", action="store_true", help="print the game versions CurseForge knows (read only)")
    args = parser.parse_args()

    if args.list_versions:
        for v in request(f"{API}/game/versions"):
            print(v["id"], v["name"])
        return
    if not (args.jars and args.version and args.changelog_file):
        parser.error("--jars, --version and --changelog-file are required")

    versions = request(f"{API}/game/versions")
    changelog = args.changelog_file.read_text(encoding="utf-8")
    plan = []
    for minecraft, java in MINECRAFT.items():
        own = minecraft_version_of(minecraft, args.version)
        if own != args.version:
            print(f"skipping Minecraft {minecraft}: mod_version {own} is not {args.version}")
            continue
        jar = args.jars / f"barelysorts-mc{minecraft}-{args.version}.jar"
        if not jar.is_file():
            sys.exit(f"Missing combined jar {jar}")
        ids = [resolve(versions, minecraft), *(resolve(versions, loader) for loader in LOADERS
                 if module_versions(minecraft).get(loader) == args.version),
               resolve(versions, "Client"), resolve(versions, "Server")]
        try:
            ids.append(resolve(versions, java))
        except SystemExit:
            print(f"note: CurseForge has no '{java}', uploading {minecraft} without a Java version")
        plan.append((jar, ids, f"BarelySorts {args.version} (Minecraft {minecraft})"))

    if not plan:
        sys.exit(f"No Minecraft version has mod_version {args.version}")
    for jar, ids, title in plan:
        print(f"{title}: {jar.name} ({jar.stat().st_size // 1024} KiB) game version ids {ids}, {args.release_type}")
    if args.dry_run:
        print("dry run: nothing uploaded")
        return

    for jar, ids, title in plan:
        metadata = json.dumps({
            "changelog": changelog,
            "changelogType": "markdown",
            "displayName": title,
            "gameVersions": ids,
            "releaseType": args.release_type,
        })
        body, content_type = multipart({"metadata": metadata}, "file", jar, jar.name)
        result = request(f"{API}/projects/{PROJECT_ID}/upload-file", data=body, headers={"Content-Type": content_type})
        print(f"uploaded {jar.name} as file id {result.get('id')}")


if __name__ == "__main__":
    main()
