"""Run the existing Loom smokes in isolated directories. The game owns the assertions."""

import asyncio
import os
from pathlib import Path
import re
import signal
import socket
import tempfile

import lp_mixins


SERVER_READY = 'LARPCRAFT-SMOKE: OK'
CLIENT_READY = 'LARPCRAFT-CLIENT-SMOKE: OK'
# One singleplayer verdict per jar, in the order the scenarios chain (MinecraftSmokeMixin).
GAMEPLAY = {
    'sprint': 'LARPCRAFT-GAMEPLAY-SMOKE: PASS',
    'hunger': 'LARPCRAFT-HUNGER-SMOKE: PASS',
    'creative': 'LARPCRAFT-CREATIVE-SMOKE: PASS',
    'blocks': 'LARPCRAFT-BLOCKS-SMOKE: PASS',
    'food': 'LARPCRAFT-FOOD-SMOKE: PASS',
    'biomes': 'LARPCRAFT-BIOMES-SMOKE: PASS',
    'mobs': 'LARPCRAFT-MOBS-SMOKE: PASS',
    'structures': 'LARPCRAFT-STRUCTURES-SMOKE: PASS',
}
LEGACY_LOOPBACK = ('sprint', 'hunger', 'creative')
# The other jars' loopback scenarios run one pair each; these are the companion jars each one can use.
LOOPBACK_COMPANIONS = {
    'food': ['blocks'],
    'blocks': [],
    'biomes': [],
    'mobs': ['blocks'],
    'structures': ['blocks', 'mobs', 'food'],
}
# A loopback run expects '<prefix>: <SERVER|CLIENT> OK' on each side for every selected jar, in chain order.
LOOPBACK = {
    'sprint': 'LARPCRAFT-MULTIPLAYER-SMOKE',
    'hunger': 'LARPCRAFT-HUNGER-SMOKE',
    'creative': 'LARPCRAFT-CREATIVE-SMOKE',
    'blocks': 'LARPCRAFT-BLOCKS-MULTIPLAYER',
    'food': 'LARPCRAFT-FOOD-MULTIPLAYER',
    'biomes': 'LARPCRAFT-BIOMES-MULTIPLAYER',
    'mobs': 'LARPCRAFT-MOBS-MULTIPLAYER',
    'structures': 'LARPCRAFT-STRUCTURES-MULTIPLAYER',
}
# Toggle pairs (smoke/.../ToggleMultiplayerServerSmoke): the legacy trio off on both sides, then a client
# whose toggle set differs from the server's. Each expects 'LARPCRAFT-TOGGLE: SERVER|CLIENT OK'.
TOGGLE_SCENARIOS = ('legacy-off', 'toggle-mismatch')
VERDICT = re.compile(r'\bLARPCRAFT-[A-Z]+(?:-[A-Z]+)*: (?:(?:SERVER|CLIENT) )?(?:OK|PASS|FAIL|TIMEOUT)\b')
TERMINAL_ERROR = re.compile(r'\b(?:java\.lang\.)?NoClassDefFoundError\b|\bMixinApplyError\b')
PROJECT_FRAME = re.compile(
    r'\bat (?:\S+/)?(?:dev\.larpcraft\.[\w.$]+|[\w.$-]*handler\$[\w$-]*\$larpcraft(?:-[\w.-]+)?\$[\w$-]+)'
    r'\([^)]*\.java:\d+\)'
)


def is_terminal_error(line):
    return bool(TERMINAL_ERROR.search(line)) and not re.search(r'\bWARN(?:ING)?\b', line, re.IGNORECASE)


def register(commands):
    report = commands.add_parser('diagnose', help='extract the first useful failure from a saved log or smoke run')
    report.add_argument('path', type=Path)
    report.set_defaults(run=diagnose)
    parser = commands.add_parser('smoke', help='run isolated Minecraft smoke checks')
    modes = parser.add_subparsers(dest='mode', required=True)
    for side in ('server', 'client'):
        child = modes.add_parser(side, help=f'{side} boot (default: all features)')
        child.add_argument('features', nargs='?', help='comma-separated names, or core for no features')
    modes.add_parser('food', help='sprint gameplay with the stand-in food provider')
    multiplayer = modes.add_parser('multiplayer', help='loopback pair with all features or a selected feature set')
    multiplayer.add_argument('features', nargs='?', help='comma-separated names, or core for no features')
    modes.add_parser('toggles', help='each jar off in a server boot, matching and mismatched loopback toggles, '
                                     'and warning-and-load on a saved world')
    parser.set_defaults(run=run)


