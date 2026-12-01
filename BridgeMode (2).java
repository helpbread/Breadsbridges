package dev.bridgeclient;

public enum BridgeMode {
	NINJA("Ninja", "Sneak at the edge. You walk backward (hold S)."),
	TELLY("Telly", "Auto sprint-jump forward, places mid-air."),
	CHACHA("Cha-Cha", "1 flat, 2 in a stack, hops over stacks. No sneak."),
	BREEZILY("Breezily", "Backward zigzag with long strafes.");

	public final String label;
	public final String blurb;

	BridgeMode(String label, String blurb) {
		this.label = label;
		this.blurb = blurb;
	}

	public String keyName() {
		return "key.bridgeclient." + name().toLowerCase();
	}
}
