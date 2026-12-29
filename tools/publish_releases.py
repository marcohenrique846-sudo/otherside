"""Puts the jars of F:/Mod/libs on the repository's Releases page on GitHub, one release per version, with that version's section of the
changelog. It only sends what is not there yet, so it can be run again at any time (after each new version, once pushed).

    python tools/publish_releases.py [version...]        (from the root; needs the GitHub CLI, `gh`, signed in)

Jars never go into the repository's history itself. Versions older than the repository are tagged on its first commit, and say so.
"""
import json
import os
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor

LIBS = 'F:/Mod/libs'


def run(*args):
    done = subprocess.run(args, capture_output=True, text=True, encoding='utf-8')
    if done.returncode:
        raise RuntimeError(done.stderr.strip())
    return done.stdout


def order(version):
    return tuple(int(n) for n in version.split('.'))


def commits():
    """The commit each version was sent in."""
    found = {}
    for commit in run('git', 'log', '--reverse', '--format=%H', 'origin/main', '--', 'gradle.properties').split():
        m = re.search(r'^mod_version=(\S+)', run('git', 'show', commit + ':gradle.properties'), re.M)
        if m:
            found[m[1]] = commit
    return found


def notes():
    text = open('changelog.md', encoding='utf-8').read()
    return {m[1]: re.sub(r'\n---\s*$', '', m[2].strip()).strip()
            for m in re.finditer(r'^#+ \[?v?(\d+\.\d+\.\d+)\]?[^\n]*\n(.*?)(?=^#+ \[?v?\d+\.\d+\.\d+|\Z)', text, re.M | re.S)}


def main():
    jars = {m[1]: os.path.join(LIBS, f).replace('\\', '/') for f in os.listdir(LIBS) if (m := re.fullmatch(r'otherside-(\d+\.\d+\.\d+)\.jar', f))}
    there = {}
    for page in json.loads(run('gh', 'api', '--paginate', '--slurp', 'repos/{owner}/{repo}/releases?per_page=100')):
        for r in page:
            there[r['tag_name']] = {a['name']: a['size'] for a in r['assets'] if a['state'] == 'uploaded'}
    sent, texts = commits(), notes()
    newest = max(jars, key=order)
    wanted = [v for v in sorted(jars, key=order, reverse=True) if not sys.argv[1:] or v in sys.argv[1:]]

    def publish(version):
        jar, tag, name = jars[version], 'v' + version, os.path.basename(jars[version])
        size = os.path.getsize(jar)
        if there.get(tag, {}).get(name) == size:
            return None
        try:
            if tag not in there:
                body = texts.get(version, 'As mudanças desta versão estão reunidas nas notas da 1.30.0.' if (1, 18, 0) < order(version) < (1, 30, 0)
                                 else 'Sem notas no changelog para esta versão.')[:120000]
                commit = sent.get(version)
                if commit is None:
                    commit = sent[min((v for v in sent if order(v) > order(version)), key=order)]
                    body += '\n\n> Esta versão é mais antiga que o repositório: o jar é o original, mas o código-fonte desta página é o da primeira versão enviada depois dela.'
                with tempfile.NamedTemporaryFile('w', suffix='.md', delete=False, encoding='utf-8') as f:
                    f.write(body)
                try:
                    run('gh', 'release', 'create', tag, jar, '--target', commit, '--title', 'Other Side ' + version, '--notes-file', f.name,
                        '--latest=' + ('true' if version == newest else 'false'))
                finally:
                    os.unlink(f.name)
            else:
                run('gh', 'release', 'upload', tag, jar, '--clobber')
            print('ok', version, flush=True)
            return True
        except RuntimeError as e:
            print('FALHOU', version, str(e)[:300], flush=True)
            return False

    with ThreadPoolExecutor(3) as pool:
        done = list(pool.map(publish, wanted))
    print('enviados', done.count(True), 'ja estavam', done.count(None), 'falharam', done.count(False))
    sys.exit(1 if False in done else 0)


if __name__ == '__main__':
    main()
