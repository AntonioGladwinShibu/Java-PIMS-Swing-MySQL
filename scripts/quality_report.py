"""Collect actual Surefire and JaCoCo results and guard basic source boundaries."""
import argparse
import json
import re
from pathlib import Path
import xml.etree.ElementTree as ET


def architecture_violations(source):
    files = sorted(source.rglob('*.java'))
    if not files:
        raise ValueError('No Java sources found')
    problems = []
    for path in files:
        imports = re.findall(r'^\s*import\s+(?:static\s+)?([\w.*]+)\s*;', path.read_text(encoding='utf-8'), re.M)
        name = path.stem
        presentation = path.relative_to(source).parts[0] == 'ui' or name.endswith(('Controller', 'Frame'))
        backend = name.endswith(('Service', 'ServiceImpl', 'Repo', 'Hasher')) or name == 'UserSession'
        for dependency in imports:
            forbidden = dependency.startswith(('javax.swing.', 'java.awt.'))
            forbidden |= presentation and dependency.startswith(('java.sql.', 'javax.sql.'))
            forbidden |= backend and dependency.startswith('javafx.')
            if forbidden:
                problems.append(f'{path.relative_to(source)}: {dependency}')
    return problems


def collect(root):
    source = root / 'src/main/java'
    problems = architecture_violations(source)
    if problems:
        raise ValueError('Forbidden imports: ' + '; '.join(problems))
    reports = sorted((root / 'target/surefire-reports').glob('TEST-*.xml'))
    if not reports:
        raise ValueError('No Surefire reports found')
    totals = dict.fromkeys(('tests', 'failures', 'errors', 'skipped'), 0)
    for report in reports:
        suite = ET.parse(report).getroot()
        for key in totals:
            totals[key] += int(suite.attrib[key])
    if totals['tests'] <= totals['skipped'] or totals['failures'] or totals['errors']:
        raise ValueError(f'No successful test run: {totals}')
    coverage = ET.parse(root / 'target/site/jacoco/jacoco.xml').getroot()
    def counters(node):
        result = {}
        for counter in node.findall('counter'):
            covered, missed = int(counter.attrib['covered']), int(counter.attrib['missed'])
            total = covered + missed
            result[counter.attrib['type']] = {'covered': covered, 'total': total,
                'percent': round(100 * covered / total, 2) if total else None}
        return result
    overall = counters(coverage)
    if overall.get('LINE', {}).get('covered', 0) <= 0:
        raise ValueError('No executed line coverage')
    return {'java_source_files': len(list(source.rglob('*.java'))), 'tests': totals,
            'coverage': overall, 'packages': {p.attrib['name'] or '(default)': counters(p)
                                              for p in coverage.findall('package')},
            'architecture_import_check': 'passed'}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--root', type=Path, default=Path('.'))
    parser.add_argument('--architecture-only', action='store_true')
    args = parser.parse_args()
    if args.architecture_only:
        violations = architecture_violations(args.root / 'src/main/java')
        if violations:
            raise SystemExit('\n'.join(violations))
        print('Architecture import check passed')
        return
    result = collect(args.root)
    output = args.root / 'target/quality-summary.json'
    output.write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(result, indent=2))


if __name__ == '__main__':
    main()
