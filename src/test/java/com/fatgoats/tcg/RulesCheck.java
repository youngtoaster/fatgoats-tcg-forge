package com.fatgoats.tcg;

import com.fatgoats.tcg.capability.PlayerCardData;
import com.fatgoats.tcg.data.*;
import java.util.Random;
import java.util.List;

public final class RulesCheck {
    public static void main(String[] args) {
        assert ModCards.ALL.size() == 48 && ModCards.BY_ID.size() == 48;
        SequenceCheck.run();
        FlightCheck.main(args);
        ArenaAudioCheck.main(args);
        SummonCheck.run();
        Random rng = new Random(903);
        for (int i=0; i<10000; i++) {
            assert ModCards.randomWeighted(rng,CardRarity.ULTRA_RARE).rarity() != CardRarity.RARE;
            assert ModCards.randomWeighted(rng,CardRarity.SECRET_RARE).rarity() == CardRarity.SECRET_RARE;
        }
        for (var card : ModCards.ALL) {
            assert ModCards.get(card.id()) == card;
            assert card.hp()>0 && card.atk()>0 && card.element().matchupAgainst(card.element())==1f;
            assert RulesCheck.class.getResource("/assets/fatgoats/textures/card/"+card.id()+".png") != null;
        }
        assert DuelRoster.canRelay(true, 50, false, "camila");
        assert !DuelRoster.canRelay(true, 49, false, "camila");
        // Duel Rules 2.0 checks
        assert DuelRules.summonCost(CardRarity.RARE) == 0 && DuelRules.summonCost(CardRarity.SECRET_RARE) == 55;
        var secretCard = ModCards.ALL.stream().filter(c -> c.rarity() == CardRarity.SECRET_RARE).findFirst().orElseThrow();
        assert DuelRules.effectiveSummonCost(secretCard, List.of(secretCard), 0) == 0;
        assert DuelRules.Weather.forRound(1) == DuelRules.Weather.CLEAR;
        assert DuelRules.Weather.forRound(5) == DuelRules.Weather.SOLAR;
        for (var el : CardElement.values()) assert DuelRules.skillFor(el).name().length() > 0;
        var aCard = ModCards.get("toaster_brave_knight");
        var bCard = ModCards.get("yungdueler");
        assert DuelRules.computeDamage(aCard, bCard, DuelRules.Weather.CLEAR, false, false, false, false, false, false, false, false, false, 1, 0.5f) > 0;
        assert DuelRules.computeDamage(aCard, bCard, DuelRules.Weather.CLEAR, true, false, false, false, false, false, false, false, false, 1, 0.5f)
             > DuelRules.computeDamage(aCard, bCard, DuelRules.Weather.CLEAR, false, false, false, false, false, false, false, false, false, 1, 0.5f);
        assert DuelRules.hasSynergy("Toaster", aCard) && !DuelRules.hasSynergy("Camila", aCard);
        assert !DuelRoster.canRelay(false, 100, false, "camila");
        assert !DuelRoster.canRelay(true, 100, true, "camila");
        assert !DuelRoster.canRelay(true, 100, false, "");
        var stale = new PlayerCardData();
        assert DuelRoster.available(null, stale).isEmpty();
        stale.getSquad().add("aaron");
        stale.unlock("invalid");
        assert DuelRoster.available(null, stale).isEmpty();
        stale.unlock("camila");
        assert DuelRoster.available(null, stale).equals(List.of(ModCards.get("camila")));
        stale.unlock("aaron");
        assert DuelRoster.available(null, stale).equals(List.of(ModCards.get("aaron"), ModCards.get("camila")));
        var data = new PlayerCardData();
        for (String id : List.of("aaron","camila","toaster","mikey")) {
            data.unlock(id);
            data.toggleSquad(id);
        }
        data.setFoil("camila");
        data.addStored("toaster", 2, false);
        data.addStored("toaster", 1, true);
        data.addShards(175);
        data.addDuelWin();
        data.addDuelLoss();
        data.setPinnedQuestId("syd");
        var restored = new PlayerCardData();
        restored.loadNBT(data.saveNBT());
        assert restored.getSquad().equals(List.of("camila","toaster","mikey"));
        assert restored.isFoil("camila") && restored.getStoredCount("toaster")==3 && restored.getStoredFoilCount("toaster")==1;
        assert restored.withdrawStored("toaster")==0 && restored.getStoredFoilCount("toaster")==1;
        assert restored.withdrawStored("toaster")==0 && restored.withdrawStored("toaster")==1;
        assert restored.getShards()==175 && restored.getWinStreak()==0;
        assert restored.getPinnedQuestId().equals("syd") && restored.getDuelsWon()==1;
        restored.addShards(-999);
        restored.addStored("toaster",-999);
        assert restored.getShards()==0 && restored.getTotalStored()==0;
        System.out.println("Passed card catalogue, booster floors, summon eligibility, squad, currency, stats and NBT checks.");
    }
}
