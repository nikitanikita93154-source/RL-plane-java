from stable_baselines3 import PPO
from Gymfirst import PlaneGame

opponent = PPO.load("model_0", device="cpu")
env = PlaneGame(opponent=opponent)

for i in range(5):

    model = PPO.load(f"model_{i}", env=env, device="cpu")

    model.learn(
        total_timesteps=50_000,
        reset_num_timesteps=False
    )

    model.save(f"model_{i + 1}")

    # Заменяем противника новым поколением
    env.opponent = PPO.load(f"model_{i + 1}", device="cpu")

env.close()