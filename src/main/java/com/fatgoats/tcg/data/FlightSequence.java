package com.fatgoats.tcg.data;

/** Times are in game ticks. All observers receive the elapsed time, including late arrivals. */
public final class FlightSequence {
    public static final int RIP=17, FLY=54, GRAB=23, CAPTURE=37, END=48;
    private FlightSequence() {}

    public static float ease(float time,float start,float end) {
        float u=Math.max(0,Math.min(1,(time-start)/(end-start)));
        return u*u*(3-2*u);
    }
    public static boolean vacant(boolean returning,float age) {
        return returning ? age<CAPTURE : age>=RIP;
    }
    public static float lift(boolean returning,float age) {
        return ease(age,0,10)*(1-ease(age,returning?39:30,returning?END:43));
    }
    public static float opening(boolean returning,float age) {
        return ease(age,9,returning?18:21)*(1-ease(age,returning?35:23,returning?40:32));
    }
    public static float grasp(float age) {
        return ease(age,GRAB-5,GRAB+1);
    }
    public static float reach(float age) {
        return ease(age,12,GRAB-2)*(1-ease(age,GRAB+2,CAPTURE));
    }
    public static float size(boolean returning,float age) {
        return returning ? 1-ease(age,GRAB+3,CAPTURE) : ease(age,RIP-2,28);
    }
}
