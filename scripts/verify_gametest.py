#!/usr/bin/env python3
"""Run a NeoForge GameTest server and verify its result, including loaded mods."""

from __future__ import annotations

import argparse
import fcntl
import hashlib
import os
from pathlib import Path
import re
import signal
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_MODS = {"sgex", "silentgear", "silentlib"}
MOD_ID = re.compile(r"^[a-z][a-z0-9_]*$")
NAMESPACE = re.compile(r"^[a-z0-9_.-]+$")
ANSI = re.compile(r"\x1b\[[0-9;]*m")
MOD_ENTRY = re.compile(r"^\s*.+\(([a-z][a-z0-9_]*)\)\s*$")
COMPLETED = re.compile(r"\[.*GameTestServer[^\]]*\].*\b(\d+) GAME TESTS COMPLETE\b")
PASSED = re.compile(r"\[.*GameTestServer[^\]]*\].*\bAll (\d+) required tests passed\b")
STARTED = re.compile(r"\[.*GameTestServer[^\]]*\].*\bStarted game test server\b")
TEST_FAILURE = re.compile(r"\[.*GameTestServer[^\]]*\].*\b([1-9]\d*) (?:optional|required) tests failed\b")
FATAL = re.compile(r"\[[^\]]*/FATAL\]")
RECIPE_ERROR = re.compile(
    r"\[[^\]]*/ERROR\]\s+\[[^\]]*RecipeManager(?:/[^\]]*)?\]:\s*"
    r"Parsing error loading recipe ([a-z0-9_.-]+:[a-z0-9/._-]+)\s*$"
)
RECIPE_JSON_ERROR = re.compile(
    r"\[[^\]]*/ERROR\]\s+\[[^\]]*SimpleJsonResourceReloadListener(?:/[^\]]*)?\]:\s*"
    r"Couldn't parse data file ([a-z0-9_.-]+:[a-z0-9/._-]+) "
    r"from [a-z0-9_.-]+:recipes?/[a-z0-9/._-]+\.json\s*$"
)
RESOURCE_ERRORS = (
    RECIPE_ERROR,
    re.compile(
        r"\[[^\]]*/ERROR\]\s+\[[^\]]*LootDataType(?:/[^\]]*)?\]:\s*"
        r"Couldn't parse element ResourceKey\[[^\]]+\]:([a-z0-9_.-]+:[a-z0-9/._-]+)\s+-\s"
    ),
    re.compile(
        r"\[[^\]]*/ERROR\]\s+\[[^\]]*SimpleJsonResourceReloadListener(?:/[^\]]*)?\]:\s*"
        r"Couldn't parse data file ([a-z0-9_.-]+:[a-z0-9/._-]+) from "
    ),
    re.compile(
        r"\[[^\]]*/ERROR\]\s+\[[^\]]*ServerAdvancementManager(?:/[^\]]*)?\]:\s*"
        r"Parsing error loading custom advancement ([a-z0-9_.-]+:[a-z0-9/._-]+):"
    ),
    re.compile(
        r"\[[^\]]*/ERROR\]\s+\[[^\]]*TagLoader(?:/[^\]]*)?\]:\s*"
        r"Couldn't (?:read tag list|load tag) ([a-z0-9_.-]+:[a-z0-9/._-]+) (?:from|as) "
    ),
)


