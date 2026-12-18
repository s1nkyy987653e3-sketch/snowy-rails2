package com.snowyrails.world;

import net.minecraft.core.BlockPos;
import java.util.List;

/** Read-only current-layout hints relative to station center/rail bed. Not a loot or chunk query. */
public final class CampaignLandmarks {
    private CampaignLandmarks() {}
    /** Stand beside, not inside, the existing permanent fires on floors1/5/9/13. */
    public static List<BlockPos> stationOneHeatRestSpots() {
        return List.of(new BlockPos(39,1,6),new BlockPos(39,17,6),new BlockPos(39,33,6),new BlockPos(39,49,6));
    }
    /** Exterior approach to the relevant front door/stair entrance, same order as caches. */
    public static List<BlockPos> cacheEntrances(int station) {
        return switch(station) {
            case 1 -> List.of(new BlockPos(33,1,0));
            case 2 -> VillageLayout.houses().stream().filter(h->h.row()==4&&h.column()==2)
                    .map(h->new BlockPos(h.frontX()-h.side()*2,1,h.z())).toList();
            case 3 -> CityLayout.buildings().stream()
                    .filter(b->b.kind()==CityLayout.Kind.RESIDENCE&&b.number()%9==0)
                    .map(b->new BlockPos(b.minX()-1,1,b.entryZ())).toList();
            default -> List.of();
        };
    }
    public static List<BlockPos> clothingCaches(int station) {
        return switch(station) {
            // Fourteenth floor, fourth apartment, furnishing style2 in StationOneDistrict.
            case 1 -> List.of(new BlockPos(52,53,17));
            case 2 -> VillageLayout.houses().stream().filter(h->h.row()==4&&h.column()==2)
                    .map(h->new BlockPos(h.x()+1,1,h.maxZ()-1)).toList();
            case 3 -> CityLayout.buildings().stream()
                    .filter(b->b.kind()==CityLayout.Kind.RESIDENCE&&b.number()%9==0)
                    .map(b->{int floor=b.floors()-1;var storage=CityLayout.apartmentPlan(b,floor).storage();
                        return new BlockPos(storage.x(),floor*4+1,storage.z());}).toList();
            default -> List.of();
        };
    }
}
