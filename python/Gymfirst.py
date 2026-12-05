
import gymnasium as gym
from gymnasium import spaces


class LineWorld(gym.Env):

    def __init__(self):
        super().__init__()

        self.size = 5
        self.position = 0
        self.goal = 4

        self.steps = 0
        self.max_steps = 20

        self.action_space = spaces.Discrete(2)
        self.observation_space = spaces.Discrete(5)

    def reset(self, *, seed=None, options=None):
        super().reset(seed=seed)

        self.position = 0
        self.steps = 0

        return self.position, {}

    def step(self, action):
        self.steps += 1

        if action == 0:
            self.position -= 1

        elif action == 1:
            self.position += 1

        self.position = max(
            0, min(self.position, self.size - 1)
        )

        terminated = self.position == self.goal
        truncated = self.steps >= self.max_steps

        reward = 10 if terminated else -1

        return (
            self.position,
            reward,
            terminated,
            truncated,
            {}
        )
