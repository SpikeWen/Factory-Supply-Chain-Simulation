package edu.duke.ece651.factorysim;

import edu.duke.ece651.factorysim.io.JsonConfigLoader;
import edu.duke.ece651.factorysim.model.ProductionDefinition;

public class App {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected one argument: input JSON file path");
        }
        JsonConfigLoader loader = new JsonConfigLoader();
        ProductionDefinition definition = loader.load(args[0]);
        System.out.println(definition);
    }
}
