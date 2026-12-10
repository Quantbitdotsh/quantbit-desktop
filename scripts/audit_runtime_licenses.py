from __future__ import annotations

import hashlib
import json
import os
from dataclasses import dataclass
from pathlib import Path
import re
import subprocess
import sys
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[1]
IMAGE = ROOT / "desktopApp/build/compose/binaries/main/app/QUANTBIT/app"
AUDIT_DIR = ROOT / "build/license-audit"
MAVEN = "https://repo.maven.apache.org/maven2"
REPOSITORIES = [MAVEN, "https://maven.google.com"]
@dataclass(frozen=True)
class PomInfo:
    name: str | None
    url: str
    parent: tuple[str, str, str] | None
    alternativeLicenses: list[str]


def parse_artifact_report(report: str) -> dict[str, tuple[str, str, str]]:
    artifacts = {}
    for line in report.splitlines():
        fields = line.strip().split("|")
        if len(fields) not in (2, 3):
            continue
        coordinate, digest = fields[:2]
        parts = coordinate.split(":")
        if not re.fullmatch(r"[0-9a-f]{32}", digest) or len(parts) != 3:
            continue
        if not all(re.fullmatch(r"[\w.-]+", part) for part in parts):
            continue
        if digest in artifacts and artifacts[digest] != tuple(parts):
            raise ValueError("Identical JAR content has conflicting dependency coordinates")
        artifacts[digest] = tuple(parts)
    return artifacts


def parse_native_aliases(report: str) -> dict[str, tuple[str, str, str]]:
    aliases = {}
    for line in report.splitlines():
        fields = line.strip().split("|")
        if len(fields) != 3 or not re.fullmatch(r"[0-9a-f]{64}", fields[2]):
            continue
        parts = fields[0].split(":")
        if len(parts) != 3 or not all(re.fullmatch(r"[\w.-]+", part) for part in parts):
            continue
        if fields[2] in aliases and aliases[fields[2]] != tuple(parts):
            raise ValueError("A native library has conflicting dependency coordinates")
        aliases[fields[2]] = tuple(parts)
    return aliases


def normalise_license(name: str) -> str:
    value = " ".join(name.lower().replace("_", " ").split())
    if "apache" in value and "2" in value:
        return "Apache-2.0"
    if re.search(r"\bmit\b", value) or "bouncy castle" in value:
        return "MIT"
    if "bsd" in value and "3" in value:
        return "BSD-3-Clause"
    raise ValueError(f"Unrecognized licence: {name}")


def parse_pom(text: str) -> PomInfo:
    root = ET.fromstring(text)
    licenses = root.findall("./{*}licenses/{*}license")
    selected = next((item for item in licenses if "apache" in item.findtext("./{*}name", default="").lower()), None)
    if selected is None:
        selected = licenses[0] if licenses else None
    name = selected.findtext("./{*}name", default="").strip() if selected is not None else None
    url = selected.findtext("./{*}url", default="").strip() if selected is not None else ""
    parent = root.find("./{*}parent")
    parent_coordinate = None
    if parent is not None:
        values = [parent.findtext(f"./{{*}}{field}", default="").strip() for field in ("groupId", "artifactId", "version")]
        if all(values):
            parent_coordinate = tuple(values)
    return PomInfo(
        name=name,
        url=url,
        parent=parent_coordinate,
        alternativeLicenses=[
            item.findtext("./{*}name", default="").strip()
            for item in licenses
            if item is not selected and item.findtext("./{*}name", default="").strip()
        ],
    )


def pom_url(coordinate: tuple[str, str, str], repository: str = MAVEN) -> str:
    group, artifact, version = coordinate
    return f"{repository}/{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}.pom"


def fetch_pom(coordinate: tuple[str, str, str]) -> tuple[str, str]:
    cache = AUDIT_DIR / "poms"
    cache.mkdir(parents=True, exist_ok=True)
    target = cache / ("-".join(coordinate) + ".pom")
    source = target.with_suffix(".source")
    if not target.exists():
        group, artifact, version = coordinate
        gradle_cache = Path.home() / ".gradle/caches/modules-2/files-2.1" / group / artifact / version
        resolved_poms = sorted(gradle_cache.glob(f"*/{artifact}-{version}.pom"))
        if resolved_poms:
            target.write_bytes(resolved_poms[0].read_bytes())
            source.write_text(f"gradle-cache:{':'.join(coordinate)}", encoding="utf-8")
            return target.read_text(encoding="utf-8"), source.read_text(encoding="utf-8")
        for repository in REPOSITORIES:
            url = pom_url(coordinate, repository)
            try:
                request = urllib.request.Request(url, headers={"User-Agent": "QUANTBIT-license-audit/0.1"})
                with urllib.request.urlopen(request, timeout=20) as response:
                    target.write_bytes(response.read())
                source.write_text(url, encoding="utf-8")
                break
            except urllib.error.HTTPError as error:
                if error.code != 404:
                    raise
        else:
            raise ValueError(f"No POM found for {':'.join(coordinate)}")
    return target.read_text(encoding="utf-8"), source.read_text(encoding="utf-8")


def license_for(coordinate: tuple[str, str, str]) -> tuple[str, str, str]:
    current = coordinate
    for _ in range(8):
        document, source = fetch_pom(current)
        info = parse_pom(document)
        if info.name:
            return normalise_license(info.name), info.url, source
        if info.parent is None:
            break
        current = info.parent
    raise ValueError(f"No declared licence for {':'.join(coordinate)}")


