"""Index javap declarations once per named Loom snapshot, without loading game classes."""

from contextlib import closing
from pathlib import Path
import re
import sqlite3
import subprocess
import tempfile

LOOKUP = Path('smoke/build/lookup')
CATALOG = Path('gradle/libs.versions.toml')
SNAPSHOT = LOOKUP / CATALOG.name
DATABASE = LOOKUP / 'api.sqlite'


def require_snapshot():
    if not SNAPSHOT.is_file() or SNAPSHOT.read_bytes() != CATALOG.read_bytes():
        raise ValueError('Missing or outdated named dependencies. Run tools/lp prepare.')


def declarations(db, text):
    # javap -p -s emits one unindented type header, and descriptor pairs for declared members.
    rows = []
    for line in text.splitlines():
        if line.endswith('{') and not line.startswith(' '):
            header = re.sub(r'<.*>', '', line)
            owner = re.search(r'\b(?:class|interface) (\S+)', header)[1]
            parent = re.search(r'\bextends ([\w.$]+)', header)
            db.execute('INSERT INTO types VALUES (?, ?, ?)',
                       (owner, owner.rpartition('.')[2], parent[1] if parent else None))
        elif line.startswith('  ') and not line.startswith('   '):
            declaration = line.strip()
        elif line.startswith('    descriptor: '):
            name = declaration.partition('(')[0].rstrip(';').split()[-1]
            if declaration == 'static {};':
                name = '<clinit>'
            elif name == owner:
                name = '<init>'
            rows.append((owner, name, line.split()[1], declaration))
    db.executemany('INSERT INTO members VALUES (?, ?, ?, ?)', rows)


def build_index():
    root = LOOKUP / 'classes'
    names = sorted(str(path.relative_to(root).with_suffix('')).replace('/', '.')
                   for path in root.rglob('*.class'))
    if not names:
        raise ValueError('Named classes missing. Run tools/lp prepare.')
    with tempfile.TemporaryDirectory(dir=LOOKUP) as temp:
        path = Path(temp) / DATABASE.name
        with closing(sqlite3.connect(path)) as db:
            db.executescript('''
                CREATE TABLE types (owner TEXT PRIMARY KEY, simple TEXT, parent TEXT);
                CREATE TABLE members (owner TEXT, name TEXT, descriptor TEXT, declaration TEXT);
            ''')
            for i in range(0, len(names), 600):
                result = subprocess.run(['javap', '-classpath', str(root), '-p', '-s', *names[i:i+600]],
                                        capture_output=True, text=True)
                if result.returncode:
                    raise RuntimeError('javap failed: ' + result.stderr[:600])
                declarations(db, result.stdout)
            if db.execute('SELECT count(*) FROM types').fetchone()[0] != len(names):
                raise RuntimeError('Incomplete javap output; refusing to publish index')
            db.executescript('CREATE INDEX by_type ON types(simple); CREATE INDEX by_owner ON members(owner, name);')
            count = db.execute('SELECT count(*) FROM members').fetchone()[0]
        path.replace(DATABASE)
    return f'{len(names)} types, {count} members'


def index():
    require_snapshot()
    if not DATABASE.exists() or DATABASE.stat().st_mtime_ns < SNAPSHOT.stat().st_mtime_ns:
        build_index()
    return closing(sqlite3.connect(f'file:{DATABASE}?mode=ro', uri=True))


def resolve(db, name):
    column = 'owner' if '.' in name else 'simple'
    owners = [r[0] for r in db.execute(f'SELECT owner FROM types WHERE {column}=? ORDER BY owner', (name,))]
    if not owners:
        raise ValueError(f'No indexed class {name}')
    if len(owners) > 1:
        raise ValueError(f'Ambiguous {name}; qualify one of: {", ".join(owners)}')
    return owners[0]


def members(db, owner, name, parents=False):
    """Return the declaring class too: an inherited method is not a valid injection point here."""
    while owner:
        yield from db.execute('SELECT owner, name, descriptor, declaration FROM members '
                              'WHERE owner=? AND name GLOB ? ORDER BY name, descriptor', (owner, name))
        if not parents:
            break
        row = db.execute('SELECT parent FROM types WHERE owner=?', (owner,)).fetchone()
        owner = row[0] if row else None


def api(args):
    with index() as db:
        for query in args.queries:
            name, _, pattern = query.partition('#')
            owner = resolve(db, name)
            print(owner)
            count = 0
            for source, key, desc, decl in members(db, owner, pattern or '*', args.parents):
                count += 1
                if count <= 12:
                    prefix = '' if source == owner else source.rpartition('.')[2] + ': '
                    print(f'  {prefix}{decl[:200]}  {desc}')
            if not count:
                raise ValueError(f'No match: {query}; try --parents or a quoted wildcard')
            if count > 12:
                print(f'  ... {count - 12} more; narrow with Class#pattern')