def run(args):
    if args.mode == 'food':
        features = ['sprint']
    else:
        features = None  # No selection lets the Gradle convention pick every jar.
        selection = getattr(args, 'features', None)
        if selection is not None:
            features = [] if selection == 'core' else [s.strip() for s in selection.split(',')]
            known = {p.parent.name for p in Path('features').glob('*/build.gradle.kts')}
            if set(features) - known or len(set(features)) != len(features):
                raise ValueError(f'Choose distinct features from {sorted(known)}, or core')

    if args.mode == 'multiplayer' and features == []:
        raise ValueError('multiplayer needs a jar with a loopback scenario; core alone has none')
    lp_mixins.check(features, preflight=True)
    parent = Path('smoke/build/larpcraft-smoke')
    parent.mkdir(parents=True, exist_ok=True)
    root = Path(tempfile.mkdtemp(prefix=args.mode + '-', dir=parent))
    print(f'{root}/ (server.log or client.log; client/screenshots/)', flush=True)
    try:
        asyncio.run(scenario(root, args.mode, features))
    except TimeoutError:
        raise RuntimeError(f'Smoke timed out; see {root}\n{report_logs(root)}') from None
    except (KeyboardInterrupt, asyncio.CancelledError):
        raise RuntimeError(f'Smoke interrupted; see {root}') from None


def loopback_groups(selected):
    """One server and client pair per scenario: sprint, hunger and creative share their legacy chain, and every
    other selected jar gets its own pair with the companion jars its scenario can use."""
    groups = []
    if any(feature in LEGACY_LOOPBACK for feature in selected):
        groups.append(('legacy', [feature for feature in selected if feature in LEGACY_LOOPBACK]))
    for feature in selected:
        if feature in LOOPBACK_COMPANIONS:
            groups.append((feature, [feature] + LOOPBACK_COMPANIONS[feature]))
    return groups


async def scenario(root, mode, features):
    asyncio.get_running_loop().add_signal_handler(signal.SIGTERM, asyncio.current_task().cancel)
    if mode == 'toggles':
        # Exercise a worldgen-only difference and differences that would otherwise break registry sync.
        for mismatch in (['structures'], ['blocks', 'creative']):
            directory = root / ('mismatch-' + '-'.join(mismatch))
            directory.mkdir()
            await run_pair(directory, 'multiplayer', mismatch, 'toggle-mismatch',
                           off={'client': set(mismatch)})
        trio = list(LEGACY_LOOPBACK)
        directory = root / 'legacy-off'
        directory.mkdir()
        await run_pair(directory, 'multiplayer', trio, 'legacy-off',
                       off={'server': set(trio), 'client': set(trio)})
        await world_toggle_reload(root)
        every = list(GAMEPLAY)
        for jar in every:
            directory = root / f'off-{jar}'
            directory.mkdir()
            await run_pair(directory, 'server', every, None, off={'server': {jar}})
        return
    if mode == 'multiplayer':
        for name, group in loopback_groups(features if features is not None else list(GAMEPLAY)):
            directory = root / name
            directory.mkdir()
            await run_pair(directory, mode, group, name)
        return
    await run_pair(root, mode, features, None)


async def world_toggle_reload(root):
    """Reopen the same saved world, including after an off boot has saved it."""
    previous = None
    for name, jars, off, expected in (
        ('enabled', ['sprint'], None, None),
        ('disabled', ['sprint'], {'server': {'sprint'}}, 'disabled now: [larpcraft-sprint]'),
        ('missing', [], None, 'not installed now: [larpcraft-sprint]'),
        ('restored', ['sprint'], None, None),
    ):
        directory = root / f'world-{name}'
        directory.mkdir()
        await run_pair(directory, 'server', jars, None, off=off, saved_world=previous)
        log = directory / 'server.log'
        with log.open(errors='replace') as stream:
            warnings = [line.strip() for line in stream if 'This world was saved with Larpcraft features' in line]
        if (expected is None and warnings) or (expected is not None and
                                               not any(expected in line for line in warnings)):
            raise RuntimeError(f'{log}: expected saved-world warning {expected!r}, got {warnings}')
        previous = directory / 'server/world'
        if not (previous / 'level.dat').is_file():
            raise RuntimeError(f'{previous}: headless smoke did not save its world')
        print(f'LARPCRAFT-WORLD: SERVER OK state={name}', flush=True)


