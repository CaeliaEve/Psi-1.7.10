# Conjure review

Production 9576010, November 11, 2026. Two independent gpt-6.1-sol read-only agents
reviewed common/native and client/render paths. Native review identified mutable
ItemStack NBT aliasing; the existing CAD method reproduced it, then passed after
copying serialization boundaries. Final review confirmed paid casts, original TTL,
mode invariance, snapshots and all three reachable prediction barriers.

Render review identified expanded-AABB light sampling, client chunkExists always
returning true and the need to establish client texture unit0. The corrected path
matches pinned modern parent formulas and restores GLSM/lightmap state. Final source
and local API reviews reported no remaining material findings. Actual visual/GL
acceptance remains open. Root inspected actual logs/XML and the final archive.
See [validation](../conjure-validation.md) for failed attempts and precise scope.
