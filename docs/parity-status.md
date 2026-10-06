# Psi 1.7.10 behavior parity status

The current legacy foundation supports real NBT documents, isolated compilation and
execution, and three source-derived component behaviors. This is unit/artifact
verification; CAD use and in-game spell casting are not implemented.

| Stable component ID | Isolated common behavior | Game/client integration still absent |
| --- | --- | --- |
| `psi:constant_number` | Reads `constantValue`; empty/missing, over five characters or failed parsing returns Double zero; parses other values with `Double.parseDouble`. Nonfinite Numbers fail at parameter consumption. | Number editor, keystrokes and presentation |
| `psi:operator_sum` | Required Number inputs 1/2, optional input 3 defaults to zero; returns Double; contributes complexity 1. | Game registration, progression/unlock and editor presentation |
| `psi:trick_debug` | Required Any target, optional Number label; uses `String.valueOf(target)`, source int-range label condition and `[label] target`; injected debug sink; no metadata contribution. | Caster chat delivery, AQUA/reset styles and client/game adapters |

`BasicSpellPieces.registry()` creates a fresh registry containing exactly these
three behaviors. Historic underscore aliases follow existing registry normalization.
Other component IDs remain unknown to compilation; the document codec continues to
preserve their data without supplying placeholder behavior.

The real codec-round-tripped fixture uses Debug (4,4), Sum (5,4), and Number values
1.5 at (5,3), 2.5 at (6,4). It produces `4.0`, complexity 1, bandwidth 3, potency,
cost and projection 0. Tests also cover the enabled third sum input, missing/invalid/
overlong constants, NaN and overflow infinity (`1e309`), five-character limits,
negative zero, decimal and out-of-int-range labels, required inputs, repeated
execution, independent result/stop state and compiler document copies.

## Remaining acceptance

The final acceptance scope remains all **173 components and all current content**.
Three isolated behaviors do not establish a complete port. Connectors, remaining
components, world/caster adapters, CAD checks, energy/multipliers, prediction, delay,
error handlers, permissions and live player/config/unlock adapters remain absent.
There has been no client or dedicated-server launch verification for this chain.

The compiler currently hashes raw document NBT with coordinates, while source
`SpellPiece.hashCode()` hashes canonical `toNBT()`. Both use HashSet dependency
traversal. Full-content acceptance must verify sibling action ordering and observable
execution when aliases/extension tags cause raw and canonical hashes to differ,
using all real component behaviors. The independent sibling dependency tests prove
that both siblings precede the consumer; complete permutation parity is deferred.
