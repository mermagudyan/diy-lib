# DIY Lib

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
operations and compose futures without blocking workers

For parallel CPU work, `cpu(modId, requestedWorkers, granted -> ...)` reports the available worker budget.
Count a coordinator thread that is waiting for its own workers as part of the grant. The grant lasts
until the task returns, so wait for all child work before returning to the caller.
Long-running loops with their own threads can check `cpuAllowance(requestedWorkers)` periodically and
park surplus workers at safe checkpoints, keeping their progress

Keep mutable Minecraft objects on their owning thread. Compute from a snapshot and use a
`SynchronBondage.Revision` per stream of results. Call `advance()` when replacing a request or closing a view.
Pass the returned token to `publishOn(token, minecraft::execute, apply)` to check the revision again on
the client thread before applying the result. Use `publish` for a short, atomic update of a plain data snapshot

An external CPU loop leaves one logical processor available by default. Set
`-Ddiylib.synchronBondage.reserve=0` for an isolated benchmark. The allowance accounts for the
granted DIY CPU work; it leaves other executors, thread priorities, and mod state under their owners' control

### Optional Fabric bridge

Mods can look up `diylib:synchron_bondage/v1` in `FabricLoader.getInstance().getObjectShare()`
after mod initialization. It is an immutable
`Map<String, BiFunction<String, Supplier<?>, CompletableFuture<?>>>` with keys `cpu` and `io`.
Call the selected function with your mod ID and a supplier. When the key is absent, keep using your
existing executor. The bridge accepts plain Java snapshots; apply the result through your own
client or server executor and check that the request is still current. Rejection signals backpressure

## Native shaders

Register a program from your client initializer with
`DiyShaders.register(id, fragmentId, samplesSource)`. Use your mod namespace for the ID. Put the fragment
at `assets/<mod>/shaders/<path>.fsh`. The default vertex stage is Minecraft's full-screen triangle,
which outputs `layout(location = 0) out vec2 texCoord`. There is an overload for a custom vertex stage
with the same three-vertex contract and no vertex buffers

```glsl
#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DiyShaderParams { vec4 Frame; vec4 Params; };
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;
void main() {
    fragColor = vec4(texCoord, 0.5 + 0.5 * sin(Frame.z + Params.x), 1.0);
}
```

`Frame.xy` is the actual output size in pixels and `Frame.z` is time in seconds. `Params` contains
the four floats supplied by the caller. A program registered with `samplesSource=true` also declares
`uniform sampler2D Source;` and receives a color `GpuTextureView` in `render`

Open one pass per output with `program.open(options)`. On the render thread, call
`pass.render(width, height, uniforms)` and, when it returns true, `pass.draw(graphics, x, y, width, height)`
for a gui element or `pass.output()` for another pass. Use separate passes for reading and writing
textures, and call `close()` when the screen or renderer is removed. Render each output once before
enqueueing its GUI draw calls. For a rejected or unavailable shader, draw your normal UI instead

`DiyShaderPass.Options` sets render scale, a pixel budget, update rate and texture filter per effect.
The pass reuses its color-only target and uniform buffer, skips identical procedural renders and
avoids uploading unchanged uniforms. `pass.stats()` reports submissions, reused outputs and target
allocations. `DiyShaders.backend()` returns Minecraft's active graphics API. No Iris dependency is needed
for these GLSL passes. Run the example in the debug menu with **Add component → Shader**

## Caching

`Diy.caches().create(name, AdaptiveCache.<K, V>builder(capacity))` registers a
bounded cache alongside the existing LRU cache. Choose `maximumWeight` for
entries with different memory costs. `expireAfterWrite`, `expireAfterAccess`
and `refreshAfterWrite` control when a result should expire or refresh

`getAsync` shares one load per key. Cancelling a returned future leaves the
shared load available to other callers. A configured loader supports bulk
requests and refreshing while callers still see the last successful value.
Supply an executor for blocking work. Use `invalidate` or `invalidateAll` when
the backing data changes. Check `stats()` and `weightedSize()` when tuning limits

## License

The source code is licensed under the [Mozilla Public License 2.0](LICENSE).
