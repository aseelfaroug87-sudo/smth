package dev.silenteclipse.client.state;

public enum MenuState {
    IDLE(0.0f), HOVER(0.45f), ACTIVE(0.8f), TRANSITION(1.0f), SUBMENU(0.25f), WARNING(0.95f);

    public final float moodTarget;

    MenuState(float moodTarget) {
        this.moodTarget = moodTarget;
    }
}
