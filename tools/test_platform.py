"""Regression tests for the host-side runner. Never contact adb or Gradle."""
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import MagicMock, Mock, call, patch

import devtest
import smoke
from device import Device, NS, PKG, TEST, apk, instrumentation_passed, serial_for
from performance import measurements, swipe_coordinates
from smoke import Log, Smoke, change_settings, leak_verdict, problems
from uidrive import Node, UI, parse_nodes


class EmulatorPromptTest(unittest.TestCase):
    def test_never_revokes_or_drives_on_a_phone_or_unsupported_api(self):
        for emulator, api in (("0", 33), ("", 35), ("1", 21)):
            with self.subTest(emulator=emulator, api=api):
                device = Mock(api=api)
                device.shell.return_value = emulator
                with self.assertRaises(ValueError):
                    devtest.storage_prompt(device, None)
                self.assertEqual(device.shell.call_args_list, [call("getprop", "ro.kernel.qemu")] if api >= 29 else [])

    def test_isolated_storage_only_and_requires_a_completed_dialog_test(self):
        device = Mock(api=33)
        for result in ("OK (0 tests)", "FAILURES!!!", "OK (1 test)"):
            with self.subTest(result=result), tempfile.TemporaryDirectory() as path, patch("builtins.print"):
                device.reset_mock()
                device.shell.side_effect = ["1", "", "", result]
                if result == "OK (1 test)":
                    devtest.storage_prompt(device, Path(path))
                else:
                    with self.assertRaises(RuntimeError):
                        devtest.storage_prompt(device, Path(path))
                self.assertEqual(device.shell.call_args_list[1:3], [
                    call("pm", "revoke", PKG, permission) for permission in smoke.STORAGE])
                self.assertIn(devtest.PROMPT_TEST, device.shell.call_args_list[-1].args)
                self.assertEqual((Path(path) / "storage-prompt.txt").read_text().strip(), result)


