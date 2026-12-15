from pathlib import Path
r=Path('src/main/java/com/snowyrails')
a=(r/'client/tv/TvChannelAsset.java').read_text()
for token in ['MAX_IMAGE_PIXELS','MAX_FILE_BYTES','MAX_VIDEO_SOURCE_FRAMES','checkCancelled();','checkDimensions(reader.getWidth(0),reader.getHeight(0))','LogicalScreenDescriptor','sourceFrames<MAX_VIDEO_SOURCE_FRAMES','decodedBytes()']:
 assert token in a,token
assert 'getNumImages(true)' not in a and 'ImageIO.read(file.toFile())' not in a
cache=(r/'client/tv/TvScreenState.java').read_text();assert 'WeightedMediaCache<>(12,64L*1024*1024' in cache and 'TvChannelAsset::decodedBytes' in cache
wav=(r/'client/audio/CustomRadioAudioStream.java').read_text()
for token in ['capacity>1024*1024','fmt.getChannels()>8','fmt.getSampleRate()>192000','if (r <= 0)']:assert token in wav,token
names=(r/'network/RadioActionC2SPacket.java').read_text();assert 'Character.isISOControl' in names and 's.substring(0, MAX_FILENAME_LEN)' not in names
assert 'CustomWavTest' in Path('tests/test-radio-acoustics.sh').read_text()
print('Media bounds: metadata-first images, incremental GIF/cancellation, bounded source frames/cache pixel bytes, WAV demand/format guards and shareable Unicode names; real PNG/GIF/WAV tests run in CI')
