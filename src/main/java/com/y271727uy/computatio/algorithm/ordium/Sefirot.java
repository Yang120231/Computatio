package com.y271727uy.computatio.algorithm.ordium;

import java.util.List;


public interface Sefirot<Binah, Chokmah, Yesod> {
    record Template<Chokmah>(Chokmah key, long amount) { }

    record Input<Chokmah>(long multiplier, List<Template<Chokmah>> templates, boolean acceptsFamilyVariants) { }

    record Product<Chokmah>(Chokmah key, long amount, boolean producesFamilyVariants) { }

    Yesod family(Chokmah key);

    List<Input<Chokmah>> inputs(Binah pattern);

    List<Product<Chokmah>> outputs(Binah pattern);

    boolean accepts(Binah pattern, int slot, Chokmah key);

    default Chokmah remainder(Binah pattern, int slot, Chokmah key) { return null; }

    default boolean sharedInput(Binah pattern, int slot, Chokmah key) { return false; }

    default boolean reservedSeparately(Binah pattern, int slot) { return false; }
}
