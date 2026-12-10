package net.kyle.ironcube.screen;

/** Indexes of the turret settings the screen syncs; the first four double as its button ids. */
public final class TurretSettings {
	public static final int PHANTOMS = 0;
	public static final int HOSTILES = 1;
	public static final int PLAYERS = 2;
	public static final int TEAM_ONLY = 3;
	public static final int VIEWER_IS_OWNER = 4;
	/** Whether the server config allows a target kind: this plus PHANTOMS, HOSTILES or PLAYERS. */
	public static final int ALLOWED = 5;
	public static final int SIZE = 8;

	private TurretSettings() {
	}
}
