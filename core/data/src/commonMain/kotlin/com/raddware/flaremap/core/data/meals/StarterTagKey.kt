package com.raddware.flaremap.core.data.meals

/**
 * The starter food tags (L10N-06). [storedName] is the tag's key in the starter file and in the `starter_key` column,
 * and never changes.
 */
public enum class StarterTagKey(internal val storedName: String) {
    Dairy("dairy"),
    Gluten("gluten"),
    Wheat("wheat"),
    Eggs("eggs"),
    TreeNuts("tree_nuts"),
    Peanuts("peanuts"),
    Soy("soy"),
    Fish("fish"),
    Shellfish("shellfish"),
    RedMeat("red_meat"),
    Poultry("poultry"),
    Pork("pork"),
    Spicy("spicy"),
    FriedFood("fried_food"),
    ProcessedFood("processed_food"),
    AddedSugar("added_sugar"),
    Sweets("sweets"),
    Chocolate("chocolate"),
    Citrus("citrus"),
    Tomato("tomato"),
    Onion("onion"),
    Garlic("garlic"),
    Legumes("legumes"),
    Corn("corn"),
    Rice("rice"),
    Pasta("pasta"),
    Bread("bread"),
    Fruit("fruit"),
    CookedVegetables("cooked_vegetables"),
    RawVegetables("raw_vegetables"),
    FermentedFood("fermented_food"),
    FastFood("fast_food"),
    Sauces("sauces"),
    DairyAlternatives("dairy_alternatives"),
    ArtificialSweeteners("artificial_sweeteners"),
    FizzyDrinks("fizzy_drinks"),
    Coffee("coffee"),
    Tea("tea"),
    Juice("juice"),
    Takeaway("takeaway"),
}

/** The entry whose stored name is [storedName], or `null` for one the app does not know. */
internal fun starterTagKeyOrNull(storedName: String): StarterTagKey? =
    StarterTagKey.entries.firstOrNull { it.storedName == storedName }
