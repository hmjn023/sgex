"""Deterministic checks for the GameTest log oracle; no Gradle or game is run."""

import contextlib
import io
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import verify_gametest as verify


GOOD_LOG = """[12:00:00] [main/INFO] [loader]:
     Mod List:
        Name Version (Mod Id)
        SGEX 0.1.0 (sgex)
        Silent Gear 4.2.2 (silentgear)
        Silent Lib 10.6.0 (silentlib)
        Mekanism 10.7 (mekanism)
[12:00:01] [Server thread/INFO] [minecraft/GameTestServer]: Started game test server
[12:00:02] [Server thread/INFO] [minecraft/GameTestServer]: ========= 32 GAME TESTS COMPLETE IN 300 ms =====
[12:00:02] [Server thread/INFO] [minecraft/GameTestServer]: All 32 required tests passed :)
"""
SGEX_RECIPE_ERROR = (
    "[12:00:01] [main/ERROR] [minecraft/RecipeManager]: "
    "Parsing error loading recipe sgex:compat/productivemetalworks/casting/od_ingot\n"
)
SGEX_JSON_ERROR = (
    "[12:00:01] [Worker-Main-1/ERROR] [minecraft/SimpleJsonResourceReloadListener]: "
    "Couldn't parse data file sgex:compat/invalid from sgex:recipe/compat/invalid.json\n"
)
SGEX_LOOT_ERROR = (
    "[12:00:01] [Worker-Main-3/ERROR] [minecraft/LootDataType]: "
    "Couldn't parse element ResourceKey[minecraft:root / minecraft:loot_table]:"
    "sgex:blocks/seared_rf_furnace - Unknown registry key: sgex:seared_rf_furnace\n"
)


class LogOracleTest(unittest.TestCase):
    def test_success_requires_requested_mods(self):
        self.assertEqual([], verify.analyze_log(GOOD_LOG, verify.DEFAULT_MODS | {"mekanism"}))
        self.assertTrue(any("botania" in item for item in verify.analyze_log(GOOD_LOG, {"botania"})))

    def test_no_pass_marker_and_fatal_fails(self):
        log = GOOD_LOG.split("[12:00:02]")[0] + "[12:00:02] [main/FATAL] [loader]: class missing\n"
        result = verify.analyze_log(log, verify.DEFAULT_MODS)
        self.assertTrue(any("completion marker" in item for item in result))
        self.assertTrue(any("all-required" in item for item in result))
        self.assertTrue(any("FATAL" in item for item in result))

    def test_empty_or_outdated_completion_fails(self):
        self.assertTrue(verify.analyze_log(GOOD_LOG.replace("All 32", "All 0"), verify.DEFAULT_MODS))
        self.assertTrue(verify.analyze_log(GOOD_LOG + GOOD_LOG.splitlines()[-2] + "\n", verify.DEFAULT_MODS))

    def test_mod_name_outside_discovery_list_does_not_count(self):
        log = GOOD_LOG.replace("        Mekanism 10.7 (mekanism)\n", "") + "mechanism (mekanism)\n"
        self.assertTrue(verify.analyze_log(log, verify.DEFAULT_MODS | {"mekanism"}))

    def test_inconsistent_counts_fail(self):
        self.assertTrue(verify.analyze_log(GOOD_LOG.replace("All 32", "All 33"), verify.DEFAULT_MODS))

    def test_missing_start_and_optional_failures_are_not_accepted(self):
        self.assertTrue(verify.analyze_log(GOOD_LOG.replace("Started game test server", "not started"), verify.DEFAULT_MODS))
        optional_failure = "[12:00:03] [Server thread/INFO] [minecraft/GameTestServer]: 1 optional tests failed\n"
        self.assertTrue(verify.analyze_log(GOOD_LOG + optional_failure, verify.DEFAULT_MODS))

    def test_recipe_errors_are_opt_in_and_namespace_scoped(self):
        log = GOOD_LOG + SGEX_RECIPE_ERROR
        self.assertEqual([], verify.analyze_log(log, verify.DEFAULT_MODS))
        reasons = verify.analyze_log(log, verify.DEFAULT_MODS, {"sgex"})
        self.assertEqual(1, len(reasons))
        self.assertIn("sgex:compat/productivemetalworks/casting/od_ingot", reasons[0])
        self.assertEqual([], verify.analyze_log(log, verify.DEFAULT_MODS, {"sgex_other"}))
        self.assertTrue(verify.analyze_log(log, verify.DEFAULT_MODS, {"sgex_other", "sgex"}))

    def test_json_syntax_errors_only_count_for_recipe_resources(self):
        self.assertTrue(verify.analyze_log(GOOD_LOG + SGEX_JSON_ERROR, verify.DEFAULT_MODS, {"sgex"}))
        other_json = SGEX_JSON_ERROR.replace(":recipe/", ":advancement/")
        self.assertEqual([], verify.analyze_log(GOOD_LOG + other_json, verify.DEFAULT_MODS, {"sgex"}))

    def test_recipe_match_does_not_treat_other_logs_as_errors(self):
        unrelated_namespace = SGEX_RECIPE_ERROR.replace("sgex:", "sgex_extra:")
        unrelated_logger = SGEX_RECIPE_ERROR.replace("minecraft/RecipeManager", "minecraft/OtherManager")
        info_message = SGEX_RECIPE_ERROR.replace("main/ERROR", "main/INFO")
        for line in (unrelated_namespace, unrelated_logger, info_message):
            self.assertEqual([], verify.analyze_log(GOOD_LOG + line, verify.DEFAULT_MODS, {"sgex"}))

    def test_resource_checks_are_opt_in_and_include_loot_errors(self):
        log = GOOD_LOG + SGEX_LOOT_ERROR
        self.assertEqual([], verify.analyze_log(log, verify.DEFAULT_MODS))
        self.assertEqual([], verify.analyze_log(log, verify.DEFAULT_MODS, {"sgex"}))
        reasons = verify.analyze_log(log, verify.DEFAULT_MODS, None, {"sgex"})
        self.assertEqual(1, len(reasons))
        self.assertIn("sgex:blocks/seared_rf_furnace", reasons[0])
        self.assertEqual([], verify.analyze_log(log, verify.DEFAULT_MODS, None, {"sgex_other"}))

    def test_resource_checks_support_fully_qualified_server_logger(self):
        log = GOOD_LOG + SGEX_LOOT_ERROR.replace(
            "minecraft/LootDataType", "net.minecraft.world.level.storage.loot.LootDataType/")
        self.assertTrue(verify.analyze_log(log, verify.DEFAULT_MODS, None, {"sgex"}))

    def test_resource_checks_cover_json_tags_advancements_and_recipes(self):
        lines = [SGEX_JSON_ERROR, SGEX_RECIPE_ERROR,
                 "[12:00:01] [main/ERROR] [minecraft/ServerAdvancementManager]: "
                 "Parsing error loading custom advancement sgex:test: invalid data\n",
                 "[12:00:01] [main/ERROR] [minecraft/TagLoader]: "
                 "Couldn't load tag sgex:missing as it is missing following references: foo\n"]
        for line in lines:
            self.assertTrue(verify.analyze_log(GOOD_LOG + line, verify.DEFAULT_MODS, None, {"sgex"}))

    def test_resource_check_uses_resource_namespace_not_mentions_in_error(self):
        log = GOOD_LOG + SGEX_LOOT_ERROR.replace(
            "]:sgex:blocks/seared_rf_furnace", "]:other:blocks/seared_rf_furnace")
        self.assertEqual([], verify.analyze_log(log, verify.DEFAULT_MODS, None, {"sgex"}))

    def test_combined_options_do_not_duplicate_recipe_errors(self):
        reasons = verify.analyze_log(GOOD_LOG + SGEX_RECIPE_ERROR, verify.DEFAULT_MODS, {"sgex"}, {"sgex"})
        self.assertEqual(1, len(reasons))


