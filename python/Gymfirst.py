import gymnasium as gym
from gymnasium import spaces
from client import JavaClient
import numpy as np


class PlaneGame(gym.Env):

    def __init__(self, opponent=None):
        super().__init__()

        self.client = JavaClient()
        self.previous_state = None
        self.opponent = opponent


        self.action_space = spaces.Discrete(4)
        self.observation_space = spaces.Box(0.0, 1.0, shape=(42,), dtype=np.float32)


    def get_observation(self, state):
        obs = []

        # Самолёты
        for name in ("plane1", "plane2"):
            plane = state[name]

            obs.extend([
                plane["x"] / 9,
                plane["y"] / 9,
                max(0, plane["health"]) / 100,
                plane["ammo"] / 10000
            ])

        # Пули
        for name in ("bullets1", "bullets2"):
            for bullet in state[name]:
                obs.extend([
                    bullet["x"] / 9,
                    bullet["y"] / 9,
                    int(bullet["active"])
                ])

        # Стена
        wall = state["wall"]

        obs.extend([
            (wall["x1"] + 2) / 13,
            (wall["x2"] + 2) / 13,
            wall["y"] / 9
        ])

        # Фаза игрового тика
        obs.append((state["tick"] % 20) / 19)

        return np.array(obs, dtype=np.float32)

    def reset(self, *, seed=None, options=None):
        super().reset(seed=seed)
        if self.opponent is None:
            self.client.send({"action": "reset"})
        else:
            self.client.send({"action1": "reset", "action2": "nothing"})
        self.previous_state = self.client.receive()
        observation = self.get_observation(self.previous_state)
        return observation, {}

    def calculate_reward(self, state):
        previous = self.previous_state
        previous_distance = abs(previous["plane2"]["x"] - previous["plane1"]["x"])
        distance = abs(state["plane2"]["x"] - state["plane1"]["x"])
        damage_dealt = previous["plane1"]["health"] - state["plane1"]["health"]

        return 0.1 * (previous_distance - distance) + damage_dealt / 10

    def step(self, action):
        actions = ['left','right','up','nothing']
        if self.opponent is None:
            self.client.send({"action": actions[int(action)]})
        else:
            state = self.previous_state
            opponent_state = {
                "plane1": {**state["plane2"], "y": 9 - state["plane2"]["y"]},
                "plane2": {**state["plane1"], "y": 9 - state["plane1"]["y"]},
                "bullets1": [
                    {**bullet, "y": 9 - bullet["y"] if bullet["active"] else bullet["y"]}
                    for bullet in state["bullets2"]
                ],
                "bullets2": [
                    {**bullet, "y": 9 - bullet["y"] if bullet["active"] else bullet["y"]}
                    for bullet in state["bullets1"]
                ],
                "wall": {**state["wall"], "y": 9 - state["wall"]["y"]},
                "tick": state["tick"],
            }
            opponent_obs = self.get_observation(opponent_state)
            opponent_action, _ = self.opponent.predict(opponent_obs, deterministic=True)
            self.client.send({
                "action1": actions[int(opponent_action)],
                "action2": actions[int(action)],
            })
        state = self.client.receive()

        observation = self.get_observation(state)
        reward = self.calculate_reward(state)
        terminated = state["isgameover"]
        truncated = state["tick"] >= 500 and not  terminated

        self.previous_state = state

        return observation, reward, terminated, truncated, {}

    def close(self):
        self.client.close()