def analyze_log(contents: str, expected_mods: set[str],
                reject_recipe_errors_for: set[str] | None = None,
                reject_resource_errors_for: set[str] | None = None) -> list[str]:
    """Return failure reasons. Only consume the discovery list, not crash reports."""
    lines = ANSI.sub("", contents).splitlines()
    mods: set[str] = set()
    in_mod_list = False
    saw_mod_list = False
    complete: list[tuple[int, int]] = []
    passed: list[tuple[int, int]] = []
    fatal = False
    started = False
    failed_tests = False
    recipe_errors: set[str] = set()
    resource_errors: set[str] = set()
    resource_namespaces = reject_resource_errors_for or set()
    recipe_namespaces = (reject_recipe_errors_for or set()) - resource_namespaces
    for index, line in enumerate(lines):
        if not saw_mod_list and line.strip() == "Mod List:":
            saw_mod_list = True
            in_mod_list = True
            continue
        if in_mod_list:
            if line.startswith("["):
                in_mod_list = False
            else:
                match = MOD_ENTRY.match(line)
                if match:
                    mods.add(match.group(1))
        match = COMPLETED.search(line)
        if match:
            complete.append((index, int(match.group(1))))
        match = PASSED.search(line)
        if match:
            passed.append((index, int(match.group(1))))
        if FATAL.search(line):
            fatal = True
        if STARTED.search(line):
            started = True
        if TEST_FAILURE.search(line):
            failed_tests = True
        if recipe_namespaces:
            recipe_match = RECIPE_ERROR.search(line) or RECIPE_JSON_ERROR.search(line)
            if recipe_match and recipe_match.group(1).split(":", 1)[0] in recipe_namespaces:
                recipe_errors.add(recipe_match.group(1))
        if resource_namespaces:
            for pattern in RESOURCE_ERRORS:
                resource_match = pattern.search(line)
                if resource_match and resource_match.group(1).split(":", 1)[0] in resource_namespaces:
                    resource_errors.add(resource_match.group(1))
                    break

    reasons: list[str] = []
    if not saw_mod_list or not mods:
        reasons.append("NeoForge's discovered-mod list was not found")
    missing = sorted(expected_mods - mods)
    if missing:
        reasons.append("required mods missing from the discovered-mod list: " + ", ".join(missing))
    if not started:
        reasons.append("game test server start marker was not found")
    if not complete:
        reasons.append("GameTest completion marker was not found")
    if not passed:
        reasons.append("all-required-tests-passed marker was not found")
    if complete and passed:
        complete_index, total = complete[-1]
        passed_index, required = passed[-1]
        if total <= 0 or required <= 0:
            reasons.append("the server did not run any required tests")
        if passed_index < complete_index:
            reasons.append("the last completion has no subsequent all-passed marker")
        if required > total:
            reasons.append(f"inconsistent test counts: {required} required, {total} total")
    if fatal:
        reasons.append("a FATAL log entry was recorded")
    if failed_tests:
        reasons.append("the server reported failed required or optional tests")
    if recipe_errors:
        shown = ", ".join(sorted(recipe_errors)[:5])
        remaining = len(recipe_errors) - min(len(recipe_errors), 5)
        suffix = f" (and {remaining} more)" if remaining else ""
        reasons.append(f"failed to load {len(recipe_errors)} selected-namespace recipes: {shown}{suffix}")
    if resource_errors:
        shown = ", ".join(sorted(resource_errors)[:5])
        remaining = len(resource_errors) - min(len(resource_errors), 5)
        suffix = f" (and {remaining} more)" if remaining else ""
        reasons.append(f"failed to load {len(resource_errors)} selected-namespace resources: {shown}{suffix}")
    return reasons


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--task", default="runGameTestServer", help="Gradle run task (default: runGameTestServer)")
    parser.add_argument("--gradle-arg", action="append", default=[], metavar="ARG",
                        help="additional Gradle argument; repeat as needed, e.g. --gradle-arg=-PwithCompatRuntime=true")
    parser.add_argument("--require-mod", action="append", default=[], metavar="MOD_ID",
                        help="require an additional discovered mod ID; repeat as needed")
    parser.add_argument("--reject-recipe-errors-for", action="append", default=[], metavar="NAMESPACE",
                        help="reject recipe loading errors for this namespace; repeat as needed")
    parser.add_argument("--reject-resource-errors-for", action="append", default=[], metavar="NAMESPACE",
                        help="reject data loading errors (including recipes and loot tables) for this namespace")
    parser.add_argument("--log", type=Path, help="new output log path; refuses to overwrite an existing file")
    parser.add_argument("--timeout", type=int, default=900, metavar="SECONDS", help="run timeout (default: 900)")
    parser.add_argument("--check-log", type=Path, help="inspect an existing log without running Gradle")
    args = parser.parse_args()
    if args.timeout <= 0:
        parser.error("--timeout must be positive")
    if any(not MOD_ID.fullmatch(mod) for mod in args.require_mod):
        parser.error("--require-mod must be a lowercase NeoForge mod ID")
    if any(not NAMESPACE.fullmatch(namespace) for namespace in args.reject_recipe_errors_for):
        parser.error("--reject-recipe-errors-for must be a resource namespace")
    if any(not NAMESPACE.fullmatch(namespace) for namespace in args.reject_resource_errors_for):
        parser.error("--reject-resource-errors-for must be a resource namespace")
    if args.check_log and args.log:
        parser.error("--check-log and --log cannot be used together")
    return args


