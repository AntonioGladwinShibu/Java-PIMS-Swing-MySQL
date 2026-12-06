"""Fast tests of the packaging helpers (no Maven, JDK or GUI needed)."""
import hashlib
import os
from pathlib import Path
import tarfile
import tempfile
import unittest
import zipfile

from package_release import (archive_bundle, platform_id, validate_version,
                             verify_input, write_checksum, REQUIRED_APP_FILES,
                             REQUIRED_DEP_CLASSES)


class PackagingTests(unittest.TestCase):
    def test_versions(self):
        self.assertEqual(validate_version("1.2.3"), "1.2.3")
        for invalid in ("0.1.0", "v1.2.3", "1.2", "1.2.3-rc1", "1.02.3", "1.100.0", "1.2.3\n"):
            with self.subTest(invalid=invalid), self.assertRaises(ValueError):
                validate_version(invalid)

    def test_platform_names(self):
        self.assertEqual(platform_id("Windows", "AMD64"), "windows-x64")
        self.assertEqual(platform_id("Linux", "x86_64"), "linux-x64")
        self.assertEqual(platform_id("Darwin", "arm64"), "macos-arm64")
        self.assertEqual(platform_id("Darwin", "x86_64"), "macos-x64")
        with self.assertRaises(ValueError):
            platform_id("Other", "x86_64")

    def test_archive_and_checksum(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            bundle = root / "PIMS-1.0.0-test"
            bundle.mkdir()
            payload = bundle / "launcher"
            payload.write_bytes(b"example")
            payload.chmod(0o755)
            for system, suffix in (("Windows", ".zip"), ("Linux", ".tar.gz"), ("Darwin", ".tar.gz")):
                with self.subTest(system=system):
                    archive = archive_bundle(bundle, root / (system + suffix), system)
                    name = f"{bundle.name}/launcher"
                    if system == "Windows":
                        with zipfile.ZipFile(archive) as z:
                            self.assertEqual(z.read(name), b"example")
                    else:
                        with tarfile.open(archive) as t:
                            self.assertEqual(t.extractfile(name).read(), b"example")
                            if os.name != "nt":
                                self.assertTrue(t.getmember(name).mode & 0o111)
                    digest = hashlib.sha256(archive.read_bytes()).hexdigest()
                    self.assertEqual(write_checksum(archive).read_text().strip(), f"{digest}  {archive.name}")

    def test_required_classes_and_native_library(self):
        with tempfile.TemporaryDirectory() as folder:
            app, dep = Path(folder) / "app.jar", Path(folder) / "dep.jar"
            with zipfile.ZipFile(app, "w") as z:
                for name in REQUIRED_APP_FILES:
                    z.writestr(name, b"")
            with zipfile.ZipFile(dep, "w") as z:
                for name in REQUIRED_DEP_CLASSES:
                    z.writestr(name, b"")
                z.writestr("libglass.so", b"")
            verify_input(app, [dep], "Linux")
            with self.assertRaisesRegex(RuntimeError, "native library"):
                verify_input(app, [dep], "Windows")
            with self.assertRaisesRegex(RuntimeError, "runtime dependencies"):
                verify_input(app, [], "Linux")


if __name__ == "__main__":
    unittest.main()
