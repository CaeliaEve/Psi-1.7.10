## Summary

<!-- Describe what this PR changes and why. -->

## Type of Change

- [ ] Bug fix
- [ ] New feature / mod compatibility
- [ ] Documentation / localization / build tooling

## Verification Checklist

- [ ] `./gradlew test reobfJar` passes locally with 0 failures/skipped tests
- [ ] Verified in-game (`runClient25` / `runServer25`) if gameplay, rendering, or networking changed
- [ ] No client-only classes (`net.minecraft.client.*`, `org.lwjgl.*`, `com.gtnewhorizons.angelica.*`) imported in `vazkii.psi.Psi`, `common/`, or `api/`
- [ ] Changes comply with the Psi License ([LICENSE](LICENSE)) and do not remove upstream attribution