FIRST_PARTY_JAR_PREFIXES = ("desktopApp-desktop-", "valueCore-")


def is_first_party_jar(name: str) -> bool:
    return name.startswith(FIRST_PARTY_JAR_PREFIXES)


def runtime_coordinates(report: str) -> list[tuple[str, str, str]]:
    artifacts = parse_artifact_report(report)
    native_aliases = parse_native_aliases(report)
    jars = [jar for jar in IMAGE.glob("*.jar") if not is_first_party_jar(jar.name)]
    resolved = []
    for jar in jars:
        digest = hashlib.md5(jar.read_bytes()).hexdigest()
        if digest in artifacts:
            coordinate = artifacts[digest]
            if coordinate[0].startswith("com.quantbit"):
                continue
            resolved.append(coordinate)
            continue
        with zipfile.ZipFile(jar) as archive:
            embedded = archive.read("skiko-windows-x64.dll") if "skiko-windows-x64.dll" in archive.namelist() else None
        extracted = IMAGE / "skiko-windows-x64.dll"
        native = embedded
        if native is None and extracted.is_file():
            native = extracted.read_bytes()
        if native is None or hashlib.sha256(native).hexdigest() not in native_aliases:
            raise ValueError(f"Cannot identify runtime jar: {jar.name}")
        resolved.append(native_aliases[hashlib.sha256(native).hexdigest()])
    return sorted(resolved)


def dependency_report() -> str:
    init_script = AUDIT_DIR / "resolved-artifacts.gradle"
    init_script.write_text("""
import java.security.MessageDigest
allprojects { afterEvaluate { project ->
    def configuration = project.configurations.findByName('desktopRuntimeClasspath')
    if (configuration != null) {
        project.tasks.register('printRuntimeArtifacts') {
            doLast {
                configuration.resolvedConfiguration.resolvedArtifacts.each { artifact ->
                    def digest = MessageDigest.getInstance('MD5').digest(artifact.file.bytes).encodeHex().toString()
                    def nativeDigest = ''
                    if (artifact.file.name.startsWith('skiko-awt-runtime-windows-x64')) {
                        def archive = new java.util.zip.ZipFile(artifact.file)
                        try {
                            def entry = archive.getEntry('skiko-windows-x64.dll')
                            if (entry != null) {
                                nativeDigest = MessageDigest.getInstance('SHA-256').digest(archive.getInputStream(entry).bytes).encodeHex().toString()
                            }
                        } finally {
                            archive.close()
                        }
                    }
                    println "${artifact.moduleVersion.id.group}:${artifact.moduleVersion.id.name}:${artifact.moduleVersion.id.version}|${digest}|${nativeDigest}"
                }
            }
        }
    }
} }
""", encoding="utf-8")
    command = ["cmd.exe", "/c", str(ROOT / "gradlew.bat")] if os.name == "nt" else [str(ROOT / "gradlew")]
    command += ["--init-script", str(init_script), ":desktopApp:printRuntimeArtifacts", "--console=plain"]
    result = subprocess.run(command, cwd=ROOT, capture_output=True, text=True, check=True)
    return result.stdout


def write_report(records: list[dict[str, str]]) -> None:
    lines = [
        "# Runtime dependency licence audit",
        "",
        f"This report covers all {len(records)} third-party JARs in the Windows application image. Coordinates come from resolved Gradle artifacts and each licence is read from its resolved POM or an inherited parent POM, with public Maven fallback when required. Unknown or missing licence declarations fail the audit.",
        "",
        "JAR contents are matched to the resolved Gradle artifacts. For Skiko, the native DLL extracted by packaging is matched to the original JAR's embedded DLL. Embedded JAR notices are preserved. Standard licence texts are also bundled under `packaging/common/licenses/`. Build tools and test-only dependencies are excluded from this runtime list.",
        "",
        "| Coordinate | Licence | Metadata |",
        "| --- | --- | --- |",
    ]
    lines += [
        f"| `{record['coordinate']}` | {record['license']} | " +
        (f"[POM]({record['pom']})" if record["pom"].startswith("http") else "Resolved Gradle POM") + " |"
        for record in records
    ]
    lines.append("")
    (ROOT / "docs/runtime-licences.md").write_text("\n".join(lines), encoding="utf-8")


def main() -> int:
    if not IMAGE.is_dir():
        raise ValueError("Build the Windows application image before running this audit")
    AUDIT_DIR.mkdir(parents=True, exist_ok=True)
    report = dependency_report()
    (AUDIT_DIR / "dependencies.txt").write_text(report, encoding="utf-8")
    coordinates = runtime_coordinates(report)
    records = []
    for coordinate in coordinates:
        license_name, license_url, source = license_for(coordinate)
        records.append({
            "coordinate": ":".join(coordinate),
            "license": license_name,
            "licenseUrl": license_url,
            "pom": source,
        })
    (AUDIT_DIR / "runtime-licenses.json").write_text(json.dumps(records, indent=2) + "\n", encoding="utf-8")
    write_report(records)
    print(f"Verified {len(records)} runtime dependencies; no unknown licences.")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        print(str(error), file=sys.stderr)
        sys.exit(1)
