from stable_baselines3 import PPO
from Gymfirst import LineWorld

env = LineWorld()

model = PPO.load("line_world_model", device="cpu")

obs, info = env.reset()
done = False
total_reward = 0

while not done:

    action, _ = model.predict(
        obs,
        deterministic=True
    )

    obs, reward, terminated, truncated, info = env.step(
        int(action)
    )

    total_reward += reward

    print(f"Action: {action}, Position: {obs}, Reward: {reward}")

    done = terminated or truncated

print("Total reward:", total_reward)

env.close()