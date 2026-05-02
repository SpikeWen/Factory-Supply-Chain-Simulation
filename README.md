# Factory Supply-Chain Simulation

A discrete-event factory simulation built in Java 21 with JavaFX. Buildings (Mines, Factories, Storage) produce and transport items along roads according to configurable scheduling policies.

## Architecture

The project follows an MVC pattern:

- **Model** (`model/`) — `Mine`, `Factory`, `Storage`, `Building`, `Road`, `Recipe`, `RequestPolicy`, `SourcePolicy`
- **Simulation** (`simulation/`) — `ProductionSimulation`, `World` (A\* road routing), `ConnectionManager`, `ConstructionManager`, `PolicyManager`
- **Controller** (`controller/`) — `SimulationController` bridges the UI and simulation backend
- **View** — CLI (`cli/`) and JavaFX GUI (`gui/FXApp`)
- **I/O** (`io/`) — JSON config loading, input validation, simulation assembly

## Requirements

- Java 21
- Gradle (wrapper included)

## Build & Run

```bash
# CLI mode
./gradlew run

# Run tests
./gradlew test

# Build fat jar
./gradlew assemble
```

### Docker

```bash
docker build -t factorysim .
docker run -it factorysim
```

## Configuration File Format

Pass a JSON file at startup to define the world. Example (`inputs/doors1.json`):

```json
{
  "types": [
    { "name": "door", "recipes": ["door"] }
  ],
  "buildings": [
    { "name": "D", "type": "door", "sources": ["W", "Hi", "Ha"] },
    { "name": "W", "mine": "wood", "sources": [] }
  ],
  "recipes": [
    { "output": "door", "ingredients": { "wood": 1, "handle": 1, "hinge": 3 }, "latency": 12 }
  ]
}
```

## CLI Commands

```
request 'ITEM' from 'BUILDING'     -- queue a production request
step <n>                           -- advance simulation by n cycles
finish                             -- run until all requests complete
connect 'SRC' to 'DST'            -- add a road between two buildings
disconnect 'SRC' from 'DST'       -- remove the road
build 'NAME' as 'TYPE' at X Y     -- construct a new building at grid coords
remove 'BUILDING'                  -- demolish a building
set policy request POLICY on TARGET
set policy source POLICY on TARGET
verbose <0|1|2>                    -- output verbosity level
help
```

### Scheduling Policies

**Request policies** (order in which a building picks its next job):
| Policy | Behavior |
|--------|----------|
| `fifo` | First-in, first-out (default) |
| `ready` | Prefer requests whose ingredients are already available |
| `sjf`  | Shortest job first |

**Source policies** (how a building chooses among supplier buildings):
| Policy | Behavior |
|--------|----------|
| `qlen`        | Pick the supplier with the shortest queue (default) |
| `simplelat`   | Pick the supplier with the lowest fixed latency |
| `recursivelat`| Pick the supplier with the lowest estimated end-to-end latency |

Policy targets: a quoted building name, `default` (change the global default), or `*` (apply to all buildings).

## GUI

Launch the JavaFX GUI via the `App` entry point. Left-click a building to select it as a connection source; left-click another building to connect them. Right-click for per-building actions (remove, set policy). The simulation can be stepped and requests submitted from the control panel on the right.

## Testing

```bash
./gradlew test
```

Tests use JUnit 5, TestFX (headless), and Mockito. Code coverage is measured with Clover:

```bash
./gradlew cloverGenerateReport
# report in app/build/reports/clover/
```
