from pathlib import Path

from stable_baselines3 import PPO
from Gymfirst import PlaneGame

env = PlaneGame()

try:
    model = PPO.load(Path(__file__).with_name("line_world_model.zip"), device="cpu")
    obs, _ = env.reset()
    while True:
        action, _ = model.predict(obs, deterministic=True)
        obs, reward, terminated, truncated, _ = env.step(int(action))
        print(f"Действие: {int(action)}, награда: {reward:.1f}")

        if terminated or truncated:
            break
finally:
    env.close()
