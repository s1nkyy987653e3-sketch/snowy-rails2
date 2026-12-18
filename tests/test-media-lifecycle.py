from pathlib import Path
r=Path('src/main/java/com/snowyrails')
life=(r/'client/audio/ClientMediaLifecycle.java').read_text()
for token in ['value = Dist.CLIENT','instanceof ClientLevel','ClientRadioManager.stopAllLocal()','ClientTvManager.stopAllLocal()','TvScreenState.clearSessionCache()','ClientRadioManager.pruneStopped()','ClientTvManager.pruneRemoved()']:assert token in life,token
screen=(r/'client/tv/TvScreenState.java').read_text()
for token in ['MediaGeneration generation','generation.next()','decodeTask.cancel(true)','asset = null','channelKey = ""','mc.execute(() ->','generation.close()','texture.close()','WeightedMediaCache<>(12,64L*1024*1024']:
 assert token in screen,token
assert screen.count('generation.isCurrent(ticket)')>=3
assert 'decodeQueued' not in screen
assert screen.index('if (same) return;')<screen.index('generation.next()')
assert screen.index('generation.close()')<screen.index('texture.close()')
for name in ['TrainRadioSoundInstance','TvSoundInstance']:
 s=(r/f'client/audio/{name}.java').read_text()
 for token in ['mc.level != playbackLevel','private volatile boolean disposed','disposed = true','MediaResourceGate.accept(stream, () -> !disposed)','this.volume = 0.0F;']:
  assert token in s,(name,token)
radio=(r/'client/audio/ClientRadioManager.java').read_text()
assert 'existing.customFile().equals(customName)' in radio and '!existing.instance().isStopped()' in radio
tv=(r/'client/audio/ClientTvManager.java').read_text()
assert 'prev.screen().close()' in tv and 'existing.screen().channelFile() == null' in tv
stream=(r/'client/audio/CustomRadioAudioStream.java').read_text()
assert 'public synchronized ByteBuffer read(' in stream and 'public synchronized void close()' in stream
print('Media lifecycle: world-local sound, unload disposal/cache release, generation-checked decoder publication, no-signal clear, dedup replay, late-stream closure and serialized source ownership')
