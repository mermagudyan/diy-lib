# DIY Lib

This branch builds one Fabric JAR for Minecraft 26.1, 26.1.2 and 26.2. It includes
the shared UI, caching and background-task APIs. For custom shader passes or
region blur, use the 26.3 edition. This edition exposes Minecraft's built-in
fullscreen UI blur.

The mermagudyan library for user interfaces, rendering, and background tasks in Minecraft mods.

## Setup

- LOL

## Debug UI

Add `-Ddiylib.debug=true` to the client's JVM parameters.

**Shift+Alt+]** opens the console, and **Shift+Alt+L** opens the debug menu. You can change the primary key for each shortcut in Minecraft.

## Synchron bondage

Submit background work with your mod ID through `Diy.synchronBondage().cpu(modId, supplier)` or
`io(modId, supplier)`. The bounded CPU and I/O queues rotate between waiting mods. A full queue returns
a failed future with `RejectedExecutionException`. Keep tasks short, check cancellation inside longer
operations and compose futures without blocking workers.

For parallel CPU work, `cpu(modId, requestedWorkers, granted -> ...)` reports the available worker budget.
Count a coordinator thread that is waiting for its own workers as part of the grant. The grant lasts
until the task returns, so wait for all child work before returning to the caller.
Long-running loops with their own threads can check `cpuAllowance(requestedWorkers)` periodically and
park surplus workers at safe checkpoints, keeping their progress.

Keep mutable Minecraft objects on their owning thread. Compute from a snapshot and use a
`SynchronBondage.Revision` per stream of results. Call `advance()` when replacing a request or closing a view.
Pass the returned token to `publishOn(token, minecraft::execute, apply)` to check the revision again on
the client thread before applying the result. Use `publish` for a short, atomic update of a plain data snapshot.

An external CPU loop leaves one logical processor available by default. Set
`-Ddiylib.synchronBondage.reserve=0` for an isolated benchmark. The allowance accounts for the
granted DIY CPU work; it leaves other executors, thread priorities, and mod state under their owners' control.

### Optional Fabric bridge

Mods can look up `diylib:synchron_bondage/v1` in `FabricLoader.getInstance().getObjectShare()`
after mod initialization. It is an immutable
`Map<String, BiFunction<String, Supplier<?>, CompletableFuture<?>>>` with keys `cpu` and `io`.
Call the selected function with your mod ID and a supplier. When the key is absent, keep using your
existing executor. The bridge accepts plain Java snapshots; apply the result through your own
client or server executor and check that the request is still current. Rejection signals backpressure.

## Caching

`Diy.caches().create(name, AdaptiveCache.<K, V>builder(capacity))` registers a
bounded cache alongside the existing LRU cache. Choose `maximumWeight` for
entries with different memory costs. `expireAfterWrite`, `expireAfterAccess`
and `refreshAfterWrite` control when a result should expire or refresh.

`getAsync` shares one load per key. Cancelling a returned future leaves the
shared load available to other callers. A configured loader supports bulk
requests and refreshing while callers still see the last successful value.
Supply an executor for blocking work. Use `invalidate` or `invalidateAll` when
the backing data changes. Check `stats()` and `weightedSize()` when tuning limits.

## License

The source code is licensed under the [Mozilla Public License 2.0](LICENSE).
