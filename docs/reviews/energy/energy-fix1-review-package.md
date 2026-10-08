# Review package: 78239071af53655de3e666da8f731323b744bfb9..a4a8cdb6dafcd44217d31cfcdf507843b76debfd

## Commits
a4a8cdb test: guard source double literal in damage deduction

## Files changed
 .../vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java   | 8 +++++++-
 1 file changed, 7 insertions(+), 1 deletion(-)

## Diff
diff --git a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
index e174dac..5b5b78e 100644
--- a/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
+++ b/src/test/java/vazkii/psi/common/legacy/player/PsiEnergyDeductionTest.java
@@ -122,21 +122,27 @@ class PsiEnergyDeductionTest {
     @Test
     void zeroAndNegativeDeductionRetainSourceArithmetic() {
         PlayerPsiState state = state(100, -5, false);
         PsiEnergyDeduction.Result zero = PsiEnergyDeduction.deduct(state, 0, -8, 0, null, false, false);
         assertResult(zero, 100, 100, -5, 0, 0, 0F, false, false);
         PsiEnergyDeduction.Result negative = PsiEnergyDeduction.deduct(state, -20, -3, 0, null, false, false);
         assertResult(negative, 100, 120, -3, 0, 0, 0F, false, false);
         assertState(state, 120, -3, false);
     }
 
-    // Catches changed floating-point promotion, rounding up, or missing available-energy cap.
+    // Catches replacing the source double literal with float, which rounds this fixture to 7.
+    @Test
+    void damageDeductionPreservesDoubleLiteralPromotion() {
+        assertEquals(6, PsiEnergyDeduction.damageDeduction(500, 500, 0.7F));
+    }
+
+    // Catches rounding up fractional deductions or missing the available-energy cap.
     @Test
     void damageDeductionTruncatesSourceFormulaAndCapsAtAvailableEnergy() {
         assertEquals(150, PsiEnergyDeduction.damageDeduction(5000, 5000, 1.5F));
         assertEquals(40, PsiEnergyDeduction.damageDeduction(5000, 40, 1.5F));
         assertEquals(1, PsiEnergyDeduction.damageDeduction(75, 100, 1F));
     }
 
     // Catches negative results or deductions when damage/player energy is not positive.
     @Test
     void damageDeductionNeverReturnsNegativeEnergy() {
