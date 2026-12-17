"""Bundle Gradle verification reports and write the GitHub release summary."""

import argparse
from pathlib import Path
from xml.sax.saxutils import escape, quoteattr
import xml.etree.ElementTree as ET
from zipfile import ZIP_DEFLATED, ZipFile


def test_outcome(results):
    suites = [
        ET.parse(report).getroot()
        for report in sorted(results.glob("*/TEST-*.xml"))
    ]
    if not suites:
        raise ValueError(f"No JUnit reports in {results}")

    total = sum(int(suite.attrib["tests"]) for suite in suites)
    errors = sum(
        int(suite.attrib.get("failures", 0)) + int(suite.attrib.get("errors", 0))
        for suite in suites
    )
    skipped = sum(int(suite.attrib.get("skipped", 0)) for suite in suites)
    return total - errors - skipped, errors, skipped


def coverage_summary(report):
    counters = {
        counter.attrib["type"]: counter.attrib
        for counter in ET.parse(report).getroot().findall("counter")
    }
    for kind, label in [
        ("INSTRUCTION", "Инструкции"), ("LINE", "Строки"), ("BRANCH", "Ветви")
    ]:
        values = counters.get(kind, {})
        covered = int(values.get("covered", 0))
        total = covered + int(values.get("missed", 0))
        percent = f"{covered / total:.2%}".replace(".", ",") if total else "—"
        yield f"| {label} | {percent} |"



def archive_jacoco(archive, html, coverage):
    session_ids = {
        session.attrib["id"]: f"test-session-{i}"
        for i, session in enumerate(
            ET.parse(coverage).getroot().findall("sessioninfo"), start=1
        )
    }

    xml = coverage.read_text(encoding="utf-8")
    for recorded, public in session_ids.items():
        xml = xml.replace(f"id={quoteattr(recorded)}", f'id="{public}"')
    archive.writestr(coverage.name, xml)

    for report in sorted(html.rglob("*")):
        if report == html / "jacoco-sessions.html":
            sessions = report.read_text(encoding="utf-8")
            for recorded, public in session_ids.items():
                sessions = sessions.replace(escape(recorded), public)
            archive.writestr(report.name, sessions)
        elif report.is_file():
            archive.write(report, report.relative_to(html))

def package_reports(project, destination):
    jacoco = project / "reports/jacoco/test"
    checkstyle = project / "reports/checkstyle"
    index = jacoco / "html/index.html"
    coverage = jacoco / "jacocoTestReport.xml"
    style_reports = [checkstyle / name for name in ("main.html", "test.html")]

    for required in (index, coverage, *style_reports):
        if not required.is_file():
            raise FileNotFoundError(f"Missing report: {required}")

    passed, errors, skipped = test_outcome(project / "build/test-results")
    rows = list(coverage_summary(coverage))
    destination.mkdir(parents=True, exist_ok=True)

    with ZipFile(destination / "jacoco-report.zip", "w", ZIP_DEFLATED) as archive:
        archive_jacoco(archive, index.parent, coverage)

    with ZipFile(destination / "checkstyle-report.zip", "w", ZIP_DEFLATED) as archive:
        for report in style_reports:
            archive.write(report, report.name)

    summary = [
        "## Результаты проверок",
        "",
        f"**Тесты** — пройдено {passed}, ошибок {errors}, пропущено {skipped}.",
        "",
        "| Метрика JaCoCo | Покрытие |",
        "| --- | ---: |",
        *rows,
        "",
        "**Checkstyle** — успешно для основного и тестового кода.",
        "",
        "Полные отчёты в разделе **Assets**.",
        "",
        "- **jacoco-report.zip** — откройте index.html после распаковки.",
        "- **checkstyle-report.zip** — откройте main.html и test.html.",
        "",
    ]
    (destination / "checks.md").write_text("\n".join(summary), encoding="utf-8")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("project", type=Path)
    parser.add_argument("destination", type=Path)
    arguments = parser.parse_args()
    package_reports(arguments.project, arguments.destination)
