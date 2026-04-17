# Convex Jepsen Suite Plan

This plan belongs to the dedicated Convex Jepsen repository:

- GitHub: `https://github.com/MartinKalema/convex-jepsen-tests`
- Local working copy: `/Users/martin/Desktop/convex-jepsen-tests`

The related backend implementation fork remains separate at:

- Local working copy: `/Users/martin/Desktop/convex-horizontal-scaling`

## What Jepsen's public suites consistently do

Across the Jepsen framework, `jepsen-io/postgres`, and `jepsen-io/nats`, the
same separation of concerns shows up over and over:

- `project.clj`
  Declares Clojure + Jepsen dependencies and points `:main` at a CLI namespace.
- `src/jepsen/<system>/cli.clj`
  The entrypoint. Parses CLI flags, chooses workloads, chooses nemeses, and
  assembles the final test map.
- `src/jepsen/<system>/db.clj`
  Owns cluster lifecycle: install, configure, start, stop, pause, kill,
  teardown, and log collection.
- `src/jepsen/<system>/client.clj`
  Owns client connections, request execution, and error classification.
- `src/jepsen/<system>/nemesis.clj`
  Only exists when built-in nemeses are not enough. Richer suites use this to
  package custom fault combinations and target-selection logic.
- `src/jepsen/<system>/workload/*.clj`
  System-specific wrappers around Jepsen's reusable workload/checker building
  blocks like bank, linearizable-register, and Elle append/cycle tests.
- `resources/`
  Static config files copied to cluster nodes.
- `README.md`
  How to provision nodes, run tests, and inspect `store/latest`.

This is the structure we should copy. Jepsen suites are usually thin glue over:

- Jepsen's reusable test/checker libraries
- a system-specific DB adapter
- a system-specific client

They do **not** put everything into one big file.

## Relevant upstream references

These are the best models for a Convex suite:

- Jepsen framework
  - `doc/whats-here.md`
  - `doc/tutorial/01-scaffolding.md`
  - `doc/tutorial/05-nemesis.md`
  - `jepsen/src/jepsen/tests/bank.clj`
  - `jepsen/src/jepsen/tests/linearizable_register.clj`
  - `jepsen/src/jepsen/tests/cycle/append.clj`
- Postgres suite
  - `postgres/project.clj`
  - `postgres/src/jepsen/postgres/cli.clj`
  - `postgres/src/jepsen/postgres/db.clj`
  - `postgres/src/jepsen/postgres/client.clj`
  - `postgres/src/jepsen/postgres/workload/append.clj`
- NATS suite
  - `project.clj`
  - `src/jepsen/nats/cli.clj`
  - `src/jepsen/nats/db.clj`
  - `src/jepsen/nats/nemesis.clj`

## Recommended repo layout for Convex

```text
convex-jepsen/
  README.md
  project.clj
  resources/
    convex.env
    docker-compose.yml
  src/
    jepsen/
      convex/
        cli.clj
        db.clj
        client.clj
        nemesis.clj
        api.clj
        workload/
          register.clj
          bank.clj
          txn_append.clj
  test/
```

Notes:

- `api.clj` is worth splitting out early because Convex access is likely the
  awkward part. We may need HTTP, WebSocket, or a small purpose-built harness
  app sitting in front of Convex.
- `test/` can stay mostly empty at first. In Jepsen repos, the repo itself is
  the test harness; the runtime artifacts land in `store/`.

## What each Convex file should do

### `project.clj`

Should look like the Jepsen system repos:

- `org.clojure/clojure`
- `jepsen`
- HTTP/WebSocket/JWT deps if needed for Convex access
- `:main jepsen.convex.cli`

### `src/jepsen/convex/cli.clj`

Responsibilities:

- define workloads map
- define supported nemeses
- parse CLI flags
- construct a final test name
- choose built-in vs custom nemesis package
- merge:
  - base Jepsen test
  - Convex DB adapter
  - chosen workload
  - checker bundle
  - generator bundle
- expose:
  - `single-test-cmd`
  - `test-all-cmd`
  - `serve-cmd`

### `src/jepsen/convex/db.clj`

Responsibilities:

