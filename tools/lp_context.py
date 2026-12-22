"""Build small, line-addressable work packets from the spec and live production hooks."""

from contextlib import redirect_stdout
from io import StringIO
from pathlib import Path
import re

from lp_api import DATABASE, index, members, resolve
from lp_mixins import mixins

HANDOFFS = Path('.gradle/larpcraft/handoffs')


def checkpoint(args):
    path = HANDOFFS / (args.feature + '.txt')
    fields = {'State': args.state, 'Evidence': args.evidence, 'Next': args.next}
    if not any(fields.values()):
        if not path.exists():
            raise ValueError(f'No local checkpoint for {args.feature}')
        print(path.read_text(), end='')
        return
    if not all(value and value.strip() and len(value) <= 300 for value in fields.values()):
        raise ValueError('Provide --state, --evidence and --next together (1–300 characters each)')
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(''.join(f'{key}: {" ".join(value.splitlines())}\n' for key, value in fields.items()))
    print(f'Local handoff: {path}. Start a fresh session with tools/lp brief {args.feature}.')


def numbers(value):
    result = set()
    for part in value.split(','):
        match = re.fullmatch(r'\s*(\d+)(?:[-–](\d+))?\s*', part)
        if not match:
            raise ValueError(f'Expected comma-separated numbers or ranges, got {part!r}')
        first, last = int(match[1]), int(match[2] or match[1])
        if not 1 <= first <= last <= 999:
            raise ValueError(f'Invalid range: {part}')
        result.update(range(first, last + 1))
    return result


def slice_spec(lines, rules, checks):
    wanted = {'Behaviour': rules, 'Acceptance': checks}
    found = {key: set() for key in wanted}
    references = set()
    section = ''
    for i, line in enumerate(lines, 1):
        if line.startswith('## '):
            section = line.split()[1]
        if section in wanted and (m := re.match(r'(\d+)\. ', line)) and int(m[1]) in wanted[section]:
            found[section].add(int(m[1]))
            print(f'{section} L{i}: {line}')
        if section == 'Target' and rules and (m := re.match(r'\|\s*([^|]*)\|([^|]+)\|', line)):
            try:
                selected = numbers(m[1]) & rules
            except ValueError:
                continue
            if not selected:
                continue
            print(f'Hook L{i}: {m[2].strip()}')
            owner = None
            for name, member in re.findall(r'(\w*)#([\w$]+|<init>)', m[2]):
                owner = name or owner
                if owner:
                    references.add((owner, member))
    for key in wanted:
        if missing := wanted[key] - found[key]:
            raise ValueError(f'{key} not found: {sorted(missing)}')
    return references


def _render_brief(args):
    spec = Path('docs/features') / (args.feature + '.md')
    lines = spec.read_text().splitlines()
    print(spec)
    path = HANDOFFS / (args.feature + '.txt')
    if path.exists():
        print('Local checkpoint (not current verification):')
        print(path.read_text(), end='')
    focused = args.rules or args.checks
    if focused:
        refs = slice_spec(lines, numbers(args.rules) if args.rules else set(),
                          numbers(args.checks) if args.checks else set())
    else:
        headings = [(i, s[3:]) for i, s in enumerate(lines, 1) if s.startswith('## ')]
        for (start, name), end in zip(headings, [i - 1 for i, _ in headings[1:]] + [len(lines)]):
            print(f'  {start}-{end} {name}')
        for module in (Path('core'), Path('features') / args.feature):
            for tree in ('main', 'test'):
                base = module / 'src' / tree / 'java/com/firstbober/larpcraft' / module.name
                files = sorted(str(p.relative_to(base).with_suffix('')) for p in base.rglob('*.java')
                               if 'mixin' not in p.parts)
                if files:
                    print(f'{module} {tree}: {", ".join(files)}')
    for mixin in mixins():
        owner = mixin.target.rpartition('.')[2] or '?'
        hooks = [f'{key.partition("(")[0]}:{line}' for _, key, line in mixin.selectors
                 if not focused or (owner, key.partition('(')[0]) in refs]
        if focused and not hooks:
            continue
        print(f'  {mixin.module}/{mixin.side} {owner} {mixin.path.name} {", ".join(hooks) or "inspect manually"}')
    if focused and refs and DATABASE.exists():
        with index() as db:
            for name, key in sorted(refs):
                try:
                    owner = resolve(db, name)
                except ValueError:
                    print(f'  {name}#{key}: qualify or check mapping')
                    continue
                declared = [r[2] for r in members(db, owner, key)]
                print(f'  {name}#{key} {", ".join(declared) or "not declared; check --parents"}')


def brief(args):
    if not (args.rules or args.checks):
        return _render_brief(args)

    output = StringIO()
    try:
        with redirect_stdout(output):
            _render_brief(args)
    except Exception:
        print(output.getvalue(), end='')
        raise

    packet = output.getvalue()
    if len(packet) <= 3500:
        print(packet, end='')
        return

    path = Path('.gradle/larpcraft/briefs') / f'{args.feature}.txt'
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(packet)

    notice = f'\n[Focused brief truncated; complete packet: {path}]\n'
    budget = 3500 - len(notice)
    kept = []
    used = 0
    for line in packet.splitlines(keepends=True):
        if used + len(line) > budget:
            if not kept and budget > 1:
                kept.append(line[:budget - 2].rstrip() + '…\n')
            break
        kept.append(line)
        used += len(line)
    print(''.join(kept).rstrip() + notice, end='')


def register(commands):
    features = sorted(p.stem for p in Path('docs/features').glob('*.md'))
    overview = commands.add_parser('brief', help='spec ranges and hook owners, or a scoped work packet')
    overview.add_argument('feature', choices=features)
    overview.add_argument('--rules', help='behaviour numbers, e.g. 1,3-4; includes related hooks')
    overview.add_argument('--checks', help='acceptance numbers, independent of rule numbers')
    overview.set_defaults(run=brief)
    handoff = commands.add_parser('checkpoint', help='read or replace the local milestone handoff')
    handoff.add_argument('feature', choices=features)
    for field in ('state', 'evidence', 'next'):
        handoff.add_argument('--' + field)
    handoff.set_defaults(run=checkpoint)
