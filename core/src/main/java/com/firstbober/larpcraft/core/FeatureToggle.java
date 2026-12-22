package com.firstbober.larpcraft.core;

/** A GCAPI config with a switch that must agree with the registries for the lifetime of the game. */
public interface FeatureToggle {
    /** Captures the local switch after GCAPI's first load, before any game registry events. */
    void captureStartupToggle();
}
