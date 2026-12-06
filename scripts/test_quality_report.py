import tempfile
import unittest
from pathlib import Path
from quality_report import architecture_violations, collect


class QualityReportTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.source = self.root / 'src/main/java'
        self.write('src/main/java/ui/LoginController.java', 'import javafx.fxml.FXML;\n')
        self.write('src/main/java/auth/AuthService.java', 'import java.util.Optional;\n')
        self.write('target/surefire-reports/TEST-X.xml', '<testsuite tests="3" failures="0" errors="0" skipped="1"/>')
        self.write('target/site/jacoco/jacoco.xml', '<report><counter type="LINE" missed="2" covered="3"/></report>')

    def write(self, name, text):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding='utf-8')

    def test_valid_report(self):
        result = collect(self.root)
        self.assertEqual(result['coverage']['LINE']['percent'], 60)
        self.assertEqual(result['tests']['skipped'], 1)

    def test_forbidden_imports(self):
        self.write('src/main/java/ui/LoginController.java', 'import java.sql.Connection;\nimport javax.swing.JFrame;\n')
        self.write('src/main/java/auth/AuthService.java', 'import javafx.scene.Scene;\n')
        self.assertEqual(len(architecture_violations(self.source)), 3)
        with self.assertRaises(ValueError):
            collect(self.root)

    def test_missing_coverage(self):
        (self.root / 'target/site/jacoco/jacoco.xml').unlink()
        with self.assertRaises(FileNotFoundError):
            collect(self.root)

    def test_failed_suite(self):
        self.write('target/surefire-reports/TEST-X.xml', '<testsuite tests="3" failures="1" errors="0" skipped="0"/>')
        with self.assertRaises(ValueError):
            collect(self.root)


if __name__ == '__main__':
    unittest.main()
