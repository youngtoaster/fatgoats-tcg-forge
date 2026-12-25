package com.fatgoats.tcg.data;

import com.fatgoats.tcg.item.TradingCardItem;
import com.fatgoats.tcg.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

public final class CardHelper {
    public static final String FLIGHT = "FatGoatsFlight";
    public static java.util.UUID flight(ItemStack stack) {
        var tag=stack.getTag();
        return tag!=null && tag.hasUUID(FLIGHT) ? tag.getUUID(FLIGHT) : null;
    }

    public static final String TAG_FLIPPED = "Flipped";
    public static final String TAG_FOIL = "Foil";
    public static final String TAG_GRADE = "Grade"; // 0 = ungraded, 1..10 = graded slab
    public static final String TAG_SLEEVE = "Sleeve"; // 0 = none, 1=Clear, 2=Gold, 3=Crimson, 4=Galaxy
    public static final String TAG_PRESTIGE = "Prestige"; // 0 = normal, 1..3 = Prismatic ★1..★3
    public static final String TAG_CHAOS = "Chaos";
    public static final String TAG_GOLD = "Gold";

    public enum CardFinish {
        NONE, CHAOS, GOLD;

        public int id() {
            return this == CHAOS ? 1 : this == GOLD ? 2 : 0;
        }

        public static CardFinish fromId(int id) {
            return id == 1 ? CHAOS : id == 2 ? GOLD : NONE;
        }
    }