async def run_pair(root, mode, features, scenario_name, off=None, saved_world=None):
    """Isolate a run; optionally carry a previously saved world into its server directory."""
    off = {side: set(jars) for side, jars in (off or {}).items()}
    pair = mode == 'multiplayer'
    toggle_pair = scenario_name in TOGGLE_SCENARIOS
    ready = asyncio.Event()
    env = {k: v for k, v in os.environ.items() if not k.startswith('LARPCRAFT_SMOKE_')}
    if scenario_name is not None:
        env['LARPCRAFT_SMOKE_SCENARIO'] = scenario_name
    jobs = []
    if mode in ('server', 'multiplayer'):
        # Never boot the user's world or open an offline server on a public interface.
        with socket.socket() as sock:
            sock.bind(('127.0.0.1', 0))
            port = sock.getsockname()[1]
        server = root / 'server'
        server.mkdir()
        if saved_world is not None:
            saved_world.rename(server / 'world')
        # The structures fixture is laid out for seed 0; the file's own seed (1) serves every other run.
        world_seed = 0 if 'structures' in (features if features is not None else GAMEPLAY) else 1
        seed = Path('smoke/run/server.properties').read_text()
        (server / 'server.properties').write_text(seed + f'\nserver-ip=127.0.0.1\nserver-port={port}\nlevel-seed={world_seed}\n')
        if pair:
            env.update(LARPCRAFT_SMOKE_MULTIPLAYER=str(port), LARPCRAFT_SMOKE_EXPECTED_FOOD='13')
            for side, threshold in [('server', 13), ('client', 6)]:
                config = root / side / 'config/larpcraft-sprint/config.yml'
                config.parent.mkdir(parents=True)
                config.write_text('client:\n  toggleSprint: false\n  doubleTapWindow: 7\n  fovEffectScale: 1.0\n'
                                  f'gameplay:\n  minFoodToSprint: {threshold}\n  sprintExhaustion: 0.1\n  sprintJumpExhaustion: 0.2\n')
        jobs.append('server')
    if mode != 'server':
        jobs.append('client')

    async def launch(side):
        client = side == 'client'
        if client and pair:
            await ready.wait()  # The mod's 100-tick assertion, not the vanilla startup banner.
        directory = root / side
        directory.mkdir(exist_ok=True)
        cmd = ['xvfb-run', '-a'] if client else []
        cmd += ['./gradlew', '--console=plain', f'-Plarpcraft.smokeRunDirectory={directory.resolve()}',
                f'-Plarpcraft.smokeFood={str(mode == "food").lower()}', f':smoke:runSmoke{side.title()}']
        if features is not None:
            cmd.append('-Plarpcraft.features=' + ','.join(features))
        if os.environ.get('LARPCRAFT_SMOKE_WIP'):
            cmd.append('-Plarpcraft.smokeWip=' + os.environ['LARPCRAFT_SMOKE_WIP'])
        expected = {CLIENT_READY if client else SERVER_READY}
        side_env = dict(env)
        for jar in sorted(off.get(side, ())):
            # GCAPI merges the file over its defaults; the toggle is the only entry the run needs to set.
            config = directory / f'config/larpcraft-{jar}/config.yml'
            config.parent.mkdir(parents=True, exist_ok=True)
            config.write_text((config.read_text() if config.exists() else '') + 'feature:\n  enabled: false\n')
        if off.get(side):
            side_env['LARPCRAFT_SMOKE_OFF'] = ','.join(sorted('larpcraft-' + jar for jar in off[side]))
        # Every selected jar that has a scenario prints its verdict; no selection means every jar.
        selected = features if features is not None else list(GAMEPLAY)
        if toggle_pair:
            expected.add(f'LARPCRAFT-TOGGLE: {side.upper()} OK')
        elif pair:
            # A pair plays one scenario: the legacy chain's jars, or the pair's own jar (companions stay silent).
            if scenario_name == 'legacy':
                expected.update(f'{LOOPBACK[feature]}: {side.upper()} OK' for feature in selected if feature in LEGACY_LOOPBACK)
            else:
                expected.add(f'{LOOPBACK[scenario_name]}: {side.upper()} OK')
        elif client:
            expected.update(GAMEPLAY[feature] for feature in selected if feature in GAMEPLAY)
        if not client and 'structures' in selected:
            expected.add('LARPCRAFT-STRUCTURES-SERVER: OK')
        await drive(cmd, side_env, root / f'{side}.log', expected, ready)

    async with asyncio.timeout(420):
        await asyncio.gather(*(launch(side) for side in jobs))