def stop_group(process: subprocess.Popen) -> None:
    if process.poll() is not None:
        return
    try:
        os.killpg(process.pid, signal.SIGTERM)
        process.wait(timeout=10)
    except ProcessLookupError:
        pass
    except subprocess.TimeoutExpired:
        os.killpg(process.pid, signal.SIGKILL)
        process.wait()


def main() -> int:
    args = parse_args()
    expected = DEFAULT_MODS | set(args.require_mod)
    recipe_namespaces = set(args.reject_recipe_errors_for)
    resource_namespaces = set(args.reject_resource_errors_for)
    if args.check_log:
        try:
            contents = args.check_log.read_text(encoding="utf-8", errors="replace")
        except OSError as error:
            print(f"Cannot read log: {error}", file=sys.stderr)
            return 2
        reasons = analyze_log(contents, expected, recipe_namespaces, resource_namespaces)
        if reasons:
            for reason in reasons:
                print(f"FAIL: {reason}", file=sys.stderr)
            return 1
        print("Log markers verified; the original process exit status was not checked.")
        return 0

    lock_id = hashlib.sha256(str(ROOT).encode()).hexdigest()[:16]
    lock_path = Path(tempfile.gettempdir()) / f"sgex-gametest-{os.getuid()}-{lock_id}.lock"
    with lock_path.open("a") as lock:
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            print("Another verification script is running for this checkout.", file=sys.stderr)
            return 2
        try:
            if args.log:
                log_file = args.log.open("x", encoding="utf-8")
                log_path = args.log.resolve()
            else:
                log_file = tempfile.NamedTemporaryFile(prefix="sgex-gametest-", suffix=".log", mode="w",
                                                       encoding="utf-8", delete=False)
                log_path = Path(log_file.name)
        except OSError as error:
            print(f"Cannot create a new log: {error}", file=sys.stderr)
            return 2
        command = [str(ROOT / "gradlew"), args.task, "--console=plain", *args.gradle_arg]
        print(f"Running {args.task}; log: {log_path}", flush=True)
        return_code: int | None = None
        run_error: str | None = None
        with log_file:
            try:
                process = subprocess.Popen(command, cwd=ROOT, stdout=log_file, stderr=subprocess.STDOUT,
                                           start_new_session=True)
                try:
                    return_code = process.wait(timeout=args.timeout)
                except subprocess.TimeoutExpired:
                    stop_group(process)
                    run_error = f"run exceeded {args.timeout} seconds"
                except KeyboardInterrupt:
                    stop_group(process)
                    run_error = "run interrupted"
            except OSError as error:
                run_error = f"could not start Gradle: {error}"
        contents = log_path.read_text(encoding="utf-8", errors="replace")
        reasons = analyze_log(contents, expected, recipe_namespaces, resource_namespaces)
        if run_error:
            reasons.insert(0, run_error)
        elif return_code != 0:
            reasons.insert(0, f"Gradle exited with status {return_code}")
        if reasons:
            for reason in reasons:
                print(f"FAIL: {reason}", file=sys.stderr)
            print(f"Full log: {log_path}", file=sys.stderr)
            return 1
        print(f"PASS: all required GameTests passed; required mods present. Log: {log_path}")
        return 0


if __name__ == "__main__":
    sys.exit(main())
