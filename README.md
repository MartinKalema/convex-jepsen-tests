# Convex Jepsen Tests

This repository is a dedicated Jepsen test suite for self-hosted Convex
clusters.

## Repository Location

This repository intentionally lives separately from the Convex horizontal
scaling backend fork.

- GitHub: `https://github.com/MartinKalema/convex-jepsen-tests`
- Local working copy: `/Users/martin/Desktop/convex-jepsen-tests`
- Related backend repository: `/Users/martin/Desktop/convex-horizontal-scaling`

The separation keeps the formal Jepsen harness independent from the backend
fork's Docker scripts and integration tests.

It follows the same high-level structure used by Jepsen's public system suites:

- `project.clj`
- `src/jepsen/convex/cli.clj`
- `src/jepsen/convex/db.clj`
- `src/jepsen/convex/client.clj`
- `src/jepsen/convex/nemesis.clj`
- `src/jepsen/convex/workload/*.clj`

## Current status

This repo is intentionally scaffolded first, before wiring the full Convex
cluster automation and API client.

Right now it provides:

- a standalone Git repository on `main`
- a Jepsen-style CLI entrypoint
- a placeholder Convex DB adapter namespace
- a placeholder Convex client namespace
- a first workload wrapper for linearizable register testing

What still needs to be implemented next:

1. Convex cluster lifecycle in `db.clj`
2. Convex API or harness integration in `api.clj` and `client.clj`
3. Real fault injection in `nemesis.clj`
4. Additional workloads like bank and transactional append

## Intended first milestone

The first serious milestone for this repo is:

1. bring up a self-hosted Convex cluster from Jepsen
2. run a no-op Jepsen test cleanly
3. run a linearizable register workload with no faults
4. add kill and partition nemeses

## Planned usage

Once Leiningen and dependencies are available, the normal Jepsen commands will
look like:

```bash
lein run test --workload none
lein run serve
```

Later, once the client is wired:

```bash
lein run test --workload register
```
