package com.fatgoats.tcg.data;

/** Shared timeline in game ticks. Coordinates are relative to the top center of the table. */
public record SummonSequence(float age) {
    public static final int DISPLAY = 17, LANDED = 30, RISE = 33, PRESENT = 47, TURN = 55, READY = 66;
    public static final float SLOT_X = 1.36f, SLOT_Z = .88f, PAD = 2.45f;
    public static final SummonSequence DONE = new SummonSequence(READY);

    public static int elapsed(long started,long now) {
        return started < 0 ? READY : (int)Math.min(READY,Math.max(0,now-started));
    }

    /** Start a fresh track on a new play, keep duplicate tracking packets from restarting it,
     * and catch up immediately if the server has already advanced to combat. */
    public static final class Track {
        private int sequence;
        private long origin;
        public void update(int next,int age,long tick) {
            long start=tick-Math.max(0,Math.min(READY,age));
            if(next>sequence) { sequence=next; origin=start; }
            else if(next==sequence) origin=Math.min(origin,start);
        }
        public SummonSequence frame(long tick,float partial) {
            if(sequence==0 || tick-origin>=READY) return DONE;
            return new SummonSequence(Math.max(0,tick-origin+partial));
        }
    }

    private float curve(float begin,float end) {
        float p=Math.max(0,Math.min(1,(age-begin)/(end-begin)));
        return p*p*(3-2*p);
    }
    public boolean active(){return age<READY;}
    public boolean visible(){return age>=RISE;}
    public float slide(){return curve(DISPLAY,LANDED);}
    public float spawn(){return Math.min(1,Math.max(0,(age-RISE)/(PRESENT-RISE)));}
    public float turn(){return curve(TURN,READY);}
    public float focus(){return curve(0,6)*(1-curve(TURN,READY));}
    public float scale(){return .36f+.85f*curve(0,5)-.29f*slide();}
    public float tilt(){return -90*slide();}
    public float x(boolean a){return (a?-1:1)*(.16f+(SLOT_X-.16f)*slide());}
    public float z(boolean a){return (a?-1:1)*(.56f+(SLOT_Z-.56f)*slide());}
    public float y(){
        float s=slide();
        // Keep the rotating lower edge above the mat, even on the last frames of the descent.
        return .036f+(.81f-.17f*(1-curve(0,5)))*(1-s)+.26f*(float)Math.sin(Math.PI*s);
    }
    public float aimHeight(){return y()+.73f*curve(LANDED-4,PRESENT);}
    public float yaw(boolean sideA,float rivalYaw) {
        float sign=sideA?-1:1;
        float owner=(float)Math.toDegrees(Math.atan2(-sign*SLOT_X,sign*(PAD-SLOT_Z)));
        float delta=(rivalYaw-owner)%360;
        if(delta>180)delta-=360;
        if(delta< -180)delta+=360;
        return owner+delta*turn();
    }
    public String phase(){
        if(age<DISPLAY)return "REVEAL";
        if(age<RISE)return "PLACEMENT";
        if(age<TURN)return "SUMMON";
        return active()?"TURN TO RIVAL":"READY";
    }
}
