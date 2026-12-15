#!/usr/bin/env python3
"""Verify a production JAR's identity; emit checksum and reproducible provenance, not gameplay claims."""
import argparse
import hashlib
import json
from pathlib import Path
import tomllib
import zipfile


def verify(jar, version, minecraft):
    jar = Path(jar)
    expected = f'snowyrails-{minecraft}-{version}.jar'
    if jar.name != expected:
        raise ValueError(f'Expected {expected}, got {jar.name}')
    with zipfile.ZipFile(jar) as archive:
        names = archive.namelist()
        if len(names) != len(set(names)):
            raise ValueError('Duplicate JAR entries')
        if archive.testzip() is not None:
            raise ValueError('JAR CRC failure')
        for required in ['META-INF/mods.toml', 'pack.mcmeta', 'com/snowyrails/SnowyRailsMod.class']:
            if required not in names:
                raise ValueError('Missing production entry: ' + required)
        if any(n.endswith(('SnowyTerrainGameTests.class', 'CampfireTrackBeaconGameTests.class')) for n in names):
            raise ValueError('GameTest classes leaked into production JAR')
        metadata = archive.read('META-INF/mods.toml').decode('utf-8')
        pack = archive.read('pack.mcmeta').decode('utf-8')
        if '${' in metadata + pack:
            raise ValueError('Unexpanded resource placeholder')
        mods = tomllib.loads(metadata).get('mods', [])
        if len(mods) != 1 or mods[0].get('modId') != 'snowyrails' or mods[0].get('version') != version:
            raise ValueError('Embedded mod identity/version mismatch')
        json.loads(pack)
    with jar.open('rb') as source:
        digest = hashlib.file_digest(source, 'sha256').hexdigest()
    return {'schema': 1, 'jar': jar.name, 'bytes': jar.stat().st_size,
            'sha256': digest,
            'mod_version': version, 'minecraft': minecraft}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    for arg in ['jar', 'version', 'minecraft', 'forge', 'commit', 'run-url']:
        p.add_argument('--' + arg, required=True)
    a = p.parse_args()
    result = verify(a.jar, a.version, a.minecraft)
    result.update(forge_build=a.forge, source_commit=a.commit, workflow_url=a.run_url,
                  verification='JAR identity/structure/CRC; gameplay acceptance is separate')
    jar = Path(a.jar)
    Path(str(jar) + '.sha256').write_text(f"{result['sha256']}  {jar.name}\n")
    Path(str(jar) + '.build.json').write_text(json.dumps(result, indent=2) + '\n')
    print(json.dumps(result, indent=2))

if __name__ == '__main__':
    main()
