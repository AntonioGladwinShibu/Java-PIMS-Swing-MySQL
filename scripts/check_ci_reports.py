"""Fail CI if repository integration tests or coverage were not actually produced."""
from pathlib import Path
import xml.etree.ElementTree as ET

report = Path("target/surefire-reports/TEST-JdbcRepositoriesTest.xml")
suite = ET.parse(report).getroot()
expected = {
    "lending_insertFindAndMarkReturned",
    "lending_nullDatesDoNotCrash",
    "maintenance_insertUpdateDelete_respectOwnership",
    "inventoryCrudRespectsOwnershipAndNullableExpiry",
    "authenticationRegistersHashesAndUpgradesLegacyAccounts",
}
passed = {case.attrib["name"] for case in suite.findall("testcase")
          if all(case.find(tag) is None for tag in ("skipped", "failure", "error"))}
if not expected <= passed or any(int(suite.get(k, "0")) for k in ("skipped", "failures", "errors")):
    raise SystemExit(f"Repository integration tests incomplete: {expected - passed}")
ui_suite = ET.parse("target/surefire-reports/TEST-JavaFxWorkflowTest.xml").getroot()
ui_case = ui_suite.find("testcase[@name='loginInventoryModulesAndLogout']")
if ui_case is None or any(ui_case.find(tag) is not None for tag in ("skipped", "failure", "error")) or any(
        int(ui_suite.get(k, "0")) for k in ("skipped", "failures", "errors")):
    raise SystemExit("JavaFX workflow test did not pass")
print("JavaFX workflow test passed")
coverage = ET.parse("target/site/jacoco/jacoco.xml").getroot()
line = coverage.find("counter[@type='LINE']")
if line is None or int(line.get("covered", "0")) <= 0:
    raise SystemExit("No executed line coverage recorded")
covered, missed = int(line.attrib["covered"]), int(line.attrib["missed"])
print(f"Repository integration tests passed: {len(passed)}; line coverage: {covered/(covered+missed):.2%}")
