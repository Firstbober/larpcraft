"""Navigation and preflight for this repo's single-target, literal-selector mixins."""

from contextlib import nullcontext
from dataclasses import dataclass
import json
from pathlib import Path
import re

from lp_api import LOOKUP, SNAPSHOT, index, members, resolve


@dataclass
class Mixin:
    module: str
    side: str
    path: Path
    target: str
    selectors: list


def mixins(features=None, smoke=False):
    modules = [Path('core')]
    modules.extend(p.parent for p in sorted(Path('features').glob('*/build.gradle.kts'))
                   if features is None or p.parent.name in features)
    if smoke:
        modules.append(Path('smoke'))
    for module in modules:
        main = module / 'src/main'
        resources = main / 'resources'
        metadata = json.loads((resources / 'fabric.mod.json').read_text())
        for entry in metadata.get('mixins', []):
            manifest = resources / (entry if isinstance(entry, str) else entry['config'])
            config = json.loads(manifest.read_text())
            for group in ('mixins', 'client', 'server'):
                for name in config.get(group, []):
                    qualified = config['package'] + '.' + name
                    path = main / 'java' / (qualified.replace('.', '/') + '.java')
                    if not path.is_file():
                        raise ValueError(f'{manifest}: missing {path}')
                    text = path.read_text()
                    if not re.search(r'(?m)^package\s+' + re.escape(qualified.rpartition('.')[0]) + r'\s*;', text):
                        raise ValueError(f'{path}: wrong package for {qualified}')
                    match = re.search(r'@Mixin\(\s*(?:value\s*=\s*)?([\w.]+)\.class', text)
                    target = match[1] if match else ''
                    imports = {s.rpartition('.')[2]: s for s in re.findall(r'(?m)^import ([\w.]+);', text)}
                    selectors = []
                    for m in re.finditer(r'\bmethod\s*=\s*"([^"]+)"|@Accessor\("(\w+)"\)|'
                                         r'@Shadow\s+(?:@\w+\s+)*[\w\s.$<>\[\],?]+?\s+(\w+)\s*;', text):
                        kind = 'method' if m[1] else 'field'
                        selectors.append((kind, m[1] or m[2] or m[3], 1 + text.count('\n', 0, m.start())))
                    yield Mixin(module.name, 'common' if group == 'mixins' else group, path,
                                imports.get(target, target), selectors)


def added_by_dependency_mixin(target, key):
    """True when a mod's mixin declares `key` on `target`: such a method is a real injection target that the
    vanilla-only index cannot see. Searches the decompiled dependency mixins in the lookup snapshot."""
    simple = target.rpartition('.')[2]
    for path in (LOOKUP / 'sources').rglob('*.java'):
        if not path.name.endswith('Mixin.java') and 'mixin' not in path.parts:
            continue
        try:
            text = path.read_text(errors='replace')
        except OSError:
            continue
        if f'@Mixin({simple}.class)' in text and re.search(r'\b' + re.escape(key) + r'\s*\(', text):
            return True
    return False


def check_selector(db, target, kind, selector):
    key, _, _ = selector.partition('(')
    def matches(row):
        desc = row[2]
        if kind == 'field':
            return not desc.startswith('(')
        return desc.startswith('(') and (selector == key or selector == key + desc)

    candidates = list(members(db, target, key))
    if any(map(matches, candidates)):
        return
    inherited = next((r[0] for r in members(db, target, key, True) if matches(r)), None)
    hint = f'declared by {inherited}' if inherited else 'available: ' + ', '.join(r[2] for r in candidates)
    if kind == 'method' and not candidates and added_by_dependency_mixin(target, key):
        return None
    if not inherited and not candidates:
        hint = f'try tools/lp api --parents \'{target}#*{key}*\''
    return f'{target} has no declared {kind} {selector}; {hint}'


def check(features=None, *, preflight=False):
    # First-time smoke runs don't require decompiling Minecraft. Never silently use a stale snapshot.
    source_only = preflight and not SNAPSHOT.exists()
    count = checked = 0
    errors = []
    skipped = set()
    with (nullcontext() if source_only else index()) as db:
        for mixin in mixins(features, smoke=True):
            count += 1
            if not mixin.target:
                skipped.add(mixin.path.name)
                continue
            if db is None:
                continue
            try:
                target = resolve(db, mixin.target)
            except ValueError as exc:
                errors.append(f'{mixin.path}: {exc}')
                continue
            for kind, selector, line in mixin.selectors:
                checked += 1
                if problem := check_selector(db, target, kind, selector):
                    errors.append(f'{mixin.path}:{line}: {problem}')
    if errors:
        raise ValueError(f'{len(errors)} mixin problem(s):\n' + '\n'.join(errors[:6]))
    if skipped:
        print('Manual target review: ' + ', '.join(sorted(skipped)))
    if source_only:
        print('Mixin manifests only; run tools/lp prepare for descriptor checks.')
    elif not preflight:
        print(f'OK: {count} registered mixins, {checked} literal selectors. Injection sites still need runtime checks.')
