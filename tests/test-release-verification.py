from pathlib import Path
import importlib.util
import tempfile
import zipfile
spec=importlib.util.spec_from_file_location('release_verify','tools/verify-release.py');m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
with tempfile.TemporaryDirectory() as tmp:
 jar=Path(tmp)/'snowyrails-1.20.1-9.9.9.jar'
 def make(version='9.9.9',extra=None,missing=False):
  with zipfile.ZipFile(jar,'w') as z:
   z.writestr('META-INF/mods.toml',f'[[mods]]\nmodId="snowyrails"\nversion="{version}"\n')
   z.writestr('pack.mcmeta','{"pack":{"pack_format":15,"description":"fixture"}}')
   if not missing:z.writestr('com/snowyrails/SnowyRailsMod.class',b'fixture-not-bytecode')
   if extra:z.writestr(extra,b'fixture')
 make();result=m.verify(jar,'9.9.9','1.20.1');assert len(result['sha256'])==64 and result['bytes']==jar.stat().st_size
 for options in [{'version':'0.0.0'},{'version':'${mod_version}'},{'missing':True},{'extra':'com/snowyrails/world/gen/SnowyTerrainGameTests.class'}]:
  make(**options)
  try:m.verify(jar,'9.9.9','1.20.1')
  except ValueError:pass
  else:raise AssertionError(options)
 make()
 try:m.verify(jar,'9.9.8','1.20.1')
 except ValueError:pass
 else:raise AssertionError('wrong filename accepted')
print('Release verifier: embedded version/name/required entries/placeholders/test leakage; checksum metadata, synthetic ZIPs only (not Java bytecode verification)')
