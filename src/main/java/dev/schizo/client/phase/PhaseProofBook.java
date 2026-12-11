/*
 * Licensed under the MIT License.
 * Zio is not affiliated with or endorsed by Mio.
 */

package dev.schizo.client.phase;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * PH-12/13: a proof without the current pin is stale, and a stale proof never
 * armed a commit. The book is the only writer of proofs in the client.
 */
public final class PhaseProofBook {
   public record Proof(long seed, String pin, double delta, int quietTicks, boolean corrected) {
      public Proof {
         Objects.requireNonNull(pin, "pin");
      }

      public boolean valid(String expectedPin) {
         return !this.corrected && this.delta > 1.0 && this.quietTicks >= PhaseMachine.QUIET_TICKS
            && this.pin.equals(expectedPin);
      }
   }

   public static final int MAX_PROOFS_PER_CLASS = 64;

   private final PhaseMachine.Tier tier;
   private final String pin;
   private final Set<PhaseMachine.PhaseClass> enabled = EnumSet.allOf(PhaseMachine.PhaseClass.class);
   private final Map<PhaseMachine.PhaseClass, List<Proof>> byClass = new EnumMap<>(PhaseMachine.PhaseClass.class);

   public PhaseProofBook(PhaseMachine.Tier tier, String pin) {
      this.tier = Objects.requireNonNull(tier, "tier");
      this.pin = Objects.requireNonNull(pin, "pin");
   }

   public void setClassEnabled(PhaseMachine.PhaseClass phaseClass, boolean on) {
      if (on) this.enabled.add(phaseClass);
      else this.enabled.remove(phaseClass);
   }

   public boolean classEnabled(PhaseMachine.PhaseClass phaseClass) {
      return this.enabled.contains(phaseClass);
   }

   public void record(PhaseMachine.PhaseClass phaseClass, Proof proof) {
      if (proof == null || !this.classEnabled(phaseClass)) return;
      List<Proof> list = this.byClass.computeIfAbsent(phaseClass, k -> new ArrayList<>());
      if (list.size() >= MAX_PROOFS_PER_CLASS) list.remove(0);
      list.add(proof);
   }

   public int validCount(PhaseMachine.PhaseClass phaseClass) {
      return (int) this.byClass.getOrDefault(phaseClass, List.of()).stream()
         .filter(p -> p.valid(this.pin)).count();
   }

   public boolean isStale(Proof proof) {
      return this.tier == PhaseMachine.Tier.P0 && !proof.pin().equals(this.pin);
   }

   public List<String> export() {
      List<String> lines = new ArrayList<>();
      for (Map.Entry<PhaseMachine.PhaseClass, List<Proof>> entry : this.byClass.entrySet()) {
         for (Proof proof : entry.getValue()) {
            lines.add(entry.getKey() + "|" + proof.seed() + "|" + proof.pin() + "|"
               + proof.delta() + "|" + proof.quietTicks() + "|" + proof.corrected());
         }
      }
      return List.copyOf(lines);
   }
}
