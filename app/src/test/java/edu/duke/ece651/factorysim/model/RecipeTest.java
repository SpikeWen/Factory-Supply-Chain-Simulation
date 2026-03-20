package edu.duke.ece651.factorysim.model;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeTest {
    @Test
    void test_getters() {
        Map<String, Integer> ingredients = new LinkedHashMap<>();
        ingredients.put("wood", 1);
        ingredients.put("hinge", 3);
        Recipe recipe = new Recipe("door", ingredients, 12);

        assertEquals("door", recipe.getOutput());
        assertEquals(ingredients, recipe.getIngredients());
        assertEquals(12, recipe.getLatency());
    }

    @Test
    void test_isRawResource() {
        Recipe rawRecipe = new Recipe("metal", new LinkedHashMap<>(), 1);
        Recipe normalRecipe = new Recipe("hinge", Map.of("metal", 1), 1);

        assertTrue(rawRecipe.isRawResource());
        assertFalse(normalRecipe.isRawResource());
    }

    @Test
    void test_equals() {
        Map<String, Integer> ingredients1 = new LinkedHashMap<>();
        ingredients1.put("metal", 1);
        Map<String, Integer> ingredients2 = new LinkedHashMap<>();
        ingredients2.put("metal", 1);

        Recipe recipe = new Recipe("metal", new LinkedHashMap<>(), 1);
        Recipe left = new Recipe("hinge", ingredients1, 1);
        Recipe right = new Recipe("hinge", ingredients2, 1);
        Recipe differentOutput = new Recipe("handle", Map.of("metal", 1), 1);
        Recipe differentIngredients = new Recipe("hinge", Map.of("metal", 2), 1);
        Recipe differentLatency = new Recipe("hinge", Map.of("metal", 1), 2);

        assertTrue(recipe.equals(recipe));
        assertFalse(recipe.equals(null));
        assertFalse(recipe.equals("not a recipe"));
        assertEquals(left, right);
        assertEquals(right, left);
        assertNotEquals(left, differentOutput);
        assertNotEquals(left, differentIngredients);
        assertNotEquals(left, differentLatency);
    }

    @Test
    void test_hashCode() {
        Recipe left = new Recipe("hinge", Map.of("metal", 1), 1);
        Recipe right = new Recipe("hinge", Map.of("metal", 1), 1);

        assertEquals(left.hashCode(), right.hashCode());
    }

    @Test
    void test_toString() {
        Recipe recipe = new Recipe("door", Map.of("wood", 1, "hinge", 3), 12);

        String text = recipe.toString();

        assertTrue(text.contains("output='door'"));
        assertTrue(text.contains("ingredients="));
        assertTrue(text.contains("latency=12"));
    }
}