    public static int getPrestige(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(3, tag.getInt(TAG_PRESTIGE)));
    }

    public static void setPrestige(ItemStack stack, int tier) {
        if (tier > 0) stack.getOrCreateTag().putInt(TAG_PRESTIGE, Math.min(3, tier));
        else if (stack.hasTag()) stack.getTag().remove(TAG_PRESTIGE);
    }

    public static int getSleeve(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(4, tag.getInt(TAG_SLEEVE)));
    }

    public static void setSleeve(ItemStack stack, int sleeve) {
        if (sleeve > 0) stack.getOrCreateTag().putInt(TAG_SLEEVE, Math.min(4, sleeve));
        else if (stack.hasTag()) stack.getTag().remove(TAG_SLEEVE);
    }

    public static String sleeveName(int sleeve) {
        return switch (sleeve) {
            case 1 -> "Clear Sleeve";
            case 2 -> "Gold Sleeve";
            case 3 -> "Crimson Sleeve";
            case 4 -> "Galaxy Sleeve";
            default -> "";
        };
    }

    public static int sleeveColor(int sleeve) {
        return switch (sleeve) {
            case 1 -> 0xB8ECFF;
            case 2 -> 0xFFD966;
            case 3 -> 0xFF5C6A;
            case 4 -> 0xD28CFF;
            default -> 0xFFFFFF;
        };
    }

    public static String gradeLabel(int grade) {
        return switch (grade) {
            case 10 -> "GEM MT 10";
            case 9 -> "MINT 9";
            case 8 -> "NM-MT 8";
            case 7 -> "NM 7";
            case 6 -> "EX-MT 6";
            case 5 -> "EX 5";
            case 4 -> "VG-EX 4";
            case 3 -> "VG 3";
            case 2 -> "GOOD 2";
            case 1 -> "POOR 1";
            default -> "";
        };
    }

    public static int gradeColor(int grade) {
        return switch (grade) {
            case 10 -> 0xFFD966; // radiant gold
            case 9 -> 0x7CE08A;  // emerald
            case 8 -> 0x62D6F5;  // aqua
            case 7 -> 0xC8D2E8;  // silver
            case 6 -> 0xE8C87A;  // soft brass
            case 5 -> 0xE0A860;  // amber
            case 4 -> 0xD98B52;  // copper
            case 3 -> 0xD96D52;  // rust
            case 2 -> 0xC95252;  // damaged crimson
            case 1 -> 0x9E4242;  // trashed maroon
            default -> 0xD99B66;
        };
    }

    public static String conditionName(int grade) {
        return switch (grade) {
            case 10 -> "Flawless";
            case 9 -> "Mint";
            case 8 -> "Tiny Nick";
            case 7 -> "Minor Edge Wear";
            case 6 -> "Scuffed";
            case 5 -> "Light Crease";
            case 4 -> "Worn & Folded";
            case 3 -> "Heavily Creased";
            case 2 -> "Stained & Bent";
            case 1 -> "Completely Beat Up";
            default -> "Raw";
        };
    }

    public static boolean isCard(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof TradingCardItem;
    }

    public static boolean isTrophyPhoto(ItemStack stack) {
        return isCard(stack) && stack.hasTag() && stack.getTag().contains("PhotoOwner");
    }

    /** Raw playable copies: not photos, graded slabs, sleeves, or prismatic cards. */
    public static boolean isRawCollectible(ItemStack stack) {
        return isCard(stack) && !isTrophyPhoto(stack)
                && getGrade(stack) == 0 && getSleeve(stack) == 0 && getPrestige(stack) == 0;
    }

    public static boolean canDeposit(ItemStack stack) {
        return isRawCollectible(stack) && getFinish(stack) == CardFinish.NONE;
    }

    public static boolean canConsumeAsMaterial(ItemStack stack) {
        return isRawCollectible(stack);
    }

    /** Split exactly one copy off a stack, leaving the rest in place. */
    public static ItemStack takeOne(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack one = stack.copy();
        one.setCount(1);
        stack.shrink(1);
        return one;
    }

    public static ItemStack copyPreserving(ItemStack source) {
        if (source.isEmpty()) return ItemStack.EMPTY;
        ItemStack copy = source.copy();
        copy.setCount(1);
        return copy;
    }

    public static CardDefinition getDef(ItemStack stack) {
        if (stack.getItem() instanceof TradingCardItem cardItem) {
            return cardItem.getCardDef();
        }
        return null;
    }

    public static boolean isFlipped(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_FLIPPED);
    }

    public static void setFlipped(ItemStack stack, boolean flipped) {
        stack.getOrCreateTag().putBoolean(TAG_FLIPPED, flipped);
    }

    public static boolean isFoil(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_FOIL);
    }

    public static void setFoil(ItemStack stack, boolean foil) {
        if (foil) {
            stack.getOrCreateTag().putBoolean(TAG_FOIL, true);
        } else if (stack.hasTag()) {
            stack.getTag().remove(TAG_FOIL);
        }
    }

    public static int getGrade(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(10, tag.getInt(TAG_GRADE)));
    }

    public static void setGrade(ItemStack stack, int grade) {
        if (grade > 0) {
            stack.getOrCreateTag().putInt(TAG_GRADE, Math.min(10, grade));
        } else if (stack.hasTag()) {
            stack.getTag().remove(TAG_GRADE);
        }
    }

    public static boolean isChaos(ItemStack stack) {
        return isCard(stack) && stack.hasTag() && stack.getTag().getBoolean(TAG_CHAOS);
    }

    public static boolean isGold(ItemStack stack) {
        return isCard(stack) && stack.hasTag() && stack.getTag().getBoolean(TAG_GOLD);
    }

    public static CardFinish getFinish(ItemStack stack) {
        if (isGold(stack)) return CardFinish.GOLD;
        if (isChaos(stack)) return CardFinish.CHAOS;
        return CardFinish.NONE;
    }

    public static void setChaos(ItemStack stack, boolean chaos) {
        if (!isCard(stack)) return;
        if (chaos) {
            stack.getOrCreateTag().putBoolean(TAG_CHAOS, true);
            stack.getTag().remove(TAG_GOLD);
        } else if (stack.hasTag()) {
            stack.getTag().remove(TAG_CHAOS);
        }
    }

    public static void setGold(ItemStack stack, boolean gold) {
        if (!isCard(stack)) return;
        if (gold) {
            stack.getOrCreateTag().putBoolean(TAG_GOLD, true);
            stack.getTag().remove(TAG_CHAOS);
        } else if (stack.hasTag()) {
            stack.getTag().remove(TAG_GOLD);
        }
    }

    public static void setFinish(ItemStack stack, CardFinish finish) {
        if (finish == CardFinish.GOLD) setGold(stack, true);
        else if (finish == CardFinish.CHAOS) setChaos(stack, true);
        else {
            setGold(stack, false);
            setChaos(stack, false);
        }
    }

    public static void copyFinish(ItemStack source, ItemStack dest) {
        setFinish(dest, getFinish(source));
    }

    public static ItemStack applyFinish(ItemStack stack, CardFinish finish) {
        setFinish(stack, finish);
        return stack;
    }

    public static ItemStack createStack(String cardId, int count, boolean foil, int grade) {
        RegistryObject<Item> ro = ModItems.CARDS.get(cardId);
        if (ro == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(ro.get(), count);
        if (foil) setFoil(stack, true);
        if (grade > 0) setGrade(stack, grade);
        return stack;
    }

    public static ItemStack createStack(CardDefinition def, boolean foil, int grade) {
        return createStack(def.id(), 1, foil, grade);
    }

    private CardHelper() {}
}