class DeviceTests(unittest.TestCase):
    def setUp(self):
        self.d = Device("emulator-5554")
        self.d.adb = Mock(return_value="Success")
        self.d.api = 33

    def test_explicit_serial_required(self):
        with patch.dict("os.environ", {}, clear=True):
            with self.assertRaises(ValueError):
                serial_for(None)
        self.assertEqual("192.0.2.1:5555", serial_for("192.0.2.1"))
        self.assertEqual("192.0.2.1:7777", serial_for("192.0.2.1:7777"))
        self.assertEqual(["adb", "-s", "emulator-5554"], self.d.command)

    def test_metadata_rejects_production_package_even_if_filename_matches(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            path = root / "debug"
            path.mkdir()
            (path / "ApkToolHua.apk").touch()
            for name in [NS, TEST, PKG]:
                (path / "output-metadata.json").write_text(json.dumps({
                    "applicationId": name, "elements": [{"outputFile": "ApkToolHua.apk"}]}))
                if name == PKG:
                    self.assertEqual(path / "ApkToolHua.apk", apk("debug", root))
                else:
                    with self.assertRaises(RuntimeError):
                        apk("debug", root)

    def test_never_overwrites_or_removes_existing_packages(self):
        for name in (PKG, TEST):
            self.d.adb.reset_mock()
            self.d.adb.return_value = "package:" + name
            with self.assertRaises(RuntimeError), self.d.installed("app", "test"):
                self.fail()
            self.assertEqual(1, self.d.adb.call_count)

    def test_partial_install_rolls_back_only_our_package(self):
        self.d.adb.side_effect = ["", "Success", RuntimeError("install"), "Success"]
        with self.assertRaisesRegex(RuntimeError, "install"), self.d.installed("app", "test"):
            self.fail()
        self.assertEqual(call("uninstall", PKG, timeout=90), self.d.adb.call_args)
        self.assertEqual(4, self.d.adb.call_count)

    def test_interrupt_removes_both_in_reverse_order(self):
        with self.assertRaises(KeyboardInterrupt), self.d.installed("app", "test", keep=True):
            raise KeyboardInterrupt
        self.assertEqual([call("uninstall", TEST, timeout=90), call("uninstall", PKG, timeout=90)],
                         self.d.adb.call_args_list[-2:])

    def test_no_empty_or_crashed_instrumentation_success(self):
        for result in ["", "OK (0 tests)", "FAILURES!!!", "OK (1 test)\nProcess crashed",
                       "INSTRUMENTATION_FAILED: component", "INSTRUMENTATION_CODE: -1"]:
            self.assertFalse(instrumentation_passed(result))
        self.assertTrue(instrumentation_passed("OK (1 test)\r\n\r\nINSTRUMENTATION_CODE: -1"))
        self.assertTrue(instrumentation_passed("OK (16 tests)"))

    def test_only_visible_isolated_controls_can_be_tapped(self):
        xml = f'''<hierarchy>
            <node package="{NS}" text="production" bounds="[0,0][10,10]"/>
            <node package="{PKG}" text="hidden" bounds="[0,0][0,0]"/>
            <node package="{PKG}" resource-id="{PKG}:id/list" text="A &amp; B" bounds="[5,6][25,26]"/>
            </hierarchy>'''
        [node] = parse_nodes(xml)
        self.assertEqual(("list", "A & B", 15, 16), (node.rid, node.text, node.x, node.y))

    def test_dump_retry_does_not_repeat_input_or_reuse_a_stale_file(self):
        ui = UI(self.d)
        ui.wait_front = Mock()
        ui.shell = Mock(side_effect=["", RuntimeError("no such file"), "", "", "<hierarchy/>", ""])
        with patch("uidrive.time.sleep"):
            self.assertEqual([], ui.nodes())
        self.assertEqual(2, ui.wait_front.call_count)
        self.assertEqual(["uiautomator", "cat", "rm"] * 2, [c.args[0] for c in ui.shell.call_args_list])
        self.assertNotEqual(ui.shell.call_args_list[0].args[-1], ui.shell.call_args_list[3].args[-1])

    def test_unavailable_ui_still_fails_after_bounded_retries(self):
        ui = UI(self.d)
        ui.wait_front = Mock()
        ui.shell = Mock(return_value="ERROR: no root")
        with patch("uidrive.time.sleep"), self.assertRaisesRegex(RuntimeError, "no root"):
            ui.nodes()
        self.assertEqual(3, ui.wait_front.call_count)

    def test_document_requires_enabled_export_control_from_this_package(self):
        ui = UI(self.d)
        xml = f"""<hierarchy>
            <node package="{NS}" resource-id="{NS}:id/save1" enabled="true" bounds="[1,1][9,9]"/>
            <node package="{PKG}" text="save1" enabled="true" bounds="[1,1][9,9]"/>
            <node package="{PKG}" resource-id="{PKG}:id/save1" enabled="false" bounds="[1,1][9,9]"/>
            </hierarchy>"""
        ui.nodes = Mock(return_value=list(parse_nodes(xml)))
        with self.assertRaisesRegex(RuntimeError, "save1"):
            ui.find("save1", enabled=True, timeout=0)
        ui.nodes.return_value = list(parse_nodes(xml.replace('enabled="false"', 'enabled="true"')))
        self.assertEqual("save1", ui.find("save1", enabled=True, timeout=0).rid)

    def test_exact_text_cannot_match_the_search_field_or_another_package(self):
        ui = UI(self.d)
        target = Node("row", PKG, "", 1, 2, False)
        ui.nodes = Mock(return_value=[Node("search", PKG, "", 1, 2, False),
                                      Node("row", TEST, "", 3, 4, False), target])
        self.assertIs(target, ui.find("row", exact_text=PKG))
        with self.assertRaises(RuntimeError):
            ui.find("row", timeout=0, exact_text=NS)


class FullRunTests(unittest.TestCase):
    def test_failed_scenario_retains_results_and_fails_the_run(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            with patch("sys.argv", ["devtest.py", "--full", "--device", "emulator-5554"]), \
                    patch.object(devtest, "report_dir", return_value=folder), \
                    patch.object(devtest, "host", return_value={"Debug": 2, "Release": 2}), \
                    patch.object(devtest, "Device") as constructor, \
                    patch.object(devtest, "isolated_build"), patch.object(devtest, "apk", side_effect=Path), \
                    patch.object(devtest.performance, "measure", return_value={"frames": 50}) as performance, \
                    patch.object(smoke, "run_suite", return_value={"export_apk": True, "leaks": False}) as suite, \
                    patch("builtins.print"):
                device = constructor.return_value
                device.api = 33
                device.shell.return_value = "OK (1 test)"
                with self.assertRaisesRegex(SystemExit, "Smoke failed"):
                    devtest.main()
                constructor.assert_called_once_with("emulator-5554")
                performance.assert_called_once_with(device, 1)
                device.install.assert_called_once_with(Path("release"), replace=True)
                suite.assert_called_once_with(device, folder / "smoke")
            results = json.loads((folder / "results.json").read_text(encoding="utf-8"))
            self.assertFalse(results["passed"])
            self.assertTrue(results["debug"] and results["r8"])
            self.assertEqual(50, results["performance"]["frames"])
            self.assertFalse(results["smoke"]["leaks"])
            self.assertTrue((folder / "debug.txt").is_file() and (folder / "r8.txt").is_file())

    def test_ci_follows_the_entire_deterministic_suite_and_real_devices_refuse_monkey(self):
        device = MagicMock(api=33)
        device.shell.return_value = "1"
        with tempfile.TemporaryDirectory() as tmp, patch.object(smoke, "apk"), \
                patch.object(smoke, "seed"), patch.object(smoke, "Smoke") as runner:
            runner.return_value.run.return_value = {"leaks": {"errors": []}}
            smoke.run_suite(device, Path(tmp), prebuilt=True, deterministic=True)
            runner.return_value.run.assert_called_once_with(smoke.SCENARIOS)
            device.shell.return_value = "0"
            with self.assertRaisesRegex(ValueError, "Monkey"):
                smoke.run_suite(device, Path(tmp), ["monkey_main"], prebuilt=True)
            self.assertEqual(1, device.installed.call_count)


class PerformanceTests(unittest.TestCase):
    def test_coordinates_follow_override_size(self):
        self.assertEqual(("510", 1500, 420), swipe_coordinates("Physical size: 1080x1920"))
        self.assertEqual(("255", 750, 210), swipe_coordinates("Physical size: 1080x1920\nOverride size: 540x960"))
        with self.assertRaises(RuntimeError):
            swipe_coordinates("")

    def test_empty_or_partial_metrics_cannot_pass_as_a_benchmark(self):
        keys = ["oneRead", "threeReads", "detail", "search", "bind320", "export5", "apkBytes"]
        data = "".join(f"INSTRUMENTATION_STATUS: {key}=42\n" for key in keys)
        success = "OK (1 test)"
        self.assertEqual(dict.fromkeys(keys, 42), measurements(data + success))
        for invalid in (success, data, data + success + "\nProcess crashed",
                        "INSTRUMENTATION_STATUS: detail=1\n" + success):
            with self.assertRaises(RuntimeError):
                measurements(invalid)


class SmokeTests(unittest.TestCase):
    def test_only_explicit_install_time_grants_allow_a_skip(self):
        report = "install permissions:\n" + "".join(p + ": granted=true\n" for p in smoke.STORAGE)
        self.assertTrue(smoke.storage_fixed_at_install(report + "User 0:\n  runtime permissions:\n"))
        self.assertFalse(smoke.storage_fixed_at_install(""))
        self.assertFalse(smoke.storage_fixed_at_install(report + "User 0:\n  runtime permissions:\n"
                                                      + smoke.STORAGE[0] + ": granted=true"))

    def test_permission_cycle_restores_permissions_if_search_fails(self):
        flow = Smoke(Mock(), None)
        flow.ui = Mock()
        flow.start = Mock()
        flow.shell = Mock(return_value="runtime permissions:")
        flow.storage_access = Mock()
        flow.search = Mock(side_effect=RuntimeError("search failed"))
        with self.assertRaisesRegex(RuntimeError, "search failed"):
            flow.permission_cycle()
        self.assertEqual([call(False), call(True)], flow.storage_access.call_args_list)

    def test_storage_state_requires_both_grants_on_isolated_package(self):
        device = Mock()
        flow = Smoke(device, None)
        device.shell.return_value = "android.permission.READ_EXTERNAL_STORAGE: granted=false"
        with self.assertRaisesRegex(RuntimeError, "WRITE_EXTERNAL_STORAGE"):
            flow.storage_access(False)
        for action in device.shell.call_args_list:
            self.assertIn(PKG, action.args)

    def test_export_does_not_accept_a_previous_copy(self):
        device = Mock()
        device.shell.side_effect = ["package:/tmp/base.apk", "a" * 64 + "  base.apk", "Row: 0 sha256=" + "a" * 64]
        smoke = Smoke(device, None)
        smoke.ui = Mock()
        with self.assertRaisesRegex(RuntimeError, "already exists"):
            smoke.export_apk()
        smoke.ui.step.assert_not_called()

    def test_export_waits_for_a_matching_hash_and_rejects_different_bytes(self):
        device = Mock()
        start = ["package:/tmp/base.apk", "a" * 64 + "  base.apk", "Row: 0 sha256=absent"]
        smoke = Smoke(device, None)
        smoke.ui = Mock()
        smoke.own_menu = Mock()
        device.shell.side_effect = start + ["Row: 0 sha256=" + "b" * 64, "Row: 0 sha256=" + "a" * 64]
        with patch("smoke.time.sleep"):
            smoke.export_apk()
        smoke.ui.step.assert_called_once_with("tap:clickMenuButtonBackup")
        device.shell.side_effect = start + ["Row: 0 sha256=" + "b" * 64]
        with patch("smoke.time.monotonic", side_effect=[0, 1, 21]), patch("smoke.time.sleep"):
            with self.assertRaisesRegex(RuntimeError, "SHA-256"):
                smoke.export_apk()

    def test_probe_failures_do_not_count_as_missing_exports(self):
        device = Mock()
        for output in ["", "Permission Denial", "Row: 0 sha256=broken"]:
            device.shell.return_value = output
            with self.assertRaisesRegex(RuntimeError, "probe"):
                Smoke(device, None).export_hash()

    def test_settings_restore_original_and_absent_values_on_interrupt(self):
        device = Mock()
        device.shell.side_effect = ["1.15", "null", "", ""]
        with self.assertRaises(KeyboardInterrupt), change_settings(
                device, ("system", "font_scale"), ("global", "always_finish_activities")):
            raise KeyboardInterrupt
        self.assertEqual([call("settings", "delete", "global", "always_finish_activities"),
                          call("settings", "put", "system", "font_scale", "1.15")],
                         device.shell.call_args_list[-2:])

    def test_crash_detection_excludes_production_and_other_processes(self):
        self.assertEqual([], problems(f"Process: {NS}, PID: 42\nANR in {PKG}.other"))
        for line in [f"Process: {PKG}, PID: 42", f"ANR in {PKG}", f"am_crash: [0,42,{PKG},123]",
                     f"am_anr  : [0,42,{PKG},123]"]:
            self.assertEqual([line], problems(line))

    def test_logcat_marker_and_pid_reuse(self):
        device = Mock()
        log = Log(device)
        device.shell.side_effect = lambda *args: log.lines.put(f"I ApkToolHuaSmoke: {args[-1]}\n")
        log.lines.put(f"ANR in {PKG}\n")
        log.mark()
        log.lines.put(f"I am_proc_start: [0,123,10123,{PKG},activity]\n")
        log.lines.put("12:00:01  123  124 D LeakCanary: first\n")
        log.lines.put("I am_proc_start: [0,123,10124,other,activity]\n")
        log.lines.put("12:00:02  123  124 D LeakCanary: other\n")
        self.assertEqual([], log.collect())
        self.assertEqual(["first"], log.leaks)
        log.lines.put(f"ANR in {PKG}\n")
        self.assertEqual([f"ANR in {PKG}"], log.collect())
        self.assertEqual(["first"], log.leaks)

    def test_stream_failure_and_missing_markers_cannot_pass(self):
        log = Log(Mock())
        log.lines.put(None)
        for _ in range(2):
            with self.assertRaisesRegex(RuntimeError, "stream ended"):
                log.collect()
        log.lines = Mock()
        log.lines.get.side_effect = smoke.queue.Empty()
        with self.assertRaisesRegex(RuntimeError, "Lost logcat"):
            log.mark()

    def test_stream_reader_filters_and_stops_the_local_logcat_client(self):
        device = Mock(command=["adb", "-s", "test"])
        log = Log(device)
        with patch("smoke.subprocess.Popen") as open_process:
            process = open_process.return_value.__enter__.return_value
            process.stdout = ["other app\n", f"ANR in {PKG}\n", "I ApkToolHuaSmoke: end\n"]
            process.poll.return_value = None
            with log.stream():
                self.assertEqual(f"ANR in {PKG}\n", log.lines.get(timeout=1))
                self.assertIn("ApkToolHuaSmoke", log.lines.get(timeout=1))
                self.assertIsNone(log.lines.get(timeout=1))
            process.terminate.assert_called_once()
            self.assertNotIn("-c", open_process.call_args.args[0])

    def test_restart_resets_pending_objects_but_does_not_hide_leaks(self):
        watched = "Watching instance of " + NS + ".ui.settings.SettingActivity\n"
        restart = "LeakCanary is running and ready to detect memory leaks.\n"
        pending = "Found 1 object retained, not dumping heap yet (app is visible & < 5 threshold)\n"
        self.assertIsNone(leak_verdict(watched + pending + restart + watched))
        self.assertIsNotNone(leak_verdict(watched + restart))
        self.assertIsNotNone(leak_verdict(watched + restart + watched + pending))
        clean = "HEAP ANALYSIS RESULT\n0 APPLICATION LEAKS\n"
        self.assertIsNone(leak_verdict(watched + "dumping heap now\n" + clean + restart + watched))
        for error in ["dumping heap now", "Analysis in progress", "Failed to dump heap",
                      "HEAP ANALYSIS FAILED", "HEAP ANALYSIS RESULT\n1 APPLICATION LEAKS"]:
            self.assertIsNotNone(leak_verdict(watched + error + "\n" + restart + watched + clean))

    def test_wait_for_the_count_when_a_log_marker_splits_the_heap_result(self):
        start = "LeakCanary is running and ready\nWatching instance of " + NS + ".ui.main.MainActivity\n"
        header = start + "HEAP ANALYSIS RESULT\n"
        self.assertTrue(smoke.heap_pending(header))
        self.assertIsNotNone(leak_verdict(header))
        self.assertFalse(smoke.heap_pending(header + "0 APPLICATION LEAKS\n"))
        self.assertIsNone(leak_verdict(header + "0 APPLICATION LEAKS\n"))
        self.assertIsNotNone(leak_verdict(header + "1 APPLICATION LEAKS\n"))
        self.assertIsNotNone(leak_verdict(header + start + "HEAP ANALYSIS RESULT\n0 APPLICATION LEAKS\n"))

    def test_leak_verdict_requires_a_real_observation_and_all_analyses(self):
        watched = "Watching instance of " + NS + ".ui.settings.SettingActivity\n"
        clean = "HEAP ANALYSIS RESULT\n0 APPLICATION LEAKS\n"
        self.assertIsNone(leak_verdict(watched + clean))
        self.assertIsNone(leak_verdict(watched + "Found 1 object retained\nAll retained objects have been garbage collected"))
        self.assertIsNotNone(leak_verdict(clean))
        for error in ("HEAP ANALYSIS FAILED", "HEAP ANALYSIS RESULT", "Found 2 objects retained",
                      "LeakCanary is currently disabled", "HEAP ANALYSIS RESULT\n1 APPLICATION LEAKS"):
            self.assertIsNotNone(leak_verdict(watched + clean + error))
        self.assertIsNotNone(leak_verdict(watched + "HEAP ANALYSIS RESULT\n1 APPLICATION LEAKS\n" + clean))
