package com.snowyrails.world;

import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.server.level.ServerLevel;

/** Planned interior in photo coordinates: u=width, v=depth; world x=-35-v, z=u-17.
 * Ground: living u21..32, kitchen u2..11/v14..22, bath u2..10/v24..30.
 * Upper: rear wing only (y6 floor); bedroom, landing/study. No floor over living.
 */
public final class ReferenceHouseInterior {
    private final StationBuilder.Canvas c;
    private ReferenceHouseInterior(ServerLevel level,int ox,int by,int oz){c=new StationBuilder.Canvas(level,ox,by,oz,0x484f4c49444159L);}
    public static void build(ServerLevel level,int ox,int by,int oz) {
        var h=new ReferenceHouseInterior(level,ox,by,oz);
        h.architecture();h.kitchen();h.bathroom();h.bedroom();h.living();h.tree();h.car();h.lighting();
    }
    private void set(int u,int y,int v,Block block){set(u,y,v,block.defaultBlockState());}
    private void set(int u,int y,int v,BlockState state){c.set(-35-v,y,u-17,state);}
    private void fill(int u0,int y0,int v0,int u1,int y1,int v1,Block block){
        for(int u=u0;u<=u1;u++)for(int v=v0;v<=v1;v++)for(int y=y0;y<=y1;y++)set(u,y,v,block);
    }
    private void fixture(int u,int y,int v,String name,Direction facing){
        var block=ModBlocks.MANSION_FIXTURES.get(name).get();
        set(u,y,v,block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,facing));
    }
    private void detail(int u,int y,int v,String name,Direction facing){
        set(u,y,v,ModBlocks.HOUSE_DETAILS.get(name).get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,facing));
    }
    private void door(int u,int y,int v,Direction facing){c.door(-35-v,y,u-17,facing,DoorHingeSide.LEFT,Blocks.BIRCH_DOOR,false);}
    private void pane(int u,int y,int v){c.setConn(-35-v,y,u-17,Blocks.GLASS_PANE);}
    private void rug(int u0,int v0,int u1,int v1,String color){
        for(int u=u0;u<=u1;u++)for(int v=v0;v<=v1;v++)detail(u,1,v,"rug_"+color,Direction.NORTH);
    }
    private void architecture(){
        // Remove only buried shared wing faces, never the union roof backing/exterior.
        // Keeping these old shell faces would split the living room with an accidental wall.
        for(int u=20;u<=24;u++)for(int v=13;v<=28;v++) {
            int roof=Math.max(10+Math.min(u-20,33-u),8+Math.min(v-13,31-v));
            for(int y=1;y<roof-1;y++)set(u,y,v,Blocks.AIR);
        }
        // Warm timber with a darker perimeter. Floor finish does not touch the exterior wall.
        for(int u=21;u<=32;u++)for(int v=2;v<=27;v++)set(u,0,v,
                u==21||u==32||v==2||v==27?Blocks.DARK_OAK_PLANKS:Blocks.OAK_PLANKS);
        fill(2,0,14,19,0,30,Blocks.OAK_PLANKS);
        for(int u=2;u<=11;u++)for(int v=14;v<=22;v++)set(u,0,v,(u+v)%2==0?Blocks.SMOOTH_QUARTZ:Blocks.POLISHED_DIORITE);
        // Rear-wing second floor ONLY; great room stays open to the roof (~15 blocks).
        fill(2,6,14,19,6,30,Blocks.OAK_PLANKS);
        for(int u=2;u<=19;u++)for(int v=14;v<=30;v++)
            if(!(u>=13&&u<=14&&v<=20))set(u,5,v,Blocks.SMOOTH_QUARTZ);
        // Ground-floor bathroom: solid privacy partitions, a real usable door.
        fill(2,1,23,11,5,23,Blocks.SMOOTH_QUARTZ);
        fill(11,1,24,11,5,30,Blocks.SMOOTH_QUARTZ);
        door(9,1,23,Direction.WEST);
        // Entry link -> rear hall and living. Only INTERNAL envelope faces are opened.
        door(16,1,13,Direction.WEST);
        fill(19,1,9,20,3,10,Blocks.AIR);
        door(20,1,9,Direction.SOUTH);
        fill(20,1,18,20,4,19,Blocks.AIR);
        // Bedroom has its own acoustic/privacy walls; corridor remains along u12..19.
        fill(11,7,17,11,9,28,Blocks.SMOOTH_QUARTZ);
        fill(2,7,17,10,9,17,Blocks.SMOOTH_QUARTZ);
        fill(2,7,29,10,9,29,Blocks.SMOOTH_QUARTZ);
        door(11,7,21,Direction.SOUTH);
        // Two-block wide staircase, six rises, >=2 full blocks of headroom throughout.
        fill(13,1,15,14,8,20,Blocks.AIR);
        for(int step=0;step<6;step++)for(int u=13;u<=14;u++) {
            int v=15+step,y=1+step;
            if(y>1)fill(u,1,v,u,y-1,v,Blocks.OAK_PLANKS);
            set(u,y,v,ReferenceHouse.stairs(Blocks.OAK_STAIRS,Direction.WEST,Half.BOTTOM));
        }
        for(int step=0;step<6;step++) {
            fill(12,1,15+step,12,1+step,15+step,Blocks.OAK_PLANKS);
            pane(12,2+step,15+step);
        }
        // Gallery overlooks the great room without bridging or lowering its ceiling.
        fill(20,6,20,20,6,24,Blocks.OAK_PLANKS);
        fill(20,7,20,20,9,24,Blocks.AIR);
        for(int v=20;v<=24;v++)pane(20,7,v);
        for(int v=15;v<=19;v++)pane(15,7,v);
        // Foyer furnishings stay away from the entrance and its walking axis u16.
        fixture(18,1,7,"console",Direction.NORTH);
        fixture(18,2,7,"mirror",Direction.NORTH);
        fixture(15,1,11,"planter",Direction.SOUTH);
        detail(17,4,12,"wreath",Direction.EAST);
    }
    private void kitchen(){
        for(int v=16;v<=21;v++)fixture(2,1,v,"cabinet",Direction.SOUTH);
        fixture(2,1,15,"fridge",Direction.SOUTH);
        fixture(2,1,18,"oven",Direction.SOUTH);
        fixture(2,2,18,"hob",Direction.SOUTH);
        fixture(2,4,18,"hood",Direction.SOUTH);
        fixture(2,2,20,"sink",Direction.SOUTH);
        fixture(2,2,16,"kettle",Direction.SOUTH);
        for(int v:new int[]{16,17,19,20})fixture(2,4,v,"cabinet",Direction.SOUTH);
        // Island/bar with storage, four seats, and an unobstructed circulation aisle.
        for(int u=7;u<=10;u++) {
            fixture(u,1,19,"cabinet",Direction.EAST);
            fixture(u,1,21,"dining_chair",Direction.EAST);
            detail(u,2,19,"place_setting",Direction.EAST);
        }
        for(int u=4;u<=8;u++)detail(u,4,22,"garland",Direction.EAST);
        detail(4,3,22,"wreath",Direction.EAST);
        fixture(10,1,15,"planter",Direction.NORTH);
        fixture(17,1,28,"cabinet",Direction.EAST);
        fixture(18,1,28,"cabinet",Direction.EAST);
        fixture(17,2,28,"kettle",Direction.EAST);
    }
    private void bathroom(){
        for(int u=2;u<=10;u++)for(int v=24;v<=30;v++)set(u,0,v,(u+v)%2==0?Blocks.WHITE_TERRACOTTA:Blocks.LIGHT_GRAY_TERRACOTTA);
        fixture(3,1,24,"toilet",Direction.WEST);
        fixture(4,1,24,"paper_holder",Direction.WEST);
        for(int u=7;u<=8;u++) {
            fixture(u,1,29,"cabinet",Direction.EAST);
            fixture(u,2,29,"sink",Direction.EAST);
            fixture(u,3,29,"mirror",Direction.EAST);
        }
        fixture(10,2,26,"towels",Direction.NORTH);
        fill(3,0,28,4,0,29,Blocks.SMOOTH_QUARTZ);
        fixture(3,1,29,"shower",Direction.EAST);
        for(int y=1;y<=3;y++) {
            for(int v=28;v<=29;v++)pane(2,y,v);
            for(int u=2;u<=4;u++)pane(u,y,30);
        }
        // Open walk-in side at u5/v28; no water source floods the house.
        set(4,0,29,Blocks.POLISHED_BLACKSTONE);
    }
    private void bedroom(){
        // The complete rear wall is fitted storage, not a single token cupboard.
        for(int u=2;u<=10;u++)fixture(u,7,28,"wardrobe",Direction.EAST);
        // Two adjacent real beds with joined upholstered headboard and bedside cabinets.
        for(int u=5;u<=6;u++) {
            var foot=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.WEST).setValue(BedBlock.PART,BedPart.FOOT);
            set(u,7,22,foot);set(u,7,23,foot.setValue(BedBlock.PART,BedPart.HEAD));
        }
        fill(4,7,24,7,8,24,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int u:new int[]{4,7}) {
            fixture(u,7,23,"cabinet",Direction.EAST);
            fixture(u,8,23,"table_lamp",Direction.EAST);
        }
        for(int u=4;u<=7;u++)for(int v=20;v<=21;v++)detail(u,7,v,"rug_green",Direction.NORTH);
        fixture(3,7,19,"armchair",Direction.SOUTH);
        fixture(2,7,20,"floor_lamp",Direction.SOUTH);
        fixture(9,7,18,"console",Direction.WEST);
        fixture(9,8,18,"mirror",Direction.WEST);
        detail(6,8,18,"wreath",Direction.WEST);
        // Quiet study on the landing. The stair exit at u13..14/v21 is kept free.
        fixture(17,7,26,"desk",Direction.EAST);
        fixture(17,7,24,"dining_chair",Direction.WEST);
        fixture(18,7,28,"bookcase",Direction.EAST);
        fixture(16,7,28,"planter",Direction.EAST);
    }
    private void living(){
        rug(23,3,31,10,"red");rug(24,12,31,18,"green");rug(24,21,30,26,"red");
        // Brick firebox, nonflammable hearth, enclosed smoke hood and full-height flue.
        fill(21,1,12,21,4,16,Blocks.BRICKS);
        fill(22,0,12,23,0,16,Blocks.POLISHED_ANDESITE);
        fill(22,1,12,22,3,12,Blocks.BRICKS);fill(22,1,16,22,3,16,Blocks.BRICKS);
        fill(22,3,12,22,3,16,Blocks.BRICKS);
        for(int v=12;v<=16;v++)set(22,4,v,Blocks.BRICK_SLAB);
        fill(21,5,13,21,9,15,Blocks.BRICKS);
        set(22,1,14,Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT,true).setValue(CampfireBlock.FACING,Direction.SOUTH));
        for(int v=13;v<=15;v++)c.setConn(-35-v,1,23-17,Blocks.IRON_BARS);
        for(int v:new int[]{13,15})detail(23,3,v,"stocking",Direction.SOUTH);
        for(int v=13;v<=15;v++)detail(22,5,v,"garland",Direction.SOUTH);
        // L-shaped seating, paired book/coffee tables, reading lights and library wall.
        for(int u=26;u<=30;u++)fixture(u,1,16,"sofa",Direction.EAST);
        for(int v=13;v<=15;v++)fixture(30,1,v,"sofa",Direction.NORTH);
        fixture(25,1,12,"armchair",Direction.WEST);
        for(int u=27;u<=28;u++)fixture(u,1,13,"coffee_table",Direction.EAST);
        fixture(25,1,17,"floor_lamp",Direction.EAST);
        fixture(31,1,17,"floor_lamp",Direction.NORTH);
        for(int v=21;v<=25;v++)fixture(21,1,v,"bookcase",Direction.SOUTH);
        // Six-piece dining surface and eight usable chairs; circulation along both ends.
        for(int u=26;u<=28;u++)for(int v=23;v<=24;v++)fixture(u,1,v,"dining_table",Direction.EAST);
        for(int v=23;v<=24;v++) {
            fixture(25,1,v,"dining_chair",Direction.SOUTH);
            fixture(29,1,v,"dining_chair",Direction.NORTH);
        }
        for(int u:new int[]{26,28}) {
            fixture(u,1,22,"dining_chair",Direction.WEST);
            fixture(u,1,25,"dining_chair",Direction.EAST);
        }
        fixture(31,1,26,"planter",Direction.NORTH);
    }
    private void tree(){
        // 14-block tree under the ridge. Every tier touches the trunk; no floating leaf tips.
        fill(27,1,7,27,12,7,Blocks.SPRUCE_LOG);
        for(int y=2;y<=13;y++) {
            int radius=y<=4?3:y<=7?2:y<=10?1:0;
            for(int du=-radius;du<=radius;du++)for(int dv=-radius;dv<=radius;dv++) {
                if(du==0&&dv==0&&y<13)continue;
                if(Math.abs(du)+Math.abs(dv)>radius+1)continue;
                detail(27+du,y,7+dv,"fir_bough",Direction.from2DDataValue((du-dv+y)&3));
            }
        }
        fixture(27,14,7,"star",Direction.NORTH);
        for(int[] p:new int[][]{{24,3,7},{30,3,7},{27,3,4},{27,3,10},{25,6,7},{29,6,7},{27,6,5},{27,6,9},{26,9,7},{28,9,7},{27,9,6},{27,9,8}})
            fixture(p[0],p[1],p[2],(p[0]+p[2])%2==0?"ornament_red":"ornament_gold",Direction.NORTH);
        for(int[] p:new int[][]{{25,1,5},{29,1,6},{26,1,9},{28,1,9}})fixture(p[0],p[1],p[2],"gift",Direction.NORTH);
    }
    private void car(){
        // Static detailed parked car under the existing carport; not a driveable entity.
        String[] sections={"car_front","car_hood","car_cabin","car_seats","car_rear"};
        for(int i=0;i<sections.length;i++)detail(5+i,1,4,sections[i],Direction.NORTH);
        // Garage storage/work surface behind the static sectional panels.
        for(int u=2;u<=4;u++)fixture(u,1,11,"cabinet",Direction.EAST);
        fixture(2,2,11,"kettle",Direction.EAST);
    }
    private void lighting(){
        // Flush ceiling luminaires in the rear wing; no low dangling objects in walkways.
        for(int u:new int[]{5,9,17})for(int v:new int[]{16,21,26}) {
            if(u==9&&v==21)continue;
            set(u,5,v,Blocks.SEA_LANTERN);
        }
        // Suspended two-tier chandelier over the dining table, far from the tree.
        fill(27,9,23,27,14,23,Blocks.CHAIN);
        for(int u=25;u<=29;u++)set(u,9,23,Blocks.DARK_OAK_FENCE);
        for(int u:new int[]{25,27,29})set(u,8,23,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        for(int u:new int[]{23,31}) {
            fill(u,5,20,u,u==23?13:10,20,Blocks.CHAIN);
            set(u,4,20,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        }
        fixture(18,7,26,"cabinet",Direction.EAST);
        fixture(18,8,26,"table_lamp",Direction.EAST);
    }
}