def diagnostic(path):
    """Prefer fatal class or mixin errors and their relevant stack frame over log noise."""
    first = cause = frame = fatal = fatal_frame = compile_error = last = None
    with path.open(errors='replace') as stream:
        for i, raw in enumerate(stream, 1):
            line = raw.strip()
            if not line:
                continue
            entry = f'{path}:{i}: {line[:360]}'
            if (match := VERDICT.search(line)) and match.group().endswith(('FAIL', 'TIMEOUT')):
                return entry
            if not compile_error and re.search(
                    r'\.java:\d+: error:|^e: |Invalid(?:Injection|Mixin)Exception|Mixin apply .*failed', line):
                compile_error = entry
            if is_terminal_error(line) and not fatal:
                fatal = entry
            if fatal and not fatal_frame and PROJECT_FRAME.search(line):
                fatal_frame = entry
            if 'Caused by:' in line and not cause:
                cause = entry
            if not first and re.search(r'Exception[: ]|Error: |Bad packet id|\bERROR\b|^\* What went wrong:', line):
                first = entry
            if (first or cause) and not frame and PROJECT_FRAME.search(line):
                frame = entry
            last = entry
    if fatal:
        return '\n'.join(x for x in (fatal, fatal_frame) if x)
    if compile_error:
        return compile_error
    if first or cause:
        return '\n'.join(dict.fromkeys(x for x in (first, cause, frame) if x))
    return 'No failure marker. Last line: ' + (last or f'{path}: empty log')


def report_logs(path):
    if path.is_file():
        return diagnostic(path)
    logs = sorted(path.glob('*.log'))
    if not logs:
        raise ValueError(f'No logs at {path}')
    return '\n'.join(diagnostic(log) for log in logs)


def diagnose(args):
    print(report_logs(args.path))


async def drive(cmd, env, path, expected, ready):
    warned = False
    failed = False
    terminal_error = False
    with path.open('wb') as log:
        process = await asyncio.create_subprocess_exec(*cmd, env=env, stdout=asyncio.subprocess.PIPE,
                                                       stderr=asyncio.subprocess.STDOUT, start_new_session=True)
        try:
            async for raw in process.stdout:
                # Flushed line by line: a stalled run can be diagnosed from its log while it is still alive.
                log.write(raw)
                log.flush()
                line = raw.decode(errors='replace').strip()
                if match := VERDICT.search(line):
                    marker = match.group()
                    print(line[match.start():][:700], flush=True)
                    expected.discard(marker)
                    failed |= marker.endswith(('FAIL', 'TIMEOUT'))
                    if marker == SERVER_READY:
                        ready.set()
                if 'Bad packet id' in line and not warned:
                    print(f'{path.stem} warning: {line[:240]}', flush=True)
                    warned = True
                if is_terminal_error(line):
                    terminal_error = failed = True
                    # Capture the useful frame if it follows immediately, but do not
                    # leave a failed JVM running when the remaining output stalls.
                    try:
                        async with asyncio.timeout(1):
                            while context := await process.stdout.readline():
                                log.write(context)
                                log.flush()
                                if PROJECT_FRAME.search(context.decode(errors='replace')):
                                    break
                    except TimeoutError:
                        pass
                    break
            if not terminal_error:
                status = await process.wait()
        finally:
            if process.returncode is None:
                try:
                    os.killpg(process.pid, signal.SIGTERM)
                    await asyncio.wait_for(process.wait(), 5)
                except TimeoutError:
                    os.killpg(process.pid, signal.SIGKILL)
                    await process.wait()
                except ProcessLookupError:
                    await process.wait()
    if terminal_error:
        status = process.returncode
    if terminal_error or status or failed or expected:
        raise RuntimeError(f'{path}: exit={status}, failed={failed}, missing={sorted(expected)}\n{diagnostic(path)}')
