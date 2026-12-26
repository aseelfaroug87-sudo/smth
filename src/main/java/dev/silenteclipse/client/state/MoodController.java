package dev.silenteclipse.client.state;

/** One 0..1 value that drives palette and effects, eased toward the state's target. */
public final class MoodController {
    public float mood;
    public float target;

    public void update(float dt) {
        float rate = target > mood ? 8.0f : 3.0f;
        mood += (target - mood) * (1.0f - (float) Math.exp(-rate * dt));
    }
}
