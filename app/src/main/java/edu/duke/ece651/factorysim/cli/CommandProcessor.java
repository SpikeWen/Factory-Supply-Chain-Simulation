package edu.duke.ece651.factorysim.cli;

import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import edu.duke.ece651.factorysim.controller.SimulationController;
import edu.duke.ece651.factorysim.model.RequestPolicy;
import edu.duke.ece651.factorysim.model.SourcePolicy;

/**
 * Processes command-line input for the factory simulation.
 */
public class CommandProcessor {
  private static final Pattern REQUEST_PATTERN = Pattern.compile("request '([^']+)' from '([^']+)'");
  private static final Pattern CONNECT_PATTERN = Pattern.compile("connect '([^']+)' to '([^']+)'");
  private static final Pattern BUILD_PATTERN =
      Pattern.compile("build '([^']+)' as '([^']+)' at (-?\\d+) (-?\\d+)");
  private static final Pattern SET_POLICY_PATTERN = Pattern.compile(
      "set policy (request|source) (default|'([^']+)') on (default|\\*|'([^']+)')");

  private SimulationController controller;

  public CommandProcessor(edu.duke.ece651.factorysim.simulation.Simulation simulation) {
    this.controller = new SimulationController(simulation);
  }

  /**
   * Runs the command loop using standard input.
   */
  public void run() {
    run(new Scanner(System.in));
  }

  /**
   * Runs the command loop using the given scanner.
   */
  public void run(Scanner scanner) {
    while (true) {
      System.out.print(controller.getCurrentCycle() + "> ");
      if (!scanner.hasNextLine()) {
        break;
      }
      String line = scanner.nextLine();
      execute(line);
    }
  }

  /**
   * Executes one command line.
   */
  public void execute(String line) {
    if (line == null) {
      return;
    }

    String trimmed = line.trim();
    if (trimmed.isEmpty()) {
      return;
    }

    String[] parts = trimmed.split("\\s+");
    String command = parts[0];

    switch (command) {
      case "request":
        handleRequest(trimmed);
        break;
      case "step":
        handleStep(parts);
        break;
      case "finish":
        handleFinish(parts);
        break;
      case "help":
        printHelp();
        break;
      case "verbose":
        handleVerbose(parts);
        break;
      case "connect":
        handleConnect(trimmed);
        break;
      case "disconnect":
        handleDisconnect(trimmed);
        break;
      case "build":
        handleBuild(trimmed);
        break;
      case "remove":
        handleRemove(trimmed);
        break;
      case "set":
        handleSetPolicy(trimmed);
        break;
      default:
        System.out.println("Invalid command. Type 'help' for usage.");
    }
  }

  private void printHelp() {
    System.out.println("Available commands:");
    System.out.println("  request 'ITEM' from 'BUILDING'");
    System.out.println("  step <number>");
    System.out.println("  finish");
    System.out.println("  help");
    System.out.println("  verbose <0|1|2>");
    System.out.println("  connect 'SRC' to 'DST'");
    System.out.println("  disconnect 'SRC' from 'DST'");
    System.out.println("  build 'NAME' as 'TYPE' at X Y");
    System.out.println("  remove 'BUILDING'");
    System.out.println("  set policy request POLICY on TARGET");
    System.out.println("  set policy source POLICY on TARGET");
  }

  /**
   * Handles the "build" command.
   */
  private void handleBuild(String line) {
    Matcher m = BUILD_PATTERN.matcher(line);

    if (!m.matches()) {
      System.out.println("Invalid build command");
      return;
    }

    String name = m.group(1);
    String type = m.group(2);
    int x = Integer.parseInt(m.group(3));
    int y = Integer.parseInt(m.group(4));
    controller.buildBuilding(name, type, x, y);
  }

