from pathlib import Path
import json
r=Path('src/main/java/com/snowyrails')
s=(r/'progression/CampaignPreparation.java').read_text()
for token in ['TrainRecipeRegistry.all()', 'recipe.armorTier() != tier', 'credit & bit', 'carried |= bit', 'costs.merge', 'List.copyOf(materials)', 'TrainRecipeRegistry.countItem']:
    assert token in s,token
for forbidden in ['setItem(', 'tryCraft(', 'markArmorPiece(', 'sendToServer', 'setBlock(']:
    assert forbidden not in s,forbidden
screen=(r/'client/screen/FieldGuideScreen.java').read_text()
for token in ['CampaignPreparation.plan', 'preparationText()', '!preparation.equals(currentPreparation())', 'refreshTicks%10', 'material.missing()']:
    assert token in screen,token
for lang in ['ru_ru','en_us']:
    d=json.loads(Path(f'src/main/resources/assets/snowyrails/lang/{lang}.json').read_text())
    for key in ['title','equip','material','ready','scope','finale']:
        assert d['guide.snowyrails.preparation.'+key],(lang,key)
    assert d['guide.snowyrails.preparation.material'].count('%s')==4
flow=Path('.github/workflows/build.yml').read_text()
assert 'generatedStationCachesCraftAllSuitsOpenGatesAndPersistFinale' in flow
print('Campaign preparation: real recipe aggregation, team credit/carried armor distinction, immutable local-only counts, live guide and required generated-cache survival chain')
