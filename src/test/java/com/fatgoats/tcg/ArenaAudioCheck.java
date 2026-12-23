package com.fatgoats.tcg;

import com.fatgoats.tcg.client.DuelArenaAudio;

public class ArenaAudioCheck {
    public static void main(String[] args) {
        var mix=new DuelArenaAudio();
        assert !DuelArenaAudio.reaction(0,7,4,500,4000) : "replayed on late tracking";
        assert !DuelArenaAudio.reaction(7,7,4,500,4000) : "duplicate";
        assert !DuelArenaAudio.reaction(7,6,3,500,4000) : "stale";
        for(int kind:new int[]{0,1,2,5,6})assert !DuelArenaAudio.reaction(1,2,kind,4000,4000);
        for(int kind:new int[]{3,4}){
            assert DuelArenaAudio.reaction(1,2,kind,1000,4000);
            assert !DuelArenaAudio.reaction(1,2,kind,0,1000) : "double finale";
        }
        assert mix.cheer(true,false,24)==0;
        assert mix.cheer(false,true,1)==0;
        assert mix.cheer(false,false,14)>.2f;
        assert mix.score(true,true)<.22f && mix.stands(true)<.1f;
        for(int tick=0;tick<64;tick++){
            assert mix.cheer(true,false,0)==0 : "overlap";
            mix.tick();
        }
        assert mix.score(true,true)==.30f;
        assert mix.cheer(true,false,0)==.36f;
        mix.reset();
        DuelArenaAudio.crowdEnabled=false;
        assert mix.stands(true)==0 && mix.cheer(true,false,1)==0 && mix.score(true,false)>0;
        DuelArenaAudio.crowdEnabled=true;
        DuelArenaAudio.musicEnabled=false;
        assert mix.score(true,true)==0 && mix.stands(true)==0 && mix.cheer(false,false,1)==0;
        DuelArenaAudio.musicEnabled=true;
        assert mix.cheer(false,false,20)<.15f;
        System.out.println("Verified duel sound levels, crowd mute, duplicate packets, late tracking and cheer spacing.");
    }
}
