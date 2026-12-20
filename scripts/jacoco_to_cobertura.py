"""Convert one module's JaCoCo XML report into Cobertura XML for GitHub Code Quality.

GitHub only accepts Cobertura XML. JaCoCo has no hit counts, so a line gets hits="1"
if any of its instructions ran (ci > 0), else hits="0".
File paths are written relative to the repo root (for example retry/src/main/java/...),
so they match the files in a pull request.

Usage:
  python3 scripts/jacoco_to_cobertura.py <jacoco.xml> <source-dir> <output.xml> [--fake-line-rate 0.111]

--fake-line-rate (experiment Q-b) writes wrong summary numbers: `line-rate` on the root,
every package and every class, plus the root's `lines-covered` / `lines-valid` (1 / 9 for 0.111).
The <line hits> rows stay real. Question: does GitHub trust the summary, or recount the rows?
"""
import argparse
import xml.etree.ElementTree as ET


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("jacoco_xml")
    parser.add_argument("source_dir", help="for example retry/src/main/java")
    parser.add_argument("output")
    parser.add_argument("--fake-line-rate", type=float, default=None)
    args = parser.parse_args()

    report = ET.parse(args.jacoco_xml).getroot()

    total_valid = 0
    total_covered = 0
    packages_out = []
    for package in report.findall("package"):
        package_name = package.get("name")  # for example com/example/mergequeue
        classes_out = []
        for source in package.findall("sourcefile"):
            lines = []
            for line in source.findall("line"):
                hits = 1 if int(line.get("ci")) > 0 else 0
                lines.append((int(line.get("nr")), hits))
            valid = len(lines)
            covered = sum(hits for _, hits in lines)
            total_valid += valid
            total_covered += covered
            filename = f"{args.source_dir}/{package_name}/{source.get('name')}"
            classes_out.append((source.get("name"), filename, lines, valid, covered))
        packages_out.append((package_name.replace("/", "."), classes_out))

    def rate(covered, valid):
        return f"{covered / valid:.4f}" if valid else "0"

    fake = args.fake_line_rate

    def summary_rate(covered, valid):
        # The rate written into the file: fake if asked, else the real one.
        return f"{fake:.4f}" if fake is not None else rate(covered, valid)

    root_rate = summary_rate(total_covered, total_valid)
    root_covered, root_valid = (1, 9) if fake is not None else (total_covered, total_valid)
    coverage = ET.Element("coverage", {
        "line-rate": root_rate,
        "branch-rate": "0",
        "lines-covered": str(root_covered),
        "lines-valid": str(root_valid),
        "branches-covered": "0",
        "branches-valid": "0",
        "complexity": "0",
        "version": "jacoco_to_cobertura",
        "timestamp": "0",
    })
    sources = ET.SubElement(coverage, "sources")
    ET.SubElement(sources, "source").text = "."
    packages = ET.SubElement(coverage, "packages")
    for package_name, classes_out in packages_out:
        package_valid = sum(c[3] for c in classes_out)
        package_covered = sum(c[4] for c in classes_out)
        package_el = ET.SubElement(packages, "package", {
            "name": package_name, "line-rate": summary_rate(package_covered, package_valid),
            "branch-rate": "0", "complexity": "0"})
        classes = ET.SubElement(package_el, "classes")
        for class_name, filename, lines, valid, covered in classes_out:
            class_el = ET.SubElement(classes, "class", {
                "name": class_name.removesuffix(".java"), "filename": filename,
                "line-rate": summary_rate(covered, valid), "branch-rate": "0", "complexity": "0"})
            ET.SubElement(class_el, "methods")
            lines_el = ET.SubElement(class_el, "lines")
            for number, hits in lines:
                ET.SubElement(lines_el, "line", {"number": str(number), "hits": str(hits), "branch": "false"})

    ET.ElementTree(coverage).write(args.output, encoding="utf-8", xml_declaration=True)
    print(f"Line coverage: {rate(total_covered, total_valid)} ({total_covered}/{total_valid} lines), "
          f"root line-rate written: {root_rate}")


if __name__ == "__main__":
    main()
