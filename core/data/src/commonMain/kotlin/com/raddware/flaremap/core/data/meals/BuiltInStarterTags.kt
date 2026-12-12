package com.raddware.flaremap.core.data.meals

/**
 * The food tags that ship with the app, in the file format [StarterTagParser] reads. The file carries keys only
 * (L10N-06): each tag's name in each language is in `DataStrings.tags`, and an unrenamed tag shows the one of the app
 * language. Every name is a draft the owner reviews in QA, like the illness templates. A new tag needs its entry in
 * [StarterTagKey] and its name in each language.
 */
internal object BuiltInStarterTags {
    val JSON: String = """
    {
      "version": 1,
      "tags": [
        { "key": "dairy" },
        { "key": "gluten" },
        { "key": "wheat" },
        { "key": "eggs" },
        { "key": "tree_nuts" },
        { "key": "peanuts" },
        { "key": "soy" },
        { "key": "fish" },
        { "key": "shellfish" },
        { "key": "red_meat" },
        { "key": "poultry" },
        { "key": "pork" },
        { "key": "spicy" },
        { "key": "fried_food" },
        { "key": "processed_food" },
        { "key": "added_sugar" },
        { "key": "sweets" },
        { "key": "chocolate" },
        { "key": "citrus" },
        { "key": "tomato" },
        { "key": "onion" },
        { "key": "garlic" },
        { "key": "legumes" },
        { "key": "corn" },
        { "key": "rice" },
        { "key": "pasta" },
        { "key": "bread" },
        { "key": "fruit" },
        { "key": "cooked_vegetables" },
        { "key": "raw_vegetables" },
        { "key": "fermented_food" },
        { "key": "fast_food" },
        { "key": "sauces" },
        { "key": "dairy_alternatives" },
        { "key": "artificial_sweeteners" },
        { "key": "fizzy_drinks" },
        { "key": "coffee" },
        { "key": "tea" },
        { "key": "juice" },
        { "key": "takeaway" }
      ]
    }
    """.trimIndent()
}
