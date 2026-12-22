import asyncio
import os
import sqlite3
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

import lp_api
import lp_context
import lp_mixins
import lp_smoke


class WorkflowEdgeTests(unittest.TestCase):
    def test_selector_requires_declared_exact_overload(self):
        db = sqlite3.connect(':memory:')
        self.addCleanup(db.close)
        db.executescript('''
            CREATE TABLE types (owner TEXT, simple TEXT, parent TEXT);
            CREATE TABLE members (owner TEXT, name TEXT, descriptor TEXT, declaration TEXT);
            INSERT INTO types VALUES ('demo.Base', 'Base', NULL), ('demo.Child', 'Child', 'demo.Base');
            INSERT INTO members VALUES
                ('demo.Base', 'load', '(I)V', 'load(int)'),
                ('demo.Child', 'load', '(Ljava/lang/String;)V', 'load(String)');
        ''')
        inherited = lp_mixins.check_selector(db, 'demo.Child', 'method', 'load(I)V')
        wrong = lp_mixins.check_selector(db, 'demo.Child', 'method', 'load(Z)V')
        self.assertIn('declared by demo.Base', inherited)
        self.assertIn('no declared method load(Z)V', wrong)
        self.assertIsNone(lp_mixins.check_selector(
            db, 'demo.Child', 'method', 'load(Ljava/lang/String;)V'))

    def test_bad_manifest_path_stops_smoke_before_launch(self):
        previous = os.getcwd()
        with tempfile.TemporaryDirectory() as root:
            try:
                os.chdir(root)
                resources = Path('core/src/main/resources')
                resources.mkdir(parents=True)
                (resources / 'fabric.mod.json').write_text('{"mixins": ["missing.json"]}')
                with patch('lp_smoke.scenario') as launch:
                    with self.assertRaises(FileNotFoundError):
                        lp_smoke.run(SimpleNamespace(mode='server'))
                    launch.assert_not_called()
            finally:
                os.chdir(previous)

    def test_diagnostic_selects_actionable_failure_before_gradle_footer(self):
        with tempfile.TemporaryDirectory() as root:
            log = Path(root) / 'run.log'
            for marker in ('src/BadMixin.java:17: error: invalid target',
                           'LARPCRAFT-SMOKE: FAIL'):
                with self.subTest(marker=marker):
                    log.write_text(f'Gradle task failed\n{marker}\n* What went wrong: build failed\nBUILD FAILED\n')
                    result = lp_smoke.diagnostic(log)
                    self.assertIn(marker, result)
                    self.assertNotIn('BUILD FAILED', result)

    def test_terminal_class_load_error_fails_hung_smoke_with_context(self):
        async def run():
            reader = asyncio.StreamReader()
            reader.feed_data(
                b'[main/WARN] recoverable NoClassDefFoundError mention\n'
                b'[main/ERROR] Log4j Queue is full\n'
                b'[Render thread] java.lang.NoClassDefFoundError: com/firstbober/larpcraft/creative/client/CreativeInventoryScreen\n'
                b'\tat knot//net.minecraft.client.Minecraft.handler$zze000$larpcraft-smoke$larpcraft$keepSmokeWorldRunning(Minecraft.java:2666)\n')
            process = SimpleNamespace(pid=123456, returncode=None, stdout=reader)

            async def wait():
                process.returncode = -15
                return process.returncode

            process.wait = wait

            async def create_process(*args, **kwargs):
                return process

            with patch('lp_smoke.asyncio.create_subprocess_exec', new=create_process), \
                    patch('lp_smoke.os.killpg', side_effect=ProcessLookupError):
                with self.assertRaisesRegex(RuntimeError, 'com/firstbober/larpcraft/creative/client/CreativeInventoryScreen') as raised:
                    await asyncio.wait_for(
                        lp_smoke.drive(['game'], {}, Path(root) / 'client.log', set(), asyncio.Event()), timeout=2)
                self.assertIn('Minecraft.java:2666', str(raised.exception))
                self.assertNotIn('Log4j Queue', str(raised.exception))

        with tempfile.TemporaryDirectory() as root:
            asyncio.run(run())

    def test_stale_catalog_snapshot_is_rejected(self):
        with tempfile.TemporaryDirectory() as root:
            catalog, snapshot = Path(root) / 'catalog.toml', Path(root) / 'snapshot.toml'
            catalog.write_text('current')
            snapshot.write_text('stale')
            with patch.object(lp_api, 'CATALOG', catalog), patch.object(lp_api, 'SNAPSHOT', snapshot):
                with self.assertRaisesRegex(ValueError, 'outdated'):
                    lp_api.require_snapshot()

    def test_invalid_checkpoint_update_preserves_previous_file(self):
        with tempfile.TemporaryDirectory() as root:
            handoffs = Path(root)
            checkpoint = handoffs / 'feature.txt'
            checkpoint.write_text('State: prior\nEvidence: prior\nNext: prior\n')
            args = SimpleNamespace(feature='feature', state='new', evidence='', next='next')
            with patch.object(lp_context, 'HANDOFFS', handoffs):
                with self.assertRaises(ValueError):
                    lp_context.checkpoint(args)
            self.assertEqual(checkpoint.read_text(), 'State: prior\nEvidence: prior\nNext: prior\n')
