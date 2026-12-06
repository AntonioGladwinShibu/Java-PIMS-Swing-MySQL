"""Build a platform-specific PIMS app image and a checksummed archive.
Run from a checkout with JDK 21, Maven and Python 3.12 available.
"""
import argparse
import hashlib
import os
from pathlib import Path
import platform
import re
import shutil
import subprocess
import tarfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
VERSION = re.compile(r"[1-9][0-9]{0,3}\.(?:0|[1-9][0-9]?)\.(?:0|[1-9][0-9]?)")
RUNTIME_MODULES = "java.se,jdk.crypto.ec,jdk.unsupported,jdk.zipfs,jdk.charsets,jdk.localedata"
REQUIRED_APP_FILES = {
    "Main.class", "PimsApplication.class", "LoginView.fxml", "SignupView.fxml",
    "DashboardView.fxml", "InventoryView.fxml", "LendingFrame.fxml",
    "MaintenanceFrame.fxml", "AnalyticsFrame.fxml", "modules.css",
}
REQUIRED_DEP_CLASSES = {
    "javafx/fxml/FXMLLoader.class", "javafx/scene/control/Button.class",
    "com/mysql/cj/jdbc/Driver.class",
}


def validate_version(value):
    if not VERSION.fullmatch(value):
        raise ValueError("Use a numeric release version such as 1.0.0 (major > 0; minor/patch <= 99)")
    return value


def platform_id(system=None, machine=None):
    system = system or platform.system()
    machine = (machine or platform.machine()).lower()
    os_id = {"Linux": "linux", "Windows": "windows", "Darwin": "macos"}.get(system)
    arch = {"amd64": "x64", "x86_64": "x64", "arm64": "arm64", "aarch64": "arm64"}.get(machine)
    if not os_id or not arch:
        raise ValueError(f"Unsupported platform: {system}/{machine}")
    return f"{os_id}-{arch}"


def run(*args, **kwargs):
    print("+", " ".join(map(str, args)), flush=True)
    return subprocess.run([str(a) for a in args], cwd=ROOT, check=True, **kwargs)


def tool(name):
    path = shutil.which(name + (".cmd" if name == "mvn" and os.name == "nt" else ""))
    if path is None:
        raise RuntimeError(f"Required tool not on PATH: {name}")
    return path


def verify_input(main_jar, dependency_jars, system):
    with zipfile.ZipFile(main_jar) as jar:
        missing = REQUIRED_APP_FILES - set(jar.namelist())
    if missing:
        raise RuntimeError(f"Application JAR is missing: {sorted(missing)}")
    entries = set()
    for dep in dependency_jars:
        with zipfile.ZipFile(dep) as jar:
            entries.update(jar.namelist())
    missing = REQUIRED_DEP_CLASSES - entries
    if missing:
        raise RuntimeError(f"Missing runtime dependencies: {sorted(missing)}")
    native = {"Linux": "libglass.so", "Windows": "glass.dll", "Darwin": "libglass.dylib"}[system]
    if not any(Path(entry).name == native for entry in entries):
        raise RuntimeError(f"Missing JavaFX native library for this OS: {native}")


def archive_bundle(bundle, destination, system):
    if system == "Windows":
        with zipfile.ZipFile(destination, "w", zipfile.ZIP_DEFLATED) as archive:
            for path in sorted(bundle.rglob("*")):
                if path.is_file():
                    archive.write(path, path.relative_to(bundle.parent).as_posix())
    else:
        # tar retains executable bits and symbolic links in the native app image.
        with tarfile.open(destination, "w:gz", dereference=False) as archive:
            archive.add(bundle, arcname=bundle.name)
    return destination


def write_checksum(archive):
    with archive.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    sidecar = archive.with_name(archive.name + ".sha256")
    sidecar.write_text(f"{digest}  {archive.name}\n", encoding="ascii", newline="\n")
    return sidecar


def build(version, smoke=False):
    version = validate_version(version)
    system = platform.system()
    os_arch = platform_id(system)
    if smoke and system != "Linux":
        raise ValueError("Automated packaged smoke mode is supported on Linux only")
    target = ROOT / "target"
    work = target / "release-work"
    inputs = work / "input"
    output = target / "distributions"
    bundle = work / f"PIMS-{version}-{os_arch}"
    # Maven clean removes old output. Copy runtime jars (not test libraries).
    run(tool("mvn"), "-B", "clean", "package", "-DskipTests",
        "org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies",
        "-DincludeScope=runtime", f"-DoutputDirectory={inputs}")
    jars = list(target.glob("*.jar"))
    if len(jars) != 1:
        raise RuntimeError(f"Expected one application JAR, found {jars}")
    verify_input(jars[0], sorted(inputs.glob("*.jar")), system)
    shutil.copy2(jars[0], inputs / "pims.jar")
    bundle.mkdir(parents=True)
    output.mkdir(parents=True)
    # Each OS builds its own native JavaFX dependencies and bundled runtime.
    run(tool("jpackage"), "--type", "app-image", "--name", "PIMS",
        "--app-version", version, "--input", inputs, "--dest", bundle,
        "--main-jar", "pims.jar", "--main-class", "Main",
        "--add-modules", RUNTIME_MODULES)
    image = bundle / ("PIMS.app" if system == "Darwin" else "PIMS")
    launcher = {"Linux": image / "bin/PIMS", "Windows": image / "PIMS.exe",
                "Darwin": image / "Contents/MacOS/PIMS"}[system]
    runtime_release = {"Linux": image / "lib/runtime/release", "Windows": image / "runtime/release",
                       "Darwin": image / "Contents/runtime/Contents/Home/release"}[system]
    if not launcher.is_file() or not runtime_release.is_file():
        raise RuntimeError("Packaged launcher or bundled Java runtime is missing")
    shutil.copy2(ROOT / "schema.sql", bundle / "schema.sql")
    shutil.copy2(ROOT / "docs/devops/release-quickstart.md", bundle / "QUICKSTART.md")
    if smoke:
        result = run(tool("xvfb-run"), "-a", launcher, "--smoke-test",
                     capture_output=True, text=True, timeout=60)
        print(result.stdout, end="")
        print(result.stderr, end="")
        if "PIMS_PACKAGED_SMOKE_OK" not in result.stdout:
            raise RuntimeError("Packaged application did not confirm login-view startup")
    suffix = ".zip" if system == "Windows" else ".tar.gz"
    archive = archive_bundle(bundle, output / (bundle.name + suffix), system)
    checksum = write_checksum(archive)
    print(f"Created {archive}\nCreated {checksum}", flush=True)
    return archive


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", required=True)
    parser.add_argument("--smoke", action="store_true", help="Run packaged login startup under Xvfb (Linux)")
    args = parser.parse_args()
    build(args.version, args.smoke)
