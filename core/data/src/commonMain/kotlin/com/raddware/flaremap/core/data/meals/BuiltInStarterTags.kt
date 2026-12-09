package com.raddware.flaremap.core.data.meals

/**
 * The food tags that ship with the app, in the file format [StarterTagParser] reads. Every name is a draft: the owner
 * reviews the list in QA (like the illness templates), and a tag changes only here, with no change to the code that
 * reads it. The names are English until the localization ADR lands; the [key] is what a later string table is keyed
 * by.
 */
internal object BuiltInStarterTags {
    val JSON: String = """
    {
      "version": 1,
      "tags": [
        { "key": "dairy", "name": "Dairy" },
        { "key": "gluten", "name": "Gluten" },
        { "key": "wheat", "name": "Wheat" },
        { "key": "eggs", "name": "Eggs" },
        { "key": "tree_nuts", "name": "Tree nuts" },
        { "key": "peanuts", "name": "Peanuts" },
        { "key": "soy", "name": "Soy" },
        { "key": "fish", "name": "Fish" },
        { "key": "shellfish", "name": "Shellfish" },
        { "key": "red_meat", "name": "Red meat" },
        { "key": "poultry", "name": "Poultry" },
        { "key": "pork", "name": "Pork" },
        { "key": "spicy", "name": "Spicy" },
        { "key": "fried_food", "name": "Fried food" },
        { "key": "processed_food", "name": "Processed food" },
        { "key": "added_sugar", "name": "Added sugar" },
        { "key": "sweets", "name": "Sweets" },
        { "key": "chocolate", "name": "Chocolate" },
        { "key": "citrus", "name": "Citrus" },
        { "key": "tomato", "name": "Tomato" },
        { "key": "onion", "name": "Onion" },
        { "key": "garlic", "name": "Garlic" },
        { "key": "legumes", "name": "Legumes" },
        { "key": "corn", "name": "Corn" },
        { "key": "rice", "name": "Rice" },
        { "key": "pasta", "name": "Pasta" },
        { "key": "bread", "name": "Bread" },
        { "key": "fruit", "name": "Fruit" },
        { "key": "cooked_vegetables", "name": "Cooked vegetables" },
        { "key": "raw_vegetables", "name": "Raw vegetables" },
        { "key": "fermented_food", "name": "Fermented food" },
        { "key": "fast_food", "name": "Fast food" },
        { "key": "sauces", "name": "Sauces" },
        { "key": "dairy_alternatives", "name": "Dairy alternatives" },
        { "key": "artificial_sweeteners", "name": "Artificial sweeteners" },
        { "key": "fizzy_drinks", "name": "Fizzy drinks" },
        { "key": "coffee", "name": "Coffee" },
        { "key": "tea", "name": "Tea" },
        { "key": "juice", "name": "Juice" },
        { "key": "takeaway", "name": "Takeaway" }
      ]
    }
    """.trimIndent()
}
