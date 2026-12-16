from pathlib import Path
r=Path('src/main/java/com/snowyrails')
s=(r/'blockentity/TrainStorageBlockEntity.java').read_text()
for token in ['isAccessLocked()', 'StartingMansion.storageLocked(server, worldPosition)', 'level.isLoaded(worldPosition)', 'level.getBlockEntity(worldPosition) == this', 'ShipInteractionReach.canReach', 'PlayerActionState.isIncapacitated', 'capabilityGeneration++', 'generation == capabilityGeneration', 'protected net.minecraftforge.items.IItemHandler createUnSidedHandler()']:
    assert token in s,token
assert 'return canPlayerAccess(player) && super.canOpen(player)' in s
assert 'return canPlayerAccess(player);' in s
for method in ['getStackInSlot','insertItem','extractItem','isItemValid','setStackInSlot']:
    i=s.index('@Override public ',s.index('return new net.minecraftforge.items.wrapper.InvWrapper'))
    assert method in s[i:],method
s=(r/'block/TrainStorageBlock.java').read_text()
assert 'player.openMenu(storage).isEmpty()' in s
assert s.index('player.openMenu(storage).isEmpty()')<s.index('metallicSound ? SoundEvents.IRON_TRAPDOOR_OPEN')
print('Cargo: live BE/world/finite reach and player state; temporary mansion lock; generation-revoked resolved Forge handlers; no open sound after refusal')