  /**
   * Handles the "connect" command.
   */
  private void handleConnect(String line) {
    Matcher m = CONNECT_PATTERN.matcher(line);

    if (!m.matches()) {
      System.out.println("Invalid connect command");
      return;
    }

    String src = m.group(1);
    String dst = m.group(2);

    controller.connect(src, dst);
  }

  private void handleDisconnect(String line) {
    Pattern p = Pattern.compile("disconnect '([^']+)' from '([^']+)'");
    Matcher m = p.matcher(line);

    if (!m.matches()) {
      System.out.println("Invalid disconnect command. Usage: disconnect 'SRC' from 'DST'");
      return;
    }

    controller.disconnect(m.group(1), m.group(2));
  }

  private void handleRemove(String line) {
    Pattern p = Pattern.compile("remove '([^']+)'");
    Matcher m = p.matcher(line);

    if (!m.matches()) {
      System.out.println("Invalid remove command. Usage: remove 'BUILDING'");
      return;
    }

    controller.removeBuilding(m.group(1));
  }

  /**
   * Handles the "verbose" command.
   */
  private void handleVerbose(String[] parts) {
    if (parts.length != 2) {
      System.out.println("Invalid verbose command");
      return;
    }

    try {
      int level = Integer.parseInt(parts[1]);

      if (level < 0 || level > 2) {
        System.out.println("Verbosity must be 0, 1, or 2");
        return;
      }

      controller.setVerbosity(level);

    } catch (NumberFormatException e) {
      System.out.println("Verbosity must be a number");
    }
  }

  /**
   * Handles a request command.
   */
  private void handleRequest(String line) {
    Matcher m = REQUEST_PATTERN.matcher(line);

    if (!m.matches()) {
      System.out.println("Invalid request command");
      return;
    }

    String item = m.group(1);
    String building = m.group(2);

    controller.request(item, building);
  }

  private void handleSetPolicy(String line) {
    Matcher m = SET_POLICY_PATTERN.matcher(line);
    if (!m.matches()) {
      System.out.println("Invalid set policy command");
      return;
    }

    String policyType = m.group(1);
    boolean useDefaultPolicy = "default".equals(m.group(2));
    String policyName = useDefaultPolicy ? null : m.group(3);
    boolean quotedTarget = m.group(5) != null;
    String target = extractPolicyTarget(m.group(4), m.group(5));
    boolean defaultTarget = !quotedTarget && "default".equals(target);
    boolean allTargets = !quotedTarget && "*".equals(target);

    try {
      boolean success;
      if ("request".equals(policyType)) {
        RequestPolicy policy = useDefaultPolicy ? null : RequestPolicy.fromName(policyName);
        success = controller.setRequestPolicy(
            target, policy, useDefaultPolicy, defaultTarget, allTargets);
      } else {
        SourcePolicy policy = useDefaultPolicy ? null : SourcePolicy.fromName(policyName);
        success = controller.setSourcePolicy(
            target, policy, useDefaultPolicy, defaultTarget, allTargets);
      }

      if (!success) {
        System.out.println("Error: building '" + target + "' not found.");
      }
    } catch (IllegalArgumentException e) {
      System.out.println(e.getMessage());
    }
  }

  private String extractPolicyTarget(String rawTarget, String quotedTarget) {
    if (quotedTarget != null) {
      return quotedTarget;
    }
    return rawTarget;
  }

  /**
   * Handles a step command.
   */
  private void handleStep(String[] parts) {
    if (parts.length != 2) {
      System.out.println("Invalid step command. Usage: step <number>");
      return;
    }

    try {
      int n = Integer.parseInt(parts[1]);
      controller.step(n);
    } catch (NumberFormatException e) {
      System.out.println("Invalid step command: must be a number");
    }
  }

  /**
   * Handles a finish command.
   */
  private void handleFinish(String[] parts) {
    if (parts.length != 1) {
      System.out.println("Invalid finish command");
      return;
    }

    controller.finish();
    throw new RuntimeException("Simulation finished");
  }
}
