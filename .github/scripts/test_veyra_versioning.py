#!/usr/bin/env python3
import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import veyra_versioning as vv  # noqa: E402


class TestVeyraVersioning(unittest.TestCase):
    def test_required_transitions(self):
        transitions = [
            ("v.1.0.11", "v.1.0.12"),
            ("v.1.0.12", "v.1.1.0"),
            ("v.1.1.12", "v.1.2.0"),
            ("v.1.2.12", "v.1.3.0"),
            ("v.1.3.12", "v.2.0.0"),
            ("v.2.0.12", "v.2.1.0"),
            ("v.2.3.12", "v.3.0.0"),
        ]
        for current, expected in transitions:
            with self.subTest(current=current, expected=expected):
                self.assertEqual(vv.increment_veyra_version(current), expected)

    def test_initial_release_starts_at_v_1_0_0(self):
        next_tag, prev_tag = vv.compute_next_veyra_version([])
        self.assertEqual(next_tag, "v.1.0.0")
        self.assertIsNone(prev_tag)

    def test_ignores_non_matching_tags_and_sorts_numerically(self):
        tags = ["v1.0.0", "debug-20261206-1350", "v.1.0.9", "v.1.0.11", "v.1.0.2"]
        next_tag, prev_tag = vv.compute_next_veyra_version(tags)
        self.assertEqual(prev_tag, "v.1.0.11")
        self.assertEqual(next_tag, "v.1.0.12")

    def test_full_cycle_uniqueness_and_monotonic_version_code(self):
        current = "v.1.0.0"
        seen = {current}
        prev_code = vv.compute_android_version_code(current)
        # 2 full major cycles (each major has 4 * 13 = 52 versions) + extra
        for _ in range(110):
            nxt = vv.increment_veyra_version(current)
            self.assertRegex(nxt, r"^v\.\d+\.\d+\.\d+$")
            self.assertNotIn(nxt, seen)
            seen.add(nxt)
            code = vv.compute_android_version_code(nxt)
            self.assertGreater(code, prev_code)
            prev_code = code
            current = nxt
        self.assertEqual(current, "v.3.0.6")

    def test_rejects_v_without_dot(self):
        with self.assertRaises(ValueError):
            vv.increment_veyra_version("v1.0.0")

    def test_release_notes_contain_version_features_and_fixes(self):
        notes = vv.build_release_notes(
            tag="v.1.0.12",
            previous_tag="v.1.0.11",
            commit_lines=["feat: Akıllı keşif filtresi eklendi", "fix: Google giriş callback hatası giderildi"],
            apk_filename="VEYRA-v.1.0.12.apk",
            sha256="abc123",
            size_human="18.40 MB",
        )
        self.assertIn("v.1.0.12", notes)
        self.assertIn("VEYRA-v.1.0.12.apk", notes)
        self.assertIn("### Yenilikler", notes)
        self.assertIn("### Düzeltmeler", notes)
        self.assertIn("Google giriş callback", notes)


if __name__ == "__main__":
    unittest.main()
