from stable_baselines3 import PPO
from Gymfirst import PlaneGame

env = PlaneGame()

model = PPO(
    policy="MlpPolicy",
    env=env,
    policy_kwargs=dict(net_arch=[64, 64]),
    verbose=1,
    device="cpu"
)

for i in range(5):
    model.learn(total_timesteps=50_000)

    model.save(f"line_world_model_{i}")

env.close()
