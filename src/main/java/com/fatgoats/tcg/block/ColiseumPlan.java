package com.fatgoats.tcg.block;

import java.util.ArrayList;
import java.util.List;

/** Integer coordinates relative to the table. Render and collision use the same seating chart. */
public final class ColiseumPlan {
    public enum Part implements net.minecraft.util.StringRepresentable {
        FLOOR, INLAY, TIER, HALF, WALL, PILLAR, FAN,
        NORTH, SOUTH, WEST, EAST, SCREEN_X, SCREEN_Z;
        @Override public String getSerializedName(){return name().toLowerCase(java.util.Locale.ROOT);}
        public boolean seat(){return this==NORTH || this==SOUTH || this==WEST || this==EAST;}
    }
    public record Cell(int x,int y,int z,Part part) {}
    public static final List<Cell> BOWL=build();
    public static final List<Cell> CROWD=BOWL.stream().filter(c->c.part==Part.FAN).toList();
    public static final List<Cell> SEATS=BOWL.stream().filter(c->c.part.seat()).toList();
    private ColiseumPlan(){}

    private static List<Cell> build(){
        var plan=new ArrayList<Cell>();
        for(int x=-15;x<=15;x++)for(int z=-15;z<=15;z++){
            int a=Math.abs(x),b=Math.abs(z),lane=Math.min(a,b);
            int ring=(int)Math.round(Math.hypot(x,z));
            if(ring==0 || ring>15)continue;
            if(ring<=8 || lane<2){
                plan.add(new Cell(x,0,z,ring==8 || lane==1 && ring>=5 ? Part.INLAY : Part.FLOOR));
                continue;
            }
            if(ring==15){
                boolean tower=lane==6;
                for(int y=0;y<(tower?11:6);y++)plan.add(new Cell(x,y,z,tower?Part.PILLAR:Part.WALL));
                continue;
            }
            // A three-wide ground-level entrance with a half-step staircase on each side.
            int row=(ring-7)/2;
            boolean half=lane==2 && ring%2==1;
            for(int y=0;y<row;y++)plan.add(new Cell(x,y,z,half && y==row-1?Part.HALF:Part.TIER));
            if(lane>2 && ring%2==0){
                Part part=Part.FAN;
                if(lane==3 || lane==4)part=a>b ? (x>0?Part.WEST:Part.EAST) : (z>0?Part.NORTH:Part.SOUTH);
                plan.add(new Cell(x,row,z,part));
            }
        }
        return List.copyOf(plan);
    }

    public static List<Cell> structure(boolean eastWest){
        var cells=new ArrayList<>(BOWL);
        for(int side:new int[]{-10,10})for(int u=-9;u<=9;u++)for(int y=7;y<=11;y++)
            cells.add(eastWest?new Cell(side,y,u,Part.SCREEN_X):new Cell(u,y,side,Part.SCREEN_Z));
        return cells;
    }
}
