# Psi 1.7.10 behavior parity status

The legacy backport supports real NBT documents, isolated compilation/execution,
five source-derived component behaviors, registered CAD component/stat/battery
storage, native energy application and three Forge client synchronization messages.
This is automated fixture/artifact verification; in-game spell casting is not implemented.

| Stable component ID | Isolated common behavior | Game/client integration still absent |
| --- | --- | --- |
| `psi:constant_number` | Reads `constantValue`; empty/missing, over five characters or failed parsing returns Double zero; parses other values with `Double.parseDouble`. Nonfinite Numbers fail at parameter consumption. | Number editor, keystrokes and presentation |
| `psi:operator_sum` | Required Number inputs 1/2, optional input 3 defaults to zero; returns Double; contributes complexity 1. | Game registration, progression/unlock and editor presentation |
| `psi:trick_debug` | Required Any target, optional Number label; uses `String.valueOf(target)`, source int-range label condition and `[label] target`; injected debug sink; no metadata contribution. | Caster chat delivery, AQUA/reset styles and client/game adapters |
| `psi:connector` | Required Any target (`psi.spellparam.target`, historic `_target`); redirects lookup to that side; no metadata contribution or execution action. | Game registration, progression/unlock, connector presentation |
| `psi:cross_connector` | Required distinct from1/to1/from2/to2 sides; an incoming lookup opposite to to1 follows from1, opposite to to2 follows from2, otherwise OFF; contributes complexity 1 once when reached; no execution action. | Game registration, progression/unlock, channel presentation |

`BasicSpellPieces.registry()` creates a fresh registry containing exactly these
five behaviors. Historic underscore aliases follow existing registry normalization.
Other component IDs remain unknown to compilation; the document codec continues to
preserve their data without supplying placeholder behavior.

The real codec-round-tripped fixture uses Debug (4,4), Sum (5,4), and Number values
1.5 at (5,3), 2.5 at (6,4). It produces `4.0`, complexity 1, bandwidth 3, potency,
cost and projection 0. Tests also cover the enabled third sum input, missing/invalid/
overlong constants, NaN and overflow infinity (`1e309`), five-character limits,
negative zero, decimal and out-of-int-range labels, required inputs, repeated
execution, independent result/stop state and compiler document copies.

Redirect lookup validates all parameters of every reached connector before remapping,
including unused cross channels. A required OFF side reports `psi.spellerror.unsetparam`
at the connector; enabled lookup ending at an empty/outside cell or a cross channel
without a matching output reports `psi.spellerror.nullparam` at the consumer. Duplicate
enabled cross sides report `psi.spellerror.samesideparams` at the connector. Redirection
visits are tracked by both cell and incoming direction, so a legitimate second channel
on the same walk is accepted, but a repeated pair reports `psi.spellerror.loop` without
coordinates, matching source grid errors. Cross complexity counts once across repeated
walks, parameters and entries. Executable dependencies retain the existing HashSet
traversal and shared Action move rules; only the final resolved component is executed.
Codec-round-tripped connector tests cover four directions, both cross channels in four
orientations, literal outputs, direct/double lookup, real Sum inputs, parameter aliases,
empty targets, loops, validation precedence, evaluation types and metadata deduplication.

## Isolated player energy

PlayerPsiState preserves original player NBT defaults, anchors and unknown
extensions, with deep copies and the source custom-data initialization distinction.
PsiRegeneration matches source allocation, configurable rate/order/limits,
overflow healing and cooldown modifier sequencing. PsiEnergyDeduction returns
immutable payment/overflow results and mutates player energy/cooldown/overflow;
the test battery changes a real numeric balance. The source damage formula and
infinite-CAD/shatter branches are implemented. Each task passed independent review;
the overall energy review and final regression re-review passed. The final full
offline build executed 135 tests with zero failures/errors/skips. Validation is recorded in
[energy validation](energy-validation.md).

Real IExtendedEntityProperties storage, mutable customData, watched 5000/25
attributes and preInit construction/Clone registration now pass independent task
and overall review. Actual engine death copies (both keepInventory settings) and
shared dimension transfer/rebinding are covered by real Forge fixtures. The final
build ran 145 tests with no failures/errors/skips; see
[player binding validation](player-binding-validation.md).

Real CAD ItemStacks now have identity slots, legacy component reads, source battery
behavior and a real Forge stat/default-creative/addon event chain. All 36 static
definitions/component items are registered and original resource bytes are retained.
Both tasks and the overall CAD review passed; the final build from absent production
outputs ran 154 tests with zero failures/errors/skips and 50 Java8 runtime base classes.
See [CAD validation](cad-validation.md) for actual evidence and TDD process boundaries.
Dynamic Rainbow/Psi colorizers remain unregistered (36 of 38 components). CAD
time/memory/bullets and cost/casting remain integration gates.
No game, client, dedicated-server, multiplayer or rendering verification follows
from these isolated calculations. Component coverage remains five of 173.

## Player energy runtime and synchronization

Unique CAD selection scans the complete native inventory and returns the actual
stack only when unambiguous. A real cancellable Forge regeneration event applies
source ordering to player energy/cooldown and CAD batteries. Native overload
damage occurs after payment and before marking overflow, synchronization and
server snapshot saving; listener changes are read live.

SimpleNetworkWrapper channel psi implements 3 of 16 baseline messages: full
state, deduction and overflow. Actual registered codecs/handlers, native owner
channels and real FML lifecycle/tick events are tested. Client network handlers
snapshot into a connection FIFO; START ticks apply it, first-login data waits for
the player, and stale handlers cannot erase new-connection messages. Source
energy interpolation and 20-tick deduction animation state are nonpersistent.

All three task reviews and the overall review passed without Critical/Important
findings. The clean full build ran 172 tests in 20 suites with no failures/errors/
skips, retaining all prior cases. All69 base classes are Java8; 36 resources retain
their source byte hashes. See [energy runtime validation](energy-runtime-validation.md).
The precise post-reduction/pre-absorption incoming-damage hook is installed and
covered through transformed native player methods, both config registration
orders, real armor/hurt events, native owner packets and nested overload.
See [damage hook validation](damage-hook-validation.md); launched-game acceptance remains open.
Actual client singleton ticking, game/server launch, reconnect/multiplayer and
Angelica rendering still require launched-game acceptance.

## Remaining acceptance

The final acceptance scope remains all **173 components and all current content**.
Five isolated behaviors do not establish a complete port. Remaining
components, world/caster adapters, CAD checks, energy/multipliers, prediction, delay,
error handlers, permissions and live player/config/unlock adapters remain absent.
There has been no client or dedicated-server launch verification for this chain.

The compiler currently hashes raw document NBT with coordinates, while source
`SpellPiece.hashCode()` is `Objects.hash(x, y, toNBT())`, using coordinates and
canonical NBT only, with no class factor. Source `SpellPiece.equals()` separately
requires the same class, coordinates and canonical NBT. Both use HashSet dependency
traversal. Full-content acceptance must verify sibling action ordering and observable
execution when aliases/extension tags cause raw and canonical hashes to differ,
using all real component behaviors. The independent sibling dependency tests prove
that both siblings precede the consumer; complete permutation parity is deferred.

Future Programmer/server packet adapters must pass untrusted NBT through the real
`SpellDocumentCodec` structural and direction validation before compilation, while
preserving unknown component data and root/entry extensions. Publicly constructed
`PieceDocument` instances do not imply Codec validation. See
[compiler validation](compiler-validation.md) for the evidence and remaining gates.
