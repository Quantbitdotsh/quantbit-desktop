import hashlib
import unittest
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).parent))
import audit_runtime_licenses as audit


class RuntimeLicenseAuditTest(unittest.TestCase):
    def test_artifact_content_distinguishes_same_named_jars(self):
        first = hashlib.md5(b"first").hexdigest()
        second = hashlib.md5(b"second").hexdigest()
        report = f"""
androidx.compose.runtime:runtime-desktop:1.12.0|{first}
org.jetbrains.compose.runtime:runtime-desktop:1.12.0|{second}
some irrelevant log line
"""
        self.assertEqual(
            {
                first: ("androidx.compose.runtime", "runtime-desktop", "1.12.0"),
                second: ("org.jetbrains.compose.runtime", "runtime-desktop", "1.12.0"),
            },
            audit.parse_artifact_report(report),
        )

    def test_extracted_native_library_maps_back_to_its_source(self):
        digest = hashlib.sha256(b"native-dll").hexdigest()
        report = f"org.jetbrains.skiko:skiko-awt-runtime-windows-x64:0.150.1|{'0' * 32}|{digest}"

        self.assertEqual(
            {digest: ("org.jetbrains.skiko", "skiko-awt-runtime-windows-x64", "0.150.1")},
            audit.parse_native_aliases(report),
        )

    def test_license_names_are_normalized_without_guessing(self):
        self.assertEqual("Apache-2.0", audit.normalise_license("The Apache Software License, Version 2.0"))
        self.assertEqual("MIT", audit.normalise_license("Bouncy Castle Licence"))
        self.assertEqual("BSD-3-Clause", audit.normalise_license("BSD 3-Clause"))
        with self.assertRaises(ValueError):
            audit.normalise_license("Unspecified")

    def test_dual_license_can_select_apache_when_offered(self):
        pom = """<project><licenses>
<license><name>LGPL-2.1-or-later</name></license>
<license><name>Apache-2.0</name><url>https://www.apache.org/licenses/LICENSE-2.0.txt</url></license>
</licenses></project>"""
        info = audit.parse_pom(pom)
        self.assertEqual("Apache-2.0", info.name)
        self.assertEqual(["LGPL-2.1-or-later"], info.alternativeLicenses)

    def test_pom_license_and_parent_coordinate_are_read(self):
        pom = """<project xmlns="http://maven.apache.org/POM/4.0.0">
<parent><groupId>example.parent</groupId><artifactId>parent</artifactId><version>1.0</version></parent>
<licenses><license><name>Apache-2.0</name><url>https://example.invalid/license</url></license></licenses>
</project>"""
        info = audit.parse_pom(pom)
        self.assertEqual("Apache-2.0", info.name)
        self.assertEqual("https://example.invalid/license", info.url)
        self.assertEqual(("example.parent", "parent", "1.0"), info.parent)

    def test_first_party_jars_are_not_audited_as_third_party(self):
        self.assertTrue(audit.is_first_party_jar("desktopApp-desktop-0.1.0-abc.jar"))
        self.assertTrue(audit.is_first_party_jar("valueCore-0.1.0-abc.jar"))
        self.assertFalse(audit.is_first_party_jar("bcprov-jdk18on-1.85.jar"))
        self.assertFalse(audit.is_first_party_jar("kotlin-stdlib-2.4.20.jar"))


if __name__ == "__main__":
    unittest.main()