class ProcessOracleTest(unittest.TestCase):
    def run_fake(self, fake_script: str, existing_log: bool = False, extra_args=None):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            gradle = root / "gradlew"
            gradle.write_text(fake_script)
            gradle.chmod(0o700)
            log_path = root / "result.log"
            if existing_log:
                log_path.write_text("preserve me")
            args = ["verify_gametest.py", "--log", str(log_path), "--require-mod", "mekanism"] + (extra_args or [])
            with patch.object(verify, "ROOT", root), patch("sys.argv", args):
                with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
                    status = verify.main()
            return status, log_path.read_text()

    def test_zero_exit_and_all_markers_succeed(self):
        status, _ = self.run_fake("#!/bin/sh\ncat <<'EOF'\n" + GOOD_LOG + "EOF\n")
        self.assertEqual(0, status)

    def test_nonzero_exit_fails_even_if_markers_are_present(self):
        status, _ = self.run_fake("#!/bin/sh\ncat <<'EOF'\n" + GOOD_LOG + "EOF\nexit 1\n")
        self.assertEqual(1, status)

    def test_existing_log_is_not_overwritten(self):
        status, contents = self.run_fake("#!/bin/sh\nexit 0\n", existing_log=True)
        self.assertEqual(2, status)
        self.assertEqual("preserve me", contents)

    def test_cli_rejects_selected_recipe_errors(self):
        script = "#!/bin/sh\ncat <<'EOF'\n" + GOOD_LOG + SGEX_RECIPE_ERROR + "EOF\n"
        status, _ = self.run_fake(script, extra_args=["--reject-recipe-errors-for", "sgex"])
        self.assertEqual(1, status)

    def test_cli_rejects_selected_loot_errors(self):
        script = "#!/bin/sh\ncat <<'EOF'\n" + GOOD_LOG + SGEX_LOOT_ERROR + "EOF\n"
        status, _ = self.run_fake(script, extra_args=["--reject-resource-errors-for", "sgex"])
        self.assertEqual(1, status)


if __name__ == "__main__":
    unittest.main()
