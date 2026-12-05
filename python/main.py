from stable_baselines3 import PPO
from  Gymfirst import LineWorld

env = LineWorld()

model = PPO(
    policy="MlpPolicy",
    env=env,
    policy_kwargs=dict(net_arch=[64, 64]),
    verbose=1,
    device="cpu"
)

model.learn(total_timesteps=20_000)

model.save("line_world_model")

env.close()