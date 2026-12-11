# 0.32.2 — direct baked muzzle model selection

User reports no visible flash with0.32.1; previous static tests did not prove live
model selection and the previous proposed cause was not sufficient.
Replace property registration/predicate-driven selection with a baked model
wrapper that directly returns the firing BakedModel for a confirmed shot.
Explicitly register each firing model for baking, re-wrap after each resource
reload. Keep original base/firing geometry+transforms and barrel attachment.
Shot lifetime uses monotonic120ms rather than world ticks; independent of time
updates and tick ordering. Identity/slot safeguards retained. Server confirmed
shots only; no gameplay, network, input or world edits. Missing baked models
fail explicitly instead of silently rendering no flash.
Headless/static tests cannot validate live rendering or shader compatibility.