- bring up/down the self-hosted Convex cluster
- talk to Docker or remote nodes
- seed config
- start/stop/pause/kill relevant services
- gather logs and possibly snapshots

For our specific system, this will likely own:

- Convex node processes
- NATS/JetStream
- Postgres
- optional partition-specific node targeting

### `src/jepsen/convex/client.clj`

Responsibilities:

- open and close connections to the system under test
- map Jepsen ops to Convex reads/mutations
- classify failures carefully:
  - definite fail
  - info/unknown
  - retriable

This is where we protect checker soundness. Jepsen expects the client layer to
be honest about whether an op definitely happened, definitely failed, or is
ambiguous.

### `src/jepsen/convex/nemesis.clj`

Start simple.

We should reuse built-in Jepsen nemeses first:

- `:kill`
- `:pause`
- `:partition`
- `:clock`

Only add a custom Convex nemesis when needed for:

- NATS-only partitions
- leader-targeted kill/pause
- partition-owner targeted faults
- mixed service faults across Convex + NATS + Postgres

### `src/jepsen/convex/workload/*.clj`

This is where we should spend most of the design effort.

The best practice from upstream suites is:

- wrap Jepsen's existing workload/checker packages instead of reinventing them
- keep system-specific transaction encoding here
- keep generic correctness logic in Jepsen/Elle

## Recommended workload order

### 1. `register`

Start here.

Wrap `jepsen.tests.linearizable_register/test`.

Why first:

- smallest surface area
- easiest to debug
- excellent for failover, stale reads, write routing, and leader changes
- gets the DB adapter and client plumbing working quickly

This workload answers:

- can Convex preserve linearizable single-key semantics under failover?
- do follower/replica routing bugs show up?
- do stale reads leak through?

### 2. `bank`

Second.

Wrap `jepsen.tests.bank/test`.

Why second:

- good invariant-based test
- easy to explain failures
- naturally exercises multi-key updates
- closer to real application behavior

For Convex, bank transfers are a strong fit for:

- mutation atomicity
- cross-partition correctness
- retry behavior under OCC conflicts

### 3. `txn_append`

Third.

Wrap `jepsen.tests.cycle.append/test` / Elle list-append style workloads.

Why third:

- strongest transactional signal
- catches subtle anomalies
- hardest client encoding

This is the workload most likely to reveal problems in:

- cross-partition OCC
- 2PC
- replicated visibility ordering
- failover plus commit ordering

## Best first milestone

The best first milestone is **not** "full Jepsen for all Convex features".

It is:

1. stand up a Jepsen repo with the standard layout
2. implement `db.clj` against the self-hosted Docker cluster
3. implement a minimal `client.clj`
4. get a `register` workload running end to end
5. add `kill` and `partition` faults

If we do that well, the rest of the suite has a clean place to grow.

## Convex-specific design question we need to settle early

How should Jepsen clients talk to Convex?

Options:

1. Direct Convex API
   Best if there is a stable HTTP or WebSocket interface we can call cleanly
   from the JVM.

2. Thin harness service
   A tiny app sitting in front of Convex exposing simple HTTP endpoints like
   `/read`, `/write`, `/cas`, `/transfer`, `/txn`.

3. Shell/CLI wrapper
   Worst option. Fine for experiments, bad for a serious suite.

Recommendation:

- use a thin harness service if direct JVM access to Convex is awkward
- keep Jepsen focused on correctness, not SDK friction

## How the first Convex suite should differ from the horizontal-scaling repo's current shell tests

The current shell tests are useful scenario tests, but a Jepsen suite adds:

- histories Jepsen/Elle can analyze formally
- first-class ambiguous op handling
- reusable workload generators
- reusable nemesis packages
- better minimization and repeatability of anomalies

So the Jepsen suite should complement, not replace, the existing shell suite.

## Immediate next steps once the repo exists locally

1. create `project.clj`
2. create `src/jepsen/convex/cli.clj`
3. create `src/jepsen/convex/db.clj`
4. create `src/jepsen/convex/client.clj`
5. create `src/jepsen/convex/workload/register.clj`
6. wire `lein run test` and `lein run serve`
7. point `db.clj` at the existing Convex self-hosted Docker topology
8. run a no-op Jepsen test
9. run a register test with no faults
10. add kill and partition nemeses
